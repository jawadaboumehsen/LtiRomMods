package io.ltirom.mods

import org.ide.lti.core.model.plugin.FileMetadata
import org.ide.lti.sdk.patchmod.NativeLibraryAbi
import org.ide.lti.sdk.patchmod.ModCheck
import org.ide.lti.sdk.patchmod.OperationsScope
import org.ide.lti.sdk.patchmod.Partition
import org.ide.lti.sdk.patchmod.SamsungAndroid16Target
import org.ide.lti.sdk.patchmod.literal
import org.ide.lti.sdk.patchmod.nativeLibraryAbi
import org.ide.lti.sdk.patchmod.nativeLibraryReplacementPreimage
import org.ide.lti.sdk.patchmod.romMod
import org.ide.lti.sdk.patchmod.samsungQmgDimensions
import java.io.File
import java.io.OutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.HexFormat

private val verifiedTarget = SamsungAndroid16Target.GALAXY_S21_FE_EXYNOS_THL

// Shared UN1CA tweaks validated on the Android 16 stock variant.
private fun samsungGeneralUiAndSetupMods() = listOf(
    sharedMod(
        "outdoor-mode",
        "Outdoor mode",
        "Shows Samsung's existing Outdoor mode control in Display settings.",
        edits = OperationsScope::outdoorModePatch,
    ),
    sharedMod(
        "multi-user",
        "Multiple users",
        "Enables Samsung's existing multi-user support with a default maximum of eight users.",
    ) {
        multiUserPatch(maximumRegister = "v1")
    },
    sharedMod(
        "static-carrier-labels",
        "Static carrier labels",
        "Ellipsizes long carrier labels on the lock screen and notification shade.",
        edits = OperationsScope::staticCarrierLabelPatch,
    ),
    sharedMod(
        "media-waveform",
        "Media waveform sampling",
        "Uses a 10-pixel sampling step for Samsung's media seek-bar waveform.",
        edits = OperationsScope::mediaWaveformPatch,
    ),
    sharedMod(
        "static-quick-panel-text",
        "Static Quick Panel text",
        "Ellipsizes long Quick Settings labels, carrier names, and notification shelf buttons.",
    ) {
        staticQuickPanelLayouts(samsungAndroid16 = true)
    },
    sharedMod(
        "network-speed",
        "Status bar network speed",
        "Makes Samsung's network speed switch available in Status bar settings.",
    ) {
        networkSpeedPatch(systemUiRegister = "v9", stringOpcode = "const-string")
    },
    sharedMod(
        "smart-view-tile",
        "Smart View tile visibility",
        "Enables Samsung's existing Quick Settings option to hide the Smart View tile.",
    ) {
        smartViewTilePatch(flagRegister = "v3")
    },
    sharedMod(
        "hide-remote-support",
        "Hide Remote support in Settings",
        "Removes the Remote support entry from the Settings homepage.",
        edits = OperationsScope::hideRemoteSupportPatch,
    ),
    sharedMod(
        "setup-navigation-choice",
        "Navigation style during setup",
        "Offers the existing navigation style choice in Samsung's initial setup flow.",
    ) {
        setupNavigationChoicePatch(sequenceClass = "LS2/f;", activityMethod = "f")
    },
    sharedMod(
        "setup-skip-recommended-apps",
        "Skip Recommended apps during setup",
        "Removes the optional Recommended apps screen from Samsung's default setup sequence.",
        edits = OperationsScope::skipRecommendedAppsPatch,
    ),
    sharedMod(
        "power-off-lock",
        "Power off lock",
        "Makes Samsung's Power off lock option available when a secure screen lock is configured.",
        edits = OperationsScope::powerOffLockPatch,
    ),
    sharedMod(
        "corerune-vendor-device",
        "CoreRune vendor device detection",
        "Uses Samsung's vendor model and codename for two framework feature checks in mixed system trees.",
    ) {
        apkJarPatch("corerune-vendor-device", Partition.SYSTEM, "system/framework/framework.jar") {
            method("Lcom/samsung/android/rune/CoreRune;", "<clinit>()V") {
                replace(
                    "const-string/jumbo v0, \"ro.product.device\"",
                    "const-string/jumbo v0, \"ro.product.vendor.device\"",
                )
                replace(
                    "const-string/jumbo v0, \"ro.product.model\"",
                    "const-string/jumbo v0, \"ro.product.vendor.model\"",
                )
            }
        }
    },
)

