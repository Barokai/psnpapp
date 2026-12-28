import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import repository.GuideNode
import repository.GuideNode.GenericBox
import repository.GuideNode.GuideInfoBox
import repository.GuideNode.GuideTitle
import repository.GuideNode.ImageNode
import repository.GuideNode.LinkedGuide
import repository.GuideNode.Paragraph
import repository.GuideNode.RoadmapGrid
import repository.GuideNode.RoadmapTrophy
import repository.GuideNode.SectionHeader
import repository.GuideNode.StatTag
import repository.GuideNode.Table
import repository.GuideNode.TableOfContents
import repository.GuideNode.TagNode
import repository.GuideNode.TocItem
import repository.GuideNode.TrophyGroup
import repository.GuideNode.YouTubeNode
import repository.GuideRepository.parseGuide
import repository.TextSpan

/** All HTML here is made up: it copies the site's structure, not its content. */
class GuideParserTest {

    private fun section(body: String, anchor: String = "2-tips", title: String = "") =
        """<div id="SectionContainer2"><div id="$anchor"><div class="title"><h3>$title</h3></div>$body</div></div>"""

    /** Parses [html] as the content of one plain text box. */
    private fun parseBox(html: String): List<GuideNode> =
        parseGuide(section("""<div class="box">$html</div>""")).filterIsInstance<GenericBox>().single().details

    @Test
    fun aLinkedGuideIsOneBlock() {
        val nodes = parseBox(
            """More below.<div class="linked-guide"><a href="/guide/2-night-harvest"><table><tr>
            <td><span class="name">Linked: Night Harvest</span><br>How to farm in the dark.</td>
            <td><center><span class="typo-bottom">Guide Rating</span></center></td>
            <td><center><span class="typo-top">1,234</span><br><span class="typo-bottom">Views</span></center></td>
            </tr></table></a></div>"""
        )
        assertEquals(
            LinkedGuide("Night Harvest", "How to farm in the dark.", "https://psnprofiles.com/guide/2-night-harvest"),
            nodes.last()
        )
        assertEquals(2, nodes.size)
    }

    private fun Paragraph.text() = spans.joinToString("") { it.text }

    @Test
    fun usesThePageTitle() {
        assertEquals(listOf<GuideNode>(GuideTitle("Moon Farm Guide")), parseGuide("<title> Moon Farm Guide </title>"))
    }

    @Test
    fun fallsBackToADefaultTitle() {
        assertEquals(listOf<GuideNode>(GuideTitle("Trophy Guide")), parseGuide("<p>nothing here</p>"))
    }

    @Test
    fun readsTheTableOfContents() {
        val nodes = parseGuide(
            """<ul id="TOCWrapper">
                <li class="earned"><a class="icon-sprite platinum" href="/guide/1-moon#3-all-done">All Done</a></li>
                <li><a class="icon-sprite gold" href="#4-big-harvest">Big Harvest</a></li>
                <li><a class="icon-sprite silver" href="#5-seeds">Seeds</a></li>
                <li><a href="/guide/1-moon">Overview</a></li>
                <li><a href="#6-empty"> </a></li>
            </ul>"""
        )

        assertEquals(
            listOf(
                TocItem("All Done", "3-all-done", "Platinum", true, "#B0BEC5"),
                TocItem("Big Harvest", "4-big-harvest", "Gold", false, "#FFD700"),
                TocItem("Seeds", "5-seeds", "Silver", false, "#C0C0C0"),
                TocItem("Overview", "", "Bronze", false, "#CD7F32")
            ),
            nodes.filterIsInstance<TableOfContents>().single().items
        )
    }

