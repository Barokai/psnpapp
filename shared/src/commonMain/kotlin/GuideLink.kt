package repository

/** Where a tap on a guide link leads. */
sealed class GuideLink {
    data class Section(val anchor: String) : GuideLink()

    /** Another guide, maybe with the anchor of a section. */
    data class Guide(val url: String) : GuideLink()
    data class Page(val url: String) : GuideLink()
}

private val guideId = Regex("^https?://psnprofiles\\.com/guide/(\\d+)")

/** [link] is a full URL, "#anchor" or a bare anchor; [guideUrl] is the guide being shown. */
fun resolveGuideLink(link: String, guideUrl: String): GuideLink {
    fun idOf(url: String) = guideId.find(url.substringBefore("#"))?.groupValues?.get(1)
    val leadsElsewhere = link.startsWith("http") && ("#" !in link || idOf(link) == null || idOf(link) != idOf(guideUrl))
    return when {
        !leadsElsewhere -> GuideLink.Section(link.substringAfterLast("#"))
        idOf(link) != null -> GuideLink.Guide(link)
        else -> GuideLink.Page(link)
    }
}
