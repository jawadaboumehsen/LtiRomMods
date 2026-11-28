"""Fail early if Maven publishing replaced a required JVM JAR with KMP metadata."""

from pathlib import Path
import zipfile


repository = Path.home() / ".m2/repository/org/ide/lti"
for artifact, required_class in (
    ("patch-mod-sdk", "org/ide/lti/sdk/patchmod/PackageWriter.class"),
    ("patch-mod-hooks", "org/ide/lti/sdk/patchmod/hooks/HookCompiler.class"),
):
    jar = repository / artifact / "1.0.0-SNAPSHOT" / f"{artifact}-1.0.0-SNAPSHOT.jar"
    with zipfile.ZipFile(jar) as archive:
        if required_class not in archive.namelist():
            raise RuntimeError(f"{jar}: missing {required_class}; check JVM/metadata publication coordinates")
    print(f"PASS {artifact}: compiled JVM classes present")