    @Test
    fun readsATrophySectionWithItsGuideText() {
        val nodes = parseGuide(
            section(
                """<div class="box section-holder">
                    <table class="zebra"><tr></tr><tr>
                        <td><img class="trophy earned" src="/img/small.png" srcset="/img/big.png 2x, /img/huge.png 3x"></td>
                        <td style="width: 100%"><a class="title">Big Harvest</a><br>Collect 10 turnips</td>
                        <td><span class="typo-top">12.5%</span><span class="typo-bottom"><nobr>Rare</nobr></span></td>
                        <td><img alt="Gold" src="/gold.png"></td>
                    </tr></table>
                    <p>Plant early.</p>
                </div>""",
                anchor = "4-big-harvest",
                title = "Big Harvest"
            )
        )

        assertEquals(SectionHeader("Big Harvest", "4-big-harvest"), nodes[1])
        val trophy = nodes.filterIsInstance<TrophyGroup>().single()
        assertEquals("Big Harvest", trophy.name)
        assertEquals("Collect 10 turnips", trophy.description)
        assertEquals("https://psnprofiles.com/img/big.png", trophy.img)
        assertEquals("Gold", trophy.rarity)
        assertEquals("12.5%", trophy.completionRate)
        assertEquals("Rare", trophy.rarityText)
        assertEquals("4-big-harvest", trophy.anchorId)
        assertTrue(trophy.isEarned)
        assertEquals(listOf("Plant early."), trophy.details.map { (it as Paragraph).text().trim() })
    }

    @Test
    fun unearnedTrophyWithoutSrcsetUsesItsPlainImage() {
        val trophy = parseGuide(
            section(
                """<div class="box section-holder"><table class="zebra"><tr>
                    <td><img class="trophy unearned" src="https://cdn.example/t.png"></td>
                    <td style="width: 100%"><a class="title">Seeds</a></td>
                </tr></table></div>"""
            )
        ).filterIsInstance<TrophyGroup>().single()

        assertFalse(trophy.isEarned)
        assertEquals("https://cdn.example/t.png", trophy.img)
        assertEquals("Bronze", trophy.rarity)
    }

    @Test
    fun textBoxAfterATrophyJoinsThatTrophy() {
        val nodes = parseGuide(
            section(
                """<div class="box section-holder"><table class="zebra"><tr>
                    <td style="width: 100%"><a class="title">Seeds</a></td>
                </tr></table></div>
                <div class="box"><p>Buy them at the shop.</p></div>"""
            )
        )

        assertTrue(nodes.none { it is GenericBox })
        val details = nodes.filterIsInstance<TrophyGroup>().single().details
        assertEquals("Buy them at the shop.", (details.single() as Paragraph).text())
    }

    @Test
    fun readsRoadmapStagesInOrder() {
        val nodes = parseGuide(
            section(
                """<div class="box roadmap"><div id="roadmapSteps">
                    <div id="roadmapStep1"><h1>Stage 1</h1><p>Finish the story.</p>
                        <div class="roadmap-intended-trophies">
                            <div class="col-xs-6"><div class="trophy earned">
                                <img src="/icons/Silver.png"><a class="title" href="/guide/1-moon#5-seeds">Seeds</a>
                                <span class="small-info">Buy a seed</span></div></div>
                            <div class="col-xs-6"><div class="trophy"><a class="title" href="/x">Rain</a></div></div>
                        </div>
                    </div>
                    <div id="roadmapStep2"><h1>Stage 2</h1><p>Clean up.</p></div>
                </div></div>"""
            )
        ).drop(1)

        assertEquals(SectionHeader("Stage 1", "roadmapStep1"), nodes[0])
        assertEquals("Finish the story.", (nodes[1] as Paragraph).text())
        assertEquals(
            RoadmapGrid(
                listOf(
                    RoadmapTrophy("Seeds", "Buy a seed", "Silver", "5-seeds", true),
                    RoadmapTrophy("Rain", "", "Bronze", "", false)
                )
            ),
            nodes[2]
        )
        assertEquals(SectionHeader("Stage 2", "roadmapStep2"), nodes[3])
        assertEquals("Clean up.", (nodes[4] as Paragraph).text())
        assertEquals(5, nodes.size)
    }

    @Test
    fun readsTheOverviewBox() {
        val info = parseGuide(
            section(
                """<div class="box">
                    <span class="tag" style="background-color: #112233;"><span class="typo-top">3/10</span><span class="typo-bottom">Difficulty</span></span>
                    <table><tbody>
                        <tr><td><span class="tag Collectable">Collectable</span></td>
                            <td><nobr class="earned"><a class="icon-sprite gold" href="#4-big-harvest">Big Harvest</a></nobr></td></tr>
                    </tbody></table>
                </div>""",
                anchor = "1-overview"
            )
        ).filterIsInstance<GuideInfoBox>().single()

        assertEquals("1-overview", info.anchorId)
        assertEquals(listOf(StatTag("3/10", "Difficulty", "#112233")), info.stats)
        val category = info.categories.single()
        assertEquals("Collectable", category.name)
        assertEquals("#a34544", category.colorHex)
        assertEquals(
            listOf(GuideNode.CategoryTrophy("Big Harvest", "4-big-harvest", "Gold", true)),
            category.trophies
        )
    }

