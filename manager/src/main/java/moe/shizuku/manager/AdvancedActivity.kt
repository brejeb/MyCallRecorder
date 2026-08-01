package moe.shizuku.manager

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import rikka.shizuku.Shizuku
import android.content.pm.PackageManager
import moe.shizuku.server.IShizukuService

class AdvancedActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.advanced_activity)

        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        setupListeners()
    }

    private fun setupListeners() {
        findViewById<Button>(R.id.btn_unlock_xiaomi).setOnClickListener {
            if (Shizuku.pingBinder()) {
                if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                    performXiaomiUnlock()
                } else {
                    Shizuku.requestPermission(0)
                }
            } else {
                Toast.makeText(this, "Shizuku n'est pas démarré", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<Button>(R.id.btn_battery_fix).setOnClickListener {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    private fun performXiaomiUnlock() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.xiaomi_unlock_title)
            .setMessage(R.string.xiaomi_unlock_desc)
            .setPositiveButton(R.string.unlock_now) { _, _ ->
                try {
                    val commands = arrayOf(
                        "pm uninstall -k --user 0 com.android.phone.cust.overlay.miui",
                        "pm uninstall -k --user 0 com.google.android.dialer.overlay.miui",
                        "pm uninstall -k --user 0 com.android.phone.overlay.common",
                        "pm install-existing com.android.contacts",
                        "pm install-existing com.android.incallui"
                    ).joinToString(" && ")

                    val binder = Shizuku.getBinder()
                    if (binder != null) {
                        val service = IShizukuService.Stub.asInterface(binder)
                        service.newProcess(arrayOf("sh", "-c", commands), null, null)
                        Toast.makeText(this, "Réparation profonde envoyée !", Toast.LENGTH_LONG).show()
                        showDefaultAppGuide()
                    }
                } catch (e: Exception) {
                    Toast.makeText(this, "Erreur : ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
            .setNegativeButton(R.string.cancel_action, null)
            .show()
    }

    private fun showDefaultAppGuide() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Activation")
            .setMessage("Allez dans vos réglages et changez l'application de téléphone par défaut vers 'Contacts' (icône verte).")
            .setPositiveButton("OK", null)
            .show()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
