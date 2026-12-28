package repository

import com.fleeksoft.ksoup.nodes.Element
import com.fleeksoft.ksoup.nodes.TextNode

private val percentWidth = Regex("width:\\s*([0-9.]+)?%")

/** The [table] as a node, or only its content if all it holds is a heading. Headings above the columns come first. */
internal fun parseTable(table: Element): List<GuideNode> {
    val (headingRows, htmlRows) = table.rows().map(::parseCells).filter { it.isNotEmpty() }.partition(::isHeading)
    val headings = headingRows.flatMap { it.single().cell.content }
    val rows = alignRowspans(htmlRows)
    val filledRows = rows.map { row -> row.filterNot { it.isEmpty() } }.filter { it.isNotEmpty() }
    if (filledRows.isEmpty()) return headings
    val onlyContent = filledRows.singleOrNull()?.singleOrNull()?.content
    if (onlyContent != null && onlyContent.first().isHeading()) return headings + onlyContent
    return headings + GuideNode.Table(rows, table.hasClass("invisible"), joinsPrevious = table.followsTable())
}

/** True for a row with nothing but a heading above several columns. */
private fun isHeading(row: List<HtmlCell>): Boolean {
    val cell = row.singleOrNull()?.cell ?: return false
    return cell.colSpan > 1 && cell.content.any { it.isHeading() }
}

/** The rows of this table, but not those of tables inside of it. */
private fun Element.rows(): List<Element> = children().flatMap { child ->
    when (child.tagName()) {
        "tr" -> listOf(child)
        "thead", "tbody", "tfoot" -> child.children().filter { it.tagName() == "tr" }
        else -> emptyList()
    }
}

private fun parseCells(row: Element): List<HtmlCell> =
    row.children().filter { it.tagName() == "th" || it.tagName() == "td" }.map(::parseCell)

private fun parseCell(cell: Element): HtmlCell {
    val content = parseContent(cell)
    return HtmlCell(
        GuideNode.TableCell(
            content = content,
            widthPercent = percentWidth.find(cell.attr("style"))?.groupValues?.get(1)?.toDoubleOrNull()?.toInt(),
            isIconOnly = content.singleOrNull() is GuideNode.ImageNode,
            colSpan = (cell.attr("colspan").toIntOrNull() ?: 1).coerceIn(1, 100)
        ),
        rowSpan = (cell.attr("rowspan").toIntOrNull() ?: 1).coerceIn(1, 1000)
    )
}

private fun GuideNode.isHeading() = this is GuideNode.Paragraph && isHeader

/** True if nothing, not even an empty line, separates this table from the one before it. */
private fun Element.followsTable(): Boolean {
    var previous = previousSibling()
    while (previous is TextNode && previous.isBlank()) previous = previous.previousSibling()
    return previous is Element && previous.tagName() == "table"
}

/** Puts tables that belong together into one, if they have the same number of columns. */
internal fun mergeAdjacentTables(nodes: List<GuideNode>): List<GuideNode> {
    val merged = mutableListOf<GuideNode>()
    for (node in nodes) {
        val previous = merged.lastOrNull()
        if (node is GuideNode.Table && previous is GuideNode.Table && node.continues(previous)) {
            merged[merged.lastIndex] = previous.copy(rows = previous.rows + node.rows)
        } else {
            merged.add(node)
        }
    }
    return merged.map { if (it is GuideNode.Table) it.withoutSpacers() else it }
}

private fun GuideNode.Table.continues(previous: GuideNode.Table) =
    joinsPrevious && rows.first().size == previous.rows.first().size
