"""Generate a LtiStudio schema v1 marketplace-index.json from built .lti-mod.zip packages."""

import argparse
import hashlib
import json
from pathlib import Path
import urllib.parse
import zipfile


DEFAULT_SUITES = (
    Path("build/mods"),
    Path("build/p3s-mods"),
    Path("build/samsung-android-16-mods"),
)

SCOPE_ORDER = {
    "GENERAL": 0,
    "GENERIC": 0,
    "PLATFORM": 1,
    "DEVICE": 2,
}


def format_target_summary(manifest: dict, plan: dict) -> str:
    """Builds a human-readable target summary from UN1CA targetSpecs or legacy compatibility."""
    specs = manifest.get("targetSpecs") or plan.get("targets") or []
    if specs:
        parts = []
        for spec in specs:
            brand = (spec.get("brand") or "").strip().capitalize()
            android_ver = (spec.get("androidVersion") or "").strip()
            android_label = f"Android {android_ver}" if android_ver else ""
            scope = (spec.get("scope") or "GENERAL").strip().upper()
            ssi = (spec.get("ssi") or "").strip()
            platform = (spec.get("platform") or "").strip()
            device = (spec.get("device") or "").strip()
            if scope in ("GENERAL", "GENERIC"):
                scope_label = f"General ({ssi})" if ssi else "General"
            elif scope == "PLATFORM":
                scope_label = f"Platform ({platform})" if platform else "Platform"
            else:
                scope_label = f"Device ({device})" if device else "Device"
            parts.append(" · ".join(item for item in (brand, scope_label, android_label) if item))
        # Deduplicate preserving order
        return " | ".join(dict.fromkeys(parts))

    targets = manifest.get("compatibleTargets") or []
    if targets:
        return ", ".join(targets)
    compat = plan.get("compatibility") or []
    if compat:
        return ", ".join(rule.get("device", "") for rule in compat if rule.get("device"))
    return "Any device and firmware"


def _sort_key(entry: dict, primary_spec: dict | None) -> tuple:
    if primary_spec:
        brand = (primary_spec.get("brand") or "").lower()
        android_ver = primary_spec.get("androidVersion") or ""
        scope = SCOPE_ORDER.get((primary_spec.get("scope") or "GENERAL").upper(), 9)
    else:
        brand = ""
        android_ver = ""
        scope = 9
    return (brand, android_ver, scope, entry["id"], entry["publisher"], entry["version"])


def _discover_archives(directories: list[Path]) -> list[Path]:
    seen_names: dict[str, Path] = {}
    for directory in directories:
        if not directory.is_dir():
            continue
        # Prefer root-level built archives first, then nested grouped archives if flat files were cleaned.
        root_zips = sorted(directory.glob("*.lti-mod.zip"))
        candidates = root_zips if root_zips else sorted(directory.rglob("*.lti-mod.zip"))
        for archive in candidates:
            seen_names.setdefault(archive.name, archive)
    return list(seen_names.values())


def build_index(directories: list[Path], base_url: str = "") -> dict:
    """Scans built mod ZIPs and builds a LtiStudio schemaVersion=1 marketplace index document."""
    archives = _discover_archives(directories)
    if not archives:
        searched = ", ".join(str(d) for d in directories)
        raise ValueError(f"No .lti-mod.zip packages found in: {searched}")

    normalized_base = base_url.rstrip("/")
    indexed: list[tuple[tuple, dict]] = []

    for archive in archives:
        raw_bytes = archive.read_bytes()
        file_sha256 = hashlib.sha256(raw_bytes).hexdigest()
        with zipfile.ZipFile(archive) as zf:
            manifest = json.loads(zf.read("manifest.json"))
            plan = json.loads(zf.read(manifest.get("planPath", "plan.json")))

        specs = manifest.get("targetSpecs") or plan.get("targets") or []
        encoded_name = urllib.parse.quote(archive.name)
        package_url = f"{normalized_base}/{encoded_name}" if normalized_base else encoded_name
        deps = [
            f"{dep['publisher']}:{dep['id']}"
            for dep in manifest.get("dependencies", [])
            if dep.get("publisher") and dep.get("id")
        ]
        schema_ver = manifest.get("schemaVersion", 1)
        entry = {
            "publisher": manifest["publisher"],
            "id": manifest["id"],
            "version": manifest["version"],
            "displayName": manifest.get("displayName", ""),
            "sdkApiRange": f"{schema_ver}..{schema_ver}",
            "targetSummary": format_target_summary(manifest, plan),
            "targets": manifest.get("compatibleTargets", []),
            "dependencies": deps,
            "packageUrl": package_url,
            "contentDigest": "",
            "signatureIdentity": None,
            "revoked": False,
            "fileSha256": file_sha256,
        }
        indexed.append((_sort_key(entry, specs[0] if specs else None), entry))

    indexed.sort(key=lambda item: item[0])
    return {
        "schemaVersion": 1,
        "entries": [entry for _, entry in indexed],
    }


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "directories",
        nargs="*",
        type=Path,
        default=list(DEFAULT_SUITES),
        help="Directories containing packaged .lti-mod.zip files.",
    )
    parser.add_argument(
        "--output",
        type=Path,
        default=Path("build/marketplace-index.json"),
        help="Destination path for marketplace-index.json.",
    )
    parser.add_argument(
        "--base-url",
        default="",
        help="Base HTTPS URL prefix where .lti-mod.zip assets are hosted (empty emits relative asset names).",
    )
    args = parser.parse_args()

    doc = build_index(args.directories, base_url=args.base_url)
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(doc, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print(f"Wrote {len(doc['entries'])} marketplace index entries to {args.output}")


if __name__ == "__main__":
    main()
