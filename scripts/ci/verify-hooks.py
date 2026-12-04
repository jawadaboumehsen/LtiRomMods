"""Check that the reviewed hook source and generated payloads match the recorded build."""

import argparse
import hashlib
import json
from pathlib import Path


def inventory(directory: Path, suffix: str) -> dict[str, str]:
    return {
        path.relative_to(directory).as_posix(): hashlib.sha256(
            path.read_bytes().replace(b"\r\n", b"\n")
        ).hexdigest()
        for path in sorted(directory.rglob(f"*{suffix}"))
    }


def evidence(root: Path) -> dict[str, dict[str, str]]:
    sources = inventory(root / "hooks", ".java")
    payloads = inventory(root / "files", ".smali")
    if not sources or not payloads:
        raise ValueError("No Java hooks or packaged smali found")
    return {"sources": sources, "payloads": payloads}


def verify(root: Path) -> None:
    expected = json.loads((root / "hooks-integrity.json").read_text(encoding="utf-8"))
    actual = evidence(root)
    for kind, records in actual.items():
        previous = expected.get(kind, {})
        changed = sorted(path for path in records.keys() | previous.keys() if records.get(path) != previous.get(path))
        if changed:
            raise ValueError(f"Hook {kind} drift: {', '.join(changed)}. Regenerate from verified firmware.")


def record(root: Path, generated: Path) -> None:
    actual = evidence(root)
    regenerated = inventory(generated, ".smali")
    packaged = actual["payloads"]
    changed = sorted(path for path in packaged.keys() | regenerated.keys() if packaged.get(path) != regenerated.get(path))
    if changed:
        raise ValueError(f"Fresh output differs from packaged hooks: {', '.join(changed)}")
    (root / "hooks-integrity.json").write_text(json.dumps(actual, indent=2, sort_keys=True) + "\n", encoding="utf-8")


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--record-from", type=Path, help="compare with freshly compiled smali before recording")
    args = parser.parse_args()
    root = Path(__file__).resolve().parents[2]
    if args.record_from is not None:
        record(root, args.record_from)
    verify(root)
    print("Verified the Java hook and packaged smali inventory")


if __name__ == "__main__":
    main()
