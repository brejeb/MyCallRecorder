package moe.shizuku.manager

import android.app.Application

lateinit var application: ShizukuApplication

class ShizukuApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        application = this
    }

}
