"""Exercise the failures that must prevent publishing a broken mod artifact."""

import hashlib
import importlib.util
import json
from pathlib import Path
import tempfile
import unittest
import zipfile

spec = importlib.util.spec_from_file_location("verify_packages", Path(__file__).with_name("verify-packages.py"))
verifier = importlib.util.module_from_spec(spec)
spec.loader.exec_module(verifier)


class VerifyPackagesTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.directory = Path(self.temp.name)
        self.addCleanup(self.temp.cleanup)

    def package(self, *, mod="fixture", version="1.0.0", plan_version=None, payload=b"payload", digest=None,
                dependencies=None, settings='{"type":"object","properties":{}}', extra_asset=False,
                firmware=verifier.FIRMWARE):
        identity = {"publisher": "io.ltirom", "id": mod, "version": version}
        manifest = dict(
            identity, planPath="plan.json", settingsPath="settings.schema.json",
            dependencies=dependencies or [],
            payloads=[{"path": "assets/file", "sizeBytes": len(payload),
                       "sha256": digest or hashlib.sha256(payload).hexdigest()}],
        )
        archive = self.directory / f"io.ltirom-{mod}-{version}.lti-mod.zip"
        with zipfile.ZipFile(archive, "w") as package:
            package.writestr("manifest.json", json.dumps(manifest))
            package.writestr("plan.json", json.dumps(dict(
                identity, version=plan_version or version,
                compatibility=[{"device": verifier.DEVICE, "firmwares": [firmware]}],
            )))
            package.writestr("settings.schema.json", settings)
            package.writestr("README.md", "fixture")
            package.writestr("LICENSE", "fixture")
            package.writestr("assets/file", payload)
            if extra_asset:
                package.writestr("assets/undeclared.txt", "fixture")
        return archive

    def verify(self, *ids):
        return verifier.verify(self.directory, frozenset(ids or ("fixture",)))

    def test_valid_archive_produces_matrix_name_and_checksum(self):
        archive = self.package()
        self.assertEqual(["io.ltirom-fixture-1.0.0"], self.verify())
        self.assertEqual(
            f"{hashlib.sha256(archive.read_bytes()).hexdigest()}  {archive.name}\n",
            (self.directory / "SHA256SUMS").read_text(encoding="utf-8"),
        )

    def test_no_archives_is_a_failure(self):
        with self.assertRaisesRegex(ValueError, "No mod packages"):
            self.verify()

    def test_corrupted_payload_is_not_uploaded(self):
        self.package(digest="0" * 64)
        with self.assertRaisesRegex(ValueError, "payload integrity"):
            self.verify()

    def test_plan_identity_must_match_manifest(self):
        self.package(plan_version="2.0.0")
        with self.assertRaisesRegex(ValueError, "identities differ"):
            self.verify()

    def test_dependency_must_be_available_at_the_exact_version(self):
        self.package(dependencies=[{"publisher": "io.ltirom", "id": "fixture", "versionRange": "2.0.0"}])
        with self.assertRaisesRegex(ValueError, "missing dependency"):
            self.verify()

    def test_partial_inventory_is_rejected(self):
        self.package()
        with self.assertRaisesRegex(ValueError, "inventory mismatch"):
            self.verify("fixture", "missing")

    def test_invalid_settings_are_rejected(self):
        for settings in ("invalid JSON", "[]", '{"type":"object"}'):
            with self.subTest(settings=settings):
                self.package(settings=settings)
                with self.assertRaisesRegex(ValueError, "invalid settings"):
                    self.verify()

    def test_undeclared_asset_is_rejected(self):
        self.package(extra_asset=True)
        with self.assertRaisesRegex(ValueError, "asset inventory differ"):
            self.verify()

    def test_dependency_cycle_is_rejected(self):
        def requires(mod):
            return [{"publisher": "io.ltirom", "id": mod, "versionRange": "1.0.0"}]
        self.package(mod="a", dependencies=requires("b"))
        self.package(mod="b", dependencies=requires("a"))
        with self.assertRaisesRegex(ValueError, "dependency cycle"):
            self.verify("a", "b")

    def test_unverified_firmware_is_rejected(self):
        self.package(firmware="other")
        with self.assertRaisesRegex(ValueError, "unverified firmware"):
            self.verify()


if __name__ == "__main__":
    unittest.main()
