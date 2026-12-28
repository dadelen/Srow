package com.dalean.everthing.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.dalean.everthing.EverthingApplication
import com.dalean.everthing.MainActivity
import com.dalean.everthing.R
import com.dalean.everthing.data.model.CategoryEntity
import com.dalean.everthing.data.model.ItemWithDetails
import com.dalean.everthing.domain.CostCalculator
import com.dalean.everthing.domain.WarrantyAndIdleEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

object ReminderNotifier {

    const val EXTRA_OPEN_ITEM_ID = "extra_open_item_id"
    private const val CHANNEL_ID = "stow_reminders"
    private const val PREFS_NAME = "stow_reminder_prefs"
    private const val KEY_SENT_SET = "sent_dedup_keys"
    private const val KEY_SENT_ORDERED = "sent_dedup_keys_ordered"
    private const val MAX_STORED_KEYS = 300
    private val checkMutex = Mutex()

    internal fun decodeOrderedDedupKeys(raw: String?): List<String> =
        raw?.split('\n')?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()

    internal fun appendAndTrimDedupKeys(
        existing: List<String>,
        newlySent: List<String>,
        maxSize: Int = MAX_STORED_KEYS,
    ): List<String> {
        val ordered = LinkedHashSet<String>(existing.size + newlySent.size)
        existing.forEach { if (it.isNotBlank()) ordered.add(it) }
        newlySent.forEach { if (it.isNotBlank()) ordered.add(it) }
        val list = ordered.toList()
        return if (list.size > maxSize) list.takeLast(maxSize) else list
    }

    suspend fun clearSentHistory(context: Context) = withContext(Dispatchers.IO) {
        checkMutex.withLock {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .remove(KEY_SENT_SET)
                .remove(KEY_SENT_ORDERED)
                .apply()
        }
    }

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "质保与闲置提醒",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "数码家电临近过保提醒，以及按次物品闲置 60/90 天提醒"
        }
        manager.createNotificationChannel(channel)
    }

    fun hasRuntimeNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (!hasRuntimeNotificationPermission(context)) return false
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun openNotificationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (!launched) {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallback) }
        }
    }

    suspend fun checkAndNotify(
        context: Context,
        requireEnabledSetting: Boolean = true,
    ): Int = withContext(Dispatchers.IO) {
        checkMutex.withLock {
            val app = context.applicationContext as? EverthingApplication ?: return@withLock 0
            val settings = app.settingsStore.settingsFlow.first()
            if (requireEnabledSetting && !settings.remindersEnabled) return@withLock 0
            if (!hasNotificationPermission(app)) return@withLock 0

            ensureChannel(app)

            val dao = app.database.dao()
            val categories = dao.getAllCategories().associateBy { it.id }
            val fallbackCat = CategoryEntity(id = 0, name = "其他", iconKey = "")
            val items = dao.getAllItems()
            val maintenanceByItem = dao.getAllMaintenanceRecords().groupBy { it.itemId }
            val usageByItem = dao.getAllUsageLogs().groupBy { it.itemId }
            val today = CostCalculator.todayEpochDay()

            val details = items.map { item ->
                val m = maintenanceByItem[item.id].orEmpty()
                val u = usageByItem[item.id].orEmpty()
                val breakdown = CostCalculator.calculateBreakdown(item, m, u, today)
                ItemWithDetails(
                    item = item,
                    category = categories[item.categoryId] ?: fallbackCat,
                    maintenanceRecords = m,
                    usageLogs = u,
                    breakdown = breakdown,
                )
            }

            val due = WarrantyAndIdleEngine.collectDueReminders(details, today)
            if (due.isEmpty()) return@withLock 0

            val prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val orderedRaw = prefs.getString(KEY_SENT_ORDERED, null)
            val existingKeys = if (!orderedRaw.isNullOrBlank()) {
                decodeOrderedDedupKeys(orderedRaw)
            } else {
                prefs.getStringSet(KEY_SENT_SET, emptySet()).orEmpty().toList()
            }
            val sentKeySet = existingKeys.toHashSet()
            val newlySent = mutableListOf<String>()
            val notifier = NotificationManagerCompat.from(app)
            var sentCount = 0

            for (reminder in due) {
                if (reminder.dedupKey in sentKeySet) continue

                val launchIntent = Intent(app, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra(EXTRA_OPEN_ITEM_ID, reminder.itemId)
                }
                val pendingIntent = PendingIntent.getActivity(
                    app,
                    reminder.notificationId,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )

                val notification = NotificationCompat.Builder(app, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_stat_reminder)
                    .setContentTitle(reminder.title)
                    .setContentText(reminder.body)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(reminder.body))
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .setAutoCancel(true)
                    .setContentIntent(pendingIntent)
                    .build()

                runCatching {
                    notifier.notify(reminder.notificationId, notification)
                    sentKeySet.add(reminder.dedupKey)
                    newlySent.add(reminder.dedupKey)
                    sentCount++
                }
            }

            if (sentCount > 0) {
                val updated = appendAndTrimDedupKeys(existingKeys, newlySent)
                prefs.edit()
                    .putString(KEY_SENT_ORDERED, updated.joinToString("\n"))
                    .remove(KEY_SENT_SET)
                    .apply()
            }
            sentCount
        }
    }
}
