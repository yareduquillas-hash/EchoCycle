package com.echocycle.app.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.echocycle.app.data.EchoRepository
import com.echocycle.app.data.MediaStoreToneImporter
import com.echocycle.app.data.PackArchiveManager
import com.echocycle.app.domain.QueueRotator
import com.echocycle.app.model.AppSkin
import com.echocycle.app.model.ChannelType
import com.echocycle.app.model.EchoState
import com.echocycle.app.model.PackEmblem
import com.echocycle.app.model.RotationMode
import com.echocycle.app.model.SoundPack
import com.echocycle.app.system.ClipAudioPreviewer
import com.echocycle.app.system.OemBrand
import com.echocycle.app.system.OemCompatibilityHelper
import com.echocycle.app.system.PhoneSoundState
import com.echocycle.app.system.RotationCoordinator
import com.echocycle.app.system.SystemToneApplier
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class PermissionSnapshot(
    val canWriteSettings: Boolean = false,
    val notificationListenerEnabled: Boolean = false,
    val hasPhoneState: Boolean = false,
    val hasPostNotifications: Boolean = false,
    val ignoringBattery: Boolean = false,
    val soundState: PhoneSoundState = PhoneSoundState.NORMAL
) {
    val allNotifReady: Boolean get() = canWriteSettings && notificationListenerEnabled
}

data class EchoUiState(
    val echoState: EchoState = EchoState(),
    val selectedChannel: ChannelType = ChannelType.NOTIFICATION,
    val permissions: PermissionSnapshot = PermissionSnapshot(),
    val oemBrand: OemBrand = OemCompatibilityHelper.detectOemBrand(),
    val playingClipId: String? = null,
    val isImporting: Boolean = false,
    val rotationPulseToken: Int = 0
) {
    val activePack: SoundPack? get() = echoState.activePack(selectedChannel)
    val channelPacks: List<SoundPack> get() = echoState.packsFor(selectedChannel)
    val isChannelEnabled: Boolean get() = echoState.isEnabled(selectedChannel)
}

class EchoViewModel(application: Application) : AndroidViewModel(application) {

    private val ctx get() = getApplication<Application>()
    private val previewer = ClipAudioPreviewer(application)

