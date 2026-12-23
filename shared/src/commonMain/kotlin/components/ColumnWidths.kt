package components

import repository.GuideNode.Table
import repository.GuideNode.TableCell
import repository.forEachCell

/**
 * Like [columnWidths], but gives every cell its [readableWidth] if the table is clearly too wide for the screen and has
 * to scroll anyway. A table that almost fits is squeezed instead, down to [minWidth].
 */
fun readableColumnWidths(
    table: Table,
    available: Float,
    minWidth: (TableCell) -> Float,
    readableWidth: (TableCell) -> Float
): List<Float> {
    val readable = columnWidths(table, available, readableWidth)
    return if (readable.sum() > available * 1.25f) readable else columnWidths(table, available, minWidth)
}

/**
 * Widths of the table's columns. They follow the percentages of the guide and fill [available], but no column gets
 * narrower than its content allows ([minWidth]). If that does not fit, the result is wider than [available].
 */
fun columnWidths(table: Table, available: Float, minWidth: (TableCell) -> Float): List<Float> {
    val mins = minColumnWidths(table) { minWidth(it).coerceAtMost(available) }
    if (mins.isEmpty() || mins.sum() >= available) return mins

    val percents = arrayOfNulls<Float>(mins.size)
    table.forEachCell { cell, column ->
        if (cell.colSpan == 1 && percents[column] == null) percents[column] = cell.widthPercent?.toFloat()
    }
    val known = percents.filterNotNull()
    val unknown = percents.size - known.size
    val fallback = when {
        unknown == 0 || known.isEmpty() -> 1f
        known.sum() < 100f -> (100f - known.sum()) / unknown
        else -> known.average().toFloat()
    }
    return shareWidth(percents.map { (it ?: fallback).coerceAtLeast(1f) }, mins, available)
}

/** The narrowest columns that still give every cell its [minWidth]. */
fun minColumnWidths(table: Table, minWidth: (TableCell) -> Float): List<Float> {
    val mins = FloatArray(table.rows.maxOfOrNull { row -> row.sumOf { it.colSpan } } ?: 0)
    table.forEachCell { cell, column ->
        if (cell.colSpan == 1) mins[column] = maxOf(mins[column], minWidth(cell))
    }
    table.forEachCell { cell, column ->
        if (cell.colSpan > 1) {
            val covered = column until column + cell.colSpan
            val missing = minWidth(cell) - covered.sumOf { mins[it].toDouble() }.toFloat()
            if (missing > 0) covered.forEach { mins[it] += missing / cell.colSpan }
        }
    }
    return mins.toList()
}

/** Splits [available] by [weights]; columns that would get less than their minimum get exactly that. */
private fun shareWidth(weights: List<Float>, mins: List<Float>, available: Float): List<Float> {
    val fixed = mutableSetOf<Int>()
    while (true) {
        val free = weights.indices - fixed
        val unit =
            (available - fixed.sumOf { mins[it].toDouble() }.toFloat()) /
                free.sumOf { weights[it].toDouble() }.toFloat()
        val tooNarrow = free.filter { weights[it] * unit < mins[it] }
        if (tooNarrow.isEmpty()) return weights.indices.map { if (it in fixed) mins[it] else weights[it] * unit }
        fixed += tooNarrow
    }
}
