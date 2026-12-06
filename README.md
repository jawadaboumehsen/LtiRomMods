# LtiRom mods

LtiRom's own patches and mods, written with the patch-mod Kotlin SDK. Nothing here is part of the app: each mod
is packaged as a `.lti-mod.zip` and installed on LtiRom Studio's Plugins page, like any third-party mod.

## Build

1. In `../LtiRomGui`: `./gradlew publishSdkToMavenLocal` (the SDK, `org.ide.lti:patch-mod-sdk:1.0.0-SNAPSHOT`).
2. Here: `./gradlew packageMods` generates one ZIP per mod and organizes it by compatibility.
   The task uses Python 3.9 or later on PATH (`python` on Windows, `python3` elsewhere).
   Use `-PmodZipPython=/path/to/python` to select a different interpreter.

## Organize generated ZIPs by UN1CA compatibility scopes

`scripts/organize-mod-zips.py` inspects each ZIP's structured `targetSpecs` (and `plan.json` `targets` / legacy `compatibility`) and copies verified `.lti-mod.zip` outputs into `<root>/<brand>/android-<version>/<scope-folder>/`:

- `GENERAL` (`unica/mods`, `unica/patches`) -> `<brand>/android-<version>/generic/` (with optional `ssi`, e.g. `essi`)
- `PLATFORM` (`platform/<soc>/patches`) -> `<brand>/android-<version>/<platform>/` (e.g. `samsung/android-16/exynos2100/`)
- `DEVICE` (`target/<codename>/patches`) -> `<brand>/android-<version>/<device>/` (e.g. `redmagic/android-15/astra/`, `samsung/android-15/p3s/`, `samsung/android-16/p3s/`)

It writes `SHA256SUMS.grouped` with paths relative to the suite directory while keeping flat ZIPs for `scripts/ci/verify-packages.py --suite <astra|p3s|samsung-android-16>`.

The Astra packages go in `redmagic/android-15/astra/` (`PQ84P01`, `REDMAGICOS10.5.15_NP05J_GB`).
The Galaxy S21 Ultra packages go in `samsung/android-15/p3s/` (stock Android 15 `p3s`) and `samsung/android-16/p3s/` (Android 16 UN1CA target patches).
General Samsung Android 16 packages go in `samsung/android-16/generic/` (`ssi = "essi"`), and Exynos 2100 platform packages go in `samsung/android-16/exynos2100/`.

## LtiStudio Marketplace Repositories

LtiStudio can subscribe directly to `https://github.com/jawadaboumehsen/LtiRomMods` or any community fork/custom HTTPS repository built with the same layout:

- `./gradlew generateMarketplaceIndex [-PindexBaseUrl=<https-base-url>]` builds `build/marketplace-index.json` (schema v1) with each package's `publisher`, `id`, `version`, `displayName`, structured `targetSummary`, `targets`, `dependencies`, and ZIP `fileSha256`.
- On `main` and `v*` tag pushes, `.github/workflows/package-mods.yml` publishes all verified `.lti-mod.zip` packages alongside `marketplace-index.json` and `SHA256SUMS.*.txt` to the repository's GitHub Release (`mods-latest` on `main`), which LtiStudio resolves automatically when adding `https://github.com/<owner>/<repo>` (or any HTTPS `marketplace-index.json` URL).

## Galaxy S21 Ultra mods

Run `./gradlew packageP3sMods` to build the Kotlin SDK packages under
`build/p3s-mods/samsung/android-15/p3s/`. They declare the stock Android 15 firmware
`G998BXXSJHZC2` (Exynos `SM-G998B`, AUT). The set includes Outdoor mode, Multiple users, and the ROM
identification example, plus Static carrier labels, Media waveform sampling, Status bar network speed,
Smart View tile visibility, Hide Remote support in Settings, Navigation style during setup, and
Skip Recommended apps during setup, plus Static Quick Panel text. UN1CA revision
`0c2ea1d6` supplied the target and feature references in `target/p3s/config.sh` and
`unica/mods/{outdoor,multiuser,tweaks,csc,setupwizard}`. The carrier-label port changes only the two carrier text
methods. Static Quick Panel text complements it with the shared UN1CA changes to five stock layouts.
The SDK anchors come from the stock Samsung framework, Settings, SystemUI and Setup Wizard.

