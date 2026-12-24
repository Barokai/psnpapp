package repository

/** Which trophies of a game are earned, by name. Of two with the same name, both have to be. */
fun List<TrophyRow>.earnedByName(): Map<String, Boolean> =
    groupBy { it.name }.mapValues { (_, trophies) -> trophies.all { it.earned } }

/**
 * Marks the trophies the player has earned in the game the guide was opened from, given by [earnedByName].
 * A guide can cover several versions of a game, and the site marks what was earned in only one of them. Its marks
 * therefore only count for trophies that are not in [earned].
 */
fun List<GuideNode>.markEarned(earned: Map<String, Boolean>): List<GuideNode> {
    fun isEarned(name: String, onPage: Boolean) = earned[name] ?: onPage
    fun mark(nodes: List<GuideNode>): List<GuideNode> = nodes.map { node ->
        when (node) {
            is GuideNode.TrophyGroup ->
                node.copy(isEarned = isEarned(node.name, node.isEarned), details = mark(node.details))

            is GuideNode.TableOfContents ->
                node.copy(items = node.items.map { it.copy(isEarned = isEarned(it.name, it.isEarned)) })

            is GuideNode.RoadmapGrid ->
                node.copy(trophies = node.trophies.map { it.copy(isEarned = isEarned(it.name, it.isEarned)) })

            is GuideNode.GuideInfoBox -> {
                val categories = node.categories.map { category ->
                    val trophies = category.trophies.map { it.copy(isEarned = isEarned(it.name, it.isEarned)) }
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
