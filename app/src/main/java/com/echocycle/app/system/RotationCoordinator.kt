package com.echocycle.app.system

import android.content.Context
import com.echocycle.app.data.EchoRepository
import com.echocycle.app.domain.QueueRotator
import com.echocycle.app.model.ChannelType
import com.echocycle.app.model.RotationHistoryEntry
import com.echocycle.app.model.SoundClip
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

data class RotationEventResult(
    val rotated: Boolean,
    val message: String,
    val playedClip: SoundClip? = null,
    val nextClip: SoundClip? = null,
    val channelType: ChannelType
)

object RotationCoordinator {

    private const val MAX_HISTORY = 15

    private val _rotationEvents = MutableSharedFlow<RotationEventResult>(extraBufferCapacity = 16)
    val rotationEvents: SharedFlow<RotationEventResult> = _rotationEvents.asSharedFlow()

    suspend fun activatePack(
        context: Context,
        packId: String
    ): RotationEventResult {
        val state = EchoRepository.getState(context)
        val pack = state.packs.firstOrNull { it.id == packId }
            ?: return RotationEventResult(false, "No se encontró el pack seleccionado.", channelType = ChannelType.NOTIFICATION)

        val channel = pack.channelType
        val currentSystemUri = SystemToneApplier.getCurrentDefaultUri(context, channel)?.toString()

        EchoRepository.updateState(context) { cur ->
            val withBackup = when (channel) {
                ChannelType.NOTIFICATION ->
                    if (cur.originalNotificationUri == null && currentSystemUri != null) {
                        cur.copy(originalNotificationUri = currentSystemUri)
                    } else cur

                ChannelType.CALL ->
                    if (cur.originalRingtoneUri == null && currentSystemUri != null) {
                        cur.copy(originalRingtoneUri = currentSystemUri)
                    } else cur
            }
            when (channel) {
                ChannelType.NOTIFICATION -> withBackup.copy(activeNotificationPackId = pack.id)
                ChannelType.CALL -> withBackup.copy(activeCallPackId = pack.id)
            }
        }

        val clip = pack.activeClip
        if (clip != null && SystemToneApplier.canWriteSettings(context)) {
            SystemToneApplier.applySystemTone(context, channel, clip.mediaStoreUri)
        }

        val msg = if (clip != null) {
            "Pack \"${pack.name}\" activo · listo: ${clip.displayName}"
        } else {
            "Pack \"${pack.name}\" seleccionado · añade audios para rotar"
        }
        return RotationEventResult(true, msg, nextClip = clip, channelType = channel)
    }

    suspend fun selectClipAsNext(
        context: Context,
        packId: String,
        clipIndex: Int
    ): RotationEventResult {
        var appliedClip: SoundClip? = null
        var channel = ChannelType.NOTIFICATION
        var isPackActive = false

        EchoRepository.updateState(context) { state ->
            val pack = state.packs.firstOrNull { it.id == packId } ?: return@updateState state
            channel = pack.channelType
            if (pack.clips.isEmpty()) return@updateState state
            val clamped = clipIndex.coerceIn(0, pack.clips.lastIndex)
            appliedClip = pack.clips[clamped]
            isPackActive = state.activePack(channel)?.id == pack.id
            state.copy(
                packs = state.packs.map {
                    if (it.id == packId) it.copy(currentIndex = clamped) else it
                }
            )
        }

        val target = appliedClip
            ?: return RotationEventResult(false, "Audio no encontrado.", channelType = channel)

        if (isPackActive && SystemToneApplier.canWriteSettings(context)) {
            when (val res = SystemToneApplier.applySystemTone(context, channel, target.mediaStoreUri)) {
                is ApplyResult.Success -> Unit
                ApplyResult.PermissionMissing ->
                    return RotationEventResult(false, "Falta permiso Modificar ajustes del sistema.", channelType = channel)
                ApplyResult.InvalidUri ->
                    return RotationEventResult(false, "El archivo de audio ya no existe en el teléfono.", channelType = channel)
                is ApplyResult.Error ->
                    return RotationEventResult(false, res.message, channelType = channel)
            }
        }

        val result = RotationEventResult(
            rotated = true,
            message = "Siguiente cargado: \"${target.displayName}\"",
            nextClip = target,
            channelType = channel
        )
        _rotationEvents.tryEmit(result)
        return result
    }