internal fun samsungGeneralMod(
    id: String,
    title: String,
    description: String,
    assets: Map<String, String> = emptyMap(),
    dependsOn: List<String> = emptyList(),
    version: String = "1.0.0",
    edits: OperationsScope.() -> Unit,
) = Mod(
    displayName = title,
    description = description,
    assets = assets,
    dependsOn = dependsOn,
    template = romMod(PUBLISHER, "samsung-a16-$id", version) {
        targetSamsungAndroid16General("essi", verifiedTarget)
        operations(edits)
    },
)

internal fun samsungPlatformExynos2100Mod(
    id: String,
    title: String,
    description: String,
    assets: Map<String, String> = emptyMap(),
    dependsOn: List<String> = emptyList(),
    version: String = "1.0.0",
    edits: OperationsScope.() -> Unit,
) = Mod(
    displayName = title,
    description = description,
    assets = assets,
    dependsOn = dependsOn,
    template = romMod(PUBLISHER, "samsung-a16-$id", version) {
        targetSamsungPlatform("exynos2100", androidVersion = "16", ssi = "essi", verifiedTarget)
        operations(edits)
    },
)

internal fun p3sAndroid16Mod(
    id: String,
    title: String,
    description: String,
    assets: Map<String, String> = emptyMap(),
    dependsOn: List<String> = emptyList(),
    version: String = "1.0.0",
    edits: OperationsScope.() -> Unit,
) = Mod(
    displayName = title,
    description = description,
    assets = assets,
    dependsOn = dependsOn,
    template = romMod(PUBLISHER, "p3s-a16-$id", version) {
        targetSamsungDevice("p3s", androidVersion = "16", platform = "exynos2100", ssi = "essi")
        operations(edits)
    },
)

private fun sharedMod(
    id: String,
    title: String,
    description: String,
    assets: Map<String, String> = emptyMap(),
    edits: OperationsScope.() -> Unit,
) = samsungGeneralMod(id, title, description, assets = assets, edits = edits)

private fun samsungAndroid16SharedAndPlatformMods(project: File): List<Mod> =
    samsungGeneralUiAndSetupMods() +
        samsungGeneralMods(File(project, "files")) +
        samsungGeneralPatches() +
        samsungExynos2100PlatformPatches()

private fun samsungAndroid16AllMods(project: File): List<Mod> =
    samsungAndroid16SharedAndPlatformMods(project) +
        p3sAndroid16Patches(project)

fun main(args: Array<String>) {
    val project = File(args[1])
    when (args[0]) {
        "package" -> writePackages(project, File(args[2]), samsungAndroid16AllMods(project))
        "check" -> {
            val tree = File(args[3])
            requireVerifiedStock(tree)
            check(project, samsungAndroid16SharedAndPlatformMods(project), File(args[2]), tree)
        }
        "check-p3s" -> {
            val tree = File(args[3])
            check(project, p3sAndroid16Patches(project), File(args[2]), tree)
        }
        "check-libraries" -> {
            val tree = File(args[2])
            requireVerifiedStock(tree)
            checkStockAudioLibraries(tree.resolve("system/system"))
        }
        "package-audio-repair" -> {
            val stock = File(args[2])
            requireVerifiedStock(stock)
            packageStockAudioRepair(stock, File(args[3]), File(args[4]))
        }
        "package-boot-animation" -> {
            val stock = File(args[2])
            requireVerifiedStock(stock)
            packageBootAnimation(stock, File(args[3]), File(args[4]))
        }
        "package-boot-sound" -> {
            val stock = File(args[2])
            requireVerifiedStock(stock)
            packageBootSound(stock, File(args[3]), File(args[4]))
        }
        "package-stock-config-repair" -> {
            val stock = File(args[2])
            requireVerifiedStock(stock)
            packageStockConfigRepair(stock, File(args[3]), File(args[4]))
        }
        "package-stock-hardware-repair" -> {
            val stock = File(args[2])
            requireVerifiedStock(stock)
            packageStockHardwareRepair(stock, File(args[3]), File(args[4]))
        }
        "package-stock-bluetooth-repair" -> {
            val stock = File(args[2])
            requireVerifiedStock(stock)
            packageStockBluetoothRepair(stock, File(args[3]), File(args[4]))
        }
        "package-stock-bluetooth-apex-repair" -> {
            val stock = File(args[2])
            requireVerifiedStock(stock)
            packageStockBluetoothApexRepair(stock, File(args[3]), File(args[4]))
        }
        "package-stock-battery-health-repair" -> {
            val stock = File(args[2])
            requireVerifiedStock(stock)
            packageStockBatteryHealthRepair(stock, File(args[3]), File(args[4]))
        }
        else -> error("Unknown Samsung Android 16 command: ${args[0]}")
    }
}

