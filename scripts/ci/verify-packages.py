"""Verify generated packages before GitHub exposes them as downloadable artifacts."""

import argparse
import hashlib
import json
from pathlib import Path
import re
import zipfile

EXPECTED_IDS = frozenset(
    "adb property-overrides selinux logpersist miscs signature hma keybox "
    "nubia-gameassist pif prophide settings updater".split()
)
DEVICE = "PQ84P01"
FIRMWARE = "REDMAGICOS10.5.15_NP05J_GB"


def verify(directory: Path, expected_ids: frozenset[str] = EXPECTED_IDS) -> list[str]:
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
            if plan.get("compatibility") != [{"device": DEVICE, "firmwares": [FIRMWARE]}]:
                raise ValueError(f"{archive.name}: unverified firmware compatibility")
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

    (directory / "SHA256SUMS").write_text("".join(checksums), encoding="utf-8")
    return names


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("directory", type=Path)
    parser.add_argument("--github-output", type=Path)
    args = parser.parse_args()
    names = verify(args.directory)
    if args.github_output:
        with args.github_output.open("a", encoding="utf-8") as output:
            output.write(f"packages={json.dumps(names, separators=(',', ':'))}\n")
    print(f"Verified {len(names)} installable mod and patch ZIPs")


if __name__ == "__main__":
    main()