    @Test
    fun keepsBoldItalicAndLinksInText() {
        val paragraph = parseBox(
            """<p>Go <b>left</b> or <i>right</i>, see <a href="/guide/1-moon#5-seeds">Seeds</a></p>"""
        )
            .single() as Paragraph

        assertEquals(
            listOf(
                TextSpan("Go "),
                TextSpan("left", isBold = true),
                TextSpan(" or "),
                TextSpan("right", isItalic = true),
                TextSpan(", see "),
                TextSpan("Seeds", link = "https://psnprofiles.com/guide/1-moon#5-seeds")
            ),
            paragraph.spans
        )
    }

    @Test
    fun keepsLinksToOtherPagesAndLinksAroundStyledText() {
        val paragraph = parseBox(
            """<p><a href="https://video.example/@farmer">Channel</a> <a href="//cdn.example/map"><strong>Map</strong></a> <a href="#2-tips"><u>Tips</u></a></p>"""
        ).single() as Paragraph

        assertEquals(
            listOf(
                TextSpan("Channel", link = "https://video.example/@farmer"),
                TextSpan(" "),
                TextSpan("Map", isBold = true, link = "https://cdn.example/map"),
                TextSpan(" "),
                TextSpan("Tips", link = "#2-tips")
            ),
            paragraph.spans
        )
    }

    @Test
    fun aHorizontalLineEndsTheParagraph() {
        val nodes = parseBox("More enemies.<hr><strong>Elite</strong>")
        assertEquals(listOf("More enemies.", "Elite"), nodes.map { (it as Paragraph).text() })
    }

    @Test
    fun marksHeadings() {
        val nodes = parseBox("<h2><span>Easy <b>mode</b></span></h2><p>Text</p>")
        assertEquals(
            listOf("Easy mode" to true, "Text" to false),
            nodes.map { (it as Paragraph).text() to it.isHeader }
        )
    }

    @Test
    fun turnsATableUsedOnlyAsAHeadingIntoAHeading() {
        val nodes = parseBox(
            """<table class="invisible"><tr>
                <td><table class="invisible"><tr><td><br></td></tr></table></td>
                <td><h2>Strategy</h2></td>
                <td><table class="invisible"><tr><td><br></td></tr></table></td>
            </tr></table>"""
        )
        val heading = nodes.single() as Paragraph
        assertEquals("Strategy", heading.text())
        assertTrue(heading.isHeader)
    }

    @Test
    fun keepsTheContentBelowAHeadingInTheSameTableCell() {
        val nodes =
            parseBox("<table><tr><td></td><td><h2>Strategy</h2><p>Buy low.</p><img src=\"/a.png\"></td></tr></table>")
        assertEquals(listOf("Strategy", "Buy low."), nodes.filterIsInstance<Paragraph>().map { it.text() })
        assertEquals(ImageNode("https://psnprofiles.com/a.png"), nodes.last())
    }

    @Test
    fun recognizesIconsOfTheSiteWithoutTheirClass() {
        val icon = """<img alt="Silver" src="/lib/img/icons/buttons/silver.png" class="fr-fic fr-dii">"""
        val picture = """<img alt="map.png" src="https://i.psnprofiles.com/guides/1/map.png" class="fr-fic fr-dii">"""
        val nodes = parseBox("<p>Unlock $icon Seeds first.</p>$picture")
        assertEquals(
            listOf(
                GuideNode.Paragraph(
                    listOf(
                        TextSpan("Unlock "),
                        TextSpan("Silver", iconUrl = "https://psnprofiles.com/lib/img/icons/buttons/silver.png"),
                        TextSpan(" Seeds first.")
                    )
                ),
                GuideNode.ImageNode("https://i.psnprofiles.com/guides/1/map.png")
            ),
            nodes
        )
    }