private fun requireVerifiedStock(tree: File) {
    val system = tree.resolve("system/system/build.prop").readLines()
    val vendor = tree.resolve("vendor/build.prop").readLines()
    require(
        "ro.product.system.brand=samsung" in system &&
            "ro.build.version.release=16" in system &&
            "ro.build.PDA=${verifiedTarget.firmware}" in system &&
            "ro.product.vendor.device=${verifiedTarget.codename}" in vendor,
    ) { "The stock tree must be Samsung Android 16 ${verifiedTarget.codename} / ${verifiedTarget.firmware}" }
}

private val stockAudioLibraries = mapOf("lib" to NativeLibraryAbi.ARM32, "lib64" to NativeLibraryAbi.ARM64)
    .flatMap { (directory, abi) ->
        listOf(
            "libaudiosaplus_sec_legacy.so",
            "lib_SoundAlive_play_plus_ver500.so",
            "libsamsungSoundbooster_plus_legacy.so",
            "lib_SoundBooster_ver1070.so",
        ).map { name -> "system/$directory/$name" to abi }
    } + listOf("libsapeextractor.so", "libsdffextractor.so", "libsdsfextractor.so").map { filename ->
        "system/lib64/extractors/$filename" to NativeLibraryAbi.ARM64
    }

private fun checkStockAudioLibraries(system: File) {
    for ((path, expected) in stockAudioLibraries) {
        require(nativeLibraryAbi(system.resolve(path.removePrefix("system/")).toPath()) == expected) {
            "$path requires $expected"
        }
        println("ok: $path ($expected)")
    }
}

private data class GuardedReplacement(
    val relativePath: String,
    val source: Path,
    val preimage: String,
    val partition: Partition = Partition.SYSTEM,
    val expectedSourceSha256: String? = null,
) {
    val assetPath: String
        get() = if (partition == Partition.SYSTEM) relativePath else "${partition.id}/$relativePath"
}

private fun packageStockAudioRepair(stock: File, working: File, out: File) {
    val replacements = nativeReplacements(stock, working, stockAudioLibraries)
    if (replacements.isEmpty()) {
        println("The working audio libraries already match stock. No repair ZIP needed.")
        return
    }

    packageGuardedReplacements(
        working, out, replacements,
        id = "stock-audio-repair",
        title = "Stock Samsung audio library repair",
        description = "Restores verified stock audio libraries over the exact working copies used to create this package.",
    )
}

private fun nativeReplacements(
    stock: File,
    working: File,
    libraries: List<Pair<String, NativeLibraryAbi>>,
    partition: Partition = Partition.SYSTEM,
): List<GuardedReplacement> {
    val stockPartition = stock.resolve(partition.id).toPath().toRealPath()
    val workingPartition = working.resolve(partition.id).toPath().toRealPath()
    return libraries.mapNotNull { (path, abi) ->
        val stockFile = partitionFile(stockPartition, path)
        val workingFile = partitionFile(workingPartition, path)
        nativeLibraryReplacementPreimage(stockFile, workingFile, abi)?.let {
            GuardedReplacement(path, stockFile, it, partition)
        }
    }
}

// UN1CA stock_blobs reconciles device features and ALSA data with the target firmware.
private val stockConfigFiles = listOf(
    "cocktailpanel",
    "cover",
    "cover.clearsideviewcover",
    "cover.sview",
    "motionrecognition_service",
    "pocketmode_level6",
    "sensorhub_level29",
).map { "system/etc/permissions/com.sec.feature.$it.xml" } + "system/usr/share/alsa/alsa.conf"

