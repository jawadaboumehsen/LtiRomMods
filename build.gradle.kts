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
val defaultPython = if (System.getProperty("os.name").startsWith("Windows")) "python" else "python3"
val modZipPython = providers.gradleProperty("modZipPython").getOrElse(defaultPython)

// Keep shared Samsung packages on their own classpath so the pinned Astra CI SDK can still build main.
val samsungAndroid16 by sourceSets.creating {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
}
configurations[samsungAndroid16.implementationConfigurationName].extendsFrom(configurations["implementation"])
configurations[samsungAndroid16.runtimeOnlyConfigurationName].extendsFrom(configurations["runtimeOnly"])

val samsungAndroid16ZipDirectory = layout.buildDirectory.dir("samsung-android-16-mods")
val writeSamsungAndroid16Zips = tasks.register<JavaExec>("writeSamsungAndroid16Zips") {
    classpath = samsungAndroid16.runtimeClasspath
    mainClass.set("io.ltirom.mods.SamsungAndroid16ModsKt")
    args("package", projectDir.absolutePath, samsungAndroid16ZipDirectory.get().asFile.absolutePath)
}

tasks.register<Exec>("packageSamsungAndroid16Mods") {
    group = "mods"
    description = "Builds the shared Samsung Android 16 mod ZIPs"
    dependsOn(writeSamsungAndroid16Zips)
    executable = modZipPython
    args("scripts/organize-mod-zips.py", samsungAndroid16ZipDirectory.get().asFile.absolutePath)
}

tasks.register<JavaExec>("checkSamsungAndroid16Mods") {
    group = "mods"
    description = "Checks shared Samsung Android 16 mods against decoded stock APKs (-Pdecoded) and firmware (-Ptree)"
    classpath = samsungAndroid16.runtimeClasspath
    mainClass.set("io.ltirom.mods.SamsungAndroid16ModsKt")
    val decoded = providers.gradleProperty("decoded")
    val tree = providers.gradleProperty("tree")
    argumentProviders.add(
        CommandLineArgumentProvider { listOf("check", projectDir.absolutePath, decoded.get(), tree.get()) },
    )
}

tasks.register<JavaExec>("checkSamsungAndroid16P3sMods") {
    group = "mods"
    description = "Checks p3s-specific Samsung Android 16 patches against decoded APKs (-Pdecoded) and firmware (-Ptree)"
    classpath = samsungAndroid16.runtimeClasspath
    mainClass.set("io.ltirom.mods.SamsungAndroid16ModsKt")
    val decoded = providers.gradleProperty("decoded")
    val tree = providers.gradleProperty("tree")
    argumentProviders.add(
        CommandLineArgumentProvider { listOf("check-p3s", projectDir.absolutePath, decoded.get(), tree.get()) },
    )
}

tasks.register<JavaExec>("checkSamsungAndroid16Libraries") {
    group = "mods"
    description = "Checks stock Samsung audio libraries and wrappers (-Ptree)"
    classpath = samsungAndroid16.runtimeClasspath
    mainClass.set("io.ltirom.mods.SamsungAndroid16ModsKt")
    val tree = providers.gradleProperty("tree")
    argumentProviders.add(CommandLineArgumentProvider { listOf("check-libraries", projectDir.absolutePath, tree.get()) })
}

tasks.register<JavaExec>("packageSamsungAndroid16AudioRepair") {
    group = "mods"
    description = "Packages stock Samsung audio replacements for a specific working tree (-Ptree and -PworkingTree)"
    classpath = samsungAndroid16.runtimeClasspath
    mainClass.set("io.ltirom.mods.SamsungAndroid16ModsKt")
    val stock = providers.gradleProperty("tree")
    val working = providers.gradleProperty("workingTree")
    val output = layout.buildDirectory.dir("samsung-android-16-audio-repair/samsung/android-16/generic")
    argumentProviders.add(
        CommandLineArgumentProvider {
            listOf("package-audio-repair", projectDir.absolutePath, stock.get(), working.get(), output.get().asFile.absolutePath)
        },
    )
}

