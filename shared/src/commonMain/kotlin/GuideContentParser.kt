package repository

import com.fleeksoft.ksoup.nodes.Element
import com.fleeksoft.ksoup.nodes.Node
import com.fleeksoft.ksoup.nodes.TextNode

/** Turns what is inside of [parent] into nodes, in the same order. */
internal fun parseContent(parent: Element): List<GuideNode> = GuideContentParser().parse(parent)

/** How the text at one place in the page looks and where it links to. */
private data class TextContext(val isBold: Boolean = false, val isItalic: Boolean = false, val link: String? = null)

/** A piece of a paragraph. If it is a [picture], it is only a small one in case there is text next to it. */
private class Piece(val span: TextSpan, val picture: GuideNode.ImageNode? = null) {
    val isText get() = span.iconUrl == null && span.text.isNotBlank()
}

/** Collects pieces of text until something ends the paragraph. */
private class GuideContentParser {
    private val nodes = mutableListOf<GuideNode>()
    private val pieces = mutableListOf<Piece>()

    fun parse(parent: Element): List<GuideNode> {
        parent.childNodes().filterNot { it is Element && it.isEmptyHeading() }.forEach { read(it, TextContext()) }
        endParagraph()
        return mergeAdjacentTables(nodes)
    }

    private fun Element.isEmptyHeading() = (hasClass("title") || tagName() in listOf("h3", "h4")) && text().isEmpty()

    private fun endParagraph(isHeader: Boolean = false) {
        val hasText = pieces.any { it.isText }
        val spans = mutableListOf<TextSpan>()
        for (piece in pieces) {
            if (piece.picture == null || hasText) {
                spans.add(piece.span)
            } else {
                addParagraph(spans, isHeader)
                nodes.add(piece.picture)
                spans.clear()
            }
        }
        addParagraph(spans, isHeader)
        pieces.clear()
    }

    private fun addParagraph(spans: List<TextSpan>, isHeader: Boolean) {
        if (spans.any { it.text.isNotBlank() }) nodes.add(GuideNode.Paragraph(spans.toList(), isHeader))
    }

    private fun addBlock(node: GuideNode?) {
        endParagraph()
        if (node != null) nodes.add(node)
    }

    private fun addText(text: String, context: TextContext) {
        if (text.isNotEmpty()) pieces.add(Piece(TextSpan(text, context.isBold, context.isItalic, context.link)))
    }

    /** Some editors of guides lose the class, but not the folder with the icons of the site. */
    private fun Element.isInlineIcon() = hasClass("input") || "/lib/img/icons/buttons/" in attr("src")

    /** A button of the controller or a trophy, in the middle of the text. */
    private fun addIcon(image: Element, context: TextContext) {
        val url = resolveUrl(image.attr("src")).ifEmpty { return }
        // Some guides call every trophy just "Trophy", but the picture says which one it is.
        val type = listOf("Platinum", "Gold", "Silver", "Bronze").find { url.endsWith("/${it.lowercase()}.png") }
        val name = type ?: image.attr("alt").ifBlank { "Icon" }
        pieces.add(Piece(TextSpan(name, link = context.link, iconUrl = url)))
    }

    /**
     * The editor of the site marks pictures that belong into the text. Authors leave the mark on large ones too, but
     * those have a line of their own, so [endParagraph] decides.
     */
    private fun addPicture(image: Element, context: TextContext) {
        val node = parseImage(image)
        if (node !is GuideNode.ImageNode || !image.hasClass("fr-dii")) return addBlock(node)
        pieces.add(Piece(TextSpan("Picture", link = context.link, iconUrl = node.url), node))
    }

    private fun readImage(image: Element, context: TextContext) = when {
        image.isInlineIcon() -> addIcon(image, context)

        // Drawn by the style sheet of the site, so there is no picture to show.
        image.hasClass("icon-sprite") -> image.attr("alt").let { if (it.isNotEmpty()) addText("[$it]", context) }

        else -> addPicture(image, context)
    }

