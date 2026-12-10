package com.roniezack.eyerex

import android.Manifest
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: SharedPreferences
    private lateinit var rootContainer: FrameLayout

    // सभी 14 कोर मॉड्यूल्स की लिस्ट (Manual ON/OFF के लिए)
    private val moduleList = listOf(
        Triple("mod_voice_emotion", "Voice & Emotion Engine", "Groq API से मिलीसेकंड्स में रियल-टाइम जवाब और इमोशन"),
        Triple("mod_idle_humming", "Idle Humming & Whisper", "खाली समय में धीमे से गुनगुनाना और फुसफुसाना"),
        Triple("mod_pout_forgive", "रूठना-मनाना (Pout & Care)", "लापरवाही पर रूठना और प्यार से मनाने पर मान जाना"),
        Triple("mod_relationship", "Relationship & Bond Tracker", "खास रिश्तों और बातचीत के समय को याद रखना"),
        Triple("mod_camera_vision", "Live Camera & Vision", "कैमरा के ज़रिए आस-पास की चीज़ों को देखना और पहचानना"),
        Triple("mod_emergency_alert", "Emergency & SOS Guard", "खतरे या इमरजेंसी में तुरंत अलर्ट और कॉल करना"),
        Triple("mod_death_mode", "24x7 Active Persistence", "बैकग्राउंड में बिना बंद हुए लगातार सक्रिय रहना"),
        Triple("mod_screen_touch", "Auto Screen Touch & Gesture", "स्क्रीन पर अपने आप टैप और स्वाइप करना"),
        Triple("mod_whatsapp_call", "WhatsApp & Direct Calls", "बोलने पर सीधे कॉल लगाना और मैसेज भेजना"),
        Triple("mod_device_wall", "Wallpaper & System Control", "वॉलपेपर, ब्राइटनेस और फोन की सेटिंग्स बदलना"),
        Triple("mod_floating_orb", "Floating AI Orb Overlay", "स्क्रीन के ऊपर तैरता हुआ इंटरैक्टिव AI गोला"),
        Triple("mod_admin_key_box", "Admin & Security Vault", "आपकी API Key और निजी डेटा को सुरक्षित रखना"),
        Triple("mod_master_kill", "Master Kill-Switch", "एक क्लिक में सभी ऑटोमेशन को तुरंत रोकना"),
        Triple("mod_auto_learn", "Daily Habit & Memory", "आपकी रोज़मर्रा की आदतों और पसंद को सीखना")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("EYEREX_PREFS", MODE_PRIVATE)

        rootContainer = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#0B0E14"))
        }
        setContentView(rootContainer)

        requestCorePermissions()

        val isSetupDone = prefs.getBoolean("setup_complete", false)
        if (!isSetupDone) {
            showOnboardingSetup()
        } else {
            showMainControlPanel()
        }
    }

    private fun showOnboardingSetup() {
        rootContainer.removeAllViews()
        val scroll = ScrollView(this)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 80, 48, 80)
        }

        val title = TextView(this).apply {
            text = "EYEREX AI SETUP"
            textSize = 26f
            setTextColor(Color.parseColor("#00E5FF"))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        val subTitle = TextView(this).apply {
            text = "Ronie Zack Edition • Initial Configuration"
            textSize = 13f
            setTextColor(Color.parseColor("#8A99AD"))
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 48)
        }

        val inputUser = createStyledEditText("आपका नाम (जैसे: Rahul / Ronie)")
        val inputAiName = createStyledEditText("AI का नाम (Default: EYEREX)").apply { setText("EYEREX") }
        val inputGroqKey = createStyledEditText("Groq API Key यहाँ पेस्ट करें (gsk_...)")
        val inputAdminKey = createStyledEditText("Ronie Zack सिक्योरिटी पासकोड सेट करें")

        val btnActivate = Button(this).apply {
            text = "ACTIVATE EYEREX"
            setBackgroundColor(Color.parseColor("#00E5FF"))
            setTextColor(Color.parseColor("#0B0E14"))
            typeface = Typeface.DEFAULT_BOLD
            setPadding(24, 32, 24, 32)
            setOnClickListener {
                val uName = inputUser.text.toString().trim()
                val aName = inputAiName.text.toString().trim()
                val gKey = inputGroqKey.text.toString().trim()
                val aKey = inputAdminKey.text.toString().trim()

                if (uName.isEmpty() || gKey.isEmpty() || aKey.isEmpty()) {
                    Toast.makeText(this@MainActivity, "कृपया सभी ज़रूरी जानकारी भरें!", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                prefs.edit().apply {
                    putString("user_name", uName)
                    putString("ai_name", aName.ifEmpty { "EYEREX" })
                    putString("groq_api_key", gKey)
                    putString("admin_passcode", aKey)
                    putString("current_emotion", "Happy & Caring")
                    putLong("last_chat_time", System.currentTimeMillis())
                    putBoolean("setup_complete", true)
                    moduleList.forEach { putBoolean(it.first, true) }
                    apply()
                }
                showMainControlPanel()
            }
        }

        layout.addView(title)
        layout.addView(subTitle)
        layout.addView(inputUser)
        layout.addView(inputAiName)
        layout.addView(inputGroqKey)
        layout.addView(inputAdminKey)
        layout.addView(btnActivate)

        scroll.addView(layout)
        rootContainer.addView(scroll)
    }

    private fun showMainControlPanel() {
        rootContainer.removeAllViews()
        val scroll = ScrollView(this)
        val mainLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 48, 36, 64)
        }

        // Header Card
        val headerBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createCardBackground("#131924", "#00E5FF")
            setPadding(36, 36, 36, 36)
        }

        val tvAiTitle = TextView(this).apply {
            text = "${prefs.getString("ai_name", "EYEREX")} • ONLINE"
            textSize = 22f
            setTextColor(Color.parseColor("#00E5FF"))
            typeface = Typeface.DEFAULT_BOLD
        }

        val tvSub = TextView(this).apply {
            text = "Owner: ${prefs.getString("user_name", "Ronie Zack")}"
            textSize = 14f
            setTextColor(Color.parseColor("#B0BEC5"))
            setPadding(0, 4, 0, 24)
        }

        // Emotion Selector
        val emotionLabel = TextView(this).apply {
            text = "CURRENT EMOTION STATE:"
            textSize = 11f
            setTextColor(Color.parseColor("#8A99AD"))
            typeface = Typeface.DEFAULT_BOLD
        }

        val emotions = arrayOf("Happy & Caring", "Playful & Teasing", "Pout / रूठी हुई", "Focus & Serious", "Calm & Sleepy")
        val emotionSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, emotions)
            setBackgroundColor(Color.parseColor("#1E2736"))
            setSelection(emotions.indexOf(prefs.getString("current_emotion", "Happy & Caring")).coerceAtLeast(0))
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, pos: Int, id: Long) {
                    (view as? TextView)?.setTextColor(Color.WHITE)
                    prefs.edit().putString("current_emotion", emotions[pos]).apply()
                }
                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }
        }

        headerBox.addView(tvAiTitle)
        headerBox.addView(tvSub)
        headerBox.addView(emotionLabel)
        headerBox.addView(emotionSpinner)
        mainLayout.addView(headerBox)

        // Accessibility Service Button
        val actionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 24, 0, 24)
        }

        val btnAccessibility = Button(this).apply {
            text = "ACCESSIBILITY & OVERLAY SETTINGS"
            setBackgroundColor(Color.parseColor("#1E2736"))
            setTextColor(Color.parseColor("#00E5FF"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }
        actionRow.addView(btnAccessibility)
        mainLayout.addView(actionRow)

        // Section Title for 14 Modules
        val secTitle = TextView(this).apply {
            text = "CORE MODULES (14 ACTIVE SYSTEMS)"
            textSize = 13f
            setTextColor(Color.parseColor("#8A99AD"))
            typeface = Typeface.DEFAULT_BOLD
            setPadding(8, 16, 8, 16)
        }
        mainLayout.addView(secTitle)

        // Render all 14 Manual Switches
        for ((key, title, desc) in moduleList) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                background = createCardBackground("#131924", "#232D3F")
                setPadding(32, 28, 32, 28)
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 18 }
            }

            val textContainer = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = 16
                }
            }

            val tvTitle = TextView(this).apply {
                text = title
                textSize = 15f
                setTextColor(Color.WHITE)
                typeface = Typeface.DEFAULT_BOLD
            }

            val tvDesc = TextView(this).apply {
                text = desc
                textSize = 12f
                setTextColor(Color.parseColor("#8A99AD"))
                setPadding(0, 6, 0, 0)
            }

            textContainer.addView(tvTitle)
            textContainer.addView(tvDesc)

            val toggle = Switch(this).apply {
                isChecked = prefs.getBoolean(key, true)
                setOnCheckedChangeListener { _, isChecked ->
                    prefs.edit().putBoolean(key, isChecked).apply()
                    val status = if (isChecked) "ON" else "OFF"
                    Toast.makeText(this@MainActivity, "$title: $status", Toast.LENGTH_SHORT).show()
                }
            }

            card.addView(textContainer)
            card.addView(toggle)
            mainLayout.addView(card)
        }

        scroll.addView(mainLayout)
        rootContainer.addView(scroll)
    }

    private fun createStyledEditText(hintText: String): EditText {
        return EditText(this).apply {
            hint = hintText
            setHintTextColor(Color.parseColor("#607D8B"))
            setTextColor(Color.WHITE)
            background = createCardBackground("#131924", "#2C3A4F")
            setPadding(32, 28, 32, 28)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 24 }
        }
    }

    private fun createCardBackground(fillHex: String, strokeHex: String): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.parseColor(fillHex))
            cornerRadius = 24f
            setStroke(2, Color.parseColor(strokeHex))
        }
    }

    private fun requestCorePermissions() {
        val perms = arrayOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.CAMERA,
            Manifest.permission.CALL_PHONE,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.SEND_SMS
        )
        val missing = perms.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), 101)
        }
        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            startActivity(intent)
        }
    }
}