    private val selectedChannel = MutableStateFlow(ChannelType.NOTIFICATION)
    private val permissions = MutableStateFlow(readPermissions())
    private val isImporting = MutableStateFlow(false)
    private val rotationPulse = MutableStateFlow(0)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val uiState: StateFlow<EchoUiState> = combine(
        EchoRepository.observeState(application),
        selectedChannel,
        permissions,
        previewer.playingClipId,
        combine(isImporting, rotationPulse) { imp, pulse -> imp to pulse }
    ) { echoState, channel, perms, playingId, (imp, pulse) ->
        EchoUiState(
            echoState = echoState,
            selectedChannel = channel,
            permissions = perms,
            playingClipId = playingId,
            isImporting = imp,
            rotationPulseToken = pulse
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EchoUiState(permissions = readPermissions())
    )

    init {
        viewModelScope.launch {
            RotationCoordinator.rotationEvents.collect { event ->
                if (event.rotated) {
                    rotationPulse.value += 1
                    refreshPermissions()
                }
            }
        }
    }

    fun refreshPermissions() {
        permissions.value = readPermissions()
    }

    private fun readPermissions(): PermissionSnapshot = PermissionSnapshot(
        canWriteSettings = SystemToneApplier.canWriteSettings(ctx),
        notificationListenerEnabled = SystemToneApplier.isNotificationListenerEnabled(ctx),
        hasPhoneState = SystemToneApplier.hasPhoneStatePermission(ctx),
        hasPostNotifications = SystemToneApplier.hasPostNotificationsPermission(ctx),
        ignoringBattery = OemCompatibilityHelper.isIgnoringBatteryOptimizations(ctx),
        soundState = SystemToneApplier.getCurrentSoundState(ctx)
    )

    fun selectChannel(channel: ChannelType) {
        selectedChannel.value = channel
        previewer.stop()
    }

    fun toggleRotationEnabled(channel: ChannelType) {
        viewModelScope.launch {
            val perms = readPermissions()
            permissions.value = perms

            val currentlyEnabled = EchoRepository.getState(ctx).isEnabled(channel)
            if (!currentlyEnabled) {
                if (!perms.canWriteSettings) {
                    _messages.tryEmit("Activa primero «Modificar ajustes del sistema» en Ajustes.")
                    return@launch
                }
                if (channel == ChannelType.NOTIFICATION && !perms.notificationListenerEnabled) {
                    _messages.tryEmit("Activa primero «Acceso a notificaciones» en Ajustes.")
                    return@launch
                }
                if (channel == ChannelType.CALL && !perms.hasPhoneState) {
                    _messages.tryEmit("Concede el permiso de llamadas en Ajustes para rotar ringtones.")
                    return@launch
                }
            }

            val updated = EchoRepository.updateState(ctx) { cur ->
                when (channel) {
                    ChannelType.NOTIFICATION -> cur.copy(notificationRotationEnabled = !cur.notificationRotationEnabled)
                    ChannelType.CALL -> cur.copy(callRotationEnabled = !cur.callRotationEnabled)
                }
            }

            val nowEnabled = updated.isEnabled(channel)
            if (nowEnabled) {
                val clip = updated.activePack(channel)?.activeClip
                if (clip != null) {
                    SystemToneApplier.applySystemTone(ctx, channel, clip.mediaStoreUri)
                    _messages.tryEmit("Rotación activada · próximo: ${clip.displayName}")
                } else {
                    _messages.tryEmit("Rotación activada · agrega audios a tu pack")
                }
                rotationPulse.value += 1
            } else {
                _messages.tryEmit("Rotación de ${channel.label.lowercase()} en pausa")
            }
        }
    }

    fun activatePack(packId: String) {
        viewModelScope.launch {
            previewer.stop()
            val res = RotationCoordinator.activatePack(ctx, packId)
            rotationPulse.value += 1
            _messages.tryEmit(res.message)
        }
    }

    fun createPack(
        name: String,
        subtitle: String,
        emblem: PackEmblem,
        seedColorHex: Long,
        channelType: ChannelType
    ) {
        viewModelScope.launch {
            val cleanName = name.trim().ifBlank { "Nuevo pack" }
            val newPack = SoundPack(
                id = UUID.randomUUID().toString(),
                name = cleanName,
                subtitle = subtitle.trim(),
                emblem = emblem,
                seedColorHex = seedColorHex,
                channelType = channelType
            )
            EchoRepository.updateState(ctx) { cur ->
                val withPack = cur.copy(packs = cur.packs + newPack)
                when (channelType) {
                    ChannelType.NOTIFICATION -> withPack.copy(activeNotificationPackId = newPack.id)
                    ChannelType.CALL -> withPack.copy(activeCallPackId = newPack.id)
                }
            }
            selectedChannel.value = channelType
            _messages.tryEmit("Pack «$cleanName» creado")
        }
    }

    fun updatePack(
        packId: String,
        name: String,
        subtitle: String,
        emblem: PackEmblem,
        seedColorHex: Long
    ) {
        viewModelScope.launch {
            EchoRepository.updateState(ctx) { cur ->
                cur.copy(
                    packs = cur.packs.map { pack ->
                        if (pack.id == packId) {
                            pack.copy(
                                name = name.trim().ifBlank { pack.name },
                                subtitle = subtitle.trim(),
                                emblem = emblem,
                                seedColorHex = seedColorHex
                            )
                        } else pack
                    }
                )
            }
            _messages.tryEmit("Pack actualizado")
        }
    }

    fun deletePack(packId: String) {
        viewModelScope.launch {
            previewer.stop()
            val packToRemove = EchoRepository.getState(ctx).packs.firstOrNull { it.id == packId } ?: return@launch
            packToRemove.clips.forEach { MediaStoreToneImporter.deleteMediaStoreUri(ctx, it.mediaStoreUri) }

            EchoRepository.updateState(ctx) { cur ->
                val remaining = cur.packs.filterNot { it.id == packId }
                cur.copy(
                    packs = remaining,
                    activeNotificationPackId = if (cur.activeNotificationPackId == packId) {
                        remaining.firstOrNull { it.channelType == ChannelType.NOTIFICATION }?.id
                    } else cur.activeNotificationPackId,
                    activeCallPackId = if (cur.activeCallPackId == packId) {
                        remaining.firstOrNull { it.channelType == ChannelType.CALL }?.id
                    } else cur.activeCallPackId
                )
            }
            _messages.tryEmit("Pack «${packToRemove.name}» eliminado")
        }
    }

    fun importAudioUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val targetPack = uiState.value.activePack ?: run {
            _messages.tryEmit("Crea o selecciona un pack primero.")
            return
        }

        viewModelScope.launch {
            isImporting.value = true
            try {
                val imported = uris.mapNotNull { uri ->
                    MediaStoreToneImporter.importAudioUri(
                        context = ctx,
                        sourceUri = uri,
                        packId = targetPack.id,
                        channelType = targetPack.channelType
                    ).getOrNull()
                }

                if (imported.isEmpty()) {
                    _messages.tryEmit("No se pudieron importar los archivos seleccionados.")
                    return@launch
                }

                var firstToApply: String? = null
                EchoRepository.updateState(ctx) { cur ->
                    cur.copy(
                        packs = cur.packs.map { p ->
                            if (p.id == targetPack.id) {
                                val wasEmpty = p.clips.isEmpty()
                                val merged = p.clips + imported
                                if (wasEmpty) firstToApply = merged.first().mediaStoreUri
                                p.copy(
                                    clips = merged,
                                    shuffleBag = QueueRotator.freshBag(
                                        p.copy(clips = merged),
                                        merged.getOrNull(p.currentIndex.coerceIn(0, merged.lastIndex))?.id
                                    )
                                )
                            } else p
                        }
                    )
                }

                if (firstToApply != null && SystemToneApplier.canWriteSettings(ctx)) {
                    SystemToneApplier.applySystemTone(ctx, targetPack.channelType, firstToApply!!)
                }

                rotationPulse.value += 1
                _messages.tryEmit("Se agregaron ${imported.size} audios a «${targetPack.name}»")
            } finally {
                isImporting.value = false
            }
        }
    }