tasks.register<JavaExec>("packageSamsungAndroid16BootAnimation") {
    group = "mods"
    description = "Builds the stock-matched UN1CA boot animation from local files (-Ptree and -PanimationSource)"
    classpath = samsungAndroid16.runtimeClasspath
    mainClass.set("io.ltirom.mods.SamsungAndroid16ModsKt")
    val stock = providers.gradleProperty("tree")
    val animation = providers.gradleProperty("animationSource")
    val output = layout.buildDirectory.dir("samsung-android-16-boot-animation/samsung/android-16/generic")
    argumentProviders.add(
        CommandLineArgumentProvider {
            listOf("package-boot-animation", projectDir.absolutePath, stock.get(), animation.get(), output.get().asFile.absolutePath)
        },
    )
}

tasks.register<JavaExec>("packageSamsungAndroid16BootSound") {
    group = "mods"
    description = "Builds the SM-G990E boot-sound mod from local UN1CA assets (-Ptree and -PsoundSource)"
    classpath = samsungAndroid16.runtimeClasspath
    mainClass.set("io.ltirom.mods.SamsungAndroid16ModsKt")
    val stock = providers.gradleProperty("tree")
    val sound = providers.gradleProperty("soundSource")
    val output = layout.buildDirectory.dir("samsung-android-16-boot-sound/samsung/android-16/generic")
    argumentProviders.add(
        CommandLineArgumentProvider {
            listOf("package-boot-sound", projectDir.absolutePath, stock.get(), sound.get(), output.get().asFile.absolutePath)
        },
    )
}

tasks.register<JavaExec>("packageSamsungAndroid16StockConfigRepair") {
    group = "mods"
    description = "Packages stock Samsung feature and ALSA replacements (-Ptree and -PworkingTree)"
    classpath = samsungAndroid16.runtimeClasspath
    mainClass.set("io.ltirom.mods.SamsungAndroid16ModsKt")
    val stock = providers.gradleProperty("tree")
    val working = providers.gradleProperty("workingTree")
    val output = layout.buildDirectory.dir("samsung-android-16-config-repair/samsung/android-16/generic")
    argumentProviders.add(
        CommandLineArgumentProvider {
            listOf(
                "package-stock-config-repair", projectDir.absolutePath, stock.get(), working.get(),
                output.get().asFile.absolutePath,
            )
        },
    )
}

tasks.register<JavaExec>("packageSamsungAndroid16StockHardwareRepair") {
    group = "mods"
    description = "Packages stock r9s device-health libraries and product overlays (-Ptree and -PworkingTree)"
    classpath = samsungAndroid16.runtimeClasspath
    mainClass.set("io.ltirom.mods.SamsungAndroid16ModsKt")
    val stock = providers.gradleProperty("tree")
    val working = providers.gradleProperty("workingTree")
    val output = layout.buildDirectory.dir("samsung-android-16-hardware-repair/samsung/android-16/generic")
    argumentProviders.add(
        CommandLineArgumentProvider {
            listOf(
                "package-stock-hardware-repair", projectDir.absolutePath, stock.get(), working.get(),
                output.get().asFile.absolutePath,
            )
        },
    )
}

tasks.register<JavaExec>("packageSamsungAndroid16StockBluetoothRepair") {
    group = "mods"
    description = "Packages stock r9s vendor Bluetooth A2DP sink libraries (-Ptree and -PworkingTree)"
    classpath = samsungAndroid16.runtimeClasspath
    mainClass.set("io.ltirom.mods.SamsungAndroid16ModsKt")
    val stock = providers.gradleProperty("tree")
    val working = providers.gradleProperty("workingTree")
    val output = layout.buildDirectory.dir("samsung-android-16-bluetooth-repair/samsung/android-16/generic")
    argumentProviders.add(
        CommandLineArgumentProvider {
            listOf(
                "package-stock-bluetooth-repair", projectDir.absolutePath, stock.get(), working.get(),
                output.get().asFile.absolutePath,
            )
        },
    )
}

