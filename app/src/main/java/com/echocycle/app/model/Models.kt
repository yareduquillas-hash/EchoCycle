package com.echocycle.app.model

import kotlinx.serialization.Serializable

@Serializable
enum class ChannelType(val label: String) {
    NOTIFICATION("Notificaciones"),
    CALL("Llamadas")
}

@Serializable
enum class RotationMode(val label: String) {
    SEQUENTIAL("En orden"),
    SHUFFLE_BAG("Aleatorio sin repetir")
}

@Serializable
enum class AppSkin(
    val title: String,
    val subtitle: String,
    val badge: String
) {
    GEMINI_SILK(
        title = "Gemini Silk",
        subtitle = "Aura oscura fluida, orbe orgánico y cristal sutil",
        badge = "Predeterminado"
    ),
    M3_ARCADE(
        title = "M3 Expressive Arcade",
        subtitle = "Táctil, vibrante y con física de resorte juguetona",
        badge = "Expresivo"
    ),
    LIQUID_GLASS_HUD(
        title = "Liquid Glass HUD",
        subtitle = "Paneles de cristal esmerilado con acentos tipo HUD",
        badge = "Glass"
    )
}

@Serializable
enum class PackEmblem(val id: String, val label: String) {
    NEEDLE("needle", "Aguja"),
    GRUB("grub", "Gusano"),
    FLEA("flea", "Pulga"),
    CROWN("crown", "Corona"),
    GAMEPAD("gamepad", "Mando"),
    FLAME("flame", "Llama"),
    BELL("bell", "Campana"),
    DISC("disc", "Disco"),
    HEADPHONES("headphones", "Cascos"),
    FEATHER("feather", "Pluma");

    companion object {
        fun fromId(id: String): PackEmblem =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NEEDLE
    }
}

@Serializable
data class SoundClip(
    val id: String,
    val displayName: String,
    val mediaStoreUri: String,
    val durationMs: Long = 0L,
    val mimeType: String = "audio/mpeg",
    val waveformBars: List<Float> = emptyList()
)

@Serializable
data class SoundPack(
    val id: String,
    val name: String,
    val subtitle: String = "",
    val emblem: PackEmblem = PackEmblem.NEEDLE,
    val seedColorHex: Long = 0xFFFF3B5CL,
    val channelType: ChannelType = ChannelType.NOTIFICATION,
    val clips: List<SoundClip> = emptyList(),
    val currentIndex: Int = 0,
    val shuffleBag: List<String> = emptyList(),
    val lastPlayedClipId: String? = null
) {
    val activeClip: SoundClip?
        get() = clips.getOrNull(currentIndex.coerceIn(0, (clips.size - 1).coerceAtLeast(0)))
}

@Serializable
data class RotationHistoryEntry(
    val timestampMs: Long,
    val channelType: ChannelType,
    val packName: String,
    val clipName: String,
    val triggerSource: String
)

@Serializable
data class EchoState(
    val packs: List<SoundPack> = defaultStarterPacks(),
    val activeNotificationPackId: String? = STARTER_HORNET_NOTIF_ID,
    val activeCallPackId: String? = STARTER_HORNET_CALL_ID,
    val notificationRotationEnabled: Boolean = false,
    val callRotationEnabled: Boolean = false,
    val rotationMode: RotationMode = RotationMode.SHUFFLE_BAG,
    val debounceMs: Long = 1500L,
    val skipWhenSilentOrDnd: Boolean = true,
    val selectedSkin: AppSkin = AppSkin.GEMINI_SILK,
    val originalNotificationUri: String? = null,
    val originalRingtoneUri: String? = null,
    val lastRotationTimeMs: Long = 0L,
    val totalRotations: Int = 0,
    val recentHistory: List<RotationHistoryEntry> = emptyList()
) {
    fun activePack(channelType: ChannelType): SoundPack? {
        val id = if (channelType == ChannelType.NOTIFICATION) {
            activeNotificationPackId
        } else {
            activeCallPackId
        }
        return packs.firstOrNull { it.id == id && it.channelType == channelType }
            ?: packs.firstOrNull { it.channelType == channelType }
    }

    fun packsFor(channelType: ChannelType): List<SoundPack> =
        packs.filter { it.channelType == channelType }

    fun isEnabled(channelType: ChannelType): Boolean =
        if (channelType == ChannelType.NOTIFICATION) notificationRotationEnabled else callRotationEnabled
}

const val STARTER_HORNET_NOTIF_ID = "starter_hornet_notif"
const val STARTER_GRUBS_NOTIF_ID = "starter_grubs_notif"
const val STARTER_FLEAS_NOTIF_ID = "starter_fleas_notif"
const val STARTER_HORNET_CALL_ID = "starter_hornet_call"

fun defaultStarterPacks(): List<SoundPack> = listOf(
    SoundPack(
        id = STARTER_HORNET_NOTIF_ID,
        name = "Hornet · Silksong",
        subtitle = "Shaw!, Adino!, Garama!, Hegale!",
        emblem = PackEmblem.NEEDLE,
        seedColorHex = 0xFFFF3B5CL,
        channelType = ChannelType.NOTIFICATION
    ),
    SoundPack(
        id = STARTER_GRUBS_NOTIF_ID,
        name = "Gusanos · Hollow Knight",
        subtitle = "Mwa-wa-wa!, risitas y saltos de Grubs",
        emblem = PackEmblem.GRUB,
        seedColorHex = 0xFF22C55EL,
        channelType = ChannelType.NOTIFICATION
    ),
    SoundPack(
        id = STARTER_FLEAS_NOTIF_ID,
        name = "Pulgas · Silksong",
        subtitle = "Awoo!, chirridos de la Caravana",
        emblem = PackEmblem.FLEA,
        seedColorHex = 0xFFF59E0BL,
        channelType = ChannelType.NOTIFICATION
    ),
    SoundPack(
        id = STARTER_HORNET_CALL_ID,
        name = "Hornet · Llamadas",
        subtitle = "Temas y remixes largos para llamadas",
        emblem = PackEmblem.CROWN,
        seedColorHex = 0xFFFF3B5CL,
        channelType = ChannelType.CALL
    )
)
