"""Unit tests for generate-marketplace-index.py."""

import hashlib
import importlib.util
import json
from pathlib import Path
import tempfile
import unittest
import zipfile


def _load_generator():
    path = Path(__file__).resolve().parent / "generate-marketplace-index.py"
    spec = importlib.util.spec_from_file_location("generate_marketplace_index", path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def _write_fake_mod(dest: Path, manifest: dict, targets: list[dict]) -> str:
    dest.parent.mkdir(parents=True, exist_ok=True)
    plan = {
        "schemaVersion": 1,
        "publisher": manifest["publisher"],
        "id": manifest["id"],
        "version": manifest["version"],
        "settings": [],
        "operations": [],
        "compatibility": [],
        "targets": targets,
    }
    with zipfile.ZipFile(dest, "w") as zf:
        zf.writestr("manifest.json", json.dumps(manifest))
        zf.writestr("plan.json", json.dumps(plan))
    return hashlib.sha256(dest.read_bytes()).hexdigest()


class GenerateMarketplaceIndexTest(unittest.TestCase):

    def test_builds_sorted_index_with_base_url_sha_targets_and_deps(self) -> None:
        gen = _load_generator()
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            a_sha = _write_fake_mod(
                root / "mods" / "io.ltirom-adb-1.4.2.lti-mod.zip",
                {
                    "schemaVersion": 1,
                    "publisher": "io.ltirom",
                    "id": "adb",
                    "version": "1.4.2",
                    "displayName": "ADB Debug",
                    "compatibleTargets": ["redmagic/android-15/astra"],
                    "targetSpecs": [
                        {
                            "brand": "redmagic",
                            "androidVersion": "15",
                            "scope": "DEVICE",
                            "device": "PQ84P01",
                        }
                    ],
                    "dependencies": [],
                },
                [{"brand": "redmagic", "androidVersion": "15", "scope": "DEVICE", "device": "PQ84P01"}],
            )
            b_sha = _write_fake_mod(
                root / "samsung" / "samsung" / "android-16" / "generic" / "io.ltirom-csc-hooks-1.0.0.lti-mod.zip",
                {
                    "schemaVersion": 1,
                    "publisher": "io.ltirom",
                    "id": "csc-hooks",
                    "version": "1.0.0",
                    "displayName": "Samsung CSC Hooks",
                    "compatibleTargets": ["samsung/android-16/essi"],
                    "targetSpecs": [
                        {
                            "brand": "samsung",
                            "androidVersion": "16",
                            "scope": "GENERAL",
                            "ssi": "essi",
                        }
                    ],
                    "dependencies": [{"publisher": "io.ltirom", "id": "samsung-hooks", "versionRange": "1.0.0"}],
                },
                [{"brand": "samsung", "androidVersion": "16", "scope": "GENERAL", "ssi": "essi"}],
            )

            doc = gen.build_index(
                [root / "mods", root / "samsung"],
                base_url="https://github.com/jawadaboumehsen/LtiRomMods/releases/download/mods-latest/",
            )
            self.assertEqual(1, doc["schemaVersion"])
            self.assertEqual(2, len(doc["entries"]))

            redmagic, samsung = doc["entries"]
            self.assertEqual("adb", redmagic["id"])
            self.assertEqual("ADB Debug", redmagic["displayName"])
            self.assertEqual("Redmagic · Device (PQ84P01) · Android 15", redmagic["targetSummary"])
            self.assertEqual(["redmagic/android-15/astra"], redmagic["targets"])
            self.assertEqual(a_sha, redmagic["fileSha256"])
            self.assertEqual(
                "https://github.com/jawadaboumehsen/LtiRomMods/releases/download/mods-latest/io.ltirom-adb-1.4.2.lti-mod.zip",
                redmagic["packageUrl"],
            )

            self.assertEqual("csc-hooks", samsung["id"])
            self.assertEqual("Samsung · General (essi) · Android 16", samsung["targetSummary"])
            self.assertEqual(["io.ltirom:samsung-hooks"], samsung["dependencies"])
            self.assertEqual(b_sha, samsung["fileSha256"])


if __name__ == "__main__":
    unittest.main()
