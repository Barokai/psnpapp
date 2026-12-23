package repository

import NetworkClient
import com.fleeksoft.ksoup.Ksoup
import com.fleeksoft.ksoup.nodes.Element
import io.ktor.client.HttpClient

object GuideRepository {

    suspend fun fetchGuide(url: String, client: HttpClient = NetworkClient.client): List<GuideNode> =
        loadPage(client, url, ::readGuide)

    /** Like [parseGuide], but throws [PageError.Unreadable] if there is no guide in [html]. */
    fun readGuide(html: String): List<GuideNode> {
        val nodes = parseGuide(html)
        if (nodes.all { it is GuideNode.GuideTitle }) throw PageError.Unreadable()
        return nodes
    }

    fun parseGuide(html: String): List<GuideNode> {
        val doc = Ksoup.parse(html)
        val nodes = mutableListOf<GuideNode>()
        nodes.add(GuideNode.GuideTitle(doc.selectFirst("title")?.text()?.trim() ?: "Trophy Guide"))
        doc.selectFirst("#TOCWrapper")?.let(::parseTableOfContents)?.let(nodes::add)
        doc.select("div[id^=SectionContainer]").forEach { container ->
            container.children().firstOrNull()?.let { nodes.addAll(parseSection(it)) }
        }
        return mergeAdjacentTables(nodes)
    }

    private fun parseTableOfContents(wrapper: Element): GuideNode.TableOfContents? {
        val items = wrapper.select("li a").filter { it.text().isNotBlank() }.map { link ->
            val type = trophyType(link.className())
            val isEarned = link.parent()?.hasClass("earned") == true
            GuideNode.TocItem(link.text().trim(), anchorOf(link), type, isEarned, trophyColor(type))
        }
        return if (items.isEmpty()) null else GuideNode.TableOfContents(items)
    }

    /** The id of [section] is the anchor that links lead to, e.g. "2-roadmap". */
    private fun parseSection(section: Element): List<GuideNode> {
        val nodes = mutableListOf<GuideNode>()
        val title = section.selectFirst("div.title h3, div.title h4")?.text()?.trim().orEmpty()
        if (title.isNotEmpty()) nodes.add(GuideNode.SectionHeader(title, section.id()))

        val trophies = section.select("div.box.section-holder").mapNotNull { parseTrophy(it, section.id()) }
        nodes.addAll(trophies)

        val roadmap = section.selectFirst("div.box.roadmap")
        if (roadmap != null) return nodes + parseRoadmap(roadmap)

        section.selectFirst("div.box:has(span.tag .typo-top)")?.let { nodes.add(parseOverview(it, section.id())) }

        val texts = textBoxes(section).map(::parseContent).filter { it.isNotEmpty() }
        if (trophies.isEmpty()) return nodes + texts.map { GuideNode.GenericBox(it) }
        // Further boxes of a trophy's section belong to its text.
        val last = trophies.last()
        nodes[nodes.lastIndexOf(last)] = last.copy(details = last.details + texts.flatten())
        return nodes
    }

    private fun parseTrophy(box: Element, anchor: String): GuideNode.TrophyGroup? {
        val table = box.selectFirst("table.zebra") ?: return null
        // The first row is usually empty.
        val row = table.select("tr").firstOrNull { it.children().isNotEmpty() } ?: return null
        val image = row.selectFirst("img.trophy")
        val largeImage = image?.attr("srcset").orEmpty().substringBefore(",").trim().substringBefore(" ")
        val titleCell = row.selectFirst("td[style*='width: 100%']")
        val name = titleCell?.selectFirst("a.title")?.text()?.trim().orEmpty()
        val type = row.selectFirst("img[alt=Platinum], img[alt=Gold], img[alt=Silver], img[alt=Bronze]")

        // What is left of the box is the guide's text for this trophy.
        table.remove()
        return GuideNode.TrophyGroup(
            name = name,
            description = titleCell?.text().orEmpty().substringAfter(name).trim().trimStart(',').trim(),
            img = resolveUrl(largeImage.ifEmpty { image?.attr("src").orEmpty() }),
            rarity = type?.attr("alt") ?: "Bronze",
            completionRate = row.selectFirst(".typo-top")?.text()?.trim().orEmpty(),
            rarityText = row.selectFirst(".typo-bottom nobr, .typo-bottom")?.text()?.trim().orEmpty(),
            isEarned = image?.hasClass("earned") == true,
            anchorId = anchor,
            details = parseContent(box)
        )
    }

    private fun parseRoadmap(box: Element): List<GuideNode> {
        // Not #roadmapSteps, which holds the steps: its text would appear twice.
        val steps = box.select("div[id^=roadmapStep]:not(#roadmapSteps)")
        if (steps.isEmpty()) return parseContent(box)
        return steps.flatMap { step ->
            val title = step.selectFirst(".fr-view, .step-original")?.selectFirst("h1") ?: step.selectFirst("h1")
            title?.remove()
            listOfNotNull(title?.let { GuideNode.SectionHeader(it.text().trim(), step.id()) }) + parseContent(step)
        }
    }

    /** The box with difficulty, hours and playthroughs, and trophies grouped by tags such as "Collectable". */
    private fun parseOverview(box: Element, anchor: String): GuideNode.GuideInfoBox {
        val stats = box.select("span.tag").mapNotNull { tag ->
            val top = tag.selectFirst(".typo-top") ?: return@mapNotNull null
            val bottom = tag.selectFirst(".typo-bottom")?.text()?.trim().orEmpty()
            GuideNode.StatTag(top.text().trim(), bottom, backgroundOf(tag) ?: DEFAULT_TAG_COLOR)
        }
        val categories = box.select("tbody tr").mapNotNull { row ->
            val tag = row.selectFirst("span.tag") ?: return@mapNotNull null
            val trophies = row.select("a.icon-sprite").filter { it.text().isNotBlank() }.map { link ->
                // The link itself or a <nobr> around it can be inside of what is marked as earned.
                val isEarned = generateSequence(link.parent()) { it.parent() }.take(2).any { it.hasClass("earned") }
                GuideNode.CategoryTrophy(link.text().trim(), anchorOf(link), trophyType(link.className()), isEarned)
            }
            GuideNode.CategoryGroup(tag.text().trim(), tagColor(tag), trophies)
        }
        return GuideNode.GuideInfoBox(stats, categories, anchor)
    }

    /** Boxes with nothing but text, without those inside of another one. */
    private fun textBoxes(section: Element): List<Element> {
        val boxes = section.select("div.box:not(.section-holder):not(.roadmap)")
        return boxes.filter { box ->
            box.selectFirst("span.tag .typo-top") == null && box.parents().none { it.hasClass("box") && it in boxes }
        }
    }
}
