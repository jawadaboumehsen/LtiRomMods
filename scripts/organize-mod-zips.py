"""Group existing mod ZIPs by the compatibility declared in their plans."""

import argparse
import filecmp
import hashlib
import json
from pathlib import Path
import shutil
from uuid import uuid4
import zipfile


# Use explicit device/build pairs so an unknown firmware never inherits an
# Android version from its device name.
TARGET_FOLDERS = {
    ("PQ84P01", "REDMAGICOS10.5.15_NP05J_GB"): ("redmagic", "android-15", "astra"),
}


def destinations(source: Path, root: Path) -> list[Path]:
    with zipfile.ZipFile(source) as archive:
        plan = json.loads(archive.read("plan.json"))

    rules = plan.get("compatibility", [])
    if not rules:
        raise ValueError(f"{source.name}: no declared device/build scope")

    folders = set()
    for rule in rules:
        device = rule["device"]
        firmwares = rule.get("firmwares") or [None]
        for firmware in firmwares:
            components = TARGET_FOLDERS.get((device, firmware))
            if components is None:
                raise ValueError(f"{source.name}: no folder mapping for {device} / {firmware or 'all firmware'}")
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
