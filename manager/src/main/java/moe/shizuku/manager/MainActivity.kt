package moe.shizuku.manager

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.preference.PreferenceManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import moe.shizuku.manager.databinding.HomeActivityBinding
import moe.shizuku.manager.recorder.CallDetectionService
import moe.shizuku.manager.recorder.RecordingsActivity
import android.view.Menu
import android.view.MenuItem
import moe.shizuku.manager.settings.SettingsActivity
import moe.shizuku.manager.utils.EnvironmentUtils
import rikka.shizuku.Shizuku
import moe.shizuku.server.IShizukuService
import android.util.Log

class MainActivity : AppCompatActivity() {

    private lateinit var binding: HomeActivityBinding
    private val PERMISSION_REQUEST_CODE = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = HomeActivityBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        setupListeners()
        
        Shizuku.addBinderReceivedListenerSticky(binderListener)
    }

    private val binderListener = Shizuku.OnBinderReceivedListener {
        refreshStatus()
        // On profite de la connexion pour s'auto-autoriser des droits avancés
        try {
            val cmd = "appops set $packageName RECORD_AUDIO allow && appops set $packageName SYSTEM_ALERT_WINDOW allow"
            val binder = Shizuku.getBinder()
            if (binder != null) {
                val service = IShizukuService.Stub.asInterface(binder)
                service.newProcess(arrayOf("sh", "-c", cmd), null, null)
            }
        } catch (e: Exception) {
            Log.e("ShizukuAuth", "Auto-auth failed")
        }
    }

    private fun setupListeners() {
        val prefs = PreferenceManager.getDefaultSharedPreferences(this)

        binding.mainSwitch.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                if (hasRequiredPermissions()) {
                    startRecordingServiceSafe()
                } else {
                    requestPermissions()
                    binding.mainSwitch.isChecked = false
                }
            } else {
                stopService(Intent(this, CallDetectionService::class.java))
            }
            refreshStatus()
        }

        binding.cardStandard.setOnClickListener {
            prefs.edit().putBoolean("use_shizuku", false).apply()
            refreshStatus()
            Toast.makeText(this, R.string.toast_standard_selected, Toast.LENGTH_SHORT).show()
        }

        binding.cardPro.setOnClickListener {
            if (Shizuku.pingBinder()) {
                if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                    prefs.edit().putBoolean("use_shizuku", true).apply()
                    refreshStatus()
                    Toast.makeText(this, R.string.toast_pro_activated, Toast.LENGTH_SHORT).show()
                } else {
                    Shizuku.requestPermission(0)
                }
            } else {
                showProActivationHelp()
            }
        }

        binding.btnHistory.setOnClickListener {
            startActivity(Intent(this, RecordingsActivity::class.java))
        }

        binding.btnAdvanced.setOnClickListener {
            startActivity(Intent(this, AdvancedActivity::class.java))
        }
    }

    private fun startRecordingServiceSafe() {
        try {
            val intent = Intent(this, CallDetectionService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Erreur démarrage : ${e.message}", Toast.LENGTH_LONG).show()
            binding.mainSwitch.isChecked = false
        }
    }

    private fun refreshStatus() {
        val isRunning = EnvironmentUtils.isServiceRunning(this, CallDetectionService::class.java.name)
        binding.mainSwitch.isChecked = isRunning
        binding.statusTitle.text = if (isRunning) getString(R.string.status_active) else getString(R.string.status_inactive)
        binding.statusTitle.setTextColor(if (isRunning) Color.parseColor("#4CAF50") else Color.parseColor("#F44336"))

        val isShizukuReady = Shizuku.pingBinder()
        if (isShizukuReady) {
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                binding.shizukuStatusText.text = getString(R.string.shizuku_ready)
                binding.shizukuStatusText.setTextColor(Color.parseColor("#4CAF50"))
            } else {
                binding.shizukuStatusText.text = getString(R.string.shizuku_auth_required)
                binding.shizukuStatusText.setTextColor(Color.parseColor("#FF8F00"))
            }
        } else {
            binding.shizukuStatusText.text = getString(R.string.shizuku_not_running)
            binding.shizukuStatusText.setTextColor(Color.parseColor("#F44336"))
        }
        
        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        val isShizukuMode = prefs.getBoolean("use_shizuku", false)
        binding.cardStandard.strokeWidth = if (isShizukuMode) 2 else 10
        binding.cardPro.strokeWidth = if (isShizukuMode) 10 else 2
    }

    private fun showProActivationHelp() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.shizuku_help_title)
            .setMessage(R.string.shizuku_help_msg)
            .setPositiveButton(R.string.install_action) { _, _ ->
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=moe.shizuku.privileged.api")))
            }
            .setNegativeButton(R.string.cancel_action, null)
            .show()
    }

    private fun hasRequiredPermissions(): Boolean {
        val p = mutableListOf(
            Manifest.permission.RECORD_AUDIO, 
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_CALL_LOG
        )
        if (Build.VERSION.SDK_INT >= 33) p.add(Manifest.permission.POST_NOTIFICATIONS)
        if (Build.VERSION.SDK_INT >= 34) p.add(Manifest.permission.FOREGROUND_SERVICE_MICROPHONE)
        return p.all { ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED }
    }

    private fun requestPermissions() {
        val p = mutableListOf(
            Manifest.permission.RECORD_AUDIO, 
            Manifest.permission.READ_PHONE_STATE, 
            Manifest.permission.READ_CALL_LOG
        )
        if (Build.VERSION.SDK_INT >= 33) p.add(Manifest.permission.POST_NOTIFICATIONS)
        if (Build.VERSION.SDK_INT >= 34) p.add(Manifest.permission.FOREGROUND_SERVICE_MICROPHONE)
        ActivityCompat.requestPermissions(this, p.toTypedArray(), PERMISSION_REQUEST_CODE)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_help -> {
                startActivity(Intent(this, HelpActivity::class.java))
                return true
            }
            R.id.action_settings -> {
                startActivity(Intent(this, SettingsActivity::class.java))
                return true
            }
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onDestroy() {
        Shizuku.removeBinderReceivedListener(binderListener)
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }
}