    private fun readSpan(span: Element, context: TextContext) {
        if (!span.hasClass("tag")) return readChildren(span, context.withClassesOf(span))
        val text = span.text().trim()
        addBlock(if (text.isEmpty()) null else GuideNode.TagNode(text, tagColor(span)))
    }

    private fun readChildren(element: Element, context: TextContext) =
        element.childNodes().forEach { read(it, context) }

    private fun read(node: Node, context: TextContext) {
        if (node is TextNode) addText(node.text(), context)
        if (node !is Element) return
        val linkedGuide = if (node.hasClass("linked-guide")) parseLinkedGuide(node) else null
        when {
            node.hasClass("roadmap-intended-trophies") -> addBlock(parseRoadmapGrid(node))

            linkedGuide != null -> addBlock(linkedGuide)

            node.hasClass("lazyYT") && node.hasAttr("data-youtube-id") ->
                addBlock(GuideNode.YouTubeNode(node.attr("data-youtube-id")))

            else -> readTag(node, context)
        }
    }

    private fun readTag(element: Element, context: TextContext) {
        when (val tag = element.tagName().lowercase()) {
            "br", "hr", "p", "div", "li", "ul", "ol" -> {
                endParagraph()
                readChildren(element, context)
                endParagraph()
            }

            "h1", "h2", "h3", "h4", "h5" -> {
                endParagraph()
                readChildren(element, context.copy(isBold = true))
                endParagraph(isHeader = true)
            }

            "table" -> {
                endParagraph()
                nodes.addAll(parseTable(element))
            }

            "span" -> readSpan(element, context)

            "img" -> readImage(element, context)

            "iframe" -> addBlock(parseVideoFrame(element))

            "a" -> readChildren(
                element,
                context.withClassesOf(element).copy(link = resolveLink(element.attr("href")) ?: context.link)
            )

            else -> readChildren(element, context.withStyleOf(tag))
        }
    }

    private fun TextContext.withStyleOf(tag: String) = when (tag) {
        "b", "strong" -> copy(isBold = true)
        "i", "em" -> copy(isItalic = true)
        else -> this
    }

    private fun TextContext.withClassesOf(element: Element) =
        copy(isBold = isBold || element.hasClass("bold"), isItalic = isItalic || element.hasClass("italic"))
}

private fun parseImage(image: Element): GuideNode? {
    val url = resolveUrl(image.attr("src"))
    return when {
        url.contains("youtube.com/vi/") -> GuideNode.YouTubeNode(url.substringAfter("vi/").substringBefore("/"))
        image.hasClass("trophy") || url.isEmpty() -> null
        else -> GuideNode.ImageNode(url)
    }
}

private fun parseVideoFrame(frame: Element): GuideNode? {
    val url = frame.attr("src")
    if (!url.contains("youtube.com/embed/")) return null
    return GuideNode.YouTubeNode(url.substringAfterLast("/").substringBefore("?"))
}

private fun parseLinkedGuide(box: Element): GuideNode? {
    val url = resolveLink(box.selectFirst("a")?.attr("href").orEmpty()) ?: return null
    val name = box.selectFirst(".name") ?: return null
    val description = name.parent()?.text().orEmpty().removePrefix(name.text()).trim()
    return GuideNode.LinkedGuide(name.text().removePrefix("Linked:").trim(), description, url)
}

/** The trophies to earn in one step of the roadmap. */
private fun parseRoadmapGrid(grid: Element): GuideNode? {
    val trophies = grid.select("div.col-xs-6").mapNotNull { column ->
        val trophy = column.selectFirst("div.trophy") ?: return@mapNotNull null
        val title = trophy.selectFirst("a.title, a[href*='guide']") ?: return@mapNotNull null
        GuideNode.RoadmapTrophy(
            name = title.text().trim(),
            desc = trophy.selectFirst(".small-info")?.text()?.trim().orEmpty(),
            rarityLabel = trophyType(trophy.selectFirst("img")?.attr("src").orEmpty()),
            anchor = anchorOf(title),
            isEarned = trophy.hasClass("earned")
        )
    }.filter { it.name.isNotEmpty() }
    return if (trophies.isEmpty()) null else GuideNode.RoadmapGrid(trophies)
}
