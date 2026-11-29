package hrln.interactive.phone2.launcher

import android.content.pm.ApplicationInfo
import androidx.compose.ui.graphics.vector.ImageVector
import hrln.interactive.phone2.designsystem.components.Mdi

/** The spaces after All and Unread in the category bar. */
enum class Space(val label: String, val icon: ImageVector) {
    Talk("Talk", Mdi.chat),
    Listen("Listen", Mdi.musicNote),
    Go("Go", Mdi.navigationVariant),
    Work("Work", Mdi.briefcase),
    Play("Play", Mdi.gamepadVariant),
}

/** A page of the horizontal category pager: All at the far left, then Unread, the spaces, then collections. */
sealed interface Category {
    val label: String
    val icon: ImageVector

    data object All : Category { override val label = "All"; override val icon = Mdi.apps }
    data object Unread : Category { override val label = "Unread"; override val icon = Mdi.bell }
    data class OfSpace(val space: Space) : Category {
        override val label get() = space.label
        override val icon get() = space.icon
    }

    /** A collection's page, after the spaces. The same page as long as the id matches. */
    class OfCollection(val id: String, override val label: String, override val icon: ImageVector) : Category {
        constructor(c: AppCollection) : this(c.id, c.name.ifBlank { "Untitled" }, c.glyph)
        override fun equals(other: Any?) = other is OfCollection && other.id == id
        override fun hashCode() = id.hashCode()
    }

    companion object {
        /** The built-in pages; collections follow them (see [withCollections]). */
        val pages: List<Category> = listOf(All, Unread) + Space.entries.map(::OfSpace)
        fun withCollections(collections: List<AppCollection>): List<Category> = pages + collections.map(::OfCollection)
        val UNREAD_INDEX = pages.indexOf(Unread)
    }
}

/**
 * Sorts apps into spaces: a hand-made map for common packages first (most apps don't declare a
 * category, and some declare an unhelpful one), then Android's `ApplicationInfo.category`. Apps
 * that match neither only show in All.
 */
object Spaces {
    private val packages: Map<String, Space> = buildMap {
        listOf(
            "com.google.android.apps.messaging", "com.google.android.dialer", "com.android.dialer",
            "com.google.android.contacts", "com.android.contacts", "com.whatsapp", "org.telegram.messenger",
            "org.thoughtcrime.securesms", "com.facebook.orca", "com.discord", "com.instagram.android",
            "com.snapchat.android", "com.google.android.apps.tachyon", "com.android.mms",
        ).forEach { put(it, Space.Talk) }
        listOf(
            "com.spotify.music", "com.google.android.youtube", "com.google.android.apps.youtube.music",
            "com.google.android.apps.podcasts", "com.audible.application", "com.soundcloud.android",
            "com.shazam.android", "tv.twitch.android.app", "com.pocketcasts", "au.com.shiftyjelly.pocketcasts",
            "com.netflix.mediaclient",
        ).forEach { put(it, Space.Listen) }
        listOf(
            "com.google.android.apps.maps", "com.ubercab", "com.lyft.android", "com.waze",
            "com.citymapper.app.release", "com.google.android.apps.mapslite",
        ).forEach { put(it, Space.Go) }
        listOf(
            "com.google.android.gm", "com.google.android.calendar", "com.Slack", "com.google.android.apps.docs",
            "com.google.android.keep", "com.microsoft.teams", "com.microsoft.office.outlook", "com.notion.id",
            "com.google.android.deskclock", "com.google.android.calculator", "com.google.android.apps.nbu.files",
            "com.android.chrome",
        ).forEach { put(it, Space.Work) }
        listOf(
            "com.google.android.apps.photos", "com.google.android.GoogleCamera", "com.android.camera2",
            "com.android.camera", "com.google.android.play.games",
        ).forEach { put(it, Space.Play) }
    }

    fun classify(packageName: String, category: Int): Space? = packages[packageName] ?: when (category) {
        ApplicationInfo.CATEGORY_SOCIAL -> Space.Talk
        ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO -> Space.Listen
        ApplicationInfo.CATEGORY_MAPS -> Space.Go
        ApplicationInfo.CATEGORY_PRODUCTIVITY, ApplicationInfo.CATEGORY_NEWS -> Space.Work
        ApplicationInfo.CATEGORY_GAME, ApplicationInfo.CATEGORY_IMAGE -> Space.Play
        else -> null
    }
}
