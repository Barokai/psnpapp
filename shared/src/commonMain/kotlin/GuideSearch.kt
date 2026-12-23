package repository

/** Less would match almost everywhere. */
private const val MIN_LENGTH = 2

/** A place that holds the searched text: the list item, and the [paragraph] in it, or null for a title. */
class GuideMatch(val item: Int, val paragraph: GuideNode.Paragraph? = null)

/** All places with [text], in reading order. Lists of links to sections, such as the contents, do not count. */
fun List<GuideNode>.findText(text: String): List<GuideMatch> {
    val wanted = text.trim()
    if (wanted.length < MIN_LENGTH) return emptyList()
    val matches = mutableListOf<GuideMatch>()
    fun String.isMatch() = contains(wanted, ignoreCase = true)
    fun addTitle(title: String, item: Int) {
        if (title.isMatch()) matches += GuideMatch(item)
    }
    fun addAll(node: GuideNode, item: Int): Unit = when (node) {
        is GuideNode.Paragraph -> if (node.text.isMatch()) matches += GuideMatch(item, node) else Unit

        is GuideNode.SectionHeader -> addTitle(node.title, item)

        is GuideNode.GenericBox -> node.details.forEach { addAll(it, item) }

        is GuideNode.Table -> node.rows.flatten().flatMap { it.content }.forEach { addAll(it, item) }

        is GuideNode.TrophyGroup -> {
            addTitle(node.name, item)
            addTitle(node.description, item + 1)
            node.details.forEachIndexed { i, detail -> addAll(detail, item + 2 + i) }
        }

        else -> Unit
    }
    var item = 0
    for (node in this) {
        addAll(node, item)
        item += node.listItems
    }
    return matches
}

/** As it is drawn: icons count with their name. */
private val GuideNode.Paragraph.text get() = spans.joinToString("") { it.text }

/** Where [text] is in this string, without overlaps. */
fun String.rangesOf(text: String): List<IntRange> {
    if (text.isEmpty()) return emptyList()
    return generateSequence(indexOf(text, ignoreCase = true)) { indexOf(text, it + text.length, ignoreCase = true) }
        .takeWhile { it >= 0 }
        .map { it until it + text.length }
        .toList()
}
