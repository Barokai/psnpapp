package repository

import com.fleeksoft.ksoup.nodes.Element
import com.fleeksoft.ksoup.nodes.TextNode

private val percentWidth = Regex("width:\\s*([0-9.]+)?%")

/** The [table] as a node, or only its content if all it holds is a heading. Headings above the columns come first. */
internal fun parseTable(table: Element): List<GuideNode> {
    val headings = mutableListOf<GuideNode>()
    val htmlRows = mutableListOf<List<HtmlCell>>()
    for (row in table.rows()) {
        val cells = row.children().filter { it.tagName() == "th" || it.tagName() == "td" }.map(::parseCell)
        val onlyCell = cells.singleOrNull()?.cell
        if (onlyCell != null && onlyCell.colSpan > 1 && onlyCell.content.any { it.isHeading() }) {
            headings.addAll(onlyCell.content)
        } else if (cells.isNotEmpty()) {
            htmlRows.add(cells)
        }
    }
    val rows = alignRowspans(htmlRows)
    val filledRows = rows.map { row -> row.filterNot { it.isEmpty() } }.filter { it.isNotEmpty() }
    if (filledRows.isEmpty()) return headings
    val onlyContent = filledRows.singleOrNull()?.singleOrNull()?.content
    if (onlyContent != null && onlyContent.first().isHeading()) return headings + onlyContent
    return headings + GuideNode.Table(rows, table.hasClass("invisible"), joinsPrevious = table.followsTable())
}

/** The rows of this table, but not those of tables inside of it. */
private fun Element.rows(): List<Element> = children().flatMap { child ->
    when (child.tagName()) {
        "tr" -> listOf(child)
        "thead", "tbody", "tfoot" -> child.children().filter { it.tagName() == "tr" }
        else -> emptyList()
    }
}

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
    val result = mutableListOf<GuideNode>()
    var pendingTable: GuideNode.Table? = null

    for (node in nodes) {
        if (node is GuideNode.Table) {
            if (pendingTable == null) {
                pendingTable = node
            } else {
                val pendingCols = pendingTable.rows.firstOrNull()?.size ?: 0
                val currentCols = node.rows.firstOrNull()?.size ?: 0
                if (node.joinsPrevious && pendingCols == currentCols && pendingCols > 0) {
                    pendingTable = pendingTable.copy(rows = pendingTable.rows + node.rows)
                } else {
                    result.add(pendingTable.withoutSpacers())
                    pendingTable = node
                }
            }
        } else {
            if (pendingTable != null) {
                result.add(pendingTable.withoutSpacers())
                pendingTable = null
            }
            result.add(node)
        }
    }
    if (pendingTable != null) result.add(pendingTable.withoutSpacers())
    return result
}
