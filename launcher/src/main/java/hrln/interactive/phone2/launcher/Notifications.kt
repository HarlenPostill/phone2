package hrln.interactive.phone2.launcher

import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** One unread notification, tied to an installed app. */
data class Notice(val id: String, val packageName: String, val sender: String, val message: String, val postedAt: Long)

/** Where Unread gets its notifications. [LiveNotifications] is the real one. */
interface NotificationSource {
    /** What's unread, newest first. */
    val notices: List<Notice>
    /** Everything that's come in, read or not, newest first. */
    val history: List<Notice>
    fun isRead(id: String): Boolean
    fun historyFor(packageName: String): List<Notice> = history.filter { it.packageName == packageName }
    fun markRead(id: String)
    fun markAppRead(packageName: String)
    fun markAllRead()
    fun countFor(packageName: String): Int = notices.count { it.packageName == packageName }
}

/**
 * The phone's notifications, fed by [Phone2NotificationListener] once notification access is on.
 * A notice is unread until it's read in phone2 or cleared from the shade; either way it stays in
 * [history] (in memory, [MAX_HISTORY] at most) for the orbit's Notifications card. An update to a
 * notification that's still showing replaces it and, if its text changed, makes it unread again.
 * Call everything on the main thread.
 */
object LiveNotifications : NotificationSource {
    private const val MAX_HISTORY = 200

    override var history by mutableStateOf(emptyList<Notice>())
        private set
    private var read by mutableStateOf(emptySet<String>())
    override val notices: List<Notice> get() = history.filter { it.id !in read }
    override fun isRead(id: String) = id in read

    /** What's still in the shade, so a tap can open the notification itself. */
    private val tapIntents = mutableMapOf<String, PendingIntent>()

    /** The listener connected: take what's in the shade now, newest first. */
    fun replaceActive(active: List<Pair<Notice, PendingIntent?>>) {
        tapIntents.clear()
        active.forEach { (n, tap) -> if (tap != null) tapIntents[n.id] = tap }
        val activeIds = active.map { it.first.id }.toSet()
        // Earlier notices that were cleared while phone2 wasn't listening count as read
        read = read + history.map { it.id }.filter { it !in activeIds }
        post(active.map { it.first })
    }

    fun posted(notice: Notice, tap: PendingIntent?) {
        if (tap != null) tapIntents[notice.id] = tap else tapIntents.remove(notice.id)
        post(listOf(notice))
    }

    /** Cleared from the shade: no longer unread, still in history. */
    fun removed(id: String) {
        tapIntents.remove(id)
        if (history.any { it.id == id }) read = read + id
    }

    private fun post(incoming: List<Notice>) {
        if (incoming.isEmpty()) return
        val before = history.associateBy { it.id }
        val changed = incoming.filter { n -> before[n.id].let { it == null || it.sender != n.sender || it.message != n.message } }
        val ids = incoming.map { it.id }.toSet()
        history = (incoming + history.filter { it.id !in ids }).sortedByDescending { it.postedAt }.take(MAX_HISTORY)
        val kept = history.map { it.id }.toSet()
        read = (read - changed.map { it.id }.toSet()).filter { it in kept }.toSet()
    }

    /** Opens what the notification opens, if it's still in the shade. */
    fun openNotification(context: Context, id: String): Boolean = try {
        val tap = tapIntents[id]
        if (tap != null) {
            // Home is in front: let the app's activity start from it (Android 14+ asks the sender to say so)
            val options = ActivityOptions.makeBasic()
            if (Build.VERSION.SDK_INT >= 36) options.setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_IF_VISIBLE)
            else if (Build.VERSION.SDK_INT >= 34) @Suppress("DEPRECATION") options.setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
            tap.send(context, 0, null, null, null, null, options.toBundle())
        }
        tap != null
    } catch (_: PendingIntent.CanceledException) {
        tapIntents.remove(id)
        false
    }

    override fun markRead(id: String) { read = read + id }
    override fun markAppRead(packageName: String) { read = read + history.filter { it.packageName == packageName }.map { it.id } }
    override fun markAllRead() { read = history.map { it.id }.toSet() }
}

/** "2m", "1h", "3d" since [postedAt]. */
fun ago(postedAt: Long, now: Long = System.currentTimeMillis()): String {
    val m = ((now - postedAt) / 60_000).coerceAtLeast(0)
    return when {
        m < 1 -> "now"
        m < 60 -> "${m}m"
        m < 60 * 24 -> "${m / 60}h"
        else -> "${m / (60 * 24)}d"
    }
}
