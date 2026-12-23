package repository

/**
 * Marks trophies the player has earned, by their exact [earnedNames] from the game page.
 * The guide's own marks are kept but not enough: they are missing if the guide covers another version of the game.
 */
fun List<GuideNode>.markEarned(earnedNames: Collection<String>): List<GuideNode> {
    val earned = earnedNames.toSet()
    fun mark(nodes: List<GuideNode>): List<GuideNode> = nodes.map { node ->
        when (node) {
            is GuideNode.TrophyGroup ->
                node.copy(isEarned = node.isEarned || node.name in earned, details = mark(node.details))

            is GuideNode.TableOfContents ->
                node.copy(items = node.items.map { it.copy(isEarned = it.isEarned || it.name in earned) })

            is GuideNode.RoadmapGrid ->
                node.copy(trophies = node.trophies.map { it.copy(isEarned = it.isEarned || it.name in earned) })

            is GuideNode.GuideInfoBox -> {
                val categories = node.categories.map { category ->
                    val trophies = category.trophies.map { it.copy(isEarned = it.isEarned || it.name in earned) }
                    category.copy(trophies = trophies)
                }
                node.copy(categories = categories)
            }

            is GuideNode.GenericBox -> node.copy(details = mark(node.details))

            else -> node
        }
    }
    return mark(this)
}

/** Removes trophies marked as earned, and lists that become empty by that. */
fun List<GuideNode>.withoutEarned(): List<GuideNode> = mapNotNull(::unearnedPart)

private fun unearnedPart(node: GuideNode): GuideNode? = when (node) {
    is GuideNode.TrophyGroup -> if (node.isEarned) null else node.copy(details = node.details.withoutEarned())

    is GuideNode.TableOfContents ->
        node.items.filterNot { it.isEarned }.ifEmpty { null }?.let { node.copy(items = it) }

    is GuideNode.RoadmapGrid ->
        node.trophies.filterNot { it.isEarned }.ifEmpty { null }?.let { node.copy(trophies = it) }

    is GuideNode.GuideInfoBox -> node.copy(
        categories = node.categories.mapNotNull { category ->
            category.trophies.filterNot { it.isEarned }.ifEmpty { null }?.let { category.copy(trophies = it) }
        }
    )

    is GuideNode.GenericBox -> node.details.withoutEarned().ifEmpty { null }?.let { node.copy(details = it) }

    else -> node
}
