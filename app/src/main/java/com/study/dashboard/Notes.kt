package com.study.dashboard

import android.app.*
import android.content.Context
import android.content.Intent

object Notes {
    fun open(c: Context): PendingIntent = PendingIntent.getActivity(c, 1, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
    private fun nm(c: Context) = c.getSystemService(NotificationManager::class.java).apply {
        createNotificationChannel(NotificationChannel("timer", "المؤقت", NotificationManager.IMPORTANCE_LOW))
        createNotificationChannel(NotificationChannel("alert", "انتهاء الجلسة", NotificationManager.IMPORTANCE_HIGH).apply { enableVibration(true) })
    }
    private fun base(c: Context, ch: String) = Notification.Builder(c, ch).setSmallIcon(R.drawable.ic).setContentIntent(open(c))
    private fun action(c: Context, label: String, a: String) = Notification.Action.Builder(null, label, Widget.send(c, a)).build()

    fun alert(c: Context, t: Timer) = nm(c).notify(2, base(c, "alert").setAutoCancel(true)
        .setContentTitle(if (t.end == 0L) "انتهت الجولة، أحسنت!" else "بدأت فترة ${t.title}").build())

    fun ongoing(c: Context, s: Store, t: Timer) {
        if (t.end == 0L && t.left == 0L) return nm(c).cancel(1)
        val n = base(c, "timer").setContentTitle(t.title).setContentText(s.linkedName ?: "").setOngoing(true).setOnlyAlertOnce(true)
            .addAction(action(c, if (t.end > 0) "إيقاف" else "استكمال", "toggle")).addAction(action(c, "تخطي", "skip"))
        if (t.end > 0) n.setWhen(t.end).setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(true)
        else n.setContentText("متوقف عند ${clock(t.left)}")
        nm(c).notify(1, n.build())
    }
}
