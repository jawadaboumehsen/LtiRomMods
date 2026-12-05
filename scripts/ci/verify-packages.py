"""Verify generated packages across Astra, p3s A15, and UN1CA-scoped Samsung A16 suites."""

import argparse
import hashlib
import importlib.util
import json
from pathlib import Path
import re
import zipfile

EXPECTED_ASTRA_IDS = frozenset(
    "adb property-overrides selinux logpersist miscs signature hma keybox "
    "nubia-gameassist pif prophide settings updater".split()
)

EXPECTED_P3S_IDS = frozenset(
    "p3s-rom-identification p3s-outdoor-mode p3s-multi-user p3s-static-carrier-labels "
    "p3s-media-waveform p3s-network-speed p3s-smart-view-tile p3s-hide-remote-support "
    "p3s-setup-navigation-choice p3s-setup-skip-recommended-apps p3s-static-quick-panel-text".split()
)

SAMSUNG_A16_GENERAL_IDS = frozenset(
    "samsung-a16-outdoor-mode samsung-a16-multi-user samsung-a16-static-carrier-labels "
    "samsung-a16-media-waveform samsung-a16-static-quick-panel-text samsung-a16-network-speed "
    "samsung-a16-smart-view-tile samsung-a16-hide-remote-support samsung-a16-setup-navigation-choice "
    "samsung-a16-setup-skip-recommended-apps samsung-a16-power-off-lock samsung-a16-corerune-vendor-device "
    "samsung-a16-blocklist samsung-a16-csc-hooks samsung-a16-daagent samsung-a16-deknox-knoxguard "
    "samsung-a16-gamesprops samsung-a16-hma samsung-a16-keybox samsung-a16-knoxpatch "
    "samsung-a16-monotype samsung-a16-pif samsung-a16-pinconfirm samsung-a16-prophide "
    "samsung-a16-samsung-hooks samsung-a16-settings-tweaks samsung-a16-tweaks samsung-a16-bootsound-rc "
    "samsung-a16-patch-rom-props samsung-a16-patch-signature samsung-a16-patch-miscs "
    "samsung-a16-patch-adb-debug samsung-a16-patch-camera-model samsung-a16-patch-vulkan-rc "
    "samsung-a16-patch-debloat".split()
)

SAMSUNG_A16_EXYNOS2100_IDS = frozenset(
    "samsung-a16-exynos2100-singlesim samsung-a16-exynos2100-stock-props "
    "samsung-a16-exynos2100-floating-features".split()
)

SAMSUNG_A16_P3S_IDS = frozenset(
    "p3s-a16-raw-camera p3s-a16-floating-features p3s-a16-camera-sshdr-fix "
    "p3s-a16-variants-init p3s-a16-device-configs".split()
)

EXPECTED_SAMSUNG_A16_IDS = SAMSUNG_A16_GENERAL_IDS | SAMSUNG_A16_EXYNOS2100_IDS | SAMSUNG_A16_P3S_IDS

EXPECTED_IDS = EXPECTED_ASTRA_IDS
DEVICE = "PQ84P01"
FIRMWARE = "REDMAGICOS10.5.15_NP05J_GB"

SUITE_IDS = {
    "astra": EXPECTED_ASTRA_IDS,
    "p3s": EXPECTED_P3S_IDS,
    "samsung-android-16": EXPECTED_SAMSUNG_A16_IDS,
}


