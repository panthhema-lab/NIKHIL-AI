package com.nikhilai.assistant

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var status: TextView
    private var speech: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private val requestAudio = 41

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        speech = if (SpeechRecognizer.isRecognitionAvailable(this)) SpeechRecognizer.createSpeechRecognizer(this) else null

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 36, 28, 36)
            setBackgroundColor(0xFF071426.toInt())
        }
        val heading = TextView(this).apply {
            text = "NIKHIL AI"
            textSize = 30f
            setTextColor(0xFF55DFFF.toInt())
            gravity = Gravity.CENTER
        }
        status = TextView(this).apply {
            text = "Your personal voice assistant"
            textSize = 16f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 28, 0, 28)
        }
        val listen = Button(this).apply {
            text = "TAP TO SPEAK"
            setOnClickListener { listenNow() }
        }
        val help = TextView(this).apply {
            text = "Try: Open YouTube • Open Chrome • Open Settings • What time is it?"
            textSize = 14f
            setTextColor(0xFFB8C9DA.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 0)
        }
        layout.addView(heading)
        layout.addView(status)
        layout.addView(listen)
        layout.addView(help)
        setContentView(layout)
    }

    override fun onInit(result: Int) {
        if (result == TextToSpeech.SUCCESS) tts?.language = Locale("en", "IN")
    }

    private fun listenNow() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), requestAudio)
            return
        }
        val recognizer = speech
        if (recognizer == null) {
            status.text = "Speech recognition is unavailable on this device."
            return
        }
        status.text = "Listening..."
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak a command")
        }
        recognizer.setRecognitionListener(object : android.speech.RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { status.text = "Listening..." }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { status.text = "Processing..." }
            override fun onError(error: Int) { status.text = "Couldn't hear that. Tap and try again." }
            override fun onResults(results: Bundle?) {
                val words = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                handleCommand(words)
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        recognizer.startListening(intent)
    }

    private fun handleCommand(raw: String) {
        val command = raw.lowercase(Locale.ROOT).trim()
        status.text = "You said: $raw"
        when {
            command.contains("youtube") -> openApp("com.google.android.youtube", "Opening YouTube")
            command.contains("chrome") -> openApp("com.android.chrome", "Opening Chrome")
            command.contains("settings") -> {
                speak("Opening settings")
                startActivity(Intent(android.provider.Settings.ACTION_SETTINGS))
            }
            command.contains("time") -> {
                val now = java.text.SimpleDateFormat("h:mm a", Locale.getDefault()).format(java.util.Date())
                speak("The time is $now")
                status.text = "The time is $now"
            }
            else -> speak("I heard $raw. More AI commands will be added in the next build.")
        }
    }

    private fun openApp(packageName: String, message: String) {
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        if (launch != null) {
            speak(message)
            startActivity(launch)
        } else {
            speak("That app is not installed.")
            status.text = "$message: app not found"
        }
    }

    private fun speak(message: String) {
        status.text = message
        tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "nikhil-ai-utterance")
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == requestAudio && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) listenNow()
        else if (requestCode == requestAudio) status.text = "Microphone permission is needed for voice commands."
    }

    override fun onDestroy() {
        speech?.destroy()
        tts?.shutdown()
        super.onDestroy()
    }
}
