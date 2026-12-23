import com.fleeksoft.ksoup.Ksoup
import com.fleeksoft.ksoup.nodes.Document
import io.ktor.client.HttpClient
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import repository.PageError
import repository.loadPage

data class GameListRow(
    val title: String,
    val platform: String,
    val progress: String,
    val lastPlayed: String,
    val gameIdUrl: String,
    val imageUrl: String,
    val earnedTrophies: String,
    val totalTrophies: String
)

/** One page of the game list. [hasMore] says whether the site offers another one. */
data class GamesPage(val games: List<GameListRow>, val hasMore: Boolean)

data class ProfileOverview(
    val psnId: String,
    val level: String,
    val profileUrl: String,
    val games: GamesPage,
    val barStats: List<String>,
    val avatarUrl: String?
)

/** The user named in the site menu; [profileUrl] is site-relative. */
data class SignedInUser(val username: String, val profileUrl: String, val avatarUrl: String?)

class ProfileRepository(private val client: HttpClient = NetworkClient.client) {
    suspend fun fetchProfileOverview(): ProfileOverview {
        // Fetch front page to grab dynamic username profile link
        val user = loadPage(client, "https://psnprofiles.com/", ::parseSignedInUser)
        return loadPage(client, "https://psnprofiles.com${user.profileUrl}") { parseProfile(it, user) }
    }

    /** Loads a [page] of the game list, the way the site does when scrolling down. The first one is 1. */
    suspend fun fetchGames(profileUrl: String, filter: GameFilter, page: Int): GamesPage =
        loadPage(client, "https://psnprofiles.com$profileUrl?${filter.query(page)}", ::parseMoreGames)

    /** Throws [PageError.SignedOut] if the page offers a login instead of the user menu. */
    fun parseSignedInUser(frontPageHtml: String): SignedInUser {
        val doc1: Document = Ksoup.parse(frontPageHtml)
        val userMenuNode = doc1.selectFirst("a.dropdown-toggle")
            ?: throw if (doc1.selectFirst("a[href=/login]") != null) PageError.SignedOut() else PageError.Unreadable()
        val profileUrl = userMenuNode.attr("href")
        val username = userMenuNode.text().trim()
        var avatarUrl = userMenuNode.selectFirst("img")?.attr("src")
        if (avatarUrl?.startsWith("/") == true) avatarUrl = "https://psnprofiles.com$avatarUrl"
        return SignedInUser(username, profileUrl, avatarUrl)
    }

    fun parseProfile(profileHtml: String, user: SignedInUser): ProfileOverview {
        val doc2: Document = Ksoup.parse(profileHtml)

        val barStatsNodes = doc2.select("ul.profile-bar li")
        val parsedStats = mutableListOf<String>()
        for (stat in barStatsNodes) {
            val txt = stat.text().trim()
            if (stat.hasClass("platinum") && txt.isNotEmpty()) {
                parsedStats.add("Plat: $txt")
            } else if (stat.hasClass("gold") && txt.isNotEmpty()) {
                parsedStats.add("Gold: $txt")
            } else if (stat.hasClass("silver") && txt.isNotEmpty()) {
                parsedStats.add("Silver: $txt")
            } else if (stat.hasClass("bronze") && txt.isNotEmpty()) {
                parsedStats.add("Bronze: $txt")
            } else if (stat.hasClass("total") && txt.isNotEmpty()) {
                parsedStats.add("Total: $txt")
            } else if (stat.hasClass("level") && txt.isNotEmpty()) {
                parsedStats.add("Level: $txt")
            } else if (stat.hasClass("plus")) {
                parsedStats.add("PS+")
            } else if (txt.isNotEmpty()) {
                parsedStats.add(txt)
            }
        }

        return ProfileOverview(
            psnId = user.username,
            level = "1",
            profileUrl = user.profileUrl,
            games = parseGames(doc2),
            barStats = parsedStats,
            avatarUrl = user.avatarUrl
        )
    }

    /** Reads the JSON answer that carries the table rows of a further page. */
    fun parseMoreGames(json: String): GamesPage {
        val rows = try {
            Json.parseToJsonElement(json).jsonObject.getValue("html").jsonPrimitive
        } catch (e: IllegalArgumentException) { // not JSON, or another shape
            throw PageError.Unreadable()
        } catch (e: NoSuchElementException) {
            throw PageError.Unreadable()
        }
        if (!rows.isString) throw PageError.Unreadable()
        return parseGames(Ksoup.parse("<table class=\"zebra\">${rows.content}</table>"))
    }

    private fun parseGames(doc: Document): GamesPage {
        val games = mutableListOf<GameListRow>()
        var hasMore = false
        val tableRows = doc.select("table.zebra tr")

        for (row in tableRows) {
            val titleNode = row.selectFirst("a.title")
            if (titleNode != null) {
                val title = titleNode.text()
                if (title.contains("more games", ignoreCase = true)) {
                    hasMore = true
                    continue
                }

                val href = titleNode.attr("href") // e.g. /trophies/1234-game
                val platforms = row.select("span.platform").joinToString(" ") { it.text() }
                val progress = row.selectFirst("div.progress-bar span")?.text() ?: "0%"
                val lastPlayed = row.select("td.typo-bottom").last()?.text()?.trim() ?: ""

                var imageUrl = row.selectFirst("picture.game img, img")?.attr("src") ?: ""
                if (imageUrl.startsWith("/")) imageUrl = "https://psnprofiles.com$imageUrl"

                var earnedTrophies = ""
                var totalTrophies = ""
                val smallInfoNode = row.selectFirst(".small-info")
                if (smallInfoNode != null) {
                    val bTags = smallInfoNode.select("b")
                    if (bTags.size >= 2) {
                        earnedTrophies = bTags[0].text().trim()
                        totalTrophies = bTags[1].text().trim()
                    }
                }

                games.add(
                    GameListRow(
                        title = title,
                        platform = platforms,
                        progress = progress,
                        lastPlayed = lastPlayed,
                        gameIdUrl = href,
                        imageUrl = imageUrl,
                        earnedTrophies = earnedTrophies,
                        totalTrophies = totalTrophies
                    )
                )
            }
        }
        return GamesPage(games, hasMore)
    }
}
