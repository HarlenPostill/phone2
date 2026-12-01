package hrln.interactive.phone2.launcher

import androidx.compose.ui.graphics.vector.ImageVector
import hrln.interactive.phone2.designsystem.components.Mdi
import org.json.JSONArray
import org.json.JSONObject

/**
 * A collection you make yourself (design/specs/collections.md): a name, an icon and the apps in
 * it, in the order you added them. It gets a chip and a page after the spaces. Unlike spaces, an
 * app can be in any number of collections. [apps] holds component keys.
 */
data class AppCollection(val id: String, val name: String, val icon: String, val apps: List<String>) {
    val glyph: ImageVector get() = CollectionIcons.glyph(icon)
    operator fun contains(app: LaunchableApp) = app.component.flattenToString() in apps

    companion object {
        /** Names stop here, so the open chip always fits on screen in the category bar. */
        const val NAME_MAX = 18
    }
}

/** The icons a collection can wear, by name (stored), in picker order: pages of [PER_PAGE]. */
object CollectionIcons {
    val all: List<Pair<String, ImageVector>> by lazy {
        listOf(
            "star" to Mdi.star, "heart" to Mdi.heart, "home" to Mdi.home, "folder" to Mdi.folder,
            "camera" to Mdi.camera, "coffee" to Mdi.coffee, "cart" to Mdi.cart, "dumbbell" to Mdi.dumbbell,
            "palette" to Mdi.palette, "airplane" to Mdi.airplane, "school" to Mdi.school, "sparkle" to Mdi.creation,
            "book" to Mdi.bookOpenVariant, "food" to Mdi.silverwareForkKnife, "music" to Mdi.musicNote, "chat" to Mdi.chat,
            "work" to Mdi.briefcase, "game" to Mdi.gamepadVariant, "car" to Mdi.car, "bike" to Mdi.bike,
            "run" to Mdi.run, "leaf" to Mdi.leaf, "flower" to Mdi.flower, "paw" to Mdi.paw,
            "sun" to Mdi.weatherSunny, "moon" to Mdi.weatherNight, "bolt" to Mdi.lightningBolt, "fire" to Mdi.fire,
            "rocket" to Mdi.rocketLaunch, "gift" to Mdi.gift, "wallet" to Mdi.wallet, "bank" to Mdi.bank,
            "chart" to Mdi.chartLine, "pin" to Mdi.mapMarker, "earth" to Mdi.earth, "cloud" to Mdi.cloud,
            "code" to Mdi.codeTags, "wrench" to Mdi.wrench, "brush" to Mdi.brush, "mic" to Mdi.microphone,
            "headphones" to Mdi.headphones, "tv" to Mdi.television, "movie" to Mdi.movieOpen, "puzzle" to Mdi.puzzle,
            "trophy" to Mdi.trophy, "pill" to Mdi.pill, "medical" to Mdi.medicalBag, "shopping" to Mdi.shopping,
            "idea" to Mdi.lightbulb, "people" to Mdi.accountGroup, "smile" to Mdi.emoticonHappy, "baby" to Mdi.babyCarriage,
            "beach" to Mdi.beach, "mountain" to Mdi.imageFilterHdr,
        )
    }

    /** Three rows of six a page in the picker. */
    const val PER_ROW = 6
    const val PER_PAGE = PER_ROW * 3

    fun glyph(name: String): ImageVector = all.firstOrNull { it.first == name }?.second ?: Mdi.folder

    /** A fresh collection's icon: the first one not already used, so new chips look different. */
    fun next(used: Collection<String>): String = all.firstOrNull { it.first !in used }?.first ?: "folder"
}

internal fun List<AppCollection>.toJson(): String = JSONArray(map { c ->
    JSONObject().put("id", c.id).put("name", c.name).put("icon", c.icon).put("apps", JSONArray(c.apps))
}).toString()

internal fun collectionsFromJson(json: String?): List<AppCollection> = runCatching {
    val a = JSONArray(json ?: return emptyList())
    (0 until a.length()).map { i ->
        val o = a.getJSONObject(i)
        val apps = o.getJSONArray("apps")
        AppCollection(o.getString("id"), o.getString("name").take(AppCollection.NAME_MAX), o.optString("icon", "folder"), (0 until apps.length()).map(apps::getString))
    }
}.getOrDefault(emptyList())
