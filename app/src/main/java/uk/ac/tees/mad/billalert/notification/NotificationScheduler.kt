package uk.ac.tees.mad.billalert.notification

import android.content.Context
import androidx.work.*
import uk.ac.tees.mad.billalert.core.Constants
import uk.ac.tees.mad.billalert.data.model.Bill
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

object NotificationScheduler {

    /**
     * Cancels any existing reminder for this bill, then schedules a new one.
     * The notification fires (reminderDays) before the due date at ~9 AM.
     */
    fun schedule(context: Context, bill: Bill) {
        val workManager = WorkManager.getInstance(context)

        // Cancel previous work for this bill
        workManager.cancelAllWorkByTag(Constants.WORK_TAG_BILL_REMINDER + bill.id)

        val dueDate      = runCatching { LocalDate.parse(bill.dueDate) }.getOrNull() ?: return
        val reminderDate = dueDate.minusDays(bill.reminderDays.toLong())
        val now          = LocalDate.now()

        if (reminderDate.isBefore(now)) return // already past, skip

        val reminderMillis = reminderDate
            .atTime(9, 0)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        val delay = reminderMillis - System.currentTimeMillis()
        if (delay <= 0) return

        val data = workDataOf(
            BillReminderWorker.KEY_BILL_TITLE  to bill.title,
            BillReminderWorker.KEY_BILL_AMOUNT to bill.amount,
            BillReminderWorker.KEY_DUE_DATE    to bill.dueDate,
            BillReminderWorker.KEY_BILL_ID     to bill.id
        )

        val request = OneTimeWorkRequestBuilder<BillReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(data)
            .addTag(Constants.WORK_TAG_BILL_REMINDER + bill.id)
            .setConstraints(Constraints.NONE)
            .build()

        workManager.enqueue(request)
    }

    fun cancel(context: Context, billId: String) {
        WorkManager.getInstance(context)
            .cancelAllWorkByTag(Constants.WORK_TAG_BILL_REMINDER + billId)
    }
}