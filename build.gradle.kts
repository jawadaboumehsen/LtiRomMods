// LtiRom's own patches and mods, written with the patch-mod SDK. `./gradlew packageMods` writes one
// .lti-mod.zip per mod to build/mods/ and its compatibility subfolders.
plugins {
    kotlin("jvm") version "2.4.10"
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation("org.ide.lti:patch-mod-sdk:1.0.0-SNAPSHOT")
    implementation("org.ide.lti:patch-mod-hooks:1.0.0-SNAPSHOT")
}

val modZipDirectory = layout.buildDirectory.dir("mods")
val writeModZips = tasks.register<JavaExec>("writeModZips") {
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("io.ltirom.mods.MainKt")
    args(projectDir.absolutePath, modZipDirectory.get().asFile.absolutePath)
}

tasks.register<Exec>("packageMods") {
    group = "mods"
    description = "Packages mods and groups the ZIPs by vendor, Android version, and device"
    dependsOn(writeModZips)
    val defaultPython = if (System.getProperty("os.name").startsWith("Windows")) "python" else "python3"
    executable = providers.gradleProperty("modZipPython").getOrElse(defaultPython)
    args("scripts/organize-mod-zips.py", modZipDirectory.get().asFile.absolutePath)
}

// `./gradlew checkMods -Pdecoded=<dir> [-Ptree=<work dir>]`: applies every mod's edits, in order, in memory, without
// building anything: APK/JAR edits to a firmware decoded with `apktool d` into <dir>/<component file name>/
// (services.jar, framework.jar, …), and file operations (copy, replace, delete, property and text patches) to an
// assembled work tree (a folder per partition: run the Studio through Assemble, then use that workspace's work/).
tasks.register<JavaExec>("checkMods") {
    group = "mods"
    description = "Checks every mod's edits against a decoded firmware (-Pdecoded) and a work tree (-Ptree)"
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("io.ltirom.mods.MainKt")
    val decoded = providers.gradleProperty("decoded")
    val tree = providers.gradleProperty("tree")
    argumentProviders.add(
        CommandLineArgumentProvider { listOfNotNull("check", projectDir.absolutePath, decoded.get(), tree.orNull) },
    )
}

// `./gradlew compileHooks -Pfirmware=<dir>`: compiles the Java hook classes under hooks/<mod>/<component>/<smali dir>/
// into files/ (the smali the mods add), against the firmware's own <dir>/<component> files (framework.jar, …).
tasks.register<JavaExec>("compileHooks") {
    group = "mods"
    description = "Compiles hooks/**/*.java into files/**/*.smali against a firmware (-Pfirmware=<dir>)"
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("io.ltirom.mods.MainKt")
    val firmware = providers.gradleProperty("firmware")
    // The SDK's android.jar (org.xmlpull and other libraries a firmware keeps outside framework.jar).
    val androidJar = providers.gradleProperty("androidJar")
    val hookOutput = providers.gradleProperty("hookOutput")
    argumentProviders.add(
        CommandLineArgumentProvider {
            listOf("hooks", projectDir.absolutePath, firmware.get(), androidJar.orNull.orEmpty()) +
                listOfNotNull(hookOutput.orNull)
        },
    )
}
