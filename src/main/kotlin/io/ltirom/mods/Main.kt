package io.ltirom.mods

import org.ide.lti.core.model.plugin.DependencyRef
import org.ide.lti.core.model.plugin.PluginManifest
import org.ide.lti.core.model.plugin.PluginPlanTemplate
import org.ide.lti.sdk.patchmod.ModCheck
import org.ide.lti.sdk.patchmod.PackageWriter
import org.ide.lti.sdk.patchmod.RomModScope
import org.ide.lti.sdk.patchmod.hooks.HookCompiler
import org.ide.lti.sdk.patchmod.romMod
import java.io.File
import kotlin.system.exitProcess

const val PUBLISHER: String = "io.ltirom"
const val DEVICE: String = "PQ84P01"
const val VERIFIED_FIRMWARE: String = "REDMAGICOS10.5.15_NP05J_GB"

/** One mod: its plan, and where each packaged `assets/…` file comes from (under the project). */
class Mod(
    val template: PluginPlanTemplate,
    val displayName: String,
    val description: String,
    val assets: Map<String, String> = emptyMap(),
    val dependsOn: List<String> = emptyList(),
)

/** Restrict the package to the RedMagic Android 15 Astra firmware that supplied the verified stock edit anchors. */
fun ltiMod(id: String, version: String = VERSION, block: RomModScope.() -> Unit): PluginPlanTemplate = romMod(PUBLISHER, id, version) {
    targetDevice("redmagic", "15", DEVICE, VERIFIED_FIRMWARE)
    block()
}

/** A source file of the project, under `files/` (new smali classes, added resources). */
fun File.text(path: String): String = resolve(path).readText()

/** Every mod, in the order they are meant to apply. */
fun mods(project: File): List<Mod> {
    val files = File(project, "files")
    return listOf(
        adbMod(),
        propertyOverridesMod(),
        selinuxMod(),
        logpersistMod(),
        miscsMod(),
        signatureMod(files),
        hmaMod(files),
        keyboxMod(files),
        nubiaGameAssistMod(files),
        pifMod(files),
        prophideMod(),
        settingsMod(files),
        updaterMod(files),
    )
}

/**
 * `packageMods <project dir> <out dir>`: writes `<out>/<publisher>-<id>-<version>.lti-mod.zip` per mod.
 * `check <project dir> <decoded dir> [work tree]`: [ModCheck] of every mod, in order: APK/JAR edits against a
 * decoded firmware, file operations against an assembled work tree (skipped without one).
 * `hooks <project dir> <firmware dir> [android.jar]`: compiles the `.java` files under
 * `hooks/<mod>/<component>/<smali dir>` into the same folders under `files/`, against the firmware's own
 * `<firmware dir>/<component>` files.
 */
fun main(args: Array<String>) {
    if (args.firstOrNull() == "p3s") {
        return writePackages(File(args[1]), File(args[2]), p3sMods())
    }
    if (args.firstOrNull() in setOf("check", "check-p3s")) {
        val project = File(args[1])
        val selected = if (args[0] == "check-p3s") p3sMods() else mods(project)
        return check(project, selected, File(args[2]), args.getOrNull(3)?.let(::File))
    }
    if (args.firstOrNull() == "hooks") return hooks(
        File(args[1]), File(args[2]), args.getOrNull(3)?.takeIf { it.isNotEmpty() }?.let(::File),
        args.getOrNull(4)?.let(::File),
    )
    val project = File(args[0])
    writePackages(project, File(args[1]), mods(project))
}

fun writePackages(project: File, out: File, allMods: List<Mod>) {
    out.mkdirs()
    allMods.forEach { mod ->
        val t = mod.template
        val zip = File(out, "${t.publisher}-${t.id}-${t.version}.lti-mod.zip")
        val manifest = PackageWriter.writePackage(
            manifest = PluginManifest(
                sdkApiRange = "1.x",
                publisher = t.publisher,
                id = t.id,
                version = t.version,
                displayName = mod.displayName,
                license = "MPL-2.0",
                compatibleTargets = emptyList(), // the plan's compatibleWith(…) devices
                dependencies = mod.dependsOn.map { id ->
                    val dependency = allMods.single { it.template.id == id }.template
                    DependencyRef(dependency.publisher, id, dependency.version)
                },
            ),
            template = t,
            readme = "# ${mod.displayName}\n\n${mod.description}\n",
            license = "Mozilla Public License 2.0 (https://mozilla.org/MPL/2.0/)\n",
            assets = mod.assets.mapValues { (_, source) -> File(project, source).toPath() },
            out = zip.toPath(),
        )
        println("${zip.name}: ${t.operations.size} operations, ${manifest.payloads.size} assets")
    }
}

fun check(project: File, all: List<Mod>, decoded: File, tree: File?) {
    val checks = ModCheck.check(
        all.map { it.template },
        tree = tree,
        assetExists = { template, asset ->
            all.first { it.template.id == template.id }.assets[asset.path]?.let { File(project, it).isFile } == true
        },
        decoded = { target -> File(decoded, target.relativePath.substringAfterLast('/')).takeIf { it.isDirectory } },
    )
    checks.forEach { c ->
        val mark = if (c.failed) "FAIL " else if (c.notChecked) "skip " else "ok   "
        println("$mark${c.mod}: ${c.changed}  ${c.failure.orEmpty()}")
    }
    val failed = checks.count { it.failed }
    val skipped = checks.count { it.notChecked }
    val applied = checks.size - failed - skipped
    println(if (failed == 0) "All $applied edits apply ($skipped not checked)" else "$failed of ${checks.size} do not apply")
    if (failed > 0 || skipped > 0 || applied == 0) exitProcess(1)
}

/** [androidJar]: the SDK's android.jar, for libraries the firmware keeps outside its framework (org.xmlpull). */
private fun hooks(project: File, firmware: File, androidJar: File?, generated: File?) {
    val hooks = File(project, "hooks")
    // hooks/<mod>/<component>/<smali dir>: three levels down.
    val roots = hooks.listFiles().orEmpty().flatMap { it.listFiles().orEmpty().toList() }
        .flatMap { it.listFiles().orEmpty().toList() }.filter { it.isDirectory }
        .map { HookCompiler.Root(it, File(generated ?: File(project, "files"), it.relativeTo(hooks).invariantSeparatorsPath)) }
    val components = roots.map { it.sources.parentFile.name }.distinct()
    val firmwareFiles = components.map { File(firmware, it) }.filter { it.isFile }
    // Hooks for an app also use the framework's classes.
    val classpath = (firmwareFiles + File(firmware, "framework.jar") + listOfNotNull(androidJar))
        .filter { it.isFile }.distinct()
    val problems = HookCompiler.compile(roots, classpath, File(project, "build/hooks"))
    problems.forEach { System.err.println("ERROR $it") }
    if (problems.isNotEmpty()) exitProcess(1)
    println("Compiled ${roots.size} hook folder(s) against ${classpath.map { it.name }}")
}
