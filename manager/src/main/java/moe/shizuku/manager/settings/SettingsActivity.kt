package moe.shizuku.manager.settings

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.SwitchPreferenceCompat

import androidx.preference.ListPreference
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        if (savedInstanceState == null) {
            supportFragmentManager
                .beginTransaction()
                .replace(android.R.id.content, SettingsFragment())
                .commit()
        }
            
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Paramètres"
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    class SettingsFragment : PreferenceFragmentCompat() {
        override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
            val context = preferenceManager.context
            val screen = preferenceManager.createPreferenceScreen(context)

            // Section Enregistrement
            val recordingCategory = androidx.preference.PreferenceCategory(context).apply {
                title = "Paramètres d'enregistrement"
            }
            screen.addPreference(recordingCategory)

            val shizukuPref = SwitchPreferenceCompat(context).apply {
                key = "use_shizuku"
                title = "Mode Haute Qualité (Shizuku)"
                summary = "Nécessite ADB. Enregistre le son numérique interne sans activer le haut-parleur."
                setDefaultValue(false)
            }
            recordingCategory.addPreference(shizukuPref)

            // Section Langue - Poussée vers le bas
            val langCategory = androidx.preference.PreferenceCategory(context).apply {
                title = "Préférences d'affichage"
            }
            screen.addPreference(langCategory)

            val langPref = androidx.preference.ListPreference(context).apply {
                key = "language"
                title = "Langue / Language"
                entries = arrayOf("Français", "English")
                entryValues = arrayOf("fr", "en")
                summary = "Changer la langue de l'application"
                
                setOnPreferenceChangeListener { _, newValue ->
                    val appLocale: LocaleListCompat = LocaleListCompat.forLanguageTags(newValue as String)
                    AppCompatDelegate.setApplicationLocales(appLocale)
                    true
                }
            }
            langCategory.addPreference(langPref)

            preferenceScreen = screen
        }
    }
}
