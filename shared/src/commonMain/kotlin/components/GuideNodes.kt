package components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import io.kamel.core.Resource
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import kotlinx.coroutines.delay
import repository.GuideNode
import repository.TextSpan
import repository.pictureGroups
import repository.rangesOf
import repository.videoPreviewUrl

/**
 * Adds a guide to a list. `anchorIndexes` relies on how many items each node takes.
 * [onOpenPictures] gets the pictures that belong together and the place of the tapped one.
 */
fun LazyListScope.renderGuideNodes(
    nodes: List<GuideNode>,
    onAnchorClick: (String) -> Unit,
    onOpenPictures: (urls: List<String>, index: Int) -> Unit
) {
    val pictureGroups = nodes.pictureGroups()
    nodes.forEachIndexed { index, node ->
        val onImageClick = { url: String ->
            val place = pictureGroups[index].indexOf(url)
            if (place >= 0) onOpenPictures(pictureGroups[index], place) else onOpenPictures(listOf(url), 0)
        }
        when (node) {
            is GuideNode.SectionHeader -> stickyHeader { GuideSectionTitle(node.title) }

            is GuideNode.TrophyGroup -> {
                stickyHeader { TrophyTitle(node, onImageClick) }
                // One item per part: touch stops working in the lower part of very tall items.
                item { TrophyPart(node, isLast = node.details.isEmpty()) { TrophyDescription(node) } }
                itemsIndexed(node.details) { i, detail ->
                    TrophyPart(node, isLast = i == node.details.lastIndex) {
                        StaticGuideNode(detail, onAnchorClick, onImageClick, node.details.isJoinedToNext(i))
                    }
                }
            }

            is GuideNode.GenericBox -> item { TextBox(node, onAnchorClick, onImageClick) }

            is GuideNode.GuideInfoBox -> item { GuideInfoCard(node, onAnchorClick) }

            else -> item { StaticGuideNode(node, onAnchorClick, onImageClick, nodes.isJoinedToNext(index)) }
        }
    }
}

@Composable
private fun TextBox(node: GuideNode.GenericBox, onAnchorClick: (String) -> Unit, onImageClick: (String) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
        elevation = 1.dp,
        backgroundColor = MaterialTheme.colors.card,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colors.cardBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 12.dp)) {
            StaticGuideNodes(node.details, onAnchorClick, onImageClick)
        }
    }
}

@Composable
fun StaticGuideNodes(nodes: List<GuideNode>, onAnchorClick: (String) -> Unit, onImageClick: (String) -> Unit) {
    Column {
        nodes.forEachIndexed { index, node ->
            StaticGuideNode(node, onAnchorClick, onImageClick, nodes.isJoinedToNext(index))
        }
    }
}

@Composable
private fun StaticGuideNode(
    node: GuideNode,
    onAnchorClick: (String) -> Unit,
    onImageClick: (String) -> Unit,
    joinsNext: Boolean
) {
    when (node) {
        is GuideNode.Paragraph -> GuideText(node, onAnchorClick)
        is GuideNode.ImageNode -> GuideImage(node.url, onClick = { onImageClick(node.url) })
        is GuideNode.YouTubeNode -> GuideVideo(node.videoId, onOpenLink = onAnchorClick)
        is GuideNode.TagNode -> GuideTag(node)
        is GuideNode.RoadmapGrid -> RoadmapTrophies(node, onAnchorClick)
        is GuideNode.Table -> GuideTable(node, joinsNext, onAnchorClick, onImageClick)
        is GuideNode.LinkedGuide -> LinkedGuideCard(node, onClick = { onAnchorClick(node.url) })
        else -> {}
    }
}

@Composable
private fun GuideText(node: GuideNode.Paragraph, onLinkClick: (String) -> Unit) {
    if (node.spans.isEmpty()) return
    val search = LocalGuideSearch.current
    // Boxes and tables can be higher than the screen, so the list alone does not lead to the right line.
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(search?.current) { if (search?.current?.paragraph === node) requester.bringIntoView() }
    Text(
        text = guideText(
            node.spans,
            search?.text.orEmpty(),
            linkColor = MaterialTheme.colors.primary,
            matchColor = MaterialTheme.colors.searchMatch,
            onLinkClick
        ),
        inlineContent = remember(node) { inlineIcons(node.spans) },
        style = with(MaterialTheme.typography) { if (node.isHeader) h6 else body1 }
            .copy(color = MaterialTheme.colors.onSurface),
        modifier = Modifier.bringIntoViewRequester(requester).padding(bottom = 6.dp).fillMaxWidth()
    )
}

