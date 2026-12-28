import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

// Shows where the code needs work. crap (complex functions with few tests) and duplicates (repeated code) fail if they find
// something, and CI runs them. mutants (changes to the code that no test notices) only reports.

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

repositories {
    google()
    mavenCentral()
}

fun tool(name: String, vararg libraries: String) = configurations.create(name) {
    isCanBeConsumed = false
    libraries.forEach { dependencies.add(project.dependencies.create(libs.findLibrary(it).get().get())) }
}

val pmd = tool("pmd", "pmd-cli", "pmd-kotlin")
val pitest = tool("pitest", "pitest-command-line")
val shared = project(":shared")
val reports = layout.buildDirectory.dir("reports/quality")
val sources = files("shared/src", "androidApp/src").asFileTree.matching {
    include("**/*.kt")
    exclude("*Test/**", "test/**")
}

fun JavaExec.runPmd(vararg arguments: String) {
    classpath = pmd
    mainClass = "net.sourceforge.pmd.cli.PmdCli"
    inputs.files(sources).withPathSensitivity(PathSensitivity.RELATIVE)
    val list = temporaryDir.resolve("files.txt")
    doFirst { list.writeText(sources.files.sorted().joinToString("\n")) }
    args(*arguments, "--file-list", list)
}

val findFunctions = tasks.register<JavaExec>("findFunctions") {
    val rules = file("gradle/quality/functions.xml")
    val report = reports.get().file("functions.xml").asFile
    inputs.file(rules)
    outputs.file(report)
    runPmd("check", "--rulesets", "$rules", "--format", "xml", "--report-file", "$report", "--threads", "1C")
    args("--no-cache", "--no-progress", "--no-fail-on-violation")
}

tasks.register<JavaExec>("duplicates") {
    group = "verification"
    description = "Fails if code is repeated, tests left out."
    runPmd("cpd", "--language", "kotlin", "--minimum-tokens", "50")
}

fun parseXml(file: File): Element =
    DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement

fun Element.all(tag: String) = getElementsByTagName(tag).let { found ->
    List(found.length) { found.item(it) as Element }
}

fun Element.int(attribute: String) = getAttribute(attribute).toInt()

/** The package and name of a source file, which is all that the coverage report knows about it. */
data class SourceKey(val packageName: String, val fileName: String)

/** For each file the lines with code, and whether a test ran them. */
fun readCoverage(reports: List<File>): Map<SourceKey, Map<Int, Boolean>> {
    val lines = mutableMapOf<SourceKey, MutableMap<Int, Boolean>>()
    reports.flatMap { parseXml(it).all("package") }.forEach { group ->
        // Kover gives a class without a package a group of its own, with the name of the class.
        val name = group.getAttribute("name")
        val hasPackage = group.all("class").all { it.getAttribute("name").startsWith("$name/") }
        group.all("sourcefile").forEach { source ->
            val key = SourceKey(if (hasPackage) name else "", source.getAttribute("name"))
            source.all("line").forEach { line ->
                lines.getOrPut(key) { mutableMapOf() }.merge(line.int("nr"), line.int("ci") > 0, Boolean::or)
            }
        }
    }
    return lines
}

fun sourceKey(file: File): SourceKey {
    val declaration = file.useLines { lines -> lines.firstOrNull { it.startsWith("package ") } }
    return SourceKey(declaration.orEmpty().removePrefix("package ").trim().replace('.', '/'), file.name)
}

data class Score(val place: String, val name: String, val complexity: Int, val coverage: Double) {
    val crap = complexity * complexity * Math.pow(1 - coverage, 3.0) + complexity

    /** The tests run on the JVM and cannot reach the code for iOS, so only its complexity counts. */
    val isTooHigh = (if ("/iosMain/" in place) complexity.toDouble() else crap) >= 10
}

fun scores(file: File, violations: List<Element>, coverage: Map<Int, Boolean>): List<Score> {
    val text = file.readLines()
    val (functions, decisions) = violations.partition { it.getAttribute("rule") == "Function" }
    fun Element.lines() = int("beginline")..int("endline")
    val decisionsOf = decisions.groupingBy { decision ->
        functions.filter { decision.int("beginline") in it.lines() }.minByOrNull { it.lines().count() }
    }.eachCount()
    return functions.map { function ->
        val ran = function.lines().mapNotNull(coverage::get)
        val name = function.lines().firstNotNullOfOrNull { Regex("""\bfun\b.*?(\w+|`.+`)\(""").find(text[it - 1]) }
        Score(
            place = "${file.relativeTo(rootDir).invariantSeparatorsPath}:${function.int("beginline")}",
            name = name?.groupValues?.get(1) ?: "?",
            complexity = 1 + (decisionsOf[function] ?: 0),
            coverage = if (ran.isEmpty()) 0.0 else ran.count { it }.toDouble() / ran.size
        )
    }
}

