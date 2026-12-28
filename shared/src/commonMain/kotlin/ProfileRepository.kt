import com.fleeksoft.ksoup.Ksoup
import com.fleeksoft.ksoup.nodes.Document
import com.fleeksoft.ksoup.nodes.Element
import io.ktor.client.HttpClient
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.header
import io.ktor.client.request.setBody
import io.ktor.http.HttpMethod
import io.ktor.http.encodeURLParameter
import io.ktor.http.parameters
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import repository.PageError
import repository.loadPage
import repository.resolveUrl

@Serializable
data class GameListRow(
    val title: String,
    val platform: String,
    val progress: String,
    val lastPlayed: String,
    val gameIdUrl: String,
    val imageUrl: String,
    val earnedTrophies: String,
    val totalTrophies: String,
    val hasPlatinum: Boolean
)

/** One page of the game list. [hasMore] says whether the site offers another one. */
@Serializable
data class GamesPage(val games: List<GameListRow>, val hasMore: Boolean)

@Serializable
data class ProfileOverview(
    val psnId: String,
    val profileUrl: String,
    val games: GamesPage,
    val barStats: List<String>,
    val avatarUrl: String?
)

/** The user named in the site menu; [profileUrl] is site-relative. */
data class SignedInUser(val username: String, val profileUrl: String, val avatarUrl: String?)

/** What the site says about a requested update of the profile. */
sealed interface UpdateStatus {
    data class Waiting(val title: String) : UpdateStatus
    data object Done : UpdateStatus
    data class Refused(val reason: String) : UpdateStatus
}

/** The site itself asks about as often. */
private const val UPDATE_CHECK_MILLIS = 2_000L
private const val MAX_UPDATE_CHECKS = 30

/** The classes of the numbers at the top of a profile, and how the app calls them. */
private val statLabels = mapOf(
    "platinum" to "Plat",
    "gold" to "Gold",
    "silver" to "Silver",
    "bronze" to "Bronze",
    "total" to "Total",
    "level" to "Level"
)

class ProfileRepository(private val client: HttpClient = NetworkClient.client) {
    suspend fun fetchProfileOverview(): ProfileOverview {
        // Fetch front page to grab dynamic username profile link
        val user = loadPage(client, "https://psnprofiles.com/", ::parseSignedInUser)
        return loadPage(client, "https://psnprofiles.com${user.profileUrl}") { parseProfile(it, user) }
    }

    /**
     * Lets the site fetch new trophies from PlayStation, the way its "Update Profile" link does, and waits for the result.
     * [onWaiting] gets what the site shows meanwhile. After a minute it returns [UpdateStatus.Waiting].
     */
    suspend fun updateProfile(onWaiting: (String) -> Unit): UpdateStatus {
        val (user, token) = loadPage(client, "https://psnprofiles.com/") { parseSignedInUser(it) to parseToken(it) }
        val form = parameters {
            append("psnId", user.username)
            append("g-recaptcha-response", "") // only visitors who are not signed in have to solve one
        }
        var status = loadPage(client, "https://psnprofiles.com/xhr/update", {
            method = HttpMethod.Post
            header("X-CSRF-TOKEN", token)
            setBody(FormDataContent(form))
        }, ::parseUpdateStatus)
        val statusUrl = "https://psnprofiles.com/xhr/update/status?user=${user.username.encodeURLParameter()}"
        repeat(MAX_UPDATE_CHECKS) {
            val waiting = status as? UpdateStatus.Waiting ?: return status
            onWaiting(waiting.title)
            delay(UPDATE_CHECK_MILLIS)
            status = loadPage(client, statusUrl) { parseUpdateStatus(htmlOf(it)) }
        }
        return status
    }

    private fun parseToken(html: String): String =
        Ksoup.parse(html).selectFirst("meta[name=csrf-token]")?.attr("content") ?: throw PageError.Unreadable()

