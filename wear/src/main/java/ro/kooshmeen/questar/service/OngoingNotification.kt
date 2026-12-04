package ro.kooshmeen.questar.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.wear.ongoing.OngoingActivity
import androidx.wear.ongoing.Status
import ro.kooshmeen.questar.R
import ro.kooshmeen.questar.presentation.MainActivity

/** Ongoing notification with an Ongoing Activity => on Wear OS 5+ the watch comes back to the app, not the watch face. */
object OngoingNotification {
    const val ROOM_ID = 1
    const val HUNT_ID = 2
    private const val CHANNEL_ID = "active_game"

    fun build(context: Context, id: Int, title: String): Notification {
        val appContext = context.applicationContext
        notificationManager(appContext).createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Active game", NotificationManager.IMPORTANCE_LOW)
        )
        // same intent the launcher sends => brings the running task back instead of stacking a second activity
        val openApp = PendingIntent.getActivity(
            appContext,
            0,
            Intent(appContext, MainActivity::class.java)
                .setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_walk)
            .setContentTitle(title)
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setOngoing(true)
            .setContentIntent(openApp)
        OngoingActivity.Builder(appContext, id, builder)
            .setStaticIcon(R.drawable.ic_walk)
            .setTouchIntent(openApp)
            .setStatus(
                Status.Builder()
                    .addTemplate("$title #time#")
                    .addPart("time", Status.StopwatchPart(SystemClock.elapsedRealtime()))
                    .build()
            )
            .build()
            .apply(appContext)
        return builder.build()
    }

    /** Plain notification, no foreground service: for games that need nothing running while the screen is off. */
    fun show(context: Context, id: Int, title: String) {
        notificationManager(context).notify(id, build(context, id, title))
    }

    fun cancel(context: Context, id: Int) {
        notificationManager(context).cancel(id)
    }

    private fun notificationManager(context: Context) =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
}
