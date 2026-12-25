package com.echocycle.app.system

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

enum class OemBrand(val displayName: String) {
    SAMSUNG("Samsung · One UI"),
    XIAOMI_REDMI("Xiaomi / Redmi · HyperOS"),
    GENERIC("Android")
}

enum class OemTipAction {
    BATTERY,
    XIAOMI_AUTOSTART,
    APP_INFO
}

data class OemTip(
    val title: String,
    val description: String,
    val actionLabel: String,
    val action: OemTipAction
)

object OemCompatibilityHelper {

    fun detectOemBrand(
        manufacturer: String = Build.MANUFACTURER.orEmpty(),
        brand: String = Build.BRAND.orEmpty()
    ): OemBrand {
        val m = manufacturer.lowercase()
        val b = brand.lowercase()
        return when {
            m.contains("samsung") || b.contains("samsung") -> OemBrand.SAMSUNG
            m.contains("xiaomi") || m.contains("redmi") || m.contains("poco") ||
                b.contains("xiaomi") || b.contains("redmi") || b.contains("poco") -> OemBrand.XIAOMI_REDMI
            else -> OemBrand.GENERIC
        }
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun openWriteSettings(context: Context) {
        val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startSafely(context, intent) { openAppDetails(context) }
    }

    fun openNotificationListenerSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startSafely(context, intent) { openAppDetails(context) }
    }

    fun openBatterySettings(context: Context) {
        val requestIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startSafely(context, requestIntent) {
            val listIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startSafely(context, listIntent) { openAppDetails(context) }
        }
    }

    fun openXiaomiAutostart(context: Context) {
        val candidates = listOf(
            ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
            ComponentName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity")
        )
        for (component in candidates) {
            val intent = Intent().apply {
                this.component = component
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(intent)
                return
            } catch (_: Exception) {
                // try next candidate
            }
        }
        openAppDetails(context)
    }

    fun openAppDetails(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun getOemChecklist(brand: OemBrand): List<OemTip> = when (brand) {
        OemBrand.SAMSUNG -> listOf(
            OemTip(
                title = "Batería sin restricciones",
                description = "En One UI evita que Samsung suspenda EchoCycle: pon la batería en «Sin restricciones».",
                actionLabel = "Abrir batería",
                action = OemTipAction.BATTERY
            ),
            OemTip(
                title = "Excluir de suspensión profunda",
                description = "Si notas que deja de rotar tras horas en reposo, revisa Cuidado del dispositivo → Batería → Apps nunca en suspensión.",
                actionLabel = "Info de la app",
                action = OemTipAction.APP_INFO
            ),
            OemTip(
                title = "Nota sobre Dual-SIM",
                description = "Android estándar rota el tono principal (SIM 1). Usa «Probar tono real» para confirmar cómo responde tu One UI.",
                actionLabel = "Ver ajustes",
                action = OemTipAction.APP_INFO
            )
        )

        OemBrand.XIAOMI_REDMI -> listOf(
            OemTip(
                title = "Inicio automático (imprescindible)",
                description = "En HyperOS/MIUI activa «Inicio automático en segundo plano» para EchoCycle o el sistema matará el servicio.",
                actionLabel = "Abrir inicio auto",
                action = OemTipAction.XIAOMI_AUTOSTART
            ),
            OemTip(
                title = "Ahorro de batería: Sin restricciones",
                description = "Cambia el ahorro de batería de la app a «Sin restricciones» y pon el candado en apps recientes si es necesario.",
                actionLabel = "Sin restricciones",
                action = OemTipAction.BATTERY
            ),
            OemTip(
                title = "Dual-SIM y tonos del sistema",
                description = "Si tu Redmi usa dos SIMs o WhatsApp con sonido propio, deja la app en «Predeterminado» y prueba con el botón real.",
                actionLabel = "Info de la app",
                action = OemTipAction.APP_INFO
            )
        )

        OemBrand.GENERIC -> listOf(
            OemTip(
                title = "Optimización de batería",
                description = "Desactiva la restricción de batería para que Android mantenga activo el escucha de notificaciones.",
                actionLabel = "Abrir batería",
                action = OemTipAction.BATTERY
            ),
            OemTip(
                title = "Apps con sonido propio",
                description = "Si alguna app (como WhatsApp) usa un tono fijo propio, cámbialo una sola vez a «Predeterminado del sistema».",
                actionLabel = "Info de la app",
                action = OemTipAction.APP_INFO
            )
        )
    }

    private fun startSafely(context: Context, intent: Intent, fallback: () -> Unit) {
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            fallback()
        } catch (_: SecurityException) {
            fallback()
        }
    }
}
