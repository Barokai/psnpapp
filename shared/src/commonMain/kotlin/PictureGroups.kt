package repository

/**
 * For each node, the addresses of the pictures that can be seen one after another on the whole screen: those of the same
 * section, or of the same trophy.
 */
fun List<GuideNode>.pictureGroups(): List<List<String>> {
    var group = 0
    val groupOfNode = mapIndexed { index, node ->
        val isBorder = node is GuideNode.SectionHeader || node is GuideNode.TrophyGroup
        if (isBorder || getOrNull(index - 1) is GuideNode.TrophyGroup) group++
        group
    }
    val pictures = indices.groupBy({
        groupOfNode[it]
    }, { picturesIn(this[it]) }).mapValues { it.value.flatten().distinct() }
    return groupOfNode.map(pictures::getValue)
}

private fun picturesIn(node: GuideNode): List<String> = when (node) {
    is GuideNode.ImageNode -> listOf(node.url).filterNot { "psnprofiles.com/lib/img/icons/" in it }
    is GuideNode.GenericBox -> node.details.flatMap(::picturesIn)
    is GuideNode.TrophyGroup -> node.details.flatMap(::picturesIn)
    is GuideNode.Table -> node.rows.flatten().flatMap { it.content }.flatMap(::picturesIn)
    else -> emptyList()
}
