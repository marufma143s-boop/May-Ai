package com.example.device

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import android.util.Log
import com.example.core.PendingAgentAction
import java.io.BufferedReader
import java.io.InputStreamReader

private const val TAG = "DeviceControlManager"

data class ToolExecutionResult(
    val success: Boolean,
    val message: String,
    val navigateToScreen: String? = null
)

data class InstalledAppInfo(
    val label: String,
    val packageName: String
)

/**
 * Executes legitimate, permission-safe Android device operations via official Intents & APIs.
 * Never bypasses Android permissions or reports false success.
 */
class DeviceControlManager(private val context: Context) {

    fun executeAction(action: PendingAgentAction): ToolExecutionResult {
        val primary = action.parameters["primary"].orEmpty()
        val secondary = action.parameters["secondary"].orEmpty()

        return when (action.toolName) {
            "open_settings_wifi" -> openSettings(Settings.ACTION_WIFI_SETTINGS, "Wi-Fi settings")
            "open_settings_bluetooth" -> openSettings(Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth settings")
            "open_settings_location" -> openSettings(Settings.ACTION_LOCATION_SOURCE_SETTINGS, "Location settings")
            "open_settings_display" -> openSettings(Settings.ACTION_DISPLAY_SETTINGS, "Display settings")
            "open_settings_sound" -> openSettings(Settings.ACTION_SOUND_SETTINGS, "Sound settings")
            "open_settings_notifications" -> openNotificationSettings()
            "open_settings_accessibility" -> openSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS, "Accessibility settings")
            "open_app_settings" -> openAppSettings()
            "launch_app" -> launchAppByName(primary)
            "prepare_call" -> openDialer(primary)
            "prepare_sms" -> prepareSms(primary, secondary)
            "prepare_email" -> prepareEmail(primary, secondary)
            "set_alarm" -> setAlarm(primary, secondary)
            "open_camera_vision" -> ToolExecutionResult(true, "Opening Camera Vision.", navigateToScreen = "CAMERA_VISION")
            "open_document_picker" -> ToolExecutionResult(true, "Ready to select a document.", navigateToScreen = "CAMERA_VISION")
            else -> ToolExecutionResult(false, "Tool '${action.toolName}' is not supported on this device.")
        }
    }

    fun openSettings(action: String, label: String): ToolExecutionResult {
        return try {
            val intent = Intent(action).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ToolExecutionResult(true, "Opened $label.")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open $label", e)
            ToolExecutionResult(false, "Could not open $label: ${e.localizedMessage ?: "unsupported intent"}.")
        }
    }

    fun openNotificationSettings(): ToolExecutionResult {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        return try {
            context.startActivity(intent)
            ToolExecutionResult(true, "Opened notification settings.")
        } catch (e: Exception) {
            ToolExecutionResult(false, "Could not open notification settings.")
        }
    }

