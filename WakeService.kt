package com.jarvis.alwaysawake

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import java.util.Locale
import kotlin.concurrent.thread
import kotlin.math.abs

class WakeService : Service(), TextToSpeech.OnInitListener {
    private val channelId = "jarvis_always_awake"
    @Volatile private var running = false
    @Volatile private var recognizing = false
    private var recorder: AudioRecord? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var lastClapAt = 0L
    private var clapCount = 0

    override fun onCreate() {
        super.onCreate()
        createChannel()
        tts = TextToSpeech(this, this)
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Jarvis:MicWakeLock").apply {
            setReferenceCounted(false)
            acquire()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(7, buildNotification())
        if (!running) {
            running = true
            startClapLoop()
        }
        return START_STICKY
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.US
            tts?.setSpeechRate(0.92f)
        }
    }

    private fun startClapLoop() {
        thread(name = "JarvisClapDetector") {
            val sampleRate = 16000
            val minBuffer = AudioRecord.getMinBufferSize(
                sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuffer <= 0) {
                speak("Microphone initialization failed, sir.")
                stopSelf()
                return@thread
            }
            val buffer = ShortArray(maxOf(minBuffer / 2, 1024))
            try {
                recorder = AudioRecord(
                    MediaRecorder.AudioSource.VOICE_RECOGNITION,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuffer * 2
                )
                recorder?.startRecording()
                var lastPeakAt = 0L
                while (running) {
                    if (recognizing) {
                        Thread.sleep(100)
                        continue
                    }
                    val count = recorder?.read(buffer, 0, buffer.size) ?: 0
                    if (count > 0) {
                        var peak = 0
                        for (i in 0 until count) peak = maxOf(peak, abs(buffer[i].toInt()))
                        val now = System.currentTimeMillis()
                        // Basic amplitude clap detector; real-world sensitivity varies by device/room.
                        if (peak > 11500 && now - lastPeakAt > 140) {
                            lastPeakAt = now
                            if (now - lastClapAt in 180..850) clapCount++ else clapCount = 1
                            lastClapAt = now
                            if (clapCount >= 2) {
                                clapCount = 0
                                beginPhraseCheck()
                            }
                        }
                    }
                }
            } catch (_: SecurityException) {
                speak("Microphone permission is required, sir.")
                stopSelf()
            } catch (_: Exception) {
                // Service may be stopped while AudioRecord is releasing.
            } finally {
                try { recorder?.stop() } catch (_: Exception) {}
                recorder?.release()
                recorder = null
            }
        }
    }

    private fun beginPhraseCheck() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            speak("Speech recognition is not available on this device, sir.")
            return
        }
        recognizing = true
        try {
            recorder?.stop()
        } catch (_: Exception) {}
        try { recorder?.release() } catch (_: Exception) {}
        recorder = null

        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: android.os.Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) { resumeClapDetection() }
            override fun onResults(results: android.os.Bundle?) {
                val words = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.joinToString(" ")?.lowercase(Locale.US).orEmpty()
                if (words.contains("hello aloxon") || words.contains("hi aloxon") ||
                    words.contains("hey aloxon")) {
                    speak("Yes, sir. Aloxon is listening.")
                }
                resumeClapDetection()
            }
            override fun onPartialResults(partialResults: android.os.Bundle?) {}
            override fun onEvent(eventType: Int, params: android.os.Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1800)
        }
        try {
            speechRecognizer?.startListening(intent)
        } catch (_: Exception) {
            resumeClapDetection()
        }
    }

    private fun resumeClapDetection() {
        if (!running) return
        recognizing = false
        // Recreate AudioRecord because SpeechRecognizer temporarily owns the microphone.
        startClapLoop()
    }

    private fun speak(text: String) {
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis-voice")
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                channelId, "JARVIS microphone service", NotificationManager.IMPORTANCE_LOW
            ).apply { description = "Displays while JARVIS wake detection is active." }
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, channelId)
            else Notification.Builder(this)
        return builder
            .setContentTitle("ALOXON ALWAYS AWAKE")
            .setContentText("Mikrofon faol — ikki chapakdan keyin 'Hello, Aloxon'ni tinglaydi.")
            .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        running = false
        try { speechRecognizer?.cancel(); speechRecognizer?.destroy() } catch (_: Exception) {}
        speechRecognizer = null
        try { recorder?.stop() } catch (_: Exception) {}
        try { recorder?.release() } catch (_: Exception) {}
        recorder = null
        tts?.stop()
        tts?.shutdown()
        tts = null
        if (wakeLock?.isHeld == true) wakeLock?.release()
        wakeLock = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