    @Test
    fun keepsIconsInsideOfTheText() {
        val paragraph = parseBox(
            """<p>Press <img class="input" alt="R1" src="/r1.svg"> for
            <a href="#5-seeds"><img class="input" alt="Trophy" src="/gold.png"></a><img class="input" src="/x.svg"></p>"""
        ).single() as Paragraph
        assertEquals(
            listOf(
                TextSpan("Press "),
                TextSpan("R1", iconUrl = "https://psnprofiles.com/r1.svg"),
                TextSpan(" for "),
                TextSpan("Gold", link = "#5-seeds", iconUrl = "https://psnprofiles.com/gold.png"),
                TextSpan("Icon", iconUrl = "https://psnprofiles.com/x.svg")
            ),
            paragraph.spans
        )
    }

    @Test
    fun readsImagesVideosAndTags() {
        assertEquals(
            listOf(
                ImageNode("https://psnprofiles.com/shots/farm.png"),
                YouTubeNode("abc123"),
                YouTubeNode("def456"),
                TagNode("Missable", "#445566")
            ),
            parseBox(
                """<img src="/shots/farm.png">
                <div class="lazyYT" data-youtube-id="abc123"></div>
                <iframe src="https://www.youtube.com/embed/def456?rel=0"></iframe>
                <span class="tag" style="background-color: #445566">Missable</span>"""
            )
        )
    }

    @Test
    fun readsTableCellsWidthsAndSpans() {
        val table = parseBox(
            """<table><tbody>
                <tr><td style="width: 30%">Crop</td><td style="width: 70.5%">Days</td></tr>
                <tr><td colspan="2">Turnip</td></tr>
            </tbody></table>"""
        ).single() as Table

        assertFalse(table.isInvisible)
        assertEquals(listOf(listOf(30, 70), listOf(null)), table.rows.map { row -> row.map { it.widthPercent } })
        assertEquals(listOf(listOf(1, 1), listOf(2)), table.rows.map { row -> row.map { it.colSpan } })
        assertEquals(
            listOf("Crop", "Days", "Turnip"),
            table.rows.flatten().map { (it.content.single() as Paragraph).text() }
        )
    }

    @Test
    fun joinsNeighbouringTablesAndDropsEmptyColumns() {
        val table = parseBox(
            "<table><tr><td>Turnip</td><td></td><td>4</td></tr></table>" +
                "<table><tr><td>Potato</td><td> </td><td>6</td></tr></table>"
        ).single() as Table

        assertEquals(
            listOf(listOf("Turnip", "4"), listOf("Potato", "6")),
            table.rows.map { row -> row.map { (it.content.single() as Paragraph).text() } }
        )
    }

    @Test
    fun knowsWhichTablesBelongTogether() {
        val nodes = parseBox(
            """<table><tr><td>Crow</td></tr></table>
            <table><tr><td>Day</td><td>Night</td></tr></table>
            <div><br></div>
            <table><tr><td>Mole</td></tr></table>
            <hr><table><tr><td>Slug</td></tr></table>"""
        )
        assertEquals(listOf(false, true, false, false), nodes.map { (it as Table).joinsPrevious })
    }

    @Test
    fun cellsNextToARowspanKeepTheirColumn() {
        val table = parseBox(
            """<table>
                <tr><td rowspan="2">Day 1</td><td></td><td>Crow</td><td></td><td>Mole</td></tr>
                <tr><td></td><td>Snail</td><td></td><td>Slug</td></tr>
            </table>"""
        ).single() as Table

        // The spacer columns are gone, and the second row starts with a gap below "Day 1".
        assertEquals(
            listOf(listOf("Day 1", "Crow", "Mole"), listOf("", "Snail", "Slug")),
            table.rows.map { row -> row.map { cell -> cell.content.joinToString("") { (it as Paragraph).text() } } }
        )
    }

    @Test
    fun spanningCellsShrinkWithTheSpacerColumnsTheyCover() {
        val table = parseBox(
            """<table>
                <tr><td colspan="3">Animals</td></tr>
                <tr><td>Crow</td><td></td><td>Mole</td></tr>
                <tr><td> </td><td></td><td></td></tr>
            </table>"""
        ).single() as Table

        assertEquals(listOf(listOf(2), listOf(1, 1)), table.rows.map { row -> row.map { it.colSpan } })
    }