/** [spans] as one text, in which every occurrence of [searched] is marked. */
internal fun guideText(
    spans: List<TextSpan>,
    searched: String,
    linkColor: Color,
    matchColor: Color,
    onLinkClick: (String) -> Unit
): AnnotatedString = buildAnnotatedString {
    for (span in spans) {
        val link = span.link?.takeIf { it.isNotEmpty() }
        if (link != null) pushLink(LinkAnnotation.Clickable(link) { onLinkClick(link) })
        withStyle(span.style(linkColor)) {
            if (span.iconUrl != null) appendInlineContent(span.iconUrl, span.text) else append(span.text)
        }
        if (link != null) pop()
    }
    toAnnotatedString().text.rangesOf(searched).forEach {
        addStyle(SpanStyle(background = matchColor), it.first, it.last + 1)
    }
}

private fun TextSpan.style(linkColor: Color) = SpanStyle(
    fontWeight = if (isBold) FontWeight.Bold else null,
    fontStyle = if (isItalic) FontStyle.Italic else null,
    color = if (link != null) linkColor else Color.Unspecified,
    textDecoration = if (link != null) TextDecoration.Underline else null
)

private fun inlineIcons(spans: List<TextSpan>): Map<String, InlineTextContent> =
    spans.filter { it.iconUrl != null }.associate { span ->
        val url = span.iconUrl.orEmpty()
        // All icons are about square, except for the touch pad.
        val width = if (url.endsWith("/tp.svg")) 2.3.em else 1.3.em
        url to InlineTextContent(Placeholder(width, 1.3.em, PlaceholderVerticalAlign.TextCenter)) { name ->
            InlineIcon(url, name)
        }
    }

/**
 * Tries again after a failure: a guide shows the same icon many times, and of several downloads of one address at the
 * same moment some can fail. Later attempts find it in memory.
 */
@Composable
private fun InlineIcon(url: String, name: String) {
    var attempt by remember(url) { mutableStateOf(1) }
    key(attempt) {
        val icon = asyncPainterResource(data = url)
        LaunchedEffect(icon) {
            if (icon is Resource.Failure && attempt < 4) {
                delay(300L * attempt)
                attempt++
            }
        }
        KamelImage(
            resource = { icon },
            contentDescription = name,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
            onFailure = { Text(name.take(2), style = MaterialTheme.typography.caption, maxLines = 1) }
        )
    }
}

@Composable
private fun GuideImage(url: String, onClick: () -> Unit) {
    KamelImage(
        resource = { asyncPainterResource(data = url) },
        contentDescription = "Guide Image",
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).clickable(onClick = onClick),
        onFailure = {
            // Short and in one line, because the columns of tables can be narrow.
            Text(
                "No image",
                style = MaterialTheme.typography.caption,
                color = MaterialTheme.colors.mutedText,
                maxLines = 1,
                softWrap = false
            )
        }
    )
}

/** YouTube needs about this much room for its controls. Videos in narrow table columns get less. */
private val minPlayerWidth = 240.dp

/** A picture of the video that turns into the player. It ends when its part of the guide leaves the screen. */
@Composable
private fun GuideVideo(videoId: String, onOpenLink: (String) -> Unit) {
    val address = "https://www.youtube.com/watch?v=$videoId"
    var isPlaying by remember(videoId) { mutableStateOf(false) }
    BoxWithConstraints(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        val playsHere = canPlayVideos && maxWidth >= minPlayerWidth
        val size = Modifier.fillMaxWidth().aspectRatio(16 / 9f)
        if (isPlaying && playsHere) {
            Column(horizontalAlignment = Alignment.End) {
                VideoPlayer(videoId, onOpenLink, size)
                TextButton(onClick = {
                    isPlaying = false
                    onOpenLink(address)
                }) { Text("Open in YouTube") }
            }
        } else {
            VideoThumbnail(videoId, size.clickable { if (playsHere) isPlaying = true else onOpenLink(address) })
        }
    }
}

@Composable
private fun VideoThumbnail(videoId: String, modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        KamelImage(
            resource = { asyncPainterResource(data = videoPreviewUrl(videoId)) },
            contentDescription = "YouTube Thumbnail",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Surface(
            color = Color.Black.copy(alpha = 0.6f),
            shape = CircleShape,
            modifier = Modifier.size(64.dp)
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = "Play Video",
                tint = Color.White,
                modifier = Modifier.size(48.dp).padding(8.dp)
            )
        }
    }
}

@Composable
private fun GuideTag(node: GuideNode.TagNode) {
    Box(
        modifier = Modifier
            .padding(bottom = 8.dp)
            .background(hexColor(node.colorHex), shape = RoundedCornerShape(4.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(text = node.text, color = Color.White, style = MaterialTheme.typography.button)
    }
}

/** Tables without anything between them form one block, so they are drawn without a gap. */
private fun List<GuideNode>.isJoinedToNext(index: Int): Boolean =
    this[index] is GuideNode.Table && (getOrNull(index + 1) as? GuideNode.Table)?.joinsPrevious == true
