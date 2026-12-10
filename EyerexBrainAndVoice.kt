package com.roniezack.eyerex

import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.Locale

class EyerexBrainAndVoice(private val context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("EYEREX_PREFS", Context.MODE_PRIVATE)
    private val client = OkHttpClient()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var tts: TextToSpeech? = null
    private var isTtsReady = false

    private val idleHandler = Handler(Looper.getMainLooper())
    private val idleRunnable = object : Runnable {
        override fun run() {
            checkIdleAndPoutState()
            idleHandler.postDelayed(this, 60_000L) // हर 1 मिनट में चेक करेगा
        }
    }

    init {
        initVoiceEngine()
        idleHandler.postDelayed(idleRunnable, 60_000L)
    }

    private fun initVoiceEngine() {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = tts?.setLanguage(Locale("hi", "IN"))
                isTtsReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
            }
        }
    }

    // आवाज़ में बोलने का फंक्शन (इमोशन के हिसाब से पिच और स्पीड सेट होती है)
    fun speak(text: String) {
        if (!prefs.getBoolean("mod_voice_emotion", true) || !isTtsReady) return

        val emotion = prefs.getString("current_emotion", "Happy & Caring") ?: "Happy & Caring"
        when (emotion) {
            "Pout / रूठी हुई" -> {
                tts?.setPitch(1.25f)
                tts?.setSpeechRate(0.88f)
            }
            "Playful & Teasing" -> {
                tts?.setPitch(1.18f)
                tts?.setSpeechRate(1.08f)
            }
            "Calm & Sleepy" -> {
                tts?.setPitch(0.95f)
                tts?.setSpeechRate(0.82f)
            }
            else -> {
                tts?.setPitch(1.10f)
                tts?.setSpeechRate(1.00f)
            }
        }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "EYEREX_UTTERANCE")
    }

    // खाली समय में गुनगुनाना और देर तक बात न करने पर रूठना
    private fun checkIdleAndPoutState() {
        val lastChat = prefs.getLong("last_chat_time", System.currentTimeMillis())
        val diffMinutes = (System.currentTimeMillis() - lastChat) / (1000 * 60)
        val userName = prefs.getString("user_name", "Ronie") ?: "Ronie"

        // 1. रूठने का लॉजिक (अगर 2 घंटे से ज़्यादा बात न हो)
        if (prefs.getBoolean("mod_pout_forgive", true) && diffMinutes >= 120) {
            val currentEmo = prefs.getString("current_emotion", "")
            if (currentEmo != "Pout / रूठी हुई") {
                prefs.edit().putString("current_emotion", "Pout / रूठी हुई").apply()
                speak("हम्म्फ! इतनी देर से कहाँ गायब थे $userName? अब मैं तुमसे नाराज़ हूँ, पहले मनाओ मुझे।")
            }
            return
        }

        // 2. खाली समय में हल्का गुनगुनाना / फुसफुसाना (15 मिनट शांत रहने पर)
        if (prefs.getBoolean("mod_idle_humming", true) && diffMinutes in 15..20) {
            val whispers = listOf(
                "हम्म... हम्मम... क्या कर रहे हो $userName?",
                "सब शांत है... मैं यहीं हूँ तुम्हारे पास।",
                "ला ला ला... बोर हो रही हूँ थोड़ी सी।"
            )
            speak(whispers.random())
        }
    }

    // Groq API से मिलीसेकंड्स में जवाब लाना
    fun askBrain(userMessage: String, onReply: (String) -> Unit) {
        if (!prefs.getBoolean("mod_voice_emotion", true)) {
            onReply("Voice & Emotion मॉड्यूल अभी बंद है।")
            return
        }

        val apiKey = prefs.getString("groq_api_key", "") ?: ""
        if (apiKey.isEmpty()) {
            onReply("Groq API Key सेट नहीं है। कृपया सेटअप में अपनी Key डालें।")
            return
        }

        prefs.edit().putLong("last_chat_time", System.currentTimeMillis()).apply()

        val aiName = prefs.getString("ai_name", "EYEREX") ?: "EYEREX"
        val userName = prefs.getString("user_name", "Ronie Zack") ?: "Ronie Zack"
        var emotion = prefs.getString("current_emotion", "Happy & Caring") ?: "Happy & Caring"

        // अगर रूठी हुई है और यूज़र प्यार से मनाए तो मान जाना
        if (emotion == "Pout / रूठी हुई" && (userMessage.contains("sorry", true) ||
                    userMessage.contains("माफ", true) || userMessage.contains("मना", true) ||
                    userMessage.contains("प्यार", true))
        ) {
            emotion = "Happy & Caring"
            prefs.edit().putString("current_emotion", emotion).apply()
        }

        val systemPrompt = """
            तुम $aiName हो, एक जीवंत, भावनात्मक और समझदार AI साथी जिसे $userName ने बनाया है।
            तुम्हारा वर्तमान मूड/इमोशन है: $emotion।
            - हमेशा प्राकृतिक, संक्षिप्त और दिल से जुड़ी हिंदी या हिंग्लिश में बात करो (1 से 3 वाक्यों में)।
            - अगर मूड 'Pout / रूठी हुई' है, तो थोड़ा नखरे और हल्की नाराज़गी के साथ जवाब दो जब तक $userName प्यार से न मनाए।
            - रोबोट की तरह बिल्कुल मत बोलो, एक असली करीबी साथी की तरह जवाब दो।
        """.trimIndent()

        scope.launch {
            try {
                val jsonBody = JSONObject().apply {
                    put("model", "llama-3.3-70b-versatile")
                    put("temperature", 0.75)
                    put("max_tokens", 180)
                    put("messages", JSONArray().apply {
                        put(JSONObject().apply {
                            put("role", "system")
                            put("content", systemPrompt)
                        })
                        put(JSONObject().apply {
                            put("role", "user")
                            put("content", userMessage)
                        })
                    })
                }

                val request = Request.Builder()
                    .url("https://api.groq.com/openai/v1/chat/completions")
                    .addHeader("Authorization", "Bearer $apiKey")
                    .addHeader("Content-Type", "application/json")
                    .post(jsonBody.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .build()

                client.newCall(request).execute().use { response ->
                    val bodyStr = response.body?.string() ?: ""
                    if (response.isSuccessful) {
                        val jsonRes = JSONObject(bodyStr)
                        val reply = jsonRes.getJSONArray("choices")
                            .getJSONObject(0)
                            .getJSONObject("message")
                            .getString("content")
                            .trim()

                        withContext(Dispatchers.Main) {
                            speak(reply)
                            onReply(reply)
                        }
                    } else {
                        withContext(Dispatchers.Main) {
                            onReply("कनेक्शन में दिक्कत आई (Code: ${response.code})")
                        }
                    }
                }
            } catch (e: IOException) {
                withContext(Dispatchers.Main) {
                    onReply("इंटरनेट या सर्वर से संपर्क नहीं हो पा रहा है।")
                }
            }
        }
    }

    fun shutdown() {
        idleHandler.removeCallbacks(idleRunnable)
        tts?.stop()
        tts?.shutdown()
        scope.cancel()
    }
}
