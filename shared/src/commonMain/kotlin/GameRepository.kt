package repository

import NetworkClient
import com.fleeksoft.ksoup.Ksoup
import com.fleeksoft.ksoup.nodes.Document
import com.fleeksoft.ksoup.nodes.Element
import io.ktor.client.HttpClient
import kotlinx.serialization.Serializable

@Serializable
data class TrophyRow(
    val name: String,
    val description: String,
    val earned: Boolean,
    val timestamp: String?,
    val imageUrl: String?,
    val rarity: String
)

@Serializable
data class GameDetails(
    val avatarUrl: String?,
    val username: String?,
    val earnedCount: Int,
    val totalCount: Int,
    val rank: String?,
    val progressPercent: Int,

    val coverImageUrl: String?,
    val platforms: List<String>,
    val platCount: Int,
    val goldCount: Int,
    val silverCount: Int,
    val bronzeCount: Int,
    val totalTrophies: Int,
    val totalPoints: Int
)

/** A link to a guide. */
@Serializable
data class GuideRef(val title: String, val url: String)

@Serializable
data class GamePage(val trophies: List<TrophyRow>, val details: GameDetails, val guides: List<GuideRef>)

object GameRepository {

    suspend fun fetchGame(gameHref: String, client: HttpClient = NetworkClient.client): GamePage {
        val page = loadPage(client, "https://psnprofiles.com$gameHref", ::parseGame)
        if (page.trophies.isEmpty()) throw PageError.Unreadable()
        return page
    }

    fun parseGame(html: String): GamePage {
        val doc = Ksoup.parse(html)
        return GamePage(doc.select("table.zebra tr").mapNotNull(::parseTrophy), parseDetails(doc), parseGuideRefs(doc))
    }

    private fun parseTrophy(row: Element): TrophyRow? {
        val title = row.selectFirst("a.title") ?: return null
        val name = title.text()
        val isEarned = row.hasClass("completed")
        val type = row.selectFirst("img[title=Bronze], img[title=Silver], img[title=Gold], img[title=Platinum]")
        return TrophyRow(
            name = name,
            description = title.parent()?.text().orEmpty().substringAfter(name).trim(),
            earned = isEarned,
            timestamp = if (isEarned) row.selectFirst(".typo-top-date nobr")?.text()?.trim() else null,
            imageUrl = resolveUrl(row.selectFirst("picture.trophy img, img.trophy")?.attr("src").orEmpty()),
            rarity = type?.attr("title") ?: "Unknown"
        )
    }

    private fun parseDetails(doc: Document): GameDetails {
        val progress = doc.selectFirst("table.box")
        val cover = doc.selectFirst(".game-image-holder")
        val stats = cover?.nextElementSibling()
        val (earned, total) = numbersIn(progress)
        val (trophies, points) = numbersIn(stats)
        fun count(type: String) = stats?.selectFirst("li.$type")?.text()?.toIntOrNull() ?: 0
        return GameDetails(
            avatarUrl = progress?.selectFirst("img.trophy")?.attr("src")?.let(::resolveUrl),
            username = progress?.selectFirst("a.title")?.text(),
            earnedCount = earned,
            totalCount = total,
            rank = progress?.select("span[class^=game-rank]")?.text(),
            progressPercent = progress?.selectFirst(
                ".progress-bar span"
            )?.text()?.removeSuffix("%")?.toIntOrNull() ?: 0,
            coverImageUrl = cover?.selectFirst("picture.game img")?.attr("src")?.let(::resolveUrl),
            platforms = stats?.select("span.platform").orEmpty().map { it.text().trim() },
            platCount = count("platinum"),
            goldCount = count("gold"),
            silverCount = count("silver"),
            bronzeCount = count("bronze"),
            totalTrophies = trophies,
            totalPoints = points
        )
    }

    /** The two numbers in the small text of a [box], such as "5 of 20", or zeros if there are none. */
    private fun numbersIn(box: Element?): List<Int> {
        val numbers = box?.select("span.small-info b").orEmpty().map { it.text().trim().replace(",", "") }
        return if (numbers.size < 2) listOf(0, 0) else numbers.map { it.toIntOrNull() ?: 0 }
    }

    /** The page links the main guide first. A guide can be linked twice: as a tab and as a box with its title. */
    private fun parseGuideRefs(doc: Document): List<GuideRef> = doc.select("a[href*=/guide/]")
        .groupBy { "https://psnprofiles.com" + it.attr("href").removePrefix("https://psnprofiles.com") }
        .map { (url, links) ->
            val title = links.firstNotNullOfOrNull { it.selectFirst("h3") } ?: links.first()
            GuideRef(title.text().trim(), url)
        }
}
