package hrln.interactive.phone2.launcher

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** One unread notification, tied to an installed app. */
data class Notice(val id: String, val packageName: String, val sender: String, val message: String, val postedAt: Long)

/**
 * Where Unread gets its notifications. This first pass uses [SampleNotifications]; a
 * NotificationListenerService can implement the same interface later.
 */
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
 * Sample notifications for the installed apps this phone has, seeded once per launcher start.
 * Packages that aren't installed are skipped; if none match, the first few Talk and Work apps get
 * generic ones so Unread always has something to show.
 */
class SampleNotifications : NotificationSource {
    override var history by mutableStateOf(emptyList<Notice>())
        private set
    private var read by mutableStateOf(emptySet<String>())
    override val notices: List<Notice> get() = history.filter { it.id !in read }
    override fun isRead(id: String) = id in read
    private var seeded = false

    fun seed(apps: List<LaunchableApp>, now: Long = System.currentTimeMillis()) {
        if (seeded || apps.isEmpty()) return
        seeded = true
        val installed = apps.associateBy { it.packageName }
        val out = mutableListOf<Notice>()
        var minutes = 2L
        fun add(pkg: String, sender: String, message: String) {
            out += Notice("$pkg#${out.size}", pkg, sender, message, now - minutes * 60_000)
            minutes = (minutes * 1.7).toLong() + 3
        }
        SAMPLES.filter { it.first in installed }.forEach { (pkg, lines) -> lines.forEach { (s, m) -> add(pkg, s, m) } }
        if (out.isEmpty()) {
            apps.filter { it.space == Space.Talk || it.space == Space.Work }.take(4).forEach { add(it.packageName, it.label, "New activity") }
        }
        history = out.sortedByDescending { it.postedAt }
    }

    // Reading a notification keeps it in [history]
    override fun markRead(id: String) { read = read + id }
    override fun markAppRead(packageName: String) { read = read + history.filter { it.packageName == packageName }.map { it.id } }
    override fun markAllRead() { read = history.map { it.id }.toSet() }

    private companion object {
        val SAMPLES: List<Pair<String, List<Pair<String, String>>>> = listOf(
            "com.whatsapp" to listOf("Mia" to "Still on for dinner at 7?", "Mia" to "I'll book the table", "Dad" to "Call me when you can", "Climbing crew" to "Sat 9am?"),
            "com.google.android.apps.messaging" to listOf("Mia" to "Still on for dinner at 7?", "Sam" to "the Vita build is up 👀", "+61 400 112 233" to "Your code is 482 113"),
            "com.Slack" to listOf("#launcher" to "Sam: the Vita build is up 👀", "#design" to "Jo: new bubble shine looks great", "Priya" to "Can you review the sheet PR?"),
            "com.google.android.gm" to listOf("Qantas" to "Your boarding pass for QF 412", "GitHub" to "[phone2] 2 new comments", "Mum" to "Photos from Sunday"),
            "com.instagram.android" to listOf("jo.makes" to "Replied to your story", "sam.k" to "Liked your post"),
            "com.google.android.calendar" to listOf("Standup" to "Today at 17:00 · notes due"),
            "com.google.android.dialer" to listOf("Missed call" to "Dad · 2 calls"),
            "com.google.android.youtube" to listOf("Design Weekly" to "New video: Skeuomorphism is back"),
            "com.google.android.apps.photos" to listOf("Memories" to "3 years ago today"),
        )
    }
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