    @Test
    fun skipsTablesWithoutContent() {
        val nodes = parseBox("<table><tr><td> </td><td></td></tr></table><p>After</p>")
        assertEquals("After", (nodes.single() as Paragraph).text())
    }

    @Test
    fun readsANestedBoxOnce() {
        val nodes = parseGuide(section("""<div class="box"><div class="box"><p>Once</p></div></div>"""))
        val details = nodes.filterIsInstance<GenericBox>().single().details
        assertEquals("Once", (details.single() as Paragraph).text())
    }

    @Test
    fun putsSmallPicturesIntoTheText() {
        fun picture(name: String, mark: String) =
            """<img alt="1f0f63.png" src="https://i.psnprofiles.com/$name.png" class="fr-fic $mark">"""

        val seed = TextSpan("Picture", iconUrl = "https://i.psnprofiles.com/seed.png")
        val map = GuideNode.ImageNode("https://i.psnprofiles.com/map.png")
        val field = GuideNode.ImageNode("https://i.psnprofiles.com/field.png")

        assertEquals(
            listOf(GuideNode.Paragraph(listOf(TextSpan("Costs 12 ("), seed, TextSpan(")")))),
            parseBox("<ul><li>Costs 12 (${picture("seed", "fr-dii")})</li></ul>")
        )
        assertEquals(
            listOf(GuideNode.Paragraph(listOf(seed, TextSpan("Moon seed", isBold = true)))),
            parseBox("<p>${picture("seed", "fr-dii")}<b>Moon seed</b></p>"),
            "the text can follow"
        )
        assertEquals(
            listOf(map, field),
            parseBox("<p>${picture("map", "fr-dii")} &nbsp;${picture("field", "fr-dii")}</p>"),
            "without text in their line they can be large"
        )
        assertEquals(
            listOf(GuideNode.Paragraph(listOf(TextSpan("Look:"))), map),
            parseBox("<p>Look:<br>${picture("map", "fr-dii")}</p>"),
            "text in another line does not count"
        )
        assertEquals(
            listOf(GuideNode.Paragraph(listOf(TextSpan("Look:"))), map),
            parseBox("<p>Look:${picture("map", "fr-dib")}</p>"),
            "the author put it on its own"
        )
    }

    @Test
    fun blocksEndTheTextBeforeThem() {
        fun textBefore(block: String) = parseBox("Before$block").first()
        val before = Paragraph(listOf(TextSpan("Before")))
        assertEquals(before, textBefore("<p>After</p>"))
        assertEquals(before, textBefore("<h2>After</h2>"))
        assertEquals(before, textBefore("<table><tr><td>After</td></tr></table>"))
    }

    @Test
    fun keepsIconsNextToALargePicture() {
        fun icon(name: String) = """<img class="input" alt="$name" src="/$name.svg">"""
        fun iconText(name: String) = Paragraph(listOf(TextSpan(name, iconUrl = "https://psnprofiles.com/$name.svg")))
        assertEquals(
            listOf(iconText("L1"), ImageNode("https://psnprofiles.com/map.png"), iconText("R1")),
            parseBox("""<p>${icon("L1")}<img class="fr-dii" src="/map.png">${icon("R1")}</p>""")
        )
    }

    @Test
    fun aLinkWithANameIsNotALinkedGuide() {
        val nodes = parseBox("""<p><a href="/guide/2-night-harvest"><span class="name">Night Harvest</span></a></p>""")
        assertEquals("Night Harvest", (nodes.single() as Paragraph).text())
    }

    @Test
    fun skipsRoadmapTrophiesWithoutAName() {
        fun trophy(name: String) =
            """<div class="col-xs-6"><div class="trophy"><a class="title">$name</a></div></div>"""
        val nodes = parseBox("""<div class="roadmap-intended-trophies">${trophy(" ")}${trophy("Rain")}</div>""")
        assertEquals(listOf("Rain"), (nodes.single() as RoadmapGrid).trophies.map { it.name })
    }
}
