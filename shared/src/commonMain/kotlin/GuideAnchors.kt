package repository

/**
 * Where each section starts in the guide's list. A trophy takes one list item each for its pinned title, its
 * description and every detail; any other node takes one. Links to other sections, as in the roadmap, are not anchors.
 */
fun List<GuideNode>.anchorIndexes(): Map<String, Int> {
    val indexes = mutableMapOf<String, Int>()
    fun add(anchor: String, index: Int) {
        if (anchor.isNotEmpty() && anchor !in indexes) indexes[anchor] = index
    }
    fun addAll(node: GuideNode, index: Int): Unit = when (node) {
        is GuideNode.SectionHeader -> add(node.anchorId, index)

        is GuideNode.GuideInfoBox -> add(node.anchorId, index)

        is GuideNode.GenericBox -> node.details.forEach { addAll(it, index) }

        is GuideNode.TrophyGroup -> {
            add(node.anchorId, index)
            node.details.forEachIndexed { i, detail -> addAll(detail, index + 2 + i) }
        }

        else -> Unit
    }
    var index = 0
    for (node in this) {
        addAll(node, index)
        index += if (node is GuideNode.TrophyGroup) 2 + node.details.size else 1
    }
    return indexes
}
