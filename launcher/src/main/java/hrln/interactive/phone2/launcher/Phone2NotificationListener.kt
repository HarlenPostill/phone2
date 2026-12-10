package hrln.interactive.phone2.launcher

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * phone2's notification listener (design/specs/onboarding.md › Permissions): once notification
 * access is on, it feeds what the phone posts and clears into [LiveNotifications] for Unread,
 * badges and the orbit's Notifications card. Callbacks arrive on the main thread.
 */
class Phone2NotificationListener : NotificationListenerService() {
    override fun onListenerConnected() {
        val active = try { activeNotifications.orEmpty() } catch (_: SecurityException) { emptyArray() }
        LiveNotifications.replaceActive(active.mapNotNull { sbn -> notice(sbn)?.let { it to sbn.notification.contentIntent } })
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val n = notice(sbn)
        if (n == null) LiveNotifications.removed(sbn.key) else LiveNotifications.posted(n, sbn.notification.contentIntent)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) = LiveNotifications.removed(sbn.key)

    /** The notice to show for [sbn], or null for ones Unread leaves out. */
    private fun notice(sbn: StatusBarNotification): Notice? {
        val n = sbn.notification
        // Not phone2's own, not ongoing ones (music, calls, downloads), not group summaries
        if (sbn.packageName == packageName || sbn.isOngoing || n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return null
        val extras = n.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: extras.getCharSequence(Notification.EXTRA_TEXT))
            ?.toString()?.trim().orEmpty()
        if (title.isEmpty() && text.isEmpty()) return null
        val sender = title.ifEmpty { appLabel(sbn.packageName) }
        return Notice(sbn.key, sbn.packageName, sender, text, sbn.postTime)
    }

    private fun appLabel(pkg: String): String = try {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
    } catch (_: Exception) {
        pkg
    }
}

