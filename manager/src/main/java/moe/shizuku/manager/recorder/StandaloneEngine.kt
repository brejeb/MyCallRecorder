package moe.shizuku.manager.recorder

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.os.Environment
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class StandaloneEngine(private val context: Context) : RecorderEngine {

    private var mediaRecorder: MediaRecorder? = null
    private var isRecording = false
    private val TAG = "StandaloneEngine"

    override fun startRecording() {
        if (isRecording) return

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val outputDir = File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC), "Recordings")
        if (!outputDir.exists()) outputDir.mkdirs()
        
        val outputFile = File(outputDir, "appel_$timestamp.m4a")

        try {
            mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            // On utilise VOICE_RECOGNITION qui est souvent la seule source 
            // capable d'entendre l'interlocuteur sur Android 14/15 (sans haut-parleur).
            mediaRecorder?.apply {
                setAudioSource(MediaRecorder.AudioSource.VOICE_RECOGNITION)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44100)
                setAudioEncodingBitRate(128000)
                setOutputFile(outputFile.absolutePath)
                prepare()
                start()
            }
            
            isRecording = true
            Log.i(TAG, "Recording started with High Sensitivity mode")
            
        } catch (e: Exception) {
            Log.e(TAG, "Standard mode failed, trying backup MIC mode", e)
            try {
                mediaRecorder?.reset()
                mediaRecorder?.setAudioSource(MediaRecorder.AudioSource.MIC)
                mediaRecorder?.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                mediaRecorder?.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                mediaRecorder?.setOutputFile(outputFile.absolutePath)
                mediaRecorder?.prepare()
                mediaRecorder?.start()
                isRecording = true
            } catch (ex: Exception) {
                Log.e(TAG, "All audio sources blocked by Android 15", ex)
            }
        }
    }

    override fun stopRecording() {
        if (!isRecording) return
        try {
            mediaRecorder?.stop()
        } catch (e: Exception) {
            Log.e(TAG, "Stop failed")
        } finally {
            mediaRecorder?.release()
            mediaRecorder = null
            isRecording = false
        }
    }
}
