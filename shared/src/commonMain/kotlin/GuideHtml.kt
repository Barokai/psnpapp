package repository

import com.fleeksoft.ksoup.nodes.Element

internal const val DEFAULT_TAG_COLOR = "#666666"

private val scheme = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:")

internal fun resolveUrl(url: String): String = when {
    url.isEmpty() || url.startsWith("http") -> url
    url.startsWith("//") -> "https:$url"
    url.startsWith("/") -> "https://psnprofiles.com$url"
    else -> "https://psnprofiles.com/$url"
}

/** Null for links that lead to no page, such as "javascript:" and "mailto:". */
internal fun resolveLink(href: String): String? = when {
    href.isEmpty() -> null
    href.startsWith("#") || href.startsWith("http") -> href
    scheme.containsMatchIn(href) -> null
    else -> resolveUrl(href)
}

/** The section that [link] leads to, or an empty text. */
internal fun anchorOf(link: Element): String = link.attr("href").substringAfterLast("#", "")

/** Finds the type in class names or in the address of an icon. */
internal fun trophyType(text: String): String =
    listOf("Platinum", "Gold", "Silver").find { text.contains(it, ignoreCase = true) } ?: "Bronze"

internal fun trophyColor(type: String): String = when (type) {
    "Platinum" -> "#B0BEC5"
    "Gold" -> "#FFD700"
    "Silver" -> "#C0C0C0"
    else -> "#CD7F32"
}

internal fun backgroundOf(tag: Element): String? =
    tag.attr("style").substringAfter("background-color:", "").substringBefore(";").trim().ifEmpty { null }

internal fun tagColor(tag: Element): String = backgroundOf(tag) ?: when {
    tag.hasClass("Status") -> "#d78413"
    tag.hasClass("Collectable") -> "#a34544"
    else -> DEFAULT_TAG_COLOR
}
