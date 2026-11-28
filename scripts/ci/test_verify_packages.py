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

    def package(self, *, version="1.0.0", plan_version=None, payload=b"payload", digest=None, dependencies=None):
        identity = {"publisher": "io.ltirom", "id": "fixture", "version": version}
        manifest = dict(
            identity, planPath="plan.json", settingsPath="settings.schema.json",
            dependencies=dependencies or [],
            payloads=[{"path": "assets/file", "sizeBytes": len(payload),
                       "sha256": digest or hashlib.sha256(payload).hexdigest()}],
        )
        archive = self.directory / f"io.ltirom-fixture-{version}.lti-mod.zip"
        with zipfile.ZipFile(archive, "w") as package:
            package.writestr("manifest.json", json.dumps(manifest))
            package.writestr("plan.json", json.dumps(dict(identity, version=plan_version or version)))
            package.writestr("settings.schema.json", "{}")
            package.writestr("README.md", "fixture")
            package.writestr("LICENSE", "fixture")
            package.writestr("assets/file", payload)
        return archive

    def test_valid_archive_produces_matrix_name_and_checksum(self):
        archive = self.package()
        self.assertEqual(["io.ltirom-fixture-1.0.0"], verifier.verify(self.directory))
        self.assertEqual(
            f"{hashlib.sha256(archive.read_bytes()).hexdigest()}  {archive.name}\n",
            (self.directory / "SHA256SUMS").read_text(encoding="utf-8"),
        )

    def test_no_archives_is_a_failure(self):
        with self.assertRaisesRegex(ValueError, "No mod packages"):
            verifier.verify(self.directory)

    def test_corrupted_payload_is_not_uploaded(self):
        self.package(digest="0" * 64)
        with self.assertRaisesRegex(ValueError, "payload integrity"):
            verifier.verify(self.directory)

    def test_plan_identity_must_match_manifest(self):
        self.package(plan_version="2.0.0")
        with self.assertRaisesRegex(ValueError, "identities differ"):
            verifier.verify(self.directory)

    def test_dependency_must_be_available_at_the_exact_version(self):
        self.package(dependencies=[{"publisher": "io.ltirom", "id": "fixture", "versionRange": "2.0.0"}])
        with self.assertRaisesRegex(ValueError, "missing dependency"):
            verifier.verify(self.directory)


if __name__ == "__main__":
    unittest.main()
