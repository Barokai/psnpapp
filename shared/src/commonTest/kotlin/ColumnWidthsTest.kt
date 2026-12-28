import components.columnWidths
import components.readableColumnWidths
import kotlin.test.Test
import kotlin.test.assertEquals
import repository.GuideNode.Table
import repository.GuideNode.TableCell

class ColumnWidthsTest {
    private fun cell(percent: Int? = null, span: Int = 1) = TableCell(emptyList(), percent, colSpan = span)

    private fun widths(vararg rows: List<TableCell>, available: Float = 300f, min: (TableCell) -> Float = { 10f }) =
        columnWidths(Table(rows.toList(), isInvisible = false), available, min)

    @Test
    fun followsThePercentages() {
        assertEquals(listOf(90f, 210f), widths(listOf(cell(30), cell(70))))
    }

    @Test
    fun fillsTheWidthWhenPercentagesDoNotAddUp() {
        assertEquals(listOf(150f, 150f), widths(listOf(cell(20), cell(20))))
    }

    @Test
    fun sharesTheRestBetweenColumnsWithoutAWidth() {
        assertEquals(listOf(150f, 75f, 75f), widths(listOf(cell(50), cell(), cell())))
    }

    @Test
    fun givesNarrowColumnsTheSpaceTheirContentNeeds() {
        val narrow = cell(1)
        assertEquals(
            listOf(60f, 120f, 120f),
            widths(listOf(narrow, cell(40), cell(40))) {
                if (it ===
                    narrow
                ) {
                    60f
                } else {
                    10f
                }
            }
        )
    }

    @Test
    fun growsBeyondTheScreenWhenTheContentDoesNotFit() {
        assertEquals(listOf(120f, 120f, 120f), widths(listOf(cell(), cell(), cell())) { 120f })
    }

    @Test
    fun neverMakesOneCellWiderThanTheScreen() {
        assertEquals(listOf(300f), widths(listOf(cell())) { 900f })
    }

    @Test
    fun squeezesColumnsThatAlmostFitInsteadOfScrolling() {
        val table = Table(listOf(listOf(cell(), cell(), cell())), isInvisible = false)
        assertEquals(
            listOf(100f, 100f, 100f),
            readableColumnWidths(table, 300f, minWidth = {
                80f
            }, readableWidth = { 120f })
        )
    }

    @Test
    fun scrollsWhenSqueezingWouldMakeColumnsHardToRead() {
        val table = Table(listOf(listOf(cell(), cell(), cell(), cell())), isInvisible = false)
        assertEquals(List(4) { 120f }, readableColumnWidths(table, 300f, minWidth = { 70f }, readableWidth = { 120f }))
    }

    @Test
    fun takesWidthsFromRowsWithoutSpans() {
        assertEquals(listOf(90f, 210f), widths(listOf(cell(100, span = 2)), listOf(cell(30), cell(70))))
    }

    @Test
    fun columnsUnderASpanningCellHoldItsContent() {
        val title = cell(span = 2)
        assertEquals(
            listOf(80f, 130f, 130f),
            widths(listOf(cell(), title), listOf(cell(90), cell(5), cell(5))) { if (it === title) 260f else 80f }
        )
    }

    @Test
    fun aSpanningCellThatFitsChangesNothing() {
        assertEquals(listOf(200f, 200f), widths(listOf(cell(span = 2)), listOf(cell(), cell())) { 200f })
    }

    @Test
    fun theLongestRowTellsTheNumberOfColumns() {
        assertEquals(List(3) { 100f }, widths(listOf(cell()), listOf(cell(), cell(span = 2)), listOf(cell())))
    }

    @Test
    fun columnsWithoutAWidthGetTheirShareWhenThePercentagesLeaveNothing() {
        assertEquals(listOf(150f, 150f), widths(listOf(cell(100), cell())))
    }

    @Test
    fun aTableAQuarterTooWideIsStillSqueezed() {
        val table = Table(listOf(listOf(cell(), cell(), cell())), isInvisible = false)
        assertEquals(List(3) { 100f }, readableColumnWidths(table, 300f, minWidth = { 80f }, readableWidth = { 125f }))
    }
}
