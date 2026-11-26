package com.passerelle.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import com.passerelle.app.bubble.BubbleService
import com.passerelle.app.data.PreferencesRepository

class MainActivity : Activity() {
    private lateinit var languageSpinner: Spinner

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(32, 48, 32, 32)
        }

        root.addView(TextView(this).apply {
            text = "Passerelle"
            textSize = 28f
        })
        root.addView(TextView(this).apply {
            text = "Traduction du texte visible à l'écran"
            textSize = 16f
            setPadding(0, 16, 0, 24)
        })

        languageSpinner = Spinner(this)
        val languages = listOf("Français" to "fr", "English" to "en", "Español" to "es", "Português" to "pt", "العربية" to "ar", "中文" to "zh")
        languageSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            languages.map { it.first }
        )
        val saved = PreferencesRepository(this).getTargetLanguage()
        val selected = languages.indexOfFirst { it.second == saved }.coerceAtLeast(0)
        languageSpinner.setSelection(selected)
        root.addView(TextView(this).apply {
            text = "Langue de traduction"
            setPadding(0, 8, 0, 4)
        })
        root.addView(languageSpinner)

        root.addView(Button(this).apply {
            text = "Enregistrer la langue"
            setOnClickListener {
                PreferencesRepository(this@MainActivity)
                    .setTargetLanguage(languages[languageSpinner.selectedItemPosition].second)
                Toast.makeText(this@MainActivity, "Langue enregistrée", Toast.LENGTH_SHORT).show()
            }
        })

        root.addView(Button(this).apply {
            text = "Activer la bulle flottante"
            setOnClickListener { enableBubble() }
        })

        root.addView(TextView(this).apply {
            text = "Utilisation : active la bulle, ouvre une application, puis touche la bulle pour autoriser une capture et traduire le texte détecté."
            textSize = 14f
            setPadding(0, 24, 0, 0)
        })

        setContentView(root)
    }

    private fun enableBubble() {
        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
            Toast.makeText(this, "Autorise Passerelle à s'afficher par-dessus les autres applications, puis reviens ici.", Toast.LENGTH_LONG).show()
            return
        }
        val intent = Intent(this, BubbleService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent)
        else startService(intent)
        Toast.makeText(this, "Bulle activée", Toast.LENGTH_SHORT).show()
    }
}