    private fun parseUpdateStatus(html: String): UpdateStatus {
        val box = Ksoup.parse(html).selectFirst("#update") ?: throw PageError.Unreadable()
        // While the site is at work, there is only text, such as "Generating Trophy Cards".
        val title = box.selectFirst("span.success, span.error") ?: return UpdateStatus.Waiting(box.text())
        return when {
            title.hasClass("error") -> UpdateStatus.Refused(
                title.parent()?.textNodes().orEmpty().map {
                    it.text().trim()
                }.filter { it.isNotEmpty() }.joinToString(". ")
            )

            title.text() == "Updated" -> UpdateStatus.Done

            else -> UpdateStatus.Waiting(title.text())
        }
    }

    /** Loads a [page] of the game list, the way the site does when scrolling down. The first one is 1. */
    suspend fun fetchGames(profileUrl: String, filter: GameFilter, page: Int): GamesPage =
        loadPage(client, "https://psnprofiles.com$profileUrl?${filter.query(page)}", ::parseMoreGames)

    /** Throws [PageError.SignedOut] if the page offers a login instead of the user menu. */
    fun parseSignedInUser(frontPageHtml: String): SignedInUser {
        val doc = Ksoup.parse(frontPageHtml)
        val menu = doc.selectFirst("a.dropdown-toggle")
            ?: throw if (doc.selectFirst("a[href=/login]") != null) PageError.SignedOut() else PageError.Unreadable()
        val avatarUrl = menu.selectFirst("img")?.attr("src")?.let(::resolveUrl)
        return SignedInUser(menu.text().trim(), menu.attr("href"), avatarUrl)
    }

    fun parseProfile(profileHtml: String, user: SignedInUser): ProfileOverview {
        val doc = Ksoup.parse(profileHtml)
        return ProfileOverview(
            psnId = user.username,
            profileUrl = user.profileUrl,
            games = parseGames(doc),
            barStats = doc.select("ul.profile-bar li").mapNotNull(::parseStat),
            avatarUrl = user.avatarUrl
        )
    }

    private fun parseStat(stat: Element): String? {
        val text = stat.text().trim()
        val label = statLabels.entries.firstOrNull { stat.hasClass(it.key) }?.value
        return when {
            label != null && text.isNotEmpty() -> "$label: $text"
            stat.hasClass("plus") -> "PS+"
            else -> text.ifEmpty { null }
        }
    }

    /** Reads the JSON answer that carries the table rows of a further page. */
    fun parseMoreGames(json: String): GamesPage =
        parseGames(Ksoup.parse("<table class=\"zebra\">${htmlOf(json)}</table>"))

    /** The HTML that the site packs into its JSON answers. */
    private fun htmlOf(json: String): String {
        val html = try {
            Json.parseToJsonElement(json).jsonObject.getValue("html").jsonPrimitive
        } catch (e: IllegalArgumentException) { // not JSON, or another shape
            throw PageError.Unreadable()
        } catch (e: NoSuchElementException) {
            throw PageError.Unreadable()
        }
        if (!html.isString) throw PageError.Unreadable()
        return html.content
    }

    private fun parseGames(doc: Document): GamesPage {
        val rows = doc.select("table.zebra tr").mapNotNull { row -> row.selectFirst("a.title")?.let { row to it } }
        // The last row can be a link that loads further pages.
        val (links, games) = rows.partition { (_, title) -> title.text().contains("more games", ignoreCase = true) }
        return GamesPage(games.map { (row, title) -> parseGame(row, title) }, hasMore = links.isNotEmpty())
    }

    private fun parseGame(row: Element, title: Element): GameListRow {
        val trophies = row.selectFirst(".small-info")?.select("b").orEmpty().map { it.text().trim() }
        val (earned, total) = if (trophies.size < 2) listOf("", "") else trophies
        return GameListRow(
            title = title.text(),
            platform = row.select("span.platform").joinToString(" ") { it.text() },
            progress = row.selectFirst("div.progress-bar span")?.text() ?: "0%",
            lastPlayed = row.select("td.typo-bottom").lastOrNull()?.text().orEmpty().trim(),
            gameIdUrl = title.attr("href"), // e.g. /trophies/1234-game
            imageUrl = resolveUrl(row.selectFirst("picture.game img, img")?.attr("src").orEmpty()),
            earnedTrophies = earned,
            totalTrophies = total,
            hasPlatinum = row.hasClass("platinum")
        )
    }
}
