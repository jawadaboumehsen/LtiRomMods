"""Group existing mod ZIPs by UN1CA-style target scope (brand / android-<ver> / generic|platform|device) or legacy compatibility."""

import argparse
import filecmp
import hashlib
import json
from pathlib import Path
import shutil
from uuid import uuid4
import zipfile


# Legacy device/build pairs used only when a package lacks structured UN1CA targetSpecs.
TARGET_FOLDERS = {
    ("PQ84P01", "REDMAGICOS10.5.15_NP05J_GB"): ("redmagic", "android-15", "astra"),
    ("p3s", "G998BXXSJHZC2"): ("samsung", "android-15", "p3s"),
    ("r9s", "G990EXXSOHZH4"): ("samsung", "android-16", "generic"),
}

DEVICE_FOLDER_ALIASES = {
    "PQ84P01": "astra",
}


def _spec_folder(source_name: str, spec: dict) -> tuple[str, str, str]:
    brand = (spec.get("brand") or "").strip().lower()
    android_version = (spec.get("androidVersion") or "").strip()
    scope = (spec.get("scope") or "GENERAL").strip().upper()
    if not brand or not android_version:
        raise ValueError(f"{source_name}: incomplete targetSpec {spec}")
    android_segment = f"android-{android_version}"
    if scope in ("GENERAL", "GENERIC"):
        leaf = "generic"
    elif scope == "PLATFORM":
        platform = (spec.get("platform") or "").strip()
        if not platform:
            raise ValueError(f"{source_name}: PLATFORM scope missing platform in {spec}")
        leaf = platform
    elif scope == "DEVICE":
        device = (spec.get("device") or "").strip()
        if not device:
            raise ValueError(f"{source_name}: DEVICE scope missing device in {spec}")
        leaf = DEVICE_FOLDER_ALIASES.get(device, device)
    else:
        raise ValueError(f"{source_name}: unsupported target scope {scope}")
    return (brand, android_segment, leaf)


def destinations(source: Path, root: Path) -> list[Path]:
    with zipfile.ZipFile(source) as archive:
        manifest = json.loads(archive.read("manifest.json"))
        plan = json.loads(archive.read(manifest.get("planPath", "plan.json")))

    folders = set()
    specs = manifest.get("targetSpecs") or plan.get("targets") or []
    if specs:
        for spec in specs:
            folders.add(root.joinpath(*_spec_folder(source.name, spec)))
    else:
        rules = plan.get("compatibility", [])
        if not rules:
            raise ValueError(f"{source.name}: no declared device/build scope")
        for rule in rules:
            device = rule["device"]
            firmwares = rule.get("firmwares") or [None]
            for firmware in firmwares:
                components = TARGET_FOLDERS.get((device, firmware))
                if components is None:
                    raise ValueError(
                        f"{source.name}: no folder mapping for {device} / {firmware or 'all firmware'}"
                    )
                folders.add(root.joinpath(*components))

    return [folder / source.name for folder in sorted(folders)]


def organize(root: Path) -> int:
    sources = sorted(root.glob("*.lti-mod.zip"))
    if not sources:
        raise ValueError(f"No generated ZIPs found in {root}")

    copies = [(source, dest) for source in sources for dest in destinations(source, root)]
    for _, dest in copies:
        if not dest.resolve().is_relative_to(root):
            raise ValueError(f"Output path leaves the ZIP directory: {dest}")
        if dest.is_symlink() or (dest.exists() and not dest.is_file()):
            raise ValueError(f"Output ZIP path is not a regular file: {dest}")

    checksums = []
    for source, dest in copies:
        dest.parent.mkdir(parents=True, exist_ok=True)
        if not dest.exists() or not filecmp.cmp(source, dest, shallow=False):
            temporary = dest.with_name(f".{dest.name}.{uuid4().hex}.tmp")
            try:
                with source.open("rb") as incoming, temporary.open("xb") as outgoing:
                    shutil.copyfileobj(incoming, outgoing)
                if not filecmp.cmp(source, temporary, shallow=False):
                    raise ValueError(f"Copied ZIP differs from its source: {dest}")
                temporary.replace(dest)
            finally:
                temporary.unlink(missing_ok=True)
        digest = hashlib.sha256()
        with dest.open("rb") as contents:
            for chunk in iter(lambda: contents.read(1024 * 1024), b""):
                digest.update(chunk)
        checksums.append(f"{digest.hexdigest()}  {dest.relative_to(root).as_posix()}\n")

    manifest = root / "SHA256SUMS.grouped"
    if manifest.is_symlink():
        raise ValueError(f"Checksum path is a symlink: {manifest}")
    manifest.write_bytes("".join(checksums).encode("utf-8"))
    return len(copies)


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("directory", nargs="?", type=Path, default=Path("build/mods"))
    args = parser.parse_args()
    try:
        count = organize(args.directory.resolve())
    except (OSError, ValueError, KeyError, zipfile.BadZipFile) as error:
        parser.exit(1, f"{error}\n")
    print(f"Verified {count} ZIP placements under {args.directory}")


if __name__ == "__main__":
    main()
