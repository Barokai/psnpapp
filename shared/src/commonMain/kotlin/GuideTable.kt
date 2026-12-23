package repository

import repository.GuideNode.Table
import repository.GuideNode.TableCell

/** A cell as written in HTML, before [alignRowspans] puts it into its column. */
internal class HtmlCell(val cell: TableCell, val rowSpan: Int)

private val gap = TableCell(emptyList())

/** Fills the places covered by a rowspan with empty cells, so cells of one column line up in all rows. */
internal fun alignRowspans(rows: List<List<HtmlCell>>): List<List<TableCell>> {
    val coveredRows = mutableMapOf<Int, Int>() // column -> rows still covered from above
    return rows.map { row ->
        val aligned = mutableListOf<TableCell>()
        var column = 0
        fun fillGaps() {
            while (true) {
                val left = coveredRows[column] ?: 0
                if (left == 0) return
                coveredRows[column] = left - 1
                aligned.add(gap)
                column++
            }
        }
        for (html in row) {
            fillGaps()
            aligned.add(html.cell)
            repeat(html.cell.colSpan) { coveredRows[column++] = html.rowSpan - 1 }
        }
        fillGaps()
        aligned
    }
}

/** Removes rows and columns that only serve as spacing; there is no room for them on a phone. */
internal fun Table.withoutSpacers(): Table {
    val used = mutableSetOf<Int>()
    forEachCell { cell, column -> if (cell.colSpan == 1 && !cell.isEmpty()) used.add(column) }
    // A spanning cell needs at least one of its columns.
    forEachCell { cell, column ->
        val covered = column until column + cell.colSpan
        if (!cell.isEmpty() && covered.none { it in used }) used.add(column)
    }
    return copy(
        rows = rows.filterNot { row -> row.all { it.isEmpty() } }.map { row ->
            var column = 0
            row.mapNotNull { cell ->
                val span = (column until column + cell.colSpan).count { it in used }
                column += cell.colSpan
                if (span == 0) null else cell.copy(colSpan = span)
            }
        }
    )
}

/** Calls [action] with every cell and its first column. */
internal fun Table.forEachCell(action: (cell: TableCell, column: Int) -> Unit) {
    for (row in rows) {
        var column = 0
        for (cell in row) {
            action(cell, column)
            column += cell.colSpan
        }
    }
}

internal fun TableCell.isEmpty(): Boolean = content.all { node ->
    when (node) {
        is GuideNode.Paragraph -> node.spans.all { it.text.isBlank() }
        is Table -> node.rows.all { row -> row.all { it.isEmpty() } }
        else -> false
    }
}