def _load_organizer():
    path = Path(__file__).resolve().parents[1] / "organize-mod-zips.py"
    spec = importlib.util.spec_from_file_location("organize_mod_zips", path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def _validate_target_spec(archive_name: str, mod_id: str, manifest: dict, plan: dict, suite: str) -> None:
    specs = manifest.get("targetSpecs") or plan.get("targets") or []
    compat = plan.get("compatibility", [])
    if suite == "astra":
        if compat != [{"device": DEVICE, "firmwares": [FIRMWARE]}]:
            raise ValueError(f"{archive_name}: unverified firmware compatibility")
        if specs:
            expected = {
                "brand": "redmagic",
                "androidVersion": "15",
                "scope": "DEVICE",
                "device": DEVICE,
                "firmwares": [FIRMWARE],
            }
            first = specs[0]
            if any(first.get(k) != v for k, v in expected.items()):
                raise ValueError(f"{archive_name}: unexpected Astra targetSpec {specs}")
        return

    if not specs:
        raise ValueError(f"{archive_name}: missing UN1CA targetSpecs declaration")
    if plan.get("targets") != manifest.get("targetSpecs"):
        raise ValueError(f"{archive_name}: manifest targetSpecs and plan targets differ")

    spec = specs[0]
    if suite == "p3s":
        if compat != [{"device": "p3s", "firmwares": ["G998BXXSJHZC2"]}]:
            raise ValueError(f"{archive_name}: unverified p3s A15 compatibility {compat}")
        expected = {
            "brand": "samsung",
            "androidVersion": "15",
            "scope": "DEVICE",
            "platform": "exynos2100",
            "ssi": "essi",
            "device": "p3s",
            "firmwares": ["G998BXXSJHZC2"],
        }
        if any(spec.get(k) != v for k, v in expected.items()):
            raise ValueError(f"{archive_name}: unexpected p3s A15 targetSpec {spec}")
        return

    if suite == "samsung-android-16":
        if spec.get("brand") != "samsung" or spec.get("androidVersion") != "16" or spec.get("ssi") != "essi":
            raise ValueError(f"{archive_name}: invalid Samsung A16 base targetSpec {spec}")
        if mod_id in SAMSUNG_A16_GENERAL_IDS:
            if spec.get("scope", "GENERAL") != "GENERAL":
                raise ValueError(f"{archive_name}: expected GENERAL scope, got {spec}")
        elif mod_id in SAMSUNG_A16_EXYNOS2100_IDS:
            if spec.get("scope") != "PLATFORM" or spec.get("platform") != "exynos2100":
                raise ValueError(f"{archive_name}: expected exynos2100 PLATFORM scope, got {spec}")
        elif mod_id in SAMSUNG_A16_P3S_IDS:
            if spec.get("scope") != "DEVICE" or spec.get("device") != "p3s" or spec.get("platform") != "exynos2100":
                raise ValueError(f"{archive_name}: expected p3s DEVICE scope, got {spec}")


def verify(directory: Path, expected_ids: frozenset[str] | None = None, suite: str = "astra") -> list[str]:
    if expected_ids is None:
        expected_ids = SUITE_IDS[suite]
    archives = sorted(directory.glob("*.lti-mod.zip"))
    if not archives:
        raise ValueError(f"No mod packages were generated in {directory}")
    manifests = {}
    checksums = []
    names = []
    for archive in archives:
        with zipfile.ZipFile(archive) as package:
            entries = package.namelist()
            if len(entries) != len(set(entries)):
                raise ValueError(f"{archive.name}: duplicate ZIP entries")
            corrupt = package.testzip()
            if corrupt:
                raise ValueError(f"{archive.name}: corrupt entry {corrupt}")
            manifest = json.loads(package.read("manifest.json"))
            plan = json.loads(package.read(manifest["planPath"]))
            try:
                settings = json.loads(package.read(manifest["settingsPath"]))
            except (UnicodeError, json.JSONDecodeError) as error:
                raise ValueError(f"{archive.name}: invalid settings JSON") from error
            if not isinstance(settings, dict) or settings.get("type") != "object" or not isinstance(
                settings.get("properties"), dict
            ):
                raise ValueError(f"{archive.name}: invalid settings schema")
            package.read("README.md")
            package.read("LICENSE")
            identity = tuple(manifest[key] for key in ("publisher", "id", "version"))
            if any(not re.fullmatch(r"[A-Za-z0-9_.-]+", part) for part in identity):
                raise ValueError(f"{archive.name}: unsafe package identity")
            if identity in manifests:
                raise ValueError(f"{archive.name}: duplicate package identity")
            if any(plan[key] != manifest[key] for key in ("publisher", "id", "version")):
                raise ValueError(f"{archive.name}: plan and manifest identities differ")
            _validate_target_spec(archive.name, manifest["id"], manifest, plan, suite)
            name = "-".join(identity)
            if archive.name != f"{name}.lti-mod.zip":
                raise ValueError(f"{archive.name}: filename does not match its manifest")
            paths = [payload["path"] for payload in manifest["payloads"]]
            assets = {entry for entry in entries if entry.startswith("assets/") and not entry.endswith("/")}
            if len(paths) != len(set(paths)) or set(paths) != assets:
                raise ValueError(f"{archive.name}: manifest and ZIP asset inventory differ")
            for payload in manifest["payloads"]:
                content = package.read(payload["path"])
                if len(content) != payload["sizeBytes"] or hashlib.sha256(content).hexdigest() != payload["sha256"]:
                    raise ValueError(f"{archive.name}: payload integrity failure: {payload['path']}")
            manifests[identity] = manifest
            names.append(name)
        checksums.append(f"{hashlib.sha256(archive.read_bytes()).hexdigest()}  {archive.name}\n")

    expected = {("io.ltirom", mod) for mod in expected_ids}
    actual = {(publisher, mod) for publisher, mod, _ in manifests}
    if actual != expected or len(manifests) != len(expected):
        raise ValueError(f"Package inventory mismatch: missing {sorted(expected - actual)}, "
                         f"unexpected {sorted(actual - expected)}, {len(manifests)} archives")

    edges = {identity: [] for identity in manifests}
    for identity, manifest in manifests.items():
        for dependency in manifest.get("dependencies", []):
            required = (dependency["publisher"], dependency["id"], dependency["versionRange"])
            if required not in manifests:
                raise ValueError(f"{identity}: missing dependency {required}")
            edges[identity].append(required)

    pending = set(edges)
    while pending:
        ready = {identity for identity in pending if not pending.intersection(edges[identity])}
        if not ready:
            raise ValueError(f"Package dependency cycle: {sorted(pending)}")
        pending -= ready

    grouped_manifest = directory / "SHA256SUMS.grouped"
    if grouped_manifest.is_file():
        organizer = _load_organizer()
        expected_grouped = {
            dest.relative_to(directory).as_posix()
            for archive in archives
            for dest in organizer.destinations(archive, directory)
        }
        actual_grouped = {}
        for line in grouped_manifest.read_text(encoding="utf-8").splitlines():
            digest, rel = line.split("  ", 1)
            actual_grouped[rel] = digest
        if set(actual_grouped) != expected_grouped:
            raise ValueError(
                f"Grouped ZIP layout mismatch: missing {sorted(expected_grouped - set(actual_grouped))}, "
                f"unexpected {sorted(set(actual_grouped) - expected_grouped)}"
            )
        for rel, expected_digest in actual_grouped.items():
            target = directory / rel
            if not target.is_file():
                raise ValueError(f"Missing grouped archive {rel}")
            actual_digest = hashlib.sha256(target.read_bytes()).hexdigest()
            if actual_digest != expected_digest:
                raise ValueError(f"Grouped archive checksum mismatch for {rel}")

    (directory / "SHA256SUMS").write_text("".join(checksums), encoding="utf-8")
    return names


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("directory", type=Path)
    parser.add_argument("--suite", choices=sorted(SUITE_IDS), default="astra")
    parser.add_argument("--github-output", type=Path)
    args = parser.parse_args()
    names = verify(args.directory, suite=args.suite)
    if args.github_output:
        with args.github_output.open("a", encoding="utf-8") as output:
            output.write(f"packages={json.dumps(names, separators=(',', ':'))}\n")
    print(f"Verified {len(names)} installable {args.suite} mod and patch ZIPs")


if __name__ == "__main__":
    main()
