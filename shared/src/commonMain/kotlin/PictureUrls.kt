package repository

/** The addresses of all pictures that these parts of a guide show, each once. */
fun List<GuideNode>.pictureUrls(): List<String> = flatMap(::urlsIn).filter { it.startsWith("http") }.distinct()

fun videoPreviewUrl(videoId: String) = "https://img.youtube.com/vi/$videoId/0.jpg"

private fun urlsIn(node: GuideNode): List<String> = when (node) {
    is GuideNode.ImageNode -> listOf(node.url)
    is GuideNode.YouTubeNode -> listOf(videoPreviewUrl(node.videoId))
    is GuideNode.Paragraph -> node.spans.mapNotNull { it.iconUrl }
    is GuideNode.GenericBox -> node.details.flatMap(::urlsIn)
    is GuideNode.TrophyGroup -> listOf(node.img) + node.details.flatMap(::urlsIn)
    is GuideNode.Table -> node.rows.flatten().flatMap { it.content }.flatMap(::urlsIn)
    else -> emptyList()
}