Run `./gradlew checkP3sMods -Pdecoded=<decoded-dir> -Ptree=<stock-partitions-dir>` to check the edits
in memory. The decoded directory must contain `framework.jar/`, `SecSettings.apk/`, `SystemUI.apk/`, and
`SecSetupWizard_Global.apk/` decoded from the stock build. Decode both smali and resources for Setup Wizard
and SystemUI.
This check does not rebuild the firmware or test phone behavior.

## Shared Samsung Android 16 UN1CA mods, patches, Exynos 2100 platform & p3s target

Publish the updated SDK to Maven Local (`./gradlew publishSdkToMavenLocal` in `../LtiRomGui`), then run `./gradlew packageSamsungAndroid16Mods`.
`organize-mod-zips.py` places all 43 generated ZIPs into UN1CA's scope folders:
- `build/samsung-android-16-mods/samsung/android-16/generic/` — 35 UN1CA `GENERAL` (`ssi = "essi"`) mods (`blocklist`, `csc-hooks`, `daagent`, `deknox-knoxguard`, `gamesprops`, `hma`, `keybox`, `knoxpatch`, `monotype`, `pif`, `pinconfirm`, `prophide`, `samsung-hooks`, `settings-tweaks`, `tweaks`, `bootsound-rc`, plus the 12 shared UI/setup/CSC mods) and general patches (`patch-rom-props`, `patch-signature`, `patch-miscs`, `patch-adb-debug`, `patch-camera-model`, `patch-vulkan-rc`, `patch-debloat`). Verified on stock Galaxy S21 FE Exynos (`r9s`, `SM-G990E`, THL, `G990EXXSOHZH4`).
- `build/samsung-android-16-mods/samsung/android-16/exynos2100/` — 3 UN1CA `PLATFORM` (`exynos2100`, `ssi = "essi"`) patches (`exynos2100-singlesim`, `exynos2100-stock-props`, `exynos2100-floating-features`).
- `build/samsung-android-16-mods/samsung/android-16/p3s/` — 5 UN1CA `DEVICE` (`p3s`, `platform = "exynos2100"`, `ssi = "essi"`) patches (`raw-camera`, `floating-features`, `camera-sshdr-fix`, `variants-init`, `device-configs`).

Verify the general + Exynos 2100 set against `r9s` stock (`G990EXXSOHZH4`):
`./gradlew checkSamsungAndroid16Mods -Pdecoded=<r9s-decoded-dir> -Ptree=<r9s-stock-partitions-dir>`
(requires decoded `framework.jar/`, `services.jar/`, `knoxsdk.jar/`, `samsungkeystoreutils.jar/`, `DAAgent.apk/`, `MultiSoundSetting.apk/`, `SecSettings.apk/`, `SystemUI.apk/`, and `SecSetupWizard_Global.apk/`).

Verify the `p3s` Android 16 target patches against a `p3s` vendor/system fixture:
`./gradlew checkSamsungAndroid16P3sMods -Pdecoded=<p3s-a16-decoded-dir> -Ptree=<p3s-a16-partitions-dir>`
(checks `libexynoscamera3.so` 32/64-bit, `vendor_sepolicy.cil`, `floating_feature.xml`, `SamsungCamera.apk/`, `SamsungDeviceHealthManagerService.apk/`, and `ssrm.jar/`).

Use `./gradlew checkSamsungAndroid16Libraries -Ptree=<stock-partitions-dir>`
to check SoundAlive and SoundBooster libraries and wrappers and the stock APE, DFF and DSF
extractors against their expected ELF ABIs.

