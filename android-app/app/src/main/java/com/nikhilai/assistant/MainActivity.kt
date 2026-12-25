package com.nikhilai.assistant

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.TextToSpeech
import android.view.Gravity
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var status: TextView
    private lateinit var conversation: TextView
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private val worker = Executors.newSingleThreadExecutor()
    private val history = JSONArray()
    private val prefs by lazy { getSharedPreferences("nikhil_ai", MODE_PRIVATE) }
    private val audioRequest = 41

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        recognizer = if (SpeechRecognizer.isRecognitionAvailable(this)) SpeechRecognizer.createSpeechRecognizer(this) else null
        buildScreen()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(22, 34, 22, 24)
            setBackgroundColor(0xFF071426.toInt())
        }
        val logo = TextView(this).apply { text = "◉"; textSize = 54f; gravity = Gravity.CENTER; setTextColor(0xFF55DFFF.toInt()) }
        val title = TextView(this).apply { text = "NIKHIL AI"; textSize = 28f; gravity = Gravity.CENTER; setTextColor(0xFF55DFFF.toInt()) }
        val subtitle = TextView(this).apply { text = "YOUR PERSONAL VOICE ASSISTANT"; textSize = 11f; gravity = Gravity.CENTER; setTextColor(0xFFB8C9DA.toInt()) }
        status = TextView(this).apply { text = "Ready. Tap the microphone and speak."; textSize = 15f; gravity = Gravity.CENTER; setTextColor(0xFFFFFFFF.toInt()); setPadding(0, 24, 0, 16) }
        conversation = TextView(this).apply { text = "Try: YouTube kholo • Chrome kholo • time batao • Google par weather search karo"; textSize = 14f; gravity = Gravity.CENTER; setTextColor(0xFFB8C9DA.toInt()); setPadding(8, 12, 8, 18) }
        val speak = Button(this).apply { text = "TAP TO SPEAK"; textSize = 17f; setOnClickListener { listenNow() } }
        val settings = Button(this).apply { text = "AI SERVER SETTINGS"; setOnClickListener { showServerSettings() } }
        val help = TextView(this).apply { text = "Actions run only after your command. Calls open the dialer for your confirmation."; textSize = 11f; gravity = Gravity.CENTER; setTextColor(0xFF8295AD.toInt()); setPadding(8, 20, 8, 0) }
        root.addView(logo); root.addView(title); root.addView(subtitle); root.addView(status); root.addView(conversation)
        root.addView(speak, LinearLayout.LayoutParams(-1, -2)); root.addView(settings, LinearLayout.LayoutParams(-1, -2)); root.addView(help)
        setContentView(root)
    }

    override fun onInit(result: Int) {
        if (result == TextToSpeech.SUCCESS) {
            val hindi = tts?.setLanguage(Locale("hi", "IN")) ?: TextToSpeech.LANG_NOT_SUPPORTED
            if (hindi == TextToSpeech.LANG_MISSING_DATA || hindi == TextToSpeech.LANG_NOT_SUPPORTED) tts?.language = Locale.US
        }
    }

    private fun listenNow() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), audioRequest); return
        }
        val sr = recognizer
        if (sr == null) { status.text = "Speech recognition is not available."; return }
        status.text = "Listening…"
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Boliye, NIKHIL AI sun raha hai")
        }
        sr.setRecognitionListener(object : android.speech.RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { status.text = "Listening…" }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { status.text = "Processing…" }
            override fun onError(error: Int) { status.text = "Awaaz clear nahi mili. Dobara try karein." }
            override fun onResults(results: Bundle?) { handleCommand(results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()) }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        sr.startListening(intent)
    }

    private fun handleCommand(raw: String) {
        val c = raw.lowercase(Locale.ROOT).trim()
        conversation.text = "You: $raw"
        when {
            c.contains("youtube") -> openApp("com.google.android.youtube", "YouTube khol raha hoon")
            c.contains("chrome") -> openApp("com.android.chrome", "Chrome khol raha hoon")
            c.contains("free fire") -> openFirstInstalled(listOf("com.dts.freefireth", "com.dts.freefiremax"), "Free Fire khol raha hoon")
            c.contains("whatsapp") -> openApp("com.whatsapp", "WhatsApp khol raha hoon")
            c.contains("setting") || c.contains("सेटिंग") -> { speak("Settings khol raha hoon"); startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)) }
            c.contains("wifi") || c.contains("wi-fi") -> { speak("Wi-Fi settings khol raha hoon"); startActivity(Intent(android.provider.Settings.ACTION_WIFI_SETTINGS)) }
            c.contains("bluetooth") -> { speak("Bluetooth settings khol raha hoon"); startActivity(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)) }
            c.contains("call") || c.contains("phone") -> { speak("Dialer khol raha hoon. Call karne se pehle number check kar lena."); startActivity(Intent(Intent.ACTION_DIAL)) }
            c.contains("time") || c.contains("समय") -> {
                val now = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
                conversation.text = "Time: $now"; speak("Abhi samay $now hai")
            }
            c.contains("search") || c.contains("google") || c.contains("खोज") -> {
                val query = c.replace("search", "").replace("google", "").replace("on", "").replace("for", "").trim().ifBlank { raw }
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + URLEncoder.encode(query, "UTF-8"))))
                speak("Google par search kar raha hoon")
            }
            else -> askOnlineAI(raw)
        }
    }

    private fun openApp(packageName: String, message: String) {
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        if (launch != null) { speak(message); startActivity(launch) }
        else { speak("Yeh app install nahi hai."); status.text = "App not found: $packageName" }
    }

    private fun openFirstInstalled(packages: List<String>, message: String) {
        var launch: Intent? = null
        for (pkg in packages) { launch = packageManager.getLaunchIntentForPackage(pkg); if (launch != null) break }
        if (launch != null) { speak(message); startActivity(launch!!) } else speak("Free Fire install nahi mila.")
    }

    private fun showServerSettings() {
        val field = EditText(this).apply {
            hint = "https://your-app-domain.example"
            setText(prefs.getString("server_url", ""))
            inputType = android.text.InputType.TYPE_TEXT_VARIATION_URI
        }
        AlertDialog.Builder(this).setTitle("NIKHIL AI server")
            .setMessage("Apne deployed NIKHIL AI website ka base HTTPS URL daalein. API key yahan kabhi na daalein.")
            .setView(field).setPositiveButton("Save") { _, _ ->
                val value = field.text.toString().trim().trimEnd('/')
                prefs.edit().putString("server_url", value).apply()
                status.text = if (value.startsWith("https://")) "AI server saved." else "Valid HTTPS URL enter karein."
            }.setNegativeButton("Cancel", null).show()
    }

    private fun askOnlineAI(question: String) {
        val base = prefs.getString("server_url", "")?.trim()?.trimEnd('/') ?: ""
        if (!base.startsWith("https://")) {
            status.text = "AI SERVER SETTINGS mein website URL save karein."
            speak("Pehle AI server settings mein apni website ka address save karein."); return
        }
        status.text = "NIKHIL AI soch raha hai…"
        worker.execute {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL("$base/api/chat").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"; connectTimeout = 15000; readTimeout = 30000; doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
                val body = JSONObject().put("message", question).put("history", history).toString()
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val json = JSONObject(stream.bufferedReader().use { it.readText() })
                if (code !in 200..299) throw Exception(json.optString("error", "AI request failed"))
                val answer = json.optString("reply", "Mujhe jawab nahi mila.")
                runOnUiThread {
                    conversation.text = "NIKHIL AI: $answer"; speak(answer); history.put(JSONObject().put("role", "user").put("content", question))
                    history.put(JSONObject().put("role", "assistant").put("content", answer))
                    while (history.length() > 12) history.remove(0)
                    status.text = "AI connected"
                }
            } catch (e: Exception) {
                runOnUiThread { status.text = "AI connection failed: " + (e.message ?: "Please try again"); speak("AI server se connection nahi ho paya.") }
            } finally { connection?.disconnect() }
        }
    }

    private fun speak(message: String) { tts?.speak(message.take(2500), TextToSpeech.QUEUE_FLUSH, null, "nikhil-ai-speech") }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == audioRequest && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) listenNow()
        else if (requestCode == audioRequest) status.text = "Voice ke liye microphone permission zaroori hai."
    }

    override fun onDestroy() {
        recognizer?.destroy(); tts?.shutdown(); worker.shutdownNow(); super.onDestroy()
    }
}
