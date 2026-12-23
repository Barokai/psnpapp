package repository

import NetworkClient
import com.fleeksoft.ksoup.Ksoup
import com.fleeksoft.ksoup.nodes.Document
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

        val tempTrophies = mutableListOf<TrophyRow>()
        val rows = doc.select("table.zebra tr")
        for (row in rows) {
            val titleNode = row.selectFirst("a.title")
            if (titleNode != null) {
                val name = titleNode.text()
                val desc = titleNode.parent()?.text()?.substringAfter(name)?.trim() ?: ""
                val definitelyEarned = row.hasClass("completed")
                val timestamp = if (definitelyEarned) row.selectFirst(".typo-top-date nobr")?.text()?.trim() else null

                var imageUrl = row.selectFirst("picture.trophy img, img.trophy")?.attr("src") ?: ""
                if (imageUrl.startsWith("/")) imageUrl = "https://psnprofiles.com$imageUrl"

                val rarityNode = row.selectFirst(
                    "img[title=Bronze], img[title=Silver], img[title=Gold], img[title=Platinum]"
                )
                val rarityStr = rarityNode?.attr("title") ?: "Unknown"

                tempTrophies.add(TrophyRow(name, desc, definitelyEarned, timestamp, imageUrl, rarityStr))
            }
        }

        var progAvatarUrl: String? = null
        var progUsername: String? = null
        var progEarnedCount = 0
        var progTotalCount = 0
        var progRank: String? = null
        var progPercent = 0

        val progTable = doc.selectFirst("table.box")
        if (progTable != null) {
            progAvatarUrl = progTable.selectFirst("img.trophy")?.attr("src")?.let {
                if (it.startsWith("/")) "https://psnprofiles.com$it" else it
            }
            progUsername = progTable.selectFirst("a.title")?.text()
            val infoText = progTable.select("span.small-info b").map { it.text().trim() }
            if (infoText.size >= 2) {
                progEarnedCount = infoText[0].toIntOrNull() ?: 0
                progTotalCount = infoText[1].toIntOrNull() ?: 0
            }
            progRank = progTable.select("span[class^=game-rank]").text()
            progPercent = progTable.selectFirst(".progress-bar span")?.text()?.removeSuffix("%")?.toIntOrNull() ?: 0
        }

        var coverImgUrl: String? = null
        var plats = listOf<String>()
        var pCount = 0
        var gCount = 0
        var sCount = 0
        var bCount = 0
        var tTrophies = 0
        var tPoints = 0

        val gameImgHolder = doc.selectFirst(".game-image-holder")
        if (gameImgHolder != null) {
            coverImgUrl = gameImgHolder.selectFirst("picture.game img")?.attr("src")?.let {
                if (it.startsWith("/")) "https://psnprofiles.com$it" else it
            }
            val statTable = gameImgHolder.nextElementSibling()
            if (statTable != null) {
                plats = statTable.select("span.platform").map { it.text().trim() }
                pCount = statTable.selectFirst("li.platinum")?.text()?.toIntOrNull() ?: 0
                gCount = statTable.selectFirst("li.gold")?.text()?.toIntOrNull() ?: 0
                sCount = statTable.selectFirst("li.silver")?.text()?.toIntOrNull() ?: 0
                bCount = statTable.selectFirst("li.bronze")?.text()?.toIntOrNull() ?: 0
                val bTags = statTable.select("span.small-info b").map { it.text().replace(",", "") }
                if (bTags.size >= 2) {
                    tTrophies = bTags[0].toIntOrNull() ?: 0
                    tPoints = bTags[1].toIntOrNull() ?: 0
                }
            }
        }
        val details = GameDetails(
            progAvatarUrl,
            progUsername,
            progEarnedCount,
            progTotalCount,
            progRank,
            progPercent,
            coverImgUrl,
            plats,
            pCount,
            gCount,
            sCount,
            bCount,
            tTrophies,
            tPoints
        )
        return GamePage(tempTrophies, details, parseGuideRefs(doc))
    }

    /** The page links the main guide first. A guide can be linked twice: as a tab and as a box with its title. */
    private fun parseGuideRefs(doc: Document): List<GuideRef> = doc.select("a[href*=/guide/]")
        .groupBy { "https://psnprofiles.com" + it.attr("href").removePrefix("https://psnprofiles.com") }
        .map { (url, links) ->
            val title = links.firstNotNullOfOrNull { it.selectFirst("h3") } ?: links.first()
            GuideRef(title.text().trim(), url)
        }
}
