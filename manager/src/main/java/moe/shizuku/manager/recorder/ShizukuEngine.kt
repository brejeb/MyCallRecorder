package moe.shizuku.manager.recorder

import android.content.Context
import android.os.Environment
import android.util.Log
import rikka.shizuku.Shizuku
import moe.shizuku.server.IShizukuService
import moe.shizuku.server.IRemoteProcess
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class ShizukuEngine(private val context: Context) : RecorderEngine {

    private var currentProcess: IRemoteProcess? = null
    private var isRecording = false
    private val TAG = "ShizukuEngine"

    override fun startRecording() {
        if (isRecording) return

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val outputDir = File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC), "Smart Call Recorder")
        if (!outputDir.exists()) outputDir.mkdirs()
        
        val outputFile = File(outputDir, "call_privileged_$timestamp.wav")

        try {
            val command = "tinycap ${outputFile.absolutePath} -D 0 -d 0 -r 44100 -b 16 -c 2"
            
            if (Shizuku.pingBinder()) {
                val binder = Shizuku.getBinder()
                if (binder != null) {
                    val service = IShizukuService.Stub.asInterface(binder)
                    currentProcess = service.newProcess(arrayOf("sh", "-c", command), null, null)
                    isRecording = true
                    Log.i(TAG, "Privileged recording started via Shizuku shell")
                } else {
                    Log.e(TAG, "Shizuku binder is null")
                }
            } else {
                Log.e(TAG, "Shizuku not ready")
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start recording", e)
        }
    }

    override fun stopRecording() {
        if (!isRecording) return
        try {
            currentProcess?.destroy()
            currentProcess = null
            isRecording = false
            Log.i(TAG, "Privileged recording stopped")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop process", e)
        }
    }
}