    suspend fun rotateAfterEvent(
        context: Context,
        channelType: ChannelType,
        triggerSource: String,
        forceManual: Boolean = false
    ): RotationEventResult {
        val now = System.currentTimeMillis()
        val state = EchoRepository.getState(context)

        if (!forceManual && !state.isEnabled(channelType)) {
            return RotationEventResult(false, "Rotación pausada.", channelType = channelType)
        }

        val activePack = state.activePack(channelType)
            ?: return RotationEventResult(false, "No hay un pack activo.", channelType = channelType)

        if (activePack.clips.isEmpty()) {
            return RotationEventResult(false, "Agrega audios al pack \"${activePack.name}\" primero.", channelType = channelType)
        }

        if (!forceManual && state.skipWhenSilentOrDnd && SystemToneApplier.isPhoneSilentOrDnd(context)) {
            return RotationEventResult(false, "Omitido: teléfono en silencio o No Molestar.", channelType = channelType)
        }

        if (!forceManual && (now - state.lastRotationTimeMs) < state.debounceMs) {
            return RotationEventResult(false, "Cooldown activo.", channelType = channelType)
        }

        if (!SystemToneApplier.canWriteSettings(context)) {
            return RotationEventResult(false, "Activa \"Modificar ajustes del sistema\" para rotar tonos.", channelType = channelType)
        }

        val step = QueueRotator.advance(activePack, state.rotationMode)
        val nextClip = step.nextClip
            ?: return RotationEventResult(false, "Sin clips disponibles.", channelType = channelType)

        // Back up original system tone once before our first write.
        val currentDefault = SystemToneApplier.getCurrentDefaultUri(context, channelType)?.toString()

        when (val applyRes = SystemToneApplier.applySystemTone(context, channelType, nextClip.mediaStoreUri)) {
            is ApplyResult.Success -> {
                val entry = RotationHistoryEntry(
                    timestampMs = now,
                    channelType = channelType,
                    packName = activePack.name,
                    clipName = nextClip.displayName,
                    triggerSource = triggerSource
                )
                EchoRepository.updateState(context) { cur ->
                    val withBackup = when (channelType) {
                        ChannelType.NOTIFICATION ->
                            if (cur.originalNotificationUri == null && currentDefault != null) {
                                cur.copy(originalNotificationUri = currentDefault)
                            } else cur
                        ChannelType.CALL ->
                            if (cur.originalRingtoneUri == null && currentDefault != null) {
                                cur.copy(originalRingtoneUri = currentDefault)
                            } else cur
                    }
                    withBackup.copy(
                        packs = withBackup.packs.map {
                            if (it.id == step.updatedPack.id) step.updatedPack else it
                        },
                        lastRotationTimeMs = now,
                        totalRotations = withBackup.totalRotations + 1,
                        recentHistory = (listOf(entry) + withBackup.recentHistory).take(MAX_HISTORY)
                    )
                }

                val result = RotationEventResult(
                    rotated = true,
                    message = "Próximo tono: \"${nextClip.displayName}\"",
                    playedClip = step.playedClip,
                    nextClip = nextClip,
                    channelType = channelType
                )
                _rotationEvents.tryEmit(result)
                return result
            }

            ApplyResult.PermissionMissing ->
                return RotationEventResult(false, "Falta el permiso Modificar ajustes del sistema.", channelType = channelType)

            ApplyResult.InvalidUri ->
                return RotationEventResult(false, "El URI del audio no es válido. Vuelve a importarlo.", channelType = channelType)

            is ApplyResult.Error ->
                return RotationEventResult(false, applyRes.message, channelType = channelType)
        }
    }
}
