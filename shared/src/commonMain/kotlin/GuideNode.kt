package repository

/**
 * [link] is a full URL, or "#anchor" for the same page. With an [iconUrl] it is a small picture in the text, such as a
 * button of the controller, and [text] is its name.
 */
data class TextSpan(
    val text: String,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val link: String? = null,
    val iconUrl: String? = null
)

sealed class GuideNode {
    data class Paragraph(val spans: List<TextSpan>, val isHeader: Boolean = false) : GuideNode()
    data class ImageNode(val url: String) : GuideNode()
    data class YouTubeNode(val videoId: String) : GuideNode()
    data class SectionHeader(val title: String, val anchorId: String) : GuideNode()
    data class TagNode(val text: String, val colorHex: String) : GuideNode()

    data class StatTag(val top: String, val bottom: String, val colorHex: String)
    data class CategoryTrophy(val name: String, val anchor: String, val rarity: String, val isEarned: Boolean)
    data class CategoryGroup(val name: String, val colorHex: String, val trophies: List<CategoryTrophy>)
    data class GuideInfoBox(val stats: List<StatTag>, val categories: List<CategoryGroup>, val anchorId: String) :
        GuideNode()

    data class GenericBox(val details: List<GuideNode>) : GuideNode()

    data class TrophyGroup(
        val name: String,
        val description: String,
        val img: String,
        val rarity: String,
        val completionRate: String,
        val rarityText: String,
        val isEarned: Boolean,
        val anchorId: String,
        val details: List<GuideNode>
    ) : GuideNode()

    data class TocItem(
        val name: String,
        val anchor: String,
        val rarity: String,
        val isEarned: Boolean,
        val colorHex: String
    )
    data class TableOfContents(val items: List<TocItem>) : GuideNode()

    data class RoadmapTrophy(
        val name: String,
        val desc: String,
        val rarityLabel: String,
        val anchor: String,
        val isEarned: Boolean
    )
    data class RoadmapGrid(val trophies: List<RoadmapTrophy>) : GuideNode()
    data class TableCell(
        val content: List<GuideNode>,
        val widthPercent: Int? = null,
        val isIconOnly: Boolean = false,
        val colSpan: Int = 1
    )
    data class Table(val rows: List<List<TableCell>>, val isInvisible: Boolean, val joinsPrevious: Boolean = false) :
        GuideNode()
    data class GuideTitle(val title: String) : GuideNode()
    data class LinkedGuide(val title: String, val description: String, val url: String) : GuideNode()
}
