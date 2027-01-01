package com.study.dashboard

import android.app.*
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.IBinder
import java.util.Random
import java.util.concurrent.ConcurrentHashMap

class Snd(val key: String, val name: String, val hz: Int, val icon: Int)

val NOISE = listOf(Snd("pink", "ضوضاء وردية", 0, R.drawable.s_pink), Snd("brown", "ضوضاء بنية", 0, R.drawable.s_brown), Snd("white", "ضوضاء بيضاء", 0, R.drawable.s_white))
val NATURE = listOf(Snd("rain", "مطر", 0, R.drawable.s_rain), Snd("wind", "رياح", 0, R.drawable.s_wind), Snd("water", "جدول ماء", 0, R.drawable.s_water),
    Snd("sea", "بحر", 0, R.drawable.s_sea), Snd("fire", "نار", 0, R.drawable.s_fire))

/** يولّد الأصوات ويمزجها في مسار واحد */
object Mixer {
    val on = ConcurrentHashMap<String, Float>()
    @Volatile var master = 0.7f
    @Volatile var playing = false
    private var thread: Thread? = null

    private fun prefs(c: Context) = c.getSharedPreferences("sound", 0)
    fun load(c: Context) {
        if (playing || on.isNotEmpty()) return
        val p = prefs(c)
        master = p.getFloat("master", 0.7f)
        (NOISE + NATURE).forEach { if (p.getBoolean("on_" + it.key, false)) on[it.key] = volume(c, it.key) }
    }
    fun volume(c: Context, key: String) = prefs(c).getFloat("v_" + key, 0.6f)
    fun save(c: Context) {
        val e = prefs(c).edit().putFloat("master", master)
        (NOISE + NATURE).forEach { s -> val v = on[s.key]; e.putBoolean("on_" + s.key, v != null); if (v != null) e.putFloat("v_" + s.key, v) }
        e.apply()
    }

    private class Voice {
        var a = 0f
        var b = 0f
        var e = 0f
        var c = 0f
    }

    @Synchronized fun play() {
        if (playing) return
        playing = true
        thread = Thread { loop() }.apply { start() }
    }

    @Synchronized fun stop() {
        playing = false
        thread?.join(500)
        thread = null
    }

    private fun loop() {
        val rate = 44100
        val size = maxOf(AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT), 16384)
        val track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
            .setBufferSizeInBytes(size).build()
        val out = ShortArray(2048)
        val voices = HashMap<String, Voice>()
        val random = Random()
        var n = 0L
        val tau = 2 * Math.PI
        track.play()
        while (playing) {
            val left = FloatArray(1024)
            val right = FloatArray(1024)
            for ((key, vol) in on) {
                val v = voices.getOrPut(key) { Voice() }
                val gain = vol * master
                for (i in 0 until 1024) {
                    val t = (n + i).toDouble() / rate
                    val w = random.nextFloat() * 2 - 1
                    val x = when (key) {
                        "white" -> w * 0.16f
                        "pink" -> { v.a = 0.99765f * v.a + w * 0.099f; v.b = 0.963f * v.b + w * 0.2965f; v.c = 0.57f * v.c + w * 1.0527f; (v.a + v.b + v.c + w * 0.1848f) * 0.07f }
                        "brown" -> { v.a = (v.a + 0.02f * w) / 1.02f; v.a * 3.2f }
                        "rain" -> { v.a += 0.45f * (w - v.a); if (random.nextFloat() < 0.0012f) v.e = 0.7f; v.e *= 0.985f; v.a * 0.28f + v.e * w * 0.35f }
                        "wind" -> { v.a = (v.a + 0.02f * w) / 1.02f; v.b += 0.08f * (v.a - v.b); v.b * (2.2f + 1.6f * Math.sin(tau * 0.09 * t).toFloat()) }
                        "water" -> { v.a += 0.16f * (w - v.a); v.b += 0.03f * (v.a - v.b); (v.a - v.b) * (0.8f + 0.35f * Math.sin(tau * 5.3 * t + 3 * Math.sin(tau * 0.7 * t)).toFloat()) }
                        "sea" -> { v.a = (v.a + 0.03f * w) / 1.02f; val s = (0.5 + 0.5 * Math.sin(tau * 0.11 * t)).toFloat(); v.a * (0.25f + 2.2f * s * s) }
                        else -> { v.a = (v.a + 0.02f * w) / 1.02f; if (random.nextFloat() < 0.0004f) v.e = random.nextFloat(); v.e *= 0.96f; v.a * 1.4f + v.e * w * 0.6f }
                    }
                    left[i] += x * gain
                    right[i] += x * gain
                }
            }
            n += 1024
            for (i in 0 until 1024) {
                out[i * 2] = (left[i].coerceIn(-1f, 1f) * 32767).toInt().toShort()
                out[i * 2 + 1] = (right[i].coerceIn(-1f, 1f) * 32767).toInt().toShort()
            }
            track.write(out, 0, out.size)
        }
        track.stop()
        track.release()
    }
}

/** خدمة أمامية حتى يستمر الصوت والشاشة مطفأة */
class SoundService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("sound", "الأصوات", NotificationManager.IMPORTANCE_LOW))
        val stop = PendingIntent.getService(this, 5, Intent(this, SoundService::class.java).setAction("stop"), PendingIntent.FLAG_IMMUTABLE)
        val open = PendingIntent.getActivity(this, 6, Intent(this, Sounds::class.java), PendingIntent.FLAG_IMMUTABLE)
        startForeground(3, Notification.Builder(this, "sound").setSmallIcon(R.drawable.ic).setContentTitle("الأصوات تعمل").setContentIntent(open)
            .addAction(Notification.Action.Builder(null, "إيقاف", stop).build()).build())
        if (intent?.action == "stop") { Mixer.stop(); stopForeground(STOP_FOREGROUND_REMOVE); stopSelf() } else { Mixer.load(this); Mixer.play() }
        return START_NOT_STICKY
    }
    override fun onDestroy() { Mixer.stop() }
}
