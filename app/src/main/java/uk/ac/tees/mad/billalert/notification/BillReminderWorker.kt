package uk.ac.tees.mad.billalert.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import uk.ac.tees.mad.billalert.R
import uk.ac.tees.mad.billalert.core.Constants

class BillReminderWorker(
    private val context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        const val KEY_BILL_TITLE  = "bill_title"
        const val KEY_BILL_AMOUNT = "bill_amount"
        const val KEY_DUE_DATE    = "due_date"
        const val KEY_BILL_ID     = "bill_id"
    }

    override suspend fun doWork(): Result {
        val title  = inputData.getString(KEY_BILL_TITLE)  ?: return Result.failure()
        val amount = inputData.getDouble(KEY_BILL_AMOUNT, 0.0)
        val due    = inputData.getString(KEY_DUE_DATE)    ?: return Result.failure()

        createChannel()

        val notification = NotificationCompat.Builder(context, Constants.NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Bill Due: $title")
            .setContentText("₹%.2f due on %s".format(amount, due))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        val notificationManager = context.getSystemService(NotificationManager::class.java)
        notificationManager.notify(title.hashCode(), notification)

        return Result.success()
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            Constants.NOTIFICATION_CHANNEL_ID,
            Constants.NOTIFICATION_CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply { description = "Reminders for upcoming bill payments" }

        context.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(channel)
    }
}