// Screenshot gallery. Apply in the UI module:  apply(from = rootProject.file("gradle/screenshot-gallery.gradle.kts"))
// - Points tests at docs/screenshots (system property "screenshots.dir"): baselines live there, committed.
// - Task screenshotGallery: docs/screenshots/index.html (tree by module/package, all combos per composable)
//   + one navigable _combos/<combo>.html per display combo,
//   and AI review contact sheets (12 shots, <=1500px each) in build/screenshot-sheets.
// - Tasks recordScreenshots / verifyScreenshots: stable entry points over the flavored Roborazzi tasks.
//   Flavored module: set the variant before applying this script, e.g.
//   extra["screenshots.variant"] = "FreeDebug"   (default "Debug" -> recordRoborazziDebug).
// - -PskipScreenshots on any test task excludes the screenshot tests (unit tests only).
import java.awt.Color
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import javax.imageio.ImageIO

val shotsDir: File = rootProject.file("docs/screenshots")
val sheetsDir: File = layout.buildDirectory.dir("screenshot-sheets").get().asFile

tasks.withType<Test>().configureEach {
    systemProperty("screenshots.dir", shotsDir.absolutePath)
    // Robolectric x every preview x combo outgrows Gradle's 512m test-JVM default (OOM: Java heap space).
    maxHeapSize = "4g"
    // -PskipScreenshots: plain unit tests only (the screenshot matrix is slow).
    if (project.hasProperty("skipScreenshots")) filter { excludeTestsMatching("*.screenshots.*") }
}

val screenshotVariant: String = findProperty("screenshots.variant") as String? ?: "Debug"

tasks.register("recordScreenshots") {
    group = "verification"
    description = "Records golden screenshots for every @Preview x combo into docs/screenshots, then rebuilds the gallery."
    dependsOn("recordRoborazzi$screenshotVariant")
    finalizedBy("screenshotGallery")
}

tasks.register("verifyScreenshots") {
    group = "verification"
    description = "Fails if any @Preview x combo differs from its golden in docs/screenshots."
    dependsOn("verifyRoborazzi$screenshotVariant")
}

// Per-module tasks: recordScreenshots<Module> / verifyScreenshots<Module>, one pair per preview module.
// Set before applying this script: extra["screenshots.modules"] = mapOf("Insights" to "com.example.insights", ...)
// Each narrows the scan to that module's package (system property "screenshots.packages").
@Suppress("UNCHECKED_CAST")
val screenshotModules: Map<String, String> = findProperty("screenshots.modules") as Map<String, String>? ?: emptyMap()

screenshotModules.forEach { (module, pkg) ->
    tasks.register("recordScreenshots$module") {
        group = "verification"
        description = "Records golden screenshots for $module's previews ($pkg), then rebuilds the gallery."
        dependsOn("recordRoborazzi$screenshotVariant")
        finalizedBy("screenshotGallery")
    }
    tasks.register("verifyScreenshots$module") {
        group = "verification"
        description = "Verifies $module's previews ($pkg) against their goldens."
        dependsOn("verifyRoborazzi$screenshotVariant")
    }
}

gradle.taskGraph.whenReady {
    val picked = screenshotModules.filterKeys { m ->
        hasTask("${project.path}:recordScreenshots$m") || hasTask("${project.path}:verifyScreenshots$m")
    }.values
    if (picked.isNotEmpty()) {
        tasks.withType<Test>().configureEach { systemProperty("screenshots.packages", picked.joinToString(",")) }
    }
}

tasks.register("screenshotGallery") {
    group = "verification"
    description = "Writes docs/screenshots HTML gallery and build/screenshot-sheets from recorded screenshots."
    notCompatibleWithConfigurationCache("Script-plugin task; cheap, always reruns.")
    doLast {
        System.setProperty("java.awt.headless", "true")
        // Layout: <module>/<package as folders>/<Composable>/<combo>.png (see ScreenshotMatrixTest.shotName).
        val shots = shotsDir.walkTopDown().filter { it.isFile && it.extension == "png" }
            .map { it.relativeTo(shotsDir).invariantSeparatorsPath }
            .filter { path -> path.count { it == '/' } >= 3 } // ignores files left from an older flat layout
            .toList()
        check(shots.isNotEmpty()) { "No screenshots in $shotsDir. Run recordScreenshots first." }
        val byComposable = shots.groupBy({ it.substringBeforeLast('/') }, { it.substringAfterLast('/').removeSuffix(".png") })
            .toSortedMap()
        val combos = byComposable.values.flatten().distinct().sorted()
        sheetsDir.deleteRecursively()
        sheetsDir.mkdirs()
        val comboDir = File(shotsDir, "_combos").apply { mkdirs() }
        combos.forEach { combo ->
            val names = byComposable.filterValues { combo in it }.keys.toList()
            File(comboDir, "$combo.html").writeText(comboPage(combo, combos, names))
            names.map { File(shotsDir, "$it/$combo.png") to it }.chunked(12)
                .forEachIndexed { n, chunk -> contactSheet(chunk, File(sheetsDir, "$combo-${n + 1}.png")) }
        }
        File(shotsDir, "index.html").writeText(homePage(byComposable, combos))
        println("Gallery: ${File(shotsDir, "index.html")}\nSheets:  $sheetsDir (${sheetsDir.list()?.size ?: 0})")
    }
}

/** Grid of up to 12 downscaled shots with captions, sized for one cheap AI image read. */
fun contactSheet(shots: List<Pair<File, String>>, out: File) {
    val imgs = shots.map { ImageIO.read(it.first) }
    val aspect = imgs.map { it.height.toDouble() / it.width }.sorted()[imgs.size / 2]
    val cols = if (aspect > 1.3) 6 else 4
    val cellW = 1500 / cols
    val cellH = (cellW * aspect).toInt() + 20
    val rows = (imgs.size + cols - 1) / cols
    val sheet = BufferedImage(cols * cellW, rows * cellH, BufferedImage.TYPE_INT_RGB)
    val g = sheet.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
    g.color = Color.WHITE
    g.fillRect(0, 0, sheet.width, sheet.height)
    imgs.forEachIndexed { i, img ->
        val x = i % cols * cellW
        val y = i / cols * cellH
        val s = minOf((cellW - 4.0) / img.width, (cellH - 20.0) / img.height)
        g.drawImage(img, x + 2, y + 18, (img.width * s).toInt(), (img.height * s).toInt(), null)
        g.color = Color.BLACK
        g.drawString(shots[i].second.takeLast(34), x + 4, y + 13)
    }
    g.dispose()
    ImageIO.write(sheet, "png", out)
}

/** Tree by module/package; each composable shows every combo side by side. */
fun homePage(byComposable: Map<String, List<String>>, combos: List<String>): String = """<!doctype html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Screenshots</title>
<style>
body{font:14px system-ui,sans-serif;margin:1rem}
summary{font-weight:600;cursor:pointer;padding:.3rem 0;overflow-wrap:anywhere}
section{margin:.5rem 0 1.5rem 1rem}
h3{margin:.3rem 0;font-size:1rem}
.row{display:flex;gap:10px;overflow-x:auto;padding-bottom:6px}
figure{margin:0;flex:none;text-align:center}
figure img{height:320px;box-shadow:0 0 0 1px #8886}
figcaption a{color:inherit;font-size:12px}
nav a{margin-right:.8rem}
@media (prefers-color-scheme:dark){body{background:#111;color:#eee}}
</style></head><body>
<h1>Screenshots</h1>
<p>${byComposable.size} composables, ${byComposable.values.sumOf { it.size }} shots, ${combos.size} display combos.</p>
<nav>Per-combo view: ${combos.joinToString(" ") { "<a href=\"_combos/$it.html\">$it</a>" }}</nav>
${byComposable.entries.groupBy { it.key.substringBeforeLast('/') }.entries.joinToString("\n") { (pkg, items) ->
    "<details open><summary>$pkg</summary>" + items.joinToString("") { (path, shotCombos) ->
        "<section id=\"$path\"><h3>${path.substringAfterLast('/')}</h3><div class=\"row\">" +
            combos.filter { it in shotCombos }.joinToString("") { c ->
                "<figure><img loading=\"lazy\" src=\"$path/$c.png\" alt=\"${path.substringAfterLast('/')} ($c)\">" +
                    "<figcaption><a href=\"_combos/$c.html#$path\">$c</a></figcaption></figure>"
            } + "</div></section>"
    } + "</details>"
}}
</body></html>
"""

fun comboPage(combo: String, combos: List<String>, names: List<String>): String = """<!doctype html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>$combo · screenshots</title>
<style>
body{margin:0;font:14px system-ui,sans-serif;display:grid;grid-template-columns:260px 1fr;height:100vh}
nav{overflow:auto;border-right:1px solid #8884;padding:8px;display:flex;flex-direction:column;gap:6px}
nav select,nav input{font:inherit;padding:4px}
#list a{display:block;padding:4px 6px;color:inherit;text-decoration:none;border-radius:4px;overflow-wrap:anywhere}
#list a[aria-current]{background:#1a73e8;color:#fff}
main{display:flex;flex-direction:column;align-items:center;overflow:auto;padding:12px;gap:8px}
main h1{font-size:1rem;margin:0}
img{max-height:82vh;max-width:100%;box-shadow:0 0 0 1px #8886}
button{font:inherit;padding:2px 10px}
@media (prefers-color-scheme:dark){body{background:#111;color:#eee}}
@media (max-width:700px){body{grid-template-columns:1fr;grid-template-rows:auto 1fr}nav{max-height:35vh}}
</style></head><body>
<nav>
<a href="../index.html">← All screens</a>
<select id="combo" aria-label="Display combo">${combos.joinToString("") { "<option${if (it == combo) " selected" else ""}>$it</option>" }}</select>
<input id="q" type="search" placeholder="Filter screens" aria-label="Filter screens">
<div id="list"></div>
</nav>
<main>
<div><button id="prev" aria-label="Previous screen">◀</button> <span id="pos"></span> <button id="next" aria-label="Next screen">▶</button></div>
<h1 id="t"></h1><img id="img" alt="">
<p><small>← → keys to move. The combo switcher keeps the current screen.</small></p>
</main>
<script>
const S=[${names.joinToString(",") { "\"$it\"" }}];
const el=id=>document.getElementById(id),list=el("list"),q=el("q");
let i=0;
S.forEach((n,k)=>{const a=document.createElement("a");a.href="#"+n;a.textContent=n;a.onclick=e=>{e.preventDefault();show(k)};list.append(a)});
function show(k){
  if(!S.length)return;
  i=(k+S.length)%S.length;const n=S[i];
  el("img").src="../"+n+"/$combo.png";el("img").alt=n+" ($combo)";el("t").textContent=n;el("pos").textContent=(i+1)+" / "+S.length;
  [...list.children].forEach((a,j)=>j===i?a.setAttribute("aria-current","page"):a.removeAttribute("aria-current"));
  list.children[i].scrollIntoView({block:"nearest"});history.replaceState(null,"","#"+n);
}
q.oninput=()=>[...list.children].forEach(a=>a.hidden=!a.textContent.toLowerCase().includes(q.value.toLowerCase()));
el("prev").onclick=()=>show(i-1);el("next").onclick=()=>show(i+1);
addEventListener("keydown",e=>{if(e.target===q)return;if(e.key==="ArrowLeft")show(i-1);if(e.key==="ArrowRight")show(i+1)});
el("combo").onchange=e=>location.href=e.target.value+".html#"+(S[i]||"");
show(Math.max(0,S.indexOf(decodeURIComponent(location.hash.slice(1)))));
</script>
</body></html>
"""
