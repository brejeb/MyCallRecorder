package moe.shizuku.manager.utils

import android.app.ActivityManager
import android.content.Context
import java.io.File

object EnvironmentUtils {

    fun isServiceRunning(context: Context, serviceClass: String): Boolean {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        for (service in manager.getRunningServices(Int.MAX_VALUE)) {
            if (serviceClass == service.service.className) {
                return true
            }
        }
        return false
    }
}
