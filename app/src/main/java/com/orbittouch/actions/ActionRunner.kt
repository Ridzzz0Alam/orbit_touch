package com.orbittouch.actions

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import com.orbittouch.util.GestureStore
import kotlin.math.max

/**
 * Performs what a [MenuEntry] does. Menu navigation (OPEN_MENU, DEVICE_MENU, NONE) is handled
 * by the service, because it is about the overlays rather than the phone.
 */
class ActionRunner(private val service: AccessibilityService) {

    private val handler = Handler(Looper.getMainLooper())
    private val audio = service.getSystemService(AudioManager::class.java)
    private val cameras = service.getSystemService(CameraManager::class.java)

    // Flashlight state comes from the system, so it stays right if another app toggles it.
    private val torchCameraId: String? = findTorchCamera()
    private var torchOn = false
    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCameraId) torchOn = enabled
        }
    }

    fun start() {
        cameras.registerTorchCallback(torchCallback, handler)
    }

    fun stop() {
        cameras.unregisterTorchCallback(torchCallback)
    }

    /** Runs a non-gesture entry. Returns false if the system refused it. */
    fun run(entry: MenuEntry): Boolean = when (entry) {
        is MenuEntry.Action -> runAction(entry.action)
        is MenuEntry.App -> launchApp(entry.packageName)
        is MenuEntry.Gesture -> playGesture(entry.id) {}
    }

    private fun runAction(action: OrbAction): Boolean = when (action) {
        OrbAction.NOTIFICATIONS -> global(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
        OrbAction.QUICK_SETTINGS -> global(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
        OrbAction.SCREENSHOT -> global(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
        OrbAction.BACK -> global(AccessibilityService.GLOBAL_ACTION_BACK)
        OrbAction.HOME -> global(AccessibilityService.GLOBAL_ACTION_HOME)
        OrbAction.RECENTS -> global(AccessibilityService.GLOBAL_ACTION_RECENTS)
        OrbAction.LOCK_SCREEN -> global(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
        OrbAction.POWER_MENU -> global(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
        OrbAction.SPLIT_SCREEN -> global(AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)
        OrbAction.VOLUME -> volume(AudioManager.ADJUST_SAME)
        OrbAction.VOLUME_UP -> volume(AudioManager.ADJUST_RAISE)
        OrbAction.VOLUME_DOWN -> volume(AudioManager.ADJUST_LOWER)
        OrbAction.MUTE -> volume(AudioManager.ADJUST_TOGGLE_MUTE)
        OrbAction.FLASHLIGHT -> toggleTorch()
        OrbAction.ROTATION_LOCK -> toggleRotationLock()
        OrbAction.WIFI -> startSettings(Intent(Settings.Panel.ACTION_WIFI))
        OrbAction.BLUETOOTH -> startSettings(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
        // Apps can't switch these themselves; open the pop-up / page that has the switch.
        OrbAction.MOBILE_DATA -> startSettings(Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY))
        OrbAction.LOCATION -> startSettings(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
        // Blue-light filter: Samsung "Eye comfort shield", OnePlus "Eye comfort", Pixel "Night Light".
        OrbAction.EYE_COMFORT -> startSettings(Intent(ACTION_NIGHT_DISPLAY_SETTINGS)) ||
            startSettings(Intent(Settings.ACTION_DISPLAY_SETTINGS))
        // Handled by the service.
        OrbAction.DEVICE_MENU, OrbAction.OPEN_MENU, OrbAction.NONE -> true
    }

    private fun global(id: Int): Boolean = service.performGlobalAction(id)

    private fun volume(direction: Int): Boolean {
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
        return true
    }

    private fun findTorchCamera(): String? = try {
        cameras.cameraIdList.firstOrNull { id ->
            val c = cameras.getCameraCharacteristics(id)
            c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                c.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
        }
    } catch (e: Exception) {
        Log.w(TAG, "No camera info", e)
        null
    }

    private fun toggleTorch(): Boolean {
        val id = torchCameraId ?: return toast("No flashlight found").let { false }
        return try {
            cameras.setTorchMode(id, !torchOn) // No CAMERA permission needed for the torch.
            true
        } catch (e: Exception) {
            toast("Flashlight is in use by another app")
            Log.w(TAG, "Torch failed", e)
            false
        }
    }

    /** Needs the one-time "Modify system settings" permission; opens that page if missing. */
    private fun toggleRotationLock(): Boolean {
        if (!Settings.System.canWrite(service)) {
            toast("Allow Orbit Touch to modify system settings, then try again")
            return startSettings(
                Intent(
                    Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    Uri.parse("package:${service.packageName}"),
                )
            )
        }
        val resolver = service.contentResolver
        val autoRotate = Settings.System.getInt(resolver, Settings.System.ACCELEROMETER_ROTATION, 1) == 1
        Settings.System.putInt(resolver, Settings.System.ACCELEROMETER_ROTATION, if (autoRotate) 0 else 1)
        toast(if (autoRotate) "Rotation locked" else "Auto-rotate on")
        return true
    }

    private fun startSettings(intent: Intent): Boolean = try {
        service.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: Exception) {
        Log.w(TAG, "Could not open $intent", e)
        false
    }

    private fun launchApp(packageName: String): Boolean {
        val intent = service.packageManager.getLaunchIntentForPackage(packageName)
        if (intent == null) {
            toast("That app is no longer installed")
            return false
        }
        return startSettings(intent)
    }

    /**
     * Replays a recorded gesture. [onDone] runs when it finishes, is cancelled, or fails,
     * so the caller can show the orb again.
     */
    fun playGesture(id: String, onDone: () -> Unit): Boolean {
        val gesture = GestureStore.get(service, id)
        if (gesture == null || gesture.points.isEmpty()) {
            toast("That gesture was deleted")
            onDone()
            return false
        }
        val path = android.graphics.Path().apply {
            val first = gesture.points.first()
            moveTo(max(0f, first.x), max(0f, first.y))
            gesture.points.drop(1).forEach { lineTo(max(0f, it.x), max(0f, it.y)) }
        }
        val duration = gesture.durationMs
            .coerceIn(MIN_STROKE_MS, GestureDescription.getMaxGestureDuration())
        val description = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, duration))
            .build()
        val callback = object : AccessibilityService.GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) = onDone()
            override fun onCancelled(gestureDescription: GestureDescription?) {
                Log.w(TAG, "Gesture ${gesture.name} cancelled")
                onDone()
            }
        }
        val dispatched = service.dispatchGesture(description, callback, handler)
        if (!dispatched) onDone()
        return dispatched
    }

    private fun toast(text: String) {
        Toast.makeText(service, text, Toast.LENGTH_SHORT).show()
    }

    companion object {
        private const val TAG = "OrbitTouch"
        /** Settings.ACTION_NIGHT_DISPLAY_SETTINGS is hidden from the public SDK; the string is stable. */
        private const val ACTION_NIGHT_DISPLAY_SETTINGS = "android.settings.NIGHT_DISPLAY_SETTINGS"

        /** A tap is replayed as a short press. */
        private const val MIN_STROKE_MS = 50L
    }
}
