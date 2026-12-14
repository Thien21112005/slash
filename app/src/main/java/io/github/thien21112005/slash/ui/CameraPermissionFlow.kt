package io.github.thien21112005.slash.ui

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import io.github.thien21112005.slash.R

/**
 * Asks for the camera only when the player turns it on, and explains first what the camera
 * is used for, so the system prompt never comes as a surprise. "Not now" leaves the system
 * prompt unshown. When the permission is blocked for good, offers the app settings instead.
 * Create it in `onCreate`, before the activity is started.
 */
class CameraPermissionFlow(
    private val activity: ComponentActivity,
    private val onGranted: () -> Unit,
) {
    private val launcher = activity.registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> if (granted) onGranted() else onDenied() }

    fun request() {
        if (isGranted()) {
            onGranted()
            return
        }
        AlertDialog.Builder(activity)
            .setTitle(R.string.camera_rationale_title)
            .setMessage(R.string.camera_rationale_message)
            .setPositiveButton(R.string.camera_rationale_continue) { _, _ -> launcher.launch(CAMERA) }
            .setNegativeButton(R.string.camera_rationale_later, null)
            .show()
    }

    private fun isGranted(): Boolean =
        ContextCompat.checkSelfPermission(activity, CAMERA) == PackageManager.PERMISSION_GRANTED

    private fun onDenied() {
        // After a denial, no rationale means the system will not ask again.
        if (activity.shouldShowRequestPermissionRationale(CAMERA)) return
        AlertDialog.Builder(activity)
            .setTitle(R.string.camera_denied_title)
            .setMessage(R.string.camera_denied_message)
            .setPositiveButton(R.string.camera_open_settings) { _, _ -> openAppSettings() }
            .setNegativeButton(R.string.camera_play_with_touch, null)
            .show()
    }

    private fun openAppSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", activity.packageName, null),
        )
        activity.startActivity(intent)
    }

    private companion object {
        const val CAMERA = Manifest.permission.CAMERA
    }
}
