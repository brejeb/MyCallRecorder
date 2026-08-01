package moe.shizuku.manager.recorder

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.os.Environment
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class StandardRecorder(private val context: Context) {

    private var mediaRecorder: MediaRecorder? = null
    private var isRecording = false
    private val TAG = "SmartRecorder"

    fun startRecording() {
        if (isRecording) return

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val recordingPath = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Environment.DIRECTORY_RECORDINGS else Environment.DIRECTORY_MUSIC
        val outputDir = File(context.getExternalFilesDir(recordingPath), "Smart Call Recorder")
        
        if (!outputDir.exists()) outputDir.mkdirs()
        val outputFile = File(outputDir, "call_$timestamp.m4a")

        try {
            mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            // Utilisation de VOICE_RECOGNITION : c'est souvent la seule source qui 
            // permet de capter un peu du haut-parleur sur Android 13/14/15.
            mediaRecorder?.apply {
                setAudioSource(MediaRecorder.AudioSource.VOICE_RECOGNITION)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44100)
                setAudioEncodingBitRate(96000)
                setOutputFile(outputFile.absolutePath)
                prepare()
                start()
            }
            
            isRecording = true
            Log.i(TAG, "Recording started with VOICE_RECOGNITION: ${outputFile.absolutePath}")
            
        } catch (e: Exception) {
            Log.e(TAG, "VOICE_RECOGNITION failed, trying standard MIC", e)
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
                Log.e(TAG, "All sources failed", ex)
            }
        }
    }

    fun stopRecording() {
        if (!isRecording) return
        try {
            mediaRecorder?.stop()
            Log.i(TAG, "Recording stopped")
        } catch (e: Exception) {
            Log.e(TAG, "Stop failed (call too short?)")
        } finally {
            mediaRecorder?.release()
            mediaRecorder = null
            isRecording = false
        }
    }
}
