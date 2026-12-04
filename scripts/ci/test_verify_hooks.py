"""Verify that source-only and payload-only edits invalidate hook evidence."""

import importlib.util
from pathlib import Path
import tempfile
import unittest

spec = importlib.util.spec_from_file_location("verify_hooks", Path(__file__).with_name("verify-hooks.py"))
hooks = importlib.util.module_from_spec(spec)
spec.loader.exec_module(hooks)


class VerifyHooksTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name)
        for directory in ("hooks", "files", "generated"):
            (self.root / directory).mkdir()
        self.source = self.root / "hooks/A.java"
        self.payload = self.root / "files/A.smali"
        self.generated = self.root / "generated/A.smali"
        self.source.write_text("class A {}", encoding="utf-8")
        self.payload.write_text("original", encoding="utf-8")
        self.generated.write_text("original", encoding="utf-8")
        hooks.record(self.root, self.generated.parent)

    def test_source_only_change_is_rejected(self):
        self.source.write_text("class A { int changed; }", encoding="utf-8")
        with self.assertRaisesRegex(ValueError, "sources drift: A.java"):
            hooks.verify(self.root)

    def test_payload_change_is_rejected(self):
        self.payload.write_text("changed", encoding="utf-8")
        with self.assertRaisesRegex(ValueError, "payloads drift: A.smali"):
            hooks.verify(self.root)

    def test_record_requires_matching_regeneration(self):
        self.generated.unlink()
        with self.assertRaisesRegex(ValueError, "Fresh output differs"):
            hooks.record(self.root, self.generated.parent)
