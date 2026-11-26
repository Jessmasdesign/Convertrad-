package com.passerelle.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import com.passerelle.app.bubble.BubbleService
import com.passerelle.app.data.PreferencesRepository
import java.text.DecimalFormat

class MainActivity : Activity() {
    private lateinit var preferences: PreferencesRepository
    private lateinit var rateInput: EditText
    private lateinit var currencySpinner: Spinner
    private lateinit var languageSpinner: Spinner

    private val navy = Color.rgb(18, 38, 70)
    private val blue = Color.rgb(35, 104, 210)
    private val paleBlue = Color.rgb(235, 243, 255)
    private val ink = Color.rgb(31, 43, 61)
    private val muted = Color.rgb(105, 119, 139)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        preferences = PreferencesRepository(this)
        buildScreen()
    }

    private fun buildScreen() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(28))
            setBackgroundColor(Color.rgb(246, 248, 252))
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(page)
        }

        val brandRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val logo = TextView(this).apply {
            text = "P"
            textSize = 25f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = rounded(blue, 18)
            layoutParams = LinearLayout.LayoutParams(dp(52), dp(52))
        }
        val brandText = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
            addView(label("PASSERELLE", 19f, navy, true))
            addView(label("Votre monde, dans votre langue", 12f, muted))
        }
        brandRow.addView(logo)
        brandRow.addView(brandText)
        page.addView(brandRow)

        page.addView(space(24))
        page.addView(label("Bonjour 👋", 27f, ink, true))
        page.addView(label("Comprenez et communiquez sans frontières.", 14f, muted))
        page.addView(space(20))

        val translateCard = card()
        translateCard.addView(label("TRADUCTION", 12f, blue, true))
        translateCard.addView(space(8))
        translateCard.addView(label("La traduction comme langue principale", 17f, ink, true))
        translateCard.addView(label(
            "Passerelle affichera le contenu traduit en priorité. L'original pourra être affiché en option.",
            13f, muted
        ))
        translateCard.addView(space(12))
        translateCard.addView(label("Langue principale", 13f, ink, true))
        languageSpinner = Spinner(this)
        val languages = listOf(
            "Français" to "fr",
            "English" to "en",
            "中文 — Chinois" to "zh",
            "العربية — Arabe" to "ar",
            "Español" to "es",
            "Português" to "pt",
            "Lingala" to "ln"
        )
        languageSpinner.adapter = spinnerAdapter(languages.map { it.first })
        val savedLanguageIndex = languages.indexOfFirst {
            it.second == preferences.getTargetLanguage()
        }.coerceAtLeast(0)
        languageSpinner.setSelection(savedLanguageIndex)
        languageSpinner.onItemSelectedListener = SimpleItemSelectedListener { position ->
            preferences.setTargetLanguage(languages[position].second)
        }
        translateCard.addView(languageSpinner)
        page.addView(translateCard)

        page.addView(space(14))
        val currencyCard = card()
        currencyCard.addView(label("DEVISES ET TAUX DE CHANGE", 12f, blue, true))
        currencyCard.addView(space(8))
        currencyCard.addView(label("Devise d'affichage", 16f, ink, true))
        currencySpinner = Spinner(this)
        val currencies = listOf("CDF — Franc congolais", "USD — Dollar américain",
            "EUR — Euro", "CNY — Yuan chinois", "GBP — Livre sterling")
        currencySpinner.adapter = spinnerAdapter(currencies)
        val currencyCodes = listOf("CDF", "USD", "EUR", "CNY", "GBP")
        currencySpinner.setSelection(currencyCodes.indexOf(preferences.getSelectedCurrency()).coerceAtLeast(0))
        currencySpinner.onItemSelectedListener = SimpleItemSelectedListener { position ->
            preferences.setSelectedCurrency(currencyCodes[position])
        }
        currencyCard.addView(currencySpinner)
        currencyCard.addView(space(12))
        currencyCard.addView(label("Taux manuel USD → CDF", 16f, ink, true))
        currencyCard.addView(label("Combien de francs congolais pour 1 dollar ?", 13f, muted))
        rateInput = EditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or
                android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            textSize = 18f
            setTextColor(ink)
            setSingleLine(true)
            hint = "Ex. 2850"
            setText(formatRate(preferences.getUsdToCdfRate()))
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = rounded(Color.WHITE, 12, Color.rgb(218, 226, 238))
        }
        currencyCard.addView(rateInput)
        currencyCard.addView(space(6))
        currencyCard.addView(label(
            "Le taux de départ est indicatif. Entre le taux que tu souhaites utiliser.",
            12f, muted
        ))
        currencyCard.addView(space(12))

        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val save = actionButton("Sauvegarder", blue, Color.WHITE)
        save.layoutParams = LinearLayout.LayoutParams(0, dp(48), 1f).apply {
            marginEnd = dp(6)
        }
        save.setOnClickListener { saveRate() }

        val cancel = actionButton("Annuler", paleBlue, blue)
        cancel.layoutParams = LinearLayout.LayoutParams(0, dp(48), 1f).apply {
            marginStart = dp(6)
        }
        cancel.setOnClickListener {
            rateInput.setText(formatRate(preferences.getUsdToCdfRate()))
            Toast.makeText(this, "Modifications non sauvegardées annulées", Toast.LENGTH_SHORT).show()
        }
        buttons.addView(save)
        buttons.addView(cancel)
        currencyCard.addView(buttons)

        val reset = actionButton("Réinitialiser au taux par défaut", Color.WHITE, blue)
        reset.setOnClickListener {
            preferences.resetUsdToCdfRate()
            rateInput.setText(formatRate(preferences.getUsdToCdfRate()))
            Toast.makeText(this, "Taux par défaut rétabli", Toast.LENGTH_SHORT).show()
        }
        currencyCard.addView(space(8))
        currencyCard.addView(reset)
        page.addView(currencyCard)

        page.addView(space(14))
        val bubbleCard = card()
        bubbleCard.addView(label("ASSISTANT FLOTTANT", 12f, blue, true))
        bubbleCard.addView(space(6))
        bubbleCard.addView(label("Passerelle au-dessus de tes applications", 16f, ink, true))
        bubbleCard.addView(label(
            "Active la bulle pour accéder rapidement aux outils lorsque tu navigues.",
            13f, muted
        ))
        bubbleCard.addView(space(12))
        val bubbleButton = actionButton("Activer la bulle flottante", navy, Color.WHITE)
        bubbleButton.setOnClickListener { enableBubble() }
        bubbleCard.addView(bubbleButton)
        page.addView(bubbleCard)

        page.addView(space(18))
        page.addView(label(
            "Passerelle • Les traductions et conversions automatiques seront ajoutées et testées progressivement.",
            11f, muted
        ))

        setContentView(scroll)
    }

    private fun saveRate() {
        val value = rateInput.text.toString().trim().replace(',', '.').toDoubleOrNull()
        if (value == null || value <= 0.0 || value > 1_000_000_000.0) {
            rateInput.error = "Entre un taux valide supérieur à zéro"
            return
        }
        preferences.saveUsdToCdfRate(value)
        rateInput.setText(formatRate(value))
        Toast.makeText(this, "Taux sauvegardé", Toast.LENGTH_SHORT).show()
    }

    private fun enableBubble() {
        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
            Toast.makeText(
                this,
                "Autorise Passerelle à s'afficher par-dessus les autres applications, puis reviens ici.",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        val intent = Intent(this, BubbleService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent)
        else startService(intent)
        Toast.makeText(this, "Bulle activée", Toast.LENGTH_SHORT).show()
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(16), dp(16), dp(16))
        background = rounded(Color.WHITE, 18, Color.rgb(232, 237, 245))
        elevation = dp(2).toFloat()
    }

    private fun label(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false
    ) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
        setPadding(0, dp(2), 0, dp(2))
    }

    private fun spinnerAdapter(items: List<String>) =
        ArrayAdapter(this, android.R.layout.simple_spinner_item, items).also {
            it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }

    private fun actionButton(textValue: String, bg: Int, fg: Int) =
        Button(this).apply {
            text = textValue
            textSize = 13f
            isAllCaps = false
            setTextColor(fg)
            background = rounded(bg, 12)
            minHeight = dp(46)
        }

    private fun rounded(color: Int, radius: Int, stroke: Int? = null) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (stroke != null) setStroke(dp(1), stroke)
        }

    private fun space(height: Int) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(height))
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun formatRate(value: Double): String =
        DecimalFormat("#.########").format(value)
}
