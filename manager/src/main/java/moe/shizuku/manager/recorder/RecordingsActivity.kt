package moe.shizuku.manager.recorder

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import moe.shizuku.manager.R
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class RecordingsActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: RecordingsAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.recordings_activity)

        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = "Gestionnaire d'enregistrements"
        }

        recyclerView = findViewById(R.id.recycler_view)
        recyclerView.layoutManager = LinearLayoutManager(this)
        
        loadAllData()
    }

    private fun loadAllData() {
        val files = mutableListOf<File>()
        
        // 1. Nos enregistrements (Dossier privé de l'app)
        val ourDir = File(getExternalFilesDir(Environment.DIRECTORY_MUSIC), "Recordings")
        ourDir.listFiles()?.let { files.addAll(it) }
        
        // 2. Dossiers système Xiaomi (plusieurs variantes selon la région)
        val storage = Environment.getExternalStorageDirectory()
        val paths = listOf(
            "MIUI/sound_recorder/call_rec",
            "Recordings/CallRec",
            "SoundRecorder/CallRec"
        )
        
        for (path in paths) {
            val dir = File(storage, path)
            if (dir.exists()) {
                dir.listFiles()?.let { files.addAll(it) }
            }
        }

        val sortedFiles = files.filter { it.extension in listOf("m4a", "wav", "mp3") }
            .sortedByDescending { it.lastModified() }

        adapter = RecordingsAdapter(sortedFiles, 
            onPlay = { playFile(it) },
            onDelete = { confirmDelete(it) }
        )
        recyclerView.adapter = adapter

        if (sortedFiles.isEmpty()) {
            Toast.makeText(this, "Aucun enregistrement trouvé", Toast.LENGTH_SHORT).show()
        }
    }

    private fun playFile(file: File) {
        try {
            val uri = FileProvider.getUriForFile(this, "${packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "audio/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Erreur lecture : ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun confirmDelete(file: File) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_confirm_title)
            .setMessage(R.string.delete_confirm_msg)
            .setPositiveButton(R.string.delete_action) { _, _ ->
                if (file.delete()) {
                    Toast.makeText(this, "Fichier supprimé", Toast.LENGTH_SHORT).show()
                    loadAllData()
                } else {
                    Toast.makeText(this, "Impossible de supprimer le fichier", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(R.string.cancel_action, null)
            .show()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    class RecordingsAdapter(
        private val files: List<File>,
        private val onPlay: (File) -> Unit,
        private val onDelete: (File) -> Unit
    ) : RecyclerView.Adapter<RecordingsAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val name: TextView = view.findViewById(R.id.text_name)
            val date: TextView = view.findViewById(R.id.text_date)
            val btnPlay: ImageButton = view.findViewById(R.id.btn_play)
            val btnDelete: ImageButton = view.findViewById(R.id.btn_delete)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_recording, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val file = files[position]
            
            // Formatage du nom (On essaie de rendre ça lisible)
            val cleanName = file.nameWithoutExtension
                .replace("call_", "")
                .replace("_", " ")
            
            holder.name.text = cleanName
            
            val df = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
            holder.date.text = df.format(Date(file.lastModified()))

            holder.btnPlay.setOnClickListener { onPlay(file) }
            holder.btnDelete.setOnClickListener { onDelete(file) }
        }

        override fun getItemCount() = files.size
    }
}