    fun removeClip(packId: String, clipId: String) {
        viewModelScope.launch {
            previewer.stop()
            val curState = EchoRepository.getState(ctx)
            val clip = curState.packs.firstOrNull { it.id == packId }?.clips?.firstOrNull { it.id == clipId }
            clip?.let { MediaStoreToneImporter.deleteMediaStoreUri(ctx, it.mediaStoreUri) }

            EchoRepository.updateState(ctx) { cur ->
                cur.copy(
                    packs = cur.packs.map { p ->
                        if (p.id == packId) QueueRotator.removeClip(p, clipId) else p
                    }
                )
            }
        }
    }

    fun reorderClips(packId: String, fromKey: Any, toKey: Any) {
        viewModelScope.launch {
            EchoRepository.updateState(ctx) { cur ->
                cur.copy(
                    packs = cur.packs.map { pack ->
                        if (pack.id == packId) {
                            val fromIdx = pack.clips.indexOfFirst { it.id == fromKey }
                            val toIdx = pack.clips.indexOfFirst { it.id == toKey }
                            if (fromIdx >= 0 && toIdx >= 0) {
                                QueueRotator.reorder(pack, fromIdx, toIdx)
                            } else pack
                        } else pack
                    }
                )
            }
        }
    }

    fun selectClipAsNext(packId: String, clipIndex: Int) {
        viewModelScope.launch {
            val res = RotationCoordinator.selectClipAsNext(ctx, packId, clipIndex)
            _messages.tryEmit(res.message)
        }
    }

    fun togglePreviewClip(clipId: String, uriString: String) {
        previewer.toggle(clipId, uriString)
    }

    fun rotateNow() {
        val channel = selectedChannel.value
        viewModelScope.launch {
            val res = RotationCoordinator.rotateAfterEvent(
                context = ctx,
                channelType = channel,
                triggerSource = "Manual",
                forceManual = true
            )
            _messages.tryEmit(res.message)
        }
    }

    fun sendTestNotification() {
        viewModelScope.launch {
            refreshPermissions()
            val pack = uiState.value.activePack
            if (pack == null || pack.clips.isEmpty()) {
                _messages.tryEmit("Agrega al menos un audio a tu pack para probarlo.")
                return@launch
            }
            val clip = pack.activeClip ?: return@launch
            if (SystemToneApplier.canWriteSettings(ctx)) {
                SystemToneApplier.applySystemTone(ctx, ChannelType.NOTIFICATION, clip.mediaStoreUri)
            }
            val posted = SystemToneApplier.postTestNotification(ctx, pack.name, clip.displayName)
            if (posted) {
                rotationPulse.value += 1
                _messages.tryEmit("Notificación real enviada (${clip.displayName})")
            } else {
                _messages.tryEmit("Concede el permiso de notificaciones para enviar la prueba.")
            }
        }
    }