    fun openAppSettings(): ToolExecutionResult {
        return try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ToolExecutionResult(true, "Opened Maya AI app settings.")
        } catch (e: Exception) {
            ToolExecutionResult(false, "Could not open app settings.")
        }
    }

    fun openDialer(phoneNumber: String): ToolExecutionResult {
        return try {
            val cleaned = phoneNumber.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
            val intent = Intent(Intent.ACTION_DIAL).apply {
                data = Uri.parse(if (cleaned.isNotEmpty()) "tel:$cleaned" else "tel:")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ToolExecutionResult(
                true,
                if (cleaned.isNotEmpty()) "Opened dialer with $cleaned for your review."
                else "Opened phone dialer."
            )
        } catch (e: Exception) {
            ToolExecutionResult(false, "No dialer app available on this device.")
        }
    }

    fun prepareSms(phoneNumber: String, body: String): ToolExecutionResult {
        return try {
            val cleaned = phoneNumber.filter { it.isDigit() || it == '+' }
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("smsto:$cleaned")
                if (body.isNotBlank()) putExtra("sms_body", body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ToolExecutionResult(true, "Prepared SMS draft for your review.")
        } catch (e: Exception) {
            ToolExecutionResult(false, "No SMS app available on this device.")
        }
    }

    fun prepareEmail(recipient: String, body: String, subject: String = "Message from Maya AI"): ToolExecutionResult {
        return try {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:")
                if (recipient.contains("@")) putExtra(Intent.EXTRA_EMAIL, arrayOf(recipient.trim()))
                putExtra(Intent.EXTRA_SUBJECT, subject)
                if (body.isNotBlank()) putExtra(Intent.EXTRA_TEXT, body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ToolExecutionResult(true, "Opened email draft for your review.")
        } catch (e: Exception) {
            ToolExecutionResult(false, "No email app available on this device.")
        }
    }

    fun setAlarm(timeArg: String, label: String): ToolExecutionResult {
        return try {
            val parts = Regex("(\\d{1,2})[:.](\\d{2})").find(timeArg)
            val hour = parts?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(0, 23) ?: 8
            val minute = parts?.groupValues?.get(2)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour)
                putExtra(AlarmClock.EXTRA_MINUTES, minute)
                putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "Maya AI Alarm" })
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ToolExecutionResult(true, "Opened alarm setup for %02d:%02d.".format(hour, minute))
        } catch (e: Exception) {
            ToolExecutionResult(false, "No alarm clock handler found on this device.")
        }
    }

    fun createCalendarEvent(title: String, description: String): ToolExecutionResult {
        return try {
            val now = System.currentTimeMillis() + 3_600_000L
            val intent = Intent(Intent.ACTION_INSERT).apply {
                data = CalendarContract.Events.CONTENT_URI
                putExtra(CalendarContract.Events.TITLE, title.ifBlank { "Maya Reminder" })
                putExtra(CalendarContract.Events.DESCRIPTION, description)
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, now)
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, now + 3_600_000L)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ToolExecutionResult(true, "Opened calendar event draft.")
        } catch (e: Exception) {
            ToolExecutionResult(false, "No calendar app available on this device.")
        }
    }

    fun getLaunchableApps(): List<InstalledAppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        return resolved
            .map { info ->
                InstalledAppInfo(
                    label = info.loadLabel(pm).toString(),
                    packageName = info.activityInfo.packageName
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun launchAppByName(nameQuery: String): ToolExecutionResult {
        if (nameQuery.isBlank()) return ToolExecutionResult(false, "No app name specified.")
        val target = getLaunchableApps().firstOrNull {
            it.label.contains(nameQuery.trim(), ignoreCase = true) ||
                it.packageName.contains(nameQuery.trim(), ignoreCase = true)
        } ?: return ToolExecutionResult(false, "Could not find an installed app matching '$nameQuery'.")

        return launchPackage(target.packageName, target.label)
    }

    fun launchPackage(packageName: String, label: String): ToolExecutionResult {
        return try {
            val launch = context.packageManager.getLaunchIntentForPackage(packageName)
                ?: return ToolExecutionResult(false, "$label cannot be launched directly.")
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launch)
            ToolExecutionResult(true, "Launched $label.")
        } catch (e: Exception) {
            ToolExecutionResult(false, "Failed to launch $label.")
        }
    }

    fun openExternalUrl(url: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Reads plain text files directly or renders the first PDF page as a Bitmap for multimodal Gemini analysis.
     */
    fun readDocumentForAnalysis(uri: Uri): Pair<String?, Bitmap?> {
        val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
        return if (mime.contains("pdf")) {
            val bitmap = renderFirstPdfPage(uri)
            val text = tryExtractPdfNote(uri)
            text to bitmap
        } else {
            val text = try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to read text document", e)
                null
            }
            text to null
        }
    }

    private fun renderFirstPdfPage(uri: Uri): Bitmap? {
        var fd: ParcelFileDescriptor? = null
        return try {
            fd = context.contentResolver.openFileDescriptor(uri, "r") ?: return null
            PdfRenderer(fd).use { renderer ->
                if (renderer.pageCount <= 0) return null
                renderer.openPage(0).use { page ->
                    val width = page.width.coerceAtMost(1440)
                    val scale = width.toFloat() / page.width.toFloat()
                    val height = (page.height * scale).toInt().coerceAtLeast(1)
                    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(android.graphics.Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bmp
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to render PDF page", e)
            null
        } finally {
            runCatching { fd?.close() }
        }
    }

    private fun tryExtractPdfNote(uri: Uri): String {
        return try {
            val pfd = context.contentResolver.openFileDescriptor(uri, "r")
            val pageCount = pfd?.use { descriptor ->
                PdfRenderer(descriptor).use { it.pageCount }
            } ?: 0
            "PDF document with $pageCount page(s). Analyze the attached rendered page visually."
        } catch (e: Exception) {
            "PDF document attached."
        }
    }
}
