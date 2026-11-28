package hrln.interactive.phone2.launcher

import hrln.interactive.phone2.designsystem.components.SearchMode

/** What Enter does with the query. */
enum class SearchRoute { App, Link, Web, Ask }

private val URL = Regex("^(https?://)?[\\w-]+(\\.[\\w-]+)*\\.[a-zA-Z]{2,}(:\\d+)?(/\\S*)?$")
private val QUESTION_STARTS = setOf(
    "who", "what", "when", "where", "why", "how", "which", "can", "could", "should", "would", "will",
    "is", "are", "do", "does", "did", "explain", "write", "make", "draft", "summarise", "summarize",
    "translate", "plan", "help", "tell", "give", "create", "compare", "suggest", "recommend",
)

/**
 * Auto search: a link opens, a question goes to the assistant, a short query that names an
 * installed app opens it, and anything else is a web search. Web and Ask always do their one thing.
 */
fun route(query: String, mode: SearchMode, apps: List<LaunchableApp>): SearchRoute {
    val q = query.trim()
    return when (mode) {
        SearchMode.Web -> SearchRoute.Web
        SearchMode.Ask -> SearchRoute.Ask
        SearchMode.Auto -> {
            val words = q.lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
            when {
                words.size == 1 && URL.matches(q) -> SearchRoute.Link
                q.endsWith("?") || (words.size >= 2 && isQuestionWord(words.first())) || words.size >= 5 -> SearchRoute.Ask
                words.size <= 2 && apps.any { matchesApp(it.label, q) } -> SearchRoute.App
                else -> SearchRoute.Web
            }
        }
    }
}

/** The label starts with the query, or one of its words does ("maps" → "Google Maps"). */
fun matchesApp(label: String, q: String): Boolean =
    label.startsWith(q, ignoreCase = true) || label.split(' ').any { it.startsWith(q, ignoreCase = true) }

/** "what", "what's", "whats" and "what’s" all count. */
private fun isQuestionWord(word: String): Boolean {
    val bare = word.substringBefore('\'').substringBefore('’')
    return bare in QUESTION_STARTS || bare.removeSuffix("s") in QUESTION_STARTS
}
