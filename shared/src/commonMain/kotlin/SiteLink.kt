/** A page of PSNProfiles that the app can show itself. */
sealed class SiteLink {
    data class Guide(val url: String) : SiteLink()
    data class Game(val title: String, val href: String) : SiteLink()
}

private val sitePage = Regex("""https?://(?:www\.)?psnprofiles\.com(/[A-Za-z0-9_/-]+)(?:\?[^#]*)?(#[A-Za-z0-9_-]+)?""")
private val guidePage = Regex("""/guide/\d+[A-Za-z0-9_-]*""")

/** What [link] leads to, or null if that is something else. Other apps could send anything. */
fun siteLink(link: String): SiteLink? {
    val (path, anchor) = sitePage.matchEntire(link)?.destructured ?: return null
    val page = path.removeSuffix("/")
    return when {
        guidePage.matches(page) -> SiteLink.Guide("https://psnprofiles.com$page$anchor")
        isGamePage(page) -> SiteLink.Game(gameTitle(page), page)
        else -> null
    }
}

/** "/trophies/7-moon-farm/name" is about "Moon Farm". The page itself has the exact title, but only once it is loaded. */
private fun gameTitle(href: String): String = href.removePrefix("/trophies/").substringBefore("/")
    .split("-").dropWhile { part -> part.all { it.isDigit() } }
    .joinToString(" ") { it.replaceFirstChar(Char::uppercase) }
    .ifEmpty { "Game" }
