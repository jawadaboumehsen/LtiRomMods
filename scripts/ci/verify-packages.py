"""Verify generated packages before GitHub exposes them as downloadable artifacts."""

import argparse
import hashlib
import json
from pathlib import Path
import re
import zipfile


def verify(directory: Path) -> list[str]:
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
            package.read(manifest["settingsPath"])
            package.read("README.md")
            package.read("LICENSE")
            identity = tuple(manifest[key] for key in ("publisher", "id", "version"))
            if any(not re.fullmatch(r"[A-Za-z0-9_.-]+", part) for part in identity):
                raise ValueError(f"{archive.name}: unsafe package identity")
            if identity in manifests:
                raise ValueError(f"{archive.name}: duplicate package identity")
            if any(plan[key] != manifest[key] for key in ("publisher", "id", "version")):
                raise ValueError(f"{archive.name}: plan and manifest identities differ")
            name = "-".join(identity)
            if archive.name != f"{name}.lti-mod.zip":
                raise ValueError(f"{archive.name}: filename does not match its manifest")
            for payload in manifest["payloads"]:
                content = package.read(payload["path"])
                if len(content) != payload["sizeBytes"] or hashlib.sha256(content).hexdigest() != payload["sha256"]:
                    raise ValueError(f"{archive.name}: payload integrity failure: {payload['path']}")
            manifests[identity] = manifest
            names.append(name)
        checksums.append(f"{hashlib.sha256(archive.read_bytes()).hexdigest()}  {archive.name}\n")

    for identity, manifest in manifests.items():
        for dependency in manifest.get("dependencies", []):
            key = (dependency["publisher"], dependency["id"])
            candidates = [version for publisher, mod, version in manifests if (publisher, mod) == key]
            required = dependency["versionRange"]
            # The current mods use exact versions. Other SDK range forms are left to its resolver.
            if not candidates or (re.fullmatch(r"\d+\.\d+\.\d+(?:-[\w.-]+)?", required) and required not in candidates):
                raise ValueError(f"{identity}: missing dependency {key} {required}")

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