For a working tree with different audio libraries, run
`./gradlew packageSamsungAndroid16AudioRepair -Ptree=<stock-partitions-dir> -PworkingTree=<working-partitions-dir>`.
It compares the two ARM ABIs and packages only stock files whose working copies differ. The package pins each
working library's SHA-256 preimage and is scoped to the same verified SM-G990E stock target. If all eleven files
match, the task reports that no repair ZIP is needed. Missing or wrong-ABI working libraries fail verification.
The repair ZIP uses your local stock libraries and stays separate from the shared set under
`build/samsung-android-16-audio-repair/samsung/android-16/generic/`.

To package the matching boot animation from a local UN1CA checkout, run
`./gradlew packageSamsungAndroid16BootAnimation -Ptree=<stock-partitions-dir> -PanimationSource=<UN1CA>/unica/mods/bootanim`.
The task reads the stock QMG dimensions, selects the matching source subfolder, and checks all three
boot and shutdown animations against the stock dimensions. Each replacement uses the original
stock file's SHA-256. The ZIP is written under `build/samsung-android-16-boot-animation/samsung/android-16/generic/`.

To package the boot sound, run
`./gradlew packageSamsungAndroid16BootSound -Ptree=<stock-partitions-dir> -PsoundSource=<UN1CA>/unica/mods/bootsound`.
The mod adds the verified local `PowerOn.ogg` and changes the stock init trigger to start Samsung's existing
player when `service.media.powersnd=1`. Enabling or disabling the mod controls whether the build includes
the sound. The plan pins the stock init file's SHA-256 and assigns stock system-file metadata to the tone.
The ZIP is written under `build/samsung-android-16-boot-sound/samsung/android-16/generic/`.

To restore changed stock hardware feature declarations or ALSA configuration, run
`./gradlew packageSamsungAndroid16StockConfigRepair -Ptree=<stock-partitions-dir> -PworkingTree=<working-partitions-dir>`.
The task checks seven stock Samsung feature XMLs and `alsa.conf`. It writes a ZIP under
`build/samsung-android-16-config-repair/samsung/android-16/generic/` only if at least one existing file differs.
Every replacement pins the working file's SHA-256. The task expects the listed files to be present in both trees.

Use `./gradlew packageSamsungAndroid16StockHardwareRepair -Ptree=<stock-partitions-dir> -PworkingTree=<working-partitions-dir>`
to restore changed Samsung device-health native libraries or the existing framework-res and SystemUI product
overlays for `r9s`. Native files must match the stock ARM ABI. Overlay payloads are complete stock APKs so their
original signing data is preserved. The task checks the existing files at their stock paths and packages each
repair separately under `build/samsung-android-16-hardware-repair/samsung/android-16/generic/`.
Donor-specific DVFS edits and overlay renames require a separate donor build and target binding.

Use `./gradlew packageSamsungAndroid16StockBluetoothRepair -Ptree=<stock-partitions-dir> -PworkingTree=<working-partitions-dir>`
to restore six existing ARM32 and ARM64 A2DP sink session and HAL libraries in `vendor/`. The task validates
ABIs and guards replacements with the working-file SHA-256. Its ZIP is written under
`build/samsung-android-16-bluetooth-repair/samsung/android-16/generic/`. Bluetooth APEX changes are separate
from this stock vendor repair.

To restore the original signed Bluetooth APEX and its paired ART files, run
`./gradlew packageSamsungAndroid16StockBluetoothApexRepair -Ptree=<stock-partitions-dir> -PworkingTree=<working-partitions-dir>`.
It verifies the three stock hashes, packages changed files only, and guards each replacement with the working
file's SHA-256. The ZIP is under `build/samsung-android-16-bluetooth-apex-repair/samsung/android-16/generic/`.
The six UN1CA Bluetooth text diffs matched the decoded stock APK and framework JAR in a dry check.
Applying those edits is a separate donor-dependent operation. This repair preserves the stock signatures.

