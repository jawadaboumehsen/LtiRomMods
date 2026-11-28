"""Compile and exercise the production chain reader using synthetic certificate labels."""

import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tempfile


project = Path(__file__).resolve().parents[2]
source = (
    Path(sys.argv[1]) if len(sys.argv) > 1 else
    project / "hooks/keybox/framework.jar/smali_classes6/io/lti/KeyProviderManager.java"
)
text = source.read_text(encoding="utf-8")
method = re.search(
    r"        private String\[\] getCertificateChain\(String \w+\) \{.*?^        \}",
    text,
    re.MULTILINE | re.DOTALL,
)
if method is None:
    raise RuntimeError("Production getCertificateChain method was not found")

# The old implementation uses this generated array factory. Keeping it allows the
# same fixture to reproduce its incorrect ordering before the fix.
factory = (
    "static String[] lambda$getCertificateChain$0(int size) { return new String[size]; }"
    if "lambda$getCertificateChain$0" in method.group() else ""
)
harness = """
import java.util.*;
import java.util.function.IntFunction;
public class KeyProviderManager {
    static class DefaultKeyboxProvider {
        private final Map<String, String> keyboxData = new HashMap<>();
        %s
        %s
    }
    public static void main(String[] args) {
        DefaultKeyboxProvider provider = new DefaultKeyboxProvider();
        String[] expected = new String[12];
        for (int i = 12; i >= 1; i--) {
            expected[i - 1] = "certificate-" + (13 - i);
            provider.keyboxData.put("EC.CERT_" + i, expected[i - 1]);
        }
        provider.keyboxData.put("EC.PRIV", "ignored-private-key-fixture");
        provider.keyboxData.put("RSA.CERT_2", "aaa-root");
        provider.keyboxData.put("RSA.CERT_1", "zzz-leaf");
        if (!Arrays.equals(expected, provider.getCertificateChain("EC")))
            throw new AssertionError("EC chain must keep XML order, including certificates 10 through 12");
        if (!Arrays.equals(new String[]{"zzz-leaf", "aaa-root"}, provider.getCertificateChain("RSA")))
            throw new AssertionError("RSA chain must keep XML order and exclude EC entries");
        if (provider.getCertificateChain("missing").length != 0)
            throw new AssertionError("An absent algorithm must return an empty chain");
        provider.keyboxData.clear();
        provider.keyboxData.put("EC.CERT_1", "single-certificate");
        if (!Arrays.equals(new String[]{"single-certificate"}, provider.getCertificateChain("EC")))
            throw new AssertionError("A single certificate must be preserved");
        System.out.println("PASS EC order, RSA isolation, missing chain, single certificate");
    }
}
""" % (method.group(), factory)

jdk = Path(os.environ["JAVA_HOME"]) / "bin" if os.environ.get("JAVA_HOME") else None
javac = str(jdk / "javac") if jdk else shutil.which("javac")
java = str(jdk / "java") if jdk else shutil.which("java")
if not javac or not java:
    raise RuntimeError("Run the probe with a JDK available")
with tempfile.TemporaryDirectory(prefix="keybox-chain-") as directory:
    java_source = Path(directory) / "KeyProviderManager.java"
    java_source.write_text(harness, encoding="utf-8")
    subprocess.run([javac, "-d", directory, str(java_source)], check=True)
    subprocess.run([java, "-cp", directory, "KeyProviderManager"], check=True)
