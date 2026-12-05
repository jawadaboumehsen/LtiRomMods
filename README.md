# LtiRom mods

LtiRom's own patches and mods, written with the patch-mod Kotlin SDK. Nothing here is part of the app: each mod
is packaged as a `.lti-mod.zip` and installed on LtiRom Studio's Plugins page, like any third-party mod.

## Build

1. In `../LtiRomGui`: `./gradlew publishSdkToMavenLocal` (the SDK, `org.ide.lti:patch-mod-sdk:1.0.0-SNAPSHOT`).
2. Here: `./gradlew packageMods` generates one ZIP per mod and organizes it by compatibility.
   The task uses Python 3.9 or later on PATH (`python` on Windows, `python3` elsewhere).
   Use `-PmodZipPython=/path/to/python` to select a different interpreter.

## Organize generated ZIPs by compatibility

The build reads each ZIP's `plan.json` and puts a verified copy in
`build/mods/<vendor>/android-<version>/<device-or-generic>/`. It writes `SHA256SUMS.grouped` with paths
relative to `build/mods/` and keeps the flat ZIPs available for the existing package verifier. To organize ZIPs
that were already generated, run `python scripts/organize-mod-zips.py` from this repository.

The current packages go in `redmagic/android-15/astra/` and declare support for `REDMAGICOS10.5.15_NP05J_GB`.
Future destinations can include `samsung/android-15/p3s/` for a specific device, `samsung/android-15/generic/`
for Samsung-wide support, or `global/android-15/generic/` for vendor-independent support. Add a verified folder
mapping when introducing a new compatibility declaration. The organizer reports unmapped or missing declarations.

## Automatic GitHub builds

Every push and pull request runs **Build mod and patch ZIPs** in [Actions](https://github.com/jawadaboumehsen/LtiRomMods/actions/workflows/package-mods.yml).
You can also start it with **Run workflow**. Open a successful run's **Artifacts** section:

- Each `io.ltirom-<id>-<version>.lti-mod.zip` download is ready to import into LtiRom Studio.
- `all-mods-and-patches` contains every installable ZIP in the same compatibility folders, plus
  `SHA256SUMS.grouped` at the root. After extracting, run `sha256sum --check SHA256SUMS.grouped`
  from that root to verify the downloads.

The workflow builds the SDK from pinned public LtiStudio and LtiServer revisions, verifies its JVM artifacts,
runs regression probes, and checks Java and packaged smali against recorded hook evidence. It verifies all 13
package identities, firmware restrictions, settings schemas, payloads, and exact dependencies before uploading.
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
(about 2 minutes, 125 edits; run it from PowerShell or cmd, since Git Bash rewrites the path).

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
