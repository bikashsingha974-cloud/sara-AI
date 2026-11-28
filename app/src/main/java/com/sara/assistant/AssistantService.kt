package com.sara.assistant

import ai.picovoice.porcupine.Porcupine
import ai.picovoice.porcupine.PorcupineManager
import ai.picovoice.porcupine.PorcupineManagerCallback
import android.app.*
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log

/**
 * Foreground wake-word listening shell.
 * Uses built-in JARVIS keyword as a test keyword until a custom "Hey SARA" model is supplied.
 * User must add Picovoice AccessKey via app settings/preferences before it can initialize.
 */
class AssistantService : Service() {
    private val channelId = "sara_companion"
    private var wakeManager: PorcupineManager? = null
    override fun onCreate() {
        super.onCreate()
        createNotification()
        startForeground(7, makeNotification("Wake word service • configuration needed"))
        val accessKey = getSharedPreferences("sara", MODE_PRIVATE).getString("picovoice_key", "").orEmpty()
        if (accessKey.isBlank()) {
            updateNotification("Set Picovoice AccessKey to enable wake-word listening")
            return
        }
        try {
            wakeManager = PorcupineManager.Builder()
                .setAccessKey(accessKey)
                .setKeywords(listOf(Porcupine.BuiltInKeyword.JARVIS))
                .build(this, PorcupineManagerCallback { keywordIndex ->
                    Log.i("SARA", "Wake word detected: $keywordIndex")
                    updateNotification("Wake word detected — tap SARA to speak")
                    val launch = packageManager.getLaunchIntentForPackage(packageName)
                    launch?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    launch?.let { startActivity(it) }
                })
            wakeManager?.start()
            updateNotification("Listening locally for “Jarvis” test wake word")
        } catch (e: Exception) {
            Log.e("SARA", "Wake word init error", e)
            updateNotification("Wake-word setup error: check AccessKey / permissions")
        }
    }
    private fun createNotification() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(channelId, "SARA Companion", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
    private fun makeNotification(text: String): Notification {
        return if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, channelId)
            .setContentTitle("SARA AI").setContentText(text)
            .setSmallIcon(android.R.drawable.ic_dialog_info).setOngoing(true).build()
        else @Suppress("DEPRECATION") Notification.Builder(this)
            .setContentTitle("SARA AI").setContentText(text)
            .setSmallIcon(android.R.drawable.ic_dialog_info).build()
    }
    private fun updateNotification(text: String) {
        getSystemService(NotificationManager::class.java).notify(7, makeNotification(text))
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY
    override fun onDestroy() { try { wakeManager?.stop(); wakeManager?.delete() } catch (_: Exception) {}; super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null
}
