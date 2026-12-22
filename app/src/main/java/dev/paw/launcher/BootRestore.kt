package dev.paw.launcher

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings

/** Restores the Gallery screensaver after reboot if the TV box reset the system setting. */
class BootRestore : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val action = i.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_LOCKED_BOOT_COMPLETED &&
            action != Intent.ACTION_USER_UNLOCKED) return
        val prefs = try {
            c.getSharedPreferences("home", Context.MODE_PRIVATE)
        } catch (_: IllegalStateException) {
            return // credential-encrypted storage not available yet
        }
        if (!prefs.getBoolean("ss_use_gallery", false)) return
        if (c.checkSelfPermission(MainActivity.WRITE_SECURE) != PackageManager.PERMISSION_GRANTED) return
        val gallery = ComponentName(c, GalleryDream::class.java).flattenToString()
        val current = Settings.Secure.getString(c.contentResolver, "screensaver_components").orEmpty()
        if (current == gallery) return
        try {
            Settings.Secure.putString(c.contentResolver, "screensaver_components", gallery)
            Settings.Secure.putInt(c.contentResolver, "screensaver_enabled", 1)
        } catch (_: Exception) {
        }
    }
}