Use `./gradlew packageSamsungAndroid16StockBatteryHealthRepair -Ptree=<stock-partitions-dir> -PworkingTree=<working-partitions-dir>`
to restore the original signed `SohService.apk` and its stock battery calibration assets. It checks the
verified stock APK hash and pins the existing working APK's SHA-256 before writing a repair ZIP under
`build/samsung-android-16-battery-health-repair/samsung/android-16/generic/`. The repair restores the complete
stock APK. An asset transplant into a different donor APK is a separate operation.

## Automatic GitHub builds

Every push and pull request runs **Build mod and patch ZIPs** in [Actions](https://github.com/jawadaboumehsen/LtiRomMods/actions/workflows/package-mods.yml).
You can also start it with **Run workflow**. Open a successful run's **Artifacts** section:

- Each `io.ltirom-<id>-<version>.lti-mod.zip` download is ready to import into LtiRom Studio.
- `all-mods-and-patches` contains every installable ZIP in the same compatibility folders, plus
  `SHA256SUMS.grouped` at the root. After extracting, run `sha256sum --check SHA256SUMS.grouped`
  from that root to verify the downloads.

The workflow builds the SDK from pinned public LtiStudio and LtiServer revisions, verifies its JVM artifacts,
runs regression probes, and checks Java and packaged smali against recorded hook evidence. It verifies all 13 Astra,
11 Galaxy S21 Ultra (Android 15), and 43 UN1CA-scoped Samsung Android 16 (General, Exynos 2100, and p3s)
package identities, compatibility scopes, settings schemas, payloads, and exact dependencies before uploading.
It uses the committed APK and smali payloads. No firmware, phone, private signing key or repository
secret is needed. ZIPs are build artifacts, not Git-tracked binaries or automatic GitHub Releases.
When changing SDK APIs, update the pinned source revisions in `.github/workflows/package-mods.yml` together.
The hooks SDK's metadata publication is excluded because this build consumes its JVM artifact, and the pinned
SDK revision assigns both publications the same Maven coordinates.

Version 1.4.2 restricts the package set to the verified stock firmware. Dependencies in this set also point to 1.4.2.

PropHide 1.4.1 includes UN1CA's helper from commit `0f11f5f1` (current on its `sixteen` branch at
`0c2ea1d6`). It keeps the Astra VBMeta and SELinux integration. It overrides
`sys.oem_unlock_allowed` below API 36 and skips that override on Android 16 or when the SDK is unavailable.
Run `sh scripts/probes/prophide.sh` on Linux or WSL to check the version branches with fake device commands.

Keybox 1.4.1 preserves the XML certificate chain order, including chains with ten or more certificates.
Run `python scripts/probes/keybox-certificate-order.py` with a JDK on PATH or JAVA_HOME to exercise the
production chain reader with synthetic certificate labels. Settings 1.4.1 adds validation for Google legacy and
RKP attestation roots. Install the updated Settings package alongside Keybox to use its updated XML importer.
The runtime provider continues to require EC and RSA key material and their ordered certificate chains.
PIF 1.4.1 refreshes its exact dependency to Keybox 1.4.1 so the two updated packages can resolve together.

## Check against a firmware (no build)

`./gradlew checkMods -Pdecoded=<dir> [-Ptree=<work dir>]` applies every mod's edits, in order and in memory, without
building:
- APK/JAR edits go to the firmware's components decoded with `apktool d` into `<dir>/<component file name>/`
  (`framework.jar`, `services.jar`, …);
- file operations (copy, replace, delete, property and text patches: `build.prop`, sepolicy, scripts, apps) go to an
  assembled work tree, a folder per partition. Get a stock one by running the Studio through Assemble: the
  workspace's `work/` is then stock again (after a Patches run it is already patched, and the anchors will not match).
  Without `-Ptree` those operations are listed as `skip`. Missing decodes also count as skips. The command exits
  unsuccessfully if any edits fail, any are skipped, or no edits were verified.