private fun packageStockConfigRepair(stock: File, working: File, out: File) {
    val replacements = stockFileReplacements(stock, working, Partition.SYSTEM, stockConfigFiles)
    if (replacements.isEmpty()) {
        println("The working configurations already match stock. No repair ZIP needed.")
        return
    }
    packageGuardedReplacements(
        working, out, replacements,
        id = "stock-config-repair",
        title = "Stock Samsung feature and ALSA repair",
        description = "Restores verified stock hardware feature declarations and ALSA configuration.",
    )
}

private fun stockFileReplacements(
    stock: File,
    working: File,
    partition: Partition,
    paths: List<String>,
    verifiedStockHashes: Map<String, String> = emptyMap(),
): List<GuardedReplacement> {
    val stockPartition = stock.resolve(partition.id).toPath().toRealPath()
    val workingPartition = working.resolve(partition.id).toPath().toRealPath()
    return paths.mapNotNull { path ->
        val stockFile = partitionFile(stockPartition, path)
        val workingFile = partitionFile(workingPartition, path)
        val stockHash = verifiedStockHashes[path]
        require(stockHash == null || fileSha256(stockFile) == stockHash) { "Unexpected stock SHA-256 for $path" }
        if (Files.mismatch(stockFile, workingFile) == -1L) return@mapNotNull null
        GuardedReplacement(path, stockFile, fileSha256(workingFile), partition, stockHash)
    }
}

private fun packageStockHardwareRepair(stock: File, working: File, out: File) {
    val libraries = listOf("lib" to NativeLibraryAbi.ARM32, "lib64" to NativeLibraryAbi.ARM64)
        .flatMap { (directory, abi) ->
            listOf("libcfms.ssrm.samsung.so", "libdevicehealth.ssrm.samsung.so").map { name ->
                "system/$directory/$name" to abi
            }
        }
    val overlays = listOf("framework-res", "SystemUI").map { "overlay/${it}__r9sxxx__auto_generated_rro_product.apk" }
    val libraryRepairs = nativeReplacements(stock, working, libraries)
    val overlayRepairs = stockFileReplacements(stock, working, Partition.PRODUCT, overlays)
    if (libraryRepairs.isEmpty() && overlayRepairs.isEmpty()) {
        println("The device-health libraries and product overlays already match stock. No repair ZIP needed.")
        return
    }
    if (libraryRepairs.isNotEmpty()) {
        packageGuardedReplacements(
            working, out, libraryRepairs,
            id = "stock-device-health-library-repair",
            title = "Stock Samsung device-health library repair",
            description = "Restores matching stock Samsung device-health libraries for ARM32 and ARM64.",
        )
    }
    if (overlayRepairs.isNotEmpty()) {
        packageGuardedReplacements(
            working, out, overlayRepairs,
            id = "stock-product-overlay-repair",
            title = "Stock Samsung product overlay repair",
            description = "Restores the original signed r9s product overlays for framework resources and SystemUI.",
        )
    }
}

private fun packageStockBluetoothRepair(stock: File, working: File, out: File) {
    val libraries = listOf("lib" to NativeLibraryAbi.ARM32, "lib64" to NativeLibraryAbi.ARM64)
        .flatMap { (directory, abi) ->
            listOf(
                "libbluetooth_a2dpsink_session.so",
                "vendor.samsung.hardware.bluetooth.a2dpsink@1.0.so",
                "hw/vendor.samsung.hardware.bluetooth.a2dpsink@1.0-impl.so",
            ).map { name -> "$directory/$name" to abi }
        }
    val replacements = nativeReplacements(stock, working, libraries, Partition.VENDOR)
    if (replacements.isEmpty()) {
        println("The working A2DP sink libraries already match stock. No repair ZIP needed.")
        return
    }
    packageGuardedReplacements(
        working, out, replacements,
        id = "stock-bluetooth-a2dp-repair",
        title = "Stock Samsung Bluetooth A2DP sink repair",
        description = "Restores matching stock Bluetooth A2DP sink session and vendor HAL libraries.",
    )
}