tasks.register<JavaExec>("packageSamsungAndroid16StockBluetoothApexRepair") {
    group = "mods"
    description = "Packages the verified stock Bluetooth APEX and ART files (-Ptree and -PworkingTree)"
    classpath = samsungAndroid16.runtimeClasspath
    mainClass.set("io.ltirom.mods.SamsungAndroid16ModsKt")
    val stock = providers.gradleProperty("tree")
    val working = providers.gradleProperty("workingTree")
    val output = layout.buildDirectory.dir("samsung-android-16-bluetooth-apex-repair/samsung/android-16/generic")
    argumentProviders.add(
        CommandLineArgumentProvider {
            listOf(
                "package-stock-bluetooth-apex-repair", projectDir.absolutePath, stock.get(), working.get(),
                output.get().asFile.absolutePath,
            )
        },
    )
}

tasks.register<JavaExec>("packageSamsungAndroid16StockBatteryHealthRepair") {
    group = "mods"
    description = "Packages the verified stock Samsung battery-health APK (-Ptree and -PworkingTree)"
    classpath = samsungAndroid16.runtimeClasspath
    mainClass.set("io.ltirom.mods.SamsungAndroid16ModsKt")
    val stock = providers.gradleProperty("tree")
    val working = providers.gradleProperty("workingTree")
    val output = layout.buildDirectory.dir("samsung-android-16-battery-health-repair/samsung/android-16/generic")
    argumentProviders.add(
        CommandLineArgumentProvider {
            listOf(
                "package-stock-battery-health-repair", projectDir.absolutePath, stock.get(), working.get(),
                output.get().asFile.absolutePath,
            )
        },
    )
}

val writeModZips = tasks.register<JavaExec>("writeModZips") {
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("io.ltirom.mods.MainKt")
    args(projectDir.absolutePath, modZipDirectory.get().asFile.absolutePath)
}

tasks.register<Exec>("packageMods") {
    group = "mods"
    description = "Packages mods and groups the ZIPs by vendor, Android version, and device"
    dependsOn(writeModZips)
    executable = modZipPython
    args("scripts/organize-mod-zips.py", modZipDirectory.get().asFile.absolutePath)
}

tasks.register<Exec>("generateMarketplaceIndex") {
    group = "mods"
    description = "Generates build/marketplace-index.json from all packaged suites"
    dependsOn("packageMods", "packageP3sMods", "packageSamsungAndroid16Mods")
    executable = modZipPython
    val baseUrl = providers.gradleProperty("indexBaseUrl").orElse("")
    args(
        listOf(
            "scripts/ci/generate-marketplace-index.py",
            "build/mods",
            "build/p3s-mods",
            "build/samsung-android-16-mods",
            "--output",
            "build/marketplace-index.json",
        ) + baseUrl.get().takeIf { it.isNotBlank() }?.let { listOf("--base-url", it) }.orEmpty(),
    )
}

val p3sZipDirectory = layout.buildDirectory.dir("p3s-mods")
val writeP3sModZip = tasks.register<JavaExec>("writeP3sModZip") {
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("io.ltirom.mods.MainKt")
    args("p3s", projectDir.absolutePath, p3sZipDirectory.get().asFile.absolutePath)
}

tasks.register<Exec>("packageP3sMods") {
    group = "mods"
    description = "Builds the Galaxy S21 Ultra p3s mod ZIPs"
    dependsOn(writeP3sModZip)
    executable = modZipPython
    args("scripts/organize-mod-zips.py", p3sZipDirectory.get().asFile.absolutePath)
}

tasks.register<JavaExec>("checkP3sMods") {
    group = "mods"
    description = "Checks p3s mods against decoded stock APK/JARs (-Pdecoded) and partition trees (-Ptree)"
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("io.ltirom.mods.MainKt")
    val decoded = providers.gradleProperty("decoded")
    val tree = providers.gradleProperty("tree")
    argumentProviders.add(
        CommandLineArgumentProvider { listOf("check-p3s", projectDir.absolutePath, decoded.get(), tree.get()) },
    )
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
