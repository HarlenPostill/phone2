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
}

/** The icons a collection can wear, by name (stored), in picker order. */
object CollectionIcons {
    val all: List<Pair<String, ImageVector>> by lazy {
        listOf(
            "star" to Mdi.star, "heart" to Mdi.heart, "home" to Mdi.home, "folder" to Mdi.folder,
            "camera" to Mdi.camera, "coffee" to Mdi.coffee, "cart" to Mdi.cart, "dumbbell" to Mdi.dumbbell,
            "palette" to Mdi.palette, "airplane" to Mdi.airplane, "school" to Mdi.school, "sparkle" to Mdi.creation,
        )
    }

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
        AppCollection(o.getString("id"), o.getString("name"), o.optString("icon", "folder"), (0 until apps.length()).map(apps::getString))
    }
}.getOrDefault(emptyList())