private fun packageStockBluetoothApexRepair(stock: File, working: File, out: File) {
    // The verified stock APEX and its matching ahead-of-time compiled service artifacts.
    val art = "system/framework/oat/arm64/apex@com.android.bt@javalib@service-bluetooth.jar@classes"
    val stockHashes = mapOf(
        "system/apex/com.android.bt.apex" to "b559c484351eb7072532642bba1ffd2bf90a12b335dae1f09bd87adec099950d",
        "$art.odex" to "9c28f737c46d9ef639a9aee7af03c031cbe30f0e9cd728d213707bd3855df790",
        "$art.vdex" to "3106ede9759e67f2e1fbc0f1ad8d616c35137193f2deb7f21e289f48bbad9627",
    )
    val replacements = stockFileReplacements(
        stock, working, Partition.SYSTEM, stockHashes.keys.toList(), verifiedStockHashes = stockHashes,
    )
    if (replacements.isEmpty()) {
        println("The Bluetooth APEX and service artifacts already match stock. No repair ZIP needed.")
        return
    }
    packageGuardedReplacements(
        working, out, replacements,
        id = "stock-bluetooth-apex-repair",
        title = "Stock Samsung Bluetooth APEX repair",
        description = "Restores the original Samsung Bluetooth APEX and matching stock ART files byte for byte.",
    )
}

// UN1CA stock_blobs restores target battery-health calibration data. On stock r9s the Samsung APK is the signed unit.
private fun packageStockBatteryHealthRepair(stock: File, working: File, out: File) {
    val sohApk = "system/priv-app/SohService/SohService.apk"
    val signedStockHash = "42ff5cc0307eb7a6b7229bf76aeee8255b6151c65f9a0586efaa9e6f2df5d3a6"
    val replacements = stockFileReplacements(
        stock, working, Partition.SYSTEM, listOf(sohApk), verifiedStockHashes = mapOf(sohApk to signedStockHash),
    )
    if (replacements.isEmpty()) {
        println("The battery-health APK already matches stock. No repair ZIP needed.")
        return
    }
    packageGuardedReplacements(
        working, out, replacements,
        id = "stock-battery-health-repair",
        title = "Stock Samsung battery-health repair",
        description = "Restores the original signed Samsung battery-health APK and its stock calibration data.",
    )
}

private fun partitionFile(partition: Path, relativePath: String): Path {
    val file = partition.resolve(relativePath).toRealPath()
    require(file.startsWith(partition) && Files.isRegularFile(file)) {
        "Expected a regular file inside its partition: $relativePath"
    }
    return file
}

private fun packageBootAnimation(stock: File, animationSource: File, out: File) {
    val media = stock.resolve("system/system/media")
    val dimensions = samsungQmgDimensions(media.resolve("bootsamsung.qmg").toPath())
    val resolution = "${dimensions.width}x${dimensions.height}"
    val candidates = animationSource.resolve(resolution)
    val replacements = listOf("bootsamsung.qmg", "bootsamsungloop.qmg", "shutdown.qmg").map { name ->
        val target = media.resolve(name).toPath()
        val source = candidates.resolve(name).toPath()
        require(samsungQmgDimensions(target) == dimensions && samsungQmgDimensions(source) == dimensions) {
            "$name must match the stock $resolution animation dimensions"
        }
        GuardedReplacement("system/media/$name", source, fileSha256(target))
    }
    packageGuardedReplacements(
        stock, out, replacements,
        id = "boot-animation",
        title = "UN1CA boot animation",
        description = "Replaces the verified stock boot and shutdown animations with local UN1CA $resolution assets.",
    )
}