tasks.register("crap") {
    group = "verification"
    description = "Fails if functions are too complex for the tests they have (CRAP score of 10 or more)."
    val coverageReports = listOf(
        shared.layout.buildDirectory.file("reports/kover/report.xml"),
        project(":androidApp").layout.buildDirectory.file("reports/kover/reportDebug.xml")
    )
    dependsOn(findFunctions, ":shared:koverXmlReport", ":androidApp:koverXmlReportDebug")
    doLast {
        val coverage = readCoverage(coverageReports.map { it.get().asFile })
        val all = parseXml(findFunctions.get().outputs.files.singleFile).all("file").flatMap { entry ->
            val file = file(entry.getAttribute("name"))
            scores(file, entry.all("violation"), coverage[sourceKey(file)].orEmpty())
        }
        check(all.isNotEmpty() && all.any { it.coverage > 0 }) { "Found no functions, or no coverage" }
        val high = all.filter { it.isTooHigh }.sortedByDescending { it.crap }
        if (high.isNotEmpty()) println("  CRAP  complexity  coverage")
        high.forEach {
            println(
                "%6.0f  %10d  %7.0f%%  %s (%s)".format(it.crap, it.complexity, it.coverage * 100, it.name, it.place)
            )
        }
        val result = "${high.size} of ${all.size} functions are too complex for their tests."
        if (high.isNotEmpty()) throw GradleException("$result Split or test them.")
        println(result)
    }
}

tasks.register<JavaExec>("mutants") {
    group = "verification"
    description =
        "Changes the code and lists the changes no test notices. Choose classes with -Pclasses=GuideTable*,GameList*"
    val classes = providers.gradleProperty("classes").orElse("*")
    val report = reports.get().dir("mutants")
    dependsOn(":shared:testAndroidHostTest")
    classpath = pitest
    mainClass = "org.pitest.mutationtest.commandline.MutationCoverageReport"
    doFirst {
        val test = shared.tasks.named<Test>("testAndroidHostTest").get()
        // Pitest only changes classes in folders, but the tests get them as a JAR.
        val code = shared.layout.buildDirectory.dir("classes/kotlin/android/main").get().asFile
        check(code.isDirectory) { "No compiled classes in $code" }
        val list = temporaryDir.resolve("classpath.txt")
        list.writeText((listOf(code) + test.classpath + pitest).filter { it.exists() }.distinct().joinToString("\n"))
        args("--classPathFile", list, "--mutableCodePaths", code)
        // Pitest refuses a plain "*", so it gets the names of the classes.
        val wanted = classes.get().split(",").map { Regex(it.trim().replace("*", ".*")) }
        val names = code.walk().filter { it.extension == "class" && '$' !in it.name }
            .filter { file -> wanted.any { it.matches(file.nameWithoutExtension) } }
            .map { it.relativeTo(code).invariantSeparatorsPath.removeSuffix(".class").replace('/', '.') }.toList()
        check(names.isNotEmpty()) { "No class matches ${classes.get()}" }
        args("--targetClasses", names.joinToString(",") { "$it,$it$*" })
        // Robolectric loads the code of the UI tests a second time, where Pitest cannot change it.
        args("--excludedTestClasses", "*UiTest")
        args("--targetTests", "*Test", "--sourceDirs", shared.file("src/commonMain/kotlin"))
        args("--threads", (Runtime.getRuntime().availableProcessors() / 2).coerceAtLeast(1))
        args("--reportDir", report, "--outputFormats", "HTML,XML", "--timestampedReports", "false")
        // Calls that the compiler adds.
        args("--avoidCallsTo", "kotlin.jvm.internal,kotlin.ResultKt,androidx.compose.runtime")
        val log = report.file("pitest.log").asFile
        log.parentFile.mkdirs()
        log.outputStream().let {
            standardOutput = it
            errorOutput = it
        }
        isIgnoreExitValue = true
    }
    doLast {
        check(executionResult.get().exitValue == 0) { "Pitest failed, see ${report.file("pitest.log")}" }
        // Changes to code that no test runs are left out: that code is in the CRAP report.
        // So are lines behind the end of a file, which stand for inline functions of other files.
        fun Element.text(tag: String) = all(tag).first().textContent
        val lengths = sources.groupBy({ it.name }, { it.readLines().size }).mapValues { it.value.max() }
        val mutations = parseXml(report.file("mutations.xml").asFile).all("mutation")
            .filter { it.text("lineNumber").toInt() <= (lengths[it.text("sourceFile")] ?: 0) }
            .groupBy { it.getAttribute("status") }
        val survivors = mutations["SURVIVED"].orEmpty()
        survivors.map { "${it.text("sourceFile")}:${it.text("lineNumber").padStart(4)}  ${it.text("description")}" }
            .sorted().forEach(::println)
        val tested = mutations.filterKeys { it != "NO_COVERAGE" }.values.sumOf { it.size }
        println(
            "${survivors.size} of $tested changes to tested code went unnoticed. Details: ${report.file("index.html")}"
        )
    }
}
