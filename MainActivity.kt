package uz.aloxon.ai

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private lateinit var logView: TextView
    private lateinit var input: EditText
    private lateinit var scroll: ScrollView
    private val history = JSONArray()
    private val apiUrl = "https://jarvis-ultra1.onrender.com/api/chat"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        requestNeededPermissions()
        addMessage("Aloxon", "Assalomu alaykum! Men Aloxonman. Savolingizni yozing yoki mikrofon tugmasini bosing.")
    }

    private fun buildScreen() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 28, 22, 20)
            setBackgroundColor(0xFF080B12.toInt())
        }
        val title = TextView(this).apply {
            text = "ALOXON AI"
            textSize = 28f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFC857.toInt())
            setPadding(0, 12, 0, 18)
        }
        logView = TextView(this).apply {
            textSize = 16f
            setTextColor(0xFFE8ECF4.toInt())
            setPadding(14, 14, 14, 14)
        }
        scroll = ScrollView(this).apply {
            addView(logView)
            setBackgroundColor(0xFF121824.toInt())
        }
        input = EditText(this).apply {
            hint = "Xabaringizni yozing..."
            setHintTextColor(0xFF9AA4B2.toInt())
            setTextColor(0xFFFFFFFF.toInt())
            setSingleLine(false)
            setPadding(12, 10, 12, 10)
        }
        val send = Button(this).apply {
            text = "YUBORISH"
            setOnClickListener {
                val message = input.text.toString().trim()
                if (message.isNotEmpty()) {
                    input.setText("")
                    askAloxon(message)
                }
            }
        }
        val mic = Button(this).apply {
            text = "🎙 OVOZ BILAN GAPIRISH"
            setOnClickListener { startOneShotRecognition() }
        }
        val wake = Button(this).apply {
            text = "ALOXONNI FONDA YOQISH"
            setOnClickListener { startWakeService() }
        }
        val stop = Button(this).apply {
            text = "FON REJIMINI TO‘XTATISH"
            setOnClickListener { stopService(Intent(this@MainActivity, WakeService::class.java)); addMessage("Tizim", "Fon rejimi to‘xtatildi.") }
        }
        page.addView(title)
        page.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        page.addView(input, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        page.addView(send)
        page.addView(mic)
        page.addView(wake)
        page.addView(stop)
        setContentView(page)
    }

    private fun addMessage(who: String, message: String) {
        runOnUiThread {
            logView.append("\n\n$who:\n$message")
            scroll.post { scroll.fullScroll(ScrollView.FOCUS_DOWN) }
        }
    }

    private fun askAloxon(message: String) {
        addMessage("Siz", message)
        history.put(JSONObject().put("role", "user").put("content", message))
        addMessage("Aloxon", "Javob tayyorlanmoqda...")
        thread {
            var answer = "Server bilan bog‘lanib bo‘lmadi. Internetni tekshiring."
            try {
                val connection = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 20000
                    readTimeout = 30000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
                val payload = JSONObject()
                    .put("messages", history)
                    .put("language", "uz")
                connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
                val response = stream.bufferedReader().use { it.readText() }
                val json = JSONObject(response)
                answer = json.optString("reply",
                    json.optString("response", json.optString("message", response)))
                connection.disconnect()
            } catch (e: Exception) {
                answer = "Ulanishda xatolik: ${e.localizedMessage ?: "noma’lum xato"}"
            }
            history.put(JSONObject().put("role", "assistant").put("content", answer))
            addMessage("Aloxon", answer)
        }
    }

    private fun startOneShotRecognition() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            addMessage("Tizim", "Bu qurilmada nutqni aniqlash xizmati mavjud emas.")
            return
        }
        val recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer.setRecognitionListener(object : android.speech.RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) { addMessage("Tizim", "Ovozni aniqlab bo‘lmadi."); recognizer.destroy() }
            override fun onResults(results: Bundle?) {
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                recognizer.destroy()
                if (text.isNotBlank()) askAloxon(text)
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "uz-UZ")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        recognizer.startListening(intent)
    }

    private fun requestNeededPermissions() {
        val permissions = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= 33) permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        val missing = permissions.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) requestPermissions(missing.toTypedArray(), 100)
    }

    private fun startWakeService() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestNeededPermissions()
            addMessage("Tizim", "Avval mikrofon ruxsatini bering.")
            return
        }
        val intent = Intent(this, WakeService::class.java)
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
        addMessage("Tizim", "Aloxon fon xizmati ishga tushirildi. To‘xtatish uchun ilovadagi tugmani bosing.")
    }
}