    fun setRotationMode(mode: RotationMode) {
        viewModelScope.launch {
            EchoRepository.updateState(ctx) { cur ->
                cur.copy(
                    rotationMode = mode,
                    packs = if (mode == RotationMode.SHUFFLE_BAG) {
                        cur.packs.map { p ->
                            p.copy(shuffleBag = QueueRotator.freshBag(p, p.activeClip?.id))
                        }
                    } else cur.packs
                )
            }
            _messages.tryEmit("Modo: ${mode.label}")
        }
    }

    fun setDebounceMs(valueMs: Long) {
        viewModelScope.launch {
            EchoRepository.updateState(ctx) { it.copy(debounceMs = valueMs.coerceIn(500L, 5000L)) }
        }
    }

    fun setSkipWhenSilent(skip: Boolean) {
        viewModelScope.launch {
            EchoRepository.updateState(ctx) { it.copy(skipWhenSilentOrDnd = skip) }
        }
    }

    fun setAppSkin(skin: AppSkin) {
        viewModelScope.launch {
            EchoRepository.updateState(ctx) { it.copy(selectedSkin = skin) }
            _messages.tryEmit("Interfaz: ${skin.title}")
        }
    }

    fun exportPack(pack: SoundPack, onShareIntent: (Intent) -> Unit) {
        if (pack.clips.isEmpty()) {
            _messages.tryEmit("Este pack todavía no tiene audios para exportar.")
            return
        }
        viewModelScope.launch {
            isImporting.value = true
            try {
                PackArchiveManager.exportPackToZip(ctx, pack)
                    .onSuccess { file ->
                        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/zip"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_SUBJECT, "EchoCycle Pack · ${pack.name}")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        onShareIntent(Intent.createChooser(shareIntent, "Compartir pack «${pack.name}»"))
                    }
                    .onFailure {
                        _messages.tryEmit("No se pudo exportar: ${it.message}")
                    }
            } finally {
                isImporting.value = false
            }
        }
    }

    fun importPackZip(zipUri: Uri) {
        viewModelScope.launch {
            isImporting.value = true
            try {
                PackArchiveManager.importPackFromZip(ctx, zipUri, selectedChannel.value)
                    .onSuccess { newPack ->
                        EchoRepository.updateState(ctx) { cur ->
                            val updated = cur.copy(packs = cur.packs + newPack)
                            when (newPack.channelType) {
                                ChannelType.NOTIFICATION -> updated.copy(activeNotificationPackId = newPack.id)
                                ChannelType.CALL -> updated.copy(activeCallPackId = newPack.id)
                            }
                        }
                        selectedChannel.value = newPack.channelType
                        newPack.activeClip?.let { clip ->
                            if (SystemToneApplier.canWriteSettings(ctx)) {
                                SystemToneApplier.applySystemTone(ctx, newPack.channelType, clip.mediaStoreUri)
                            }
                        }
                        rotationPulse.value += 1
                        _messages.tryEmit("Pack «${newPack.name}» importado con ${newPack.clips.size} audios")
                    }
                    .onFailure {
                        _messages.tryEmit("Error importando ZIP: ${it.message}")
                    }
            } finally {
                isImporting.value = false
            }
        }
    }

    fun restoreOriginalTone(channelType: ChannelType) {
        viewModelScope.launch {
            val state = EchoRepository.getState(ctx)
            val orig = if (channelType == ChannelType.NOTIFICATION) {
                state.originalNotificationUri
            } else {
                state.originalRingtoneUri
            }
            val ok = SystemToneApplier.restoreOriginalTone(ctx, channelType, orig)
            if (ok) {
                EchoRepository.updateState(ctx) { cur ->
                    when (channelType) {
                        ChannelType.NOTIFICATION -> cur.copy(notificationRotationEnabled = false)
                        ChannelType.CALL -> cur.copy(callRotationEnabled = false)
                    }
                }
                _messages.tryEmit("Tono original de ${channelType.label.lowercase()} restaurado")
            } else {
                _messages.tryEmit("No se pudo restaurar. Verifica el permiso Modificar ajustes.")
            }
        }
    }

    override fun onCleared() {
        previewer.stop()
        super.onCleared()
    }
}