It uses the same engines as a build and lists each edit as `ok` or why it does not apply. PQ84P01's stock decode is
in WSL; the work tree is the workspace's `work/` folder:
`gradlew.bat checkMods "-Pdecoded=\\wsl.localhost\Ubuntu\home\lti\ltimods-stock\dec" "-Ptree=\\wsl.localhost\Ubuntu\home\lti\LtiRomWorkDir\workspaces\fw-baseline\work"`
(about 2 minutes, 126 edits; run it from PowerShell or cmd, since Git Bash rewrites the path).

## Hooks (Java)

The classes the mods add to the firmware are written in Java, under `hooks/<mod>/<component>/<smali dir>/`
(`hooks/pif/framework.jar/smali_classes6/io/lti/PlayIntegrityHooks.java`), never as hand-written smali.
`./gradlew compileHooks -Pfirmware=<dir> [-PandroidJar=<android.jar>]` compiles them against the firmware's own
`<dir>/<component>` files (the stock `framework.jar`, `services.jar`, the Settings APK, as shipped: hidden APIs and
OEM classes are all there) and writes smali under `files/<mod>/<component>/<smali dir>/`, each file starting with a
`# Generated by HookCompiler` line. Commit both: packaging reads `files/`, so it needs no firmware. `-PandroidJar`
(`<Android SDK>/platforms/android-36/android.jar`) supplies libraries a firmware keeps outside its framework
(`org.xmlpull`). Run it from PowerShell for a `\wsl.localhost` path, as for `checkMods`.

Rules for hook Java: no Kotlin, no `record` (d8 would add its own `RecordTag` class to the component), and no class
in a platform package (`android.*`, `java.*`, `com.android.*`): `HookCompiler` refuses those.

To refresh hook evidence after reviewing regenerated payloads, run `compileHooks` again with
`-PhookOutput=build/review-generated-hooks` and then run
`python3 scripts/ci/verify-hooks.py --record-from build/review-generated-hooks`.
Recording requires the fresh smali to match the packaged smali. GitHub checks the recorded hashes.

## Layout

- `src/main/kotlin/io/ltirom/mods/` — the mods: `Patches.kt` (adb, property-overrides, selinux, logpersist, miscs,
  signature), `Mods.kt` (hma, keybox, nubia-gameassist, pif, prophide, settings, updater), `Main.kt` (packaging).
- `src/main/kotlin/io/ltirom/mods/changes/` — each mod's smali and resource changes, as DSL calls.
  - Smali: `method("Lcom/x/Foo;", "name") { replace(…); insertAfter(…); insertBefore(…) }`. The class is found in
    whichever `smali*` folder holds it, and the method by its name (or `name(params)return` for overloads). Each anchor
    must occur once in that method, compared as trimmed lines with blank and `.line` lines ignored, so the rest of
    the class can change between firmwares. `@{name}` in an anchor matches any register, and the same `@{name}` in
    inserted code is written as that register (see the pif hooks).
  - Resources: `xml("res/values/strings.xml") { append(…) }`, `insertAfter(element(null, "android:key" to "x"), …)`,
    `replace(element("intent", "android:action" to …), …)`. The file is edited as a document; an appended resource
    whose name or public id already exists is refused.
  - Classes a mod adds itself: `change(member) { … }`, exact text unique in the file.
- Every mod declares the verified stock firmware `REDMAGICOS10.5.15_NP05J_GB` for `PQ84P01`.
  Expand that compatibility only after checking the edit anchors and stock inputs for an additional firmware.
- `hooks/<mod>/<component>/…` — the Java source of the classes a mod adds; `files/<mod>/<component>/…` — their
  generated smali (`addSmali`) and the resource files a mod adds (`addFile`).
- `assets/<mod>/…` — files copied into the ROM (apps, scripts, binaries).