private fun packageBootSound(stock: File, soundSource: File, out: File) {
    val initPath = "system/etc/init/powersnd.rc"
    val soundPath = "system/media/audio/ui/PowerOn.ogg"
    val assetPath = "assets/$soundPath"
    val stockInitHash = "fdeaadaf0a002e6a3c666e4064b58f258897139e84357b085deea910d1c6336e"
    val soundHash = "281c6d6e3e3ec76db8d9b0c96e9c361ba1f4a0bb6f004ee81dc0d7f67759af36"
    val system = stock.resolve("system")
    require(system.resolve("system/bin/samsungpowersoundplay").isFile) { "Stock Samsung boot-sound player is missing" }
    require(system.resolve("system/lib64/libsamsungpowersound.so").isFile) { "Stock Samsung boot-sound library is missing" }
    require(!system.resolve(soundPath).exists()) { "The stock firmware already has $soundPath" }

    val mod = sharedMod(
        "boot-sound",
        "UN1CA boot sound",
        "Adds the local UN1CA boot tone and starts the stock Samsung player when SurfaceFlinger signals readiness.",
        assets = mapOf(assetPath to soundPath),
    ) {
        textPatch(
            "start-stock-power-sound",
            Partition.SYSTEM,
            initPath,
            "on boot\nservice powersnd /system/bin/samsungpowersoundplay",
            literal(
                "on property:service.media.powersnd=1\n    start powersnd\n\n" +
                    "service powersnd /system/bin/samsungpowersoundplay",
            ),
            stockInitHash,
        )
        copy(
            "add-power-on-tone",
            assetPath,
            Partition.SYSTEM,
            soundPath,
            metadata = FileMetadata(mode = "0644", label = "u:object_r:system_file:s0"),
        )
    }
    val scratch = Files.createTempDirectory("samsung-boot-sound-").toFile()
    try {
        val stagedTone = scratch.resolve(soundPath)
        Files.createDirectories(stagedTone.toPath().parent)
        Files.copy(soundSource.resolve(soundPath).toPath(), stagedTone.toPath())
        require(fileSha256(stagedTone.toPath()) == soundHash) { "Unexpected UN1CA boot-sound SHA-256" }
        val checks = ModCheck.check(
            listOf(mod.template),
            tree = stock,
            assetExists = { _, asset -> asset.path == assetPath && stagedTone.isFile },
            decoded = { null },
        )
        require(checks.size == mod.template.operations.size && checks.none { it.failed || it.notChecked }) {
            "Boot sound validation failed: ${checks.mapNotNull { it.failure }.joinToString()}"
        }
        writePackages(scratch, out, listOf(mod))
    } finally {
        scratch.deleteRecursively()
    }
}

private fun fileSha256(path: Path): String {
    val digest = MessageDigest.getInstance("SHA-256")
    DigestInputStream(Files.newInputStream(path), digest).use { it.transferTo(OutputStream.nullOutputStream()) }
    return HexFormat.of().formatHex(digest.digest())
}

private fun packageGuardedReplacements(
    working: File,
    out: File,
    replacements: List<GuardedReplacement>,
    id: String,
    title: String,
    description: String,
) {
    val scratch = Files.createTempDirectory("samsung-guarded-assets-").toFile()
    try {
        val assets = replacements.associate { replacement ->
            val staged = scratch.resolve(replacement.assetPath)
            staged.parentFile.mkdirs()
            Files.copy(replacement.source, staged.toPath())
            "assets/${replacement.assetPath}" to replacement.assetPath
        }
        val fingerprint = replacements.joinToString("\n") {
            val sourceHash = fileSha256(scratch.resolve(it.assetPath).toPath())
            require(it.expectedSourceSha256 == null || sourceHash == it.expectedSourceSha256) {
                "Stock source changed while staging ${it.assetPath}"
            }
            "${it.assetPath}:${it.preimage}:$sourceHash"
        }
        val digest = MessageDigest.getInstance("SHA-256").digest(fingerprint.encodeToByteArray())
        val version = "1.0.0+${HexFormat.of().formatHex(digest).take(16)}"
        val template = romMod(PUBLISHER, "samsung-a16-$id", version) {
            targetSamsungAndroid16General("essi", verifiedTarget)
            operations {
                replacements.forEachIndexed { index, replacement ->
                    replace(
                        "$id-${index + 1}", "assets/${replacement.assetPath}", replacement.partition,
                        replacement.relativePath, replacement.preimage,
                    )
                }
            }
        }
        val results = ModCheck.check(
            listOf(template),
            tree = working,
            assetExists = { _, asset -> assets[asset.path]?.let { scratch.resolve(it).isFile } == true },
            decoded = { null },
        )
        require(results.size == replacements.size && results.none { it.failed || it.notChecked }) {
            "$title validation failed: ${results.mapNotNull { it.failure }.joinToString()}"
        }
        writePackages(scratch, out, listOf(Mod(template, title, description, assets)))
    } finally {
        scratch.deleteRecursively()
    }
}
