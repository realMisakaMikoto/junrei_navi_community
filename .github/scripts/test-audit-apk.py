#!/usr/bin/env python3
"""Synthetic APKs show what audit-apk.sh and audit-apk-signature.sh let through and what they refuse."""

import hashlib
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import unittest
import zipfile

sys.dont_write_bytecode = True
DIRECTORY = Path(__file__).resolve().parent
BASH = shutil.which("bash")
REGION = b"TEST_ONLY_APPROVED_REGION"
REGION_SHA = hashlib.sha256(REGION).hexdigest()
REGION_PATH = "assets/approved_regions/territory_regions_v1.json"
ENDPOINTS = ("https://routes.googleapis.com/", "https://restapi.amap.com/", "https://api.transitous.org/",
    "https://api.mapbox.com/")


@unittest.skipUnless(BASH, "The audits are Bash scripts")
class ApkAuditTest(unittest.TestCase):
    def setUp(self):
        self.temporary = tempfile.TemporaryDirectory(prefix="community-apk-audit-")
        self.addCleanup(self.temporary.cleanup)
        self.root = Path(self.temporary.name)

    def audit(self, code, *arguments, text="", endpoints=ENDPOINTS, files=None, region=True):
        path = self.root / "synthetic.apk"
        with zipfile.ZipFile(path, "w") as archive:
            archive.writestr("classes.dex", "\n".join(endpoints) + "\n" + text)
            if region:
                archive.writestr(REGION_PATH, REGION)
            for name, value in (files or {}).items():
                archive.writestr(name, value)
        result = self.run_script("audit-apk.sh", path.as_posix(), *arguments)
        self.assertEqual(code, result.returncode, result.stderr)
        return result

    def run_script(self, name, *arguments):
        return subprocess.run([BASH, (DIRECTORY / name).as_posix(), *arguments],
            capture_output=True, timeout=60, encoding="utf-8", errors="replace")

    def test_an_apk_that_asks_the_services_directly_passes(self):
        self.audit(0)
        self.audit(0, REGION_SHA)

    def test_every_direct_endpoint_has_to_be_there(self):
        for missing in ENDPOINTS:
            with self.subTest(missing=missing):
                self.audit(1, endpoints=[endpoint for endpoint in ENDPOINTS if endpoint != missing])

    def test_the_official_backend_firebase_and_keys_are_refused_without_printing_them(self):
        refused = ("https://api.anitabi.afunnypersonlol0.site/v3/route", "Lcom/google/firebase/FirebaseApp;",
            "Lcom/google/firebase/crashlytics/a;", "AIza" + "A" * 35, "pk." + "eyJ" + "b" * 40, "sk." + "eyJ" + "b" * 40,
            "BEGIN PRIVATE KEY", "AMAP_SIGNATURE_SECRET")
        for text in refused:
            with self.subTest(refused=text[:20]):
                result = self.audit(1, text=text)
                self.assertNotIn(text, result.stderr + result.stdout)

    def test_a_key_in_the_compiled_manifest_is_seen(self):
        key = "AIza" + "A" * 35
        self.audit(1, files={"AndroidManifest.xml": key.encode("utf-16-le")})
        self.audit(1, files={"resources.arsc": b"\x01" + key.encode("utf-16-le")})
        self.audit(0, files={"AndroidManifest.xml": "cn.anitabi.navigator.community".encode("utf-16-le")})

    def test_only_the_release_that_was_asked_for_may_ship(self):
        aapt = self.root / "aapt2"
        badging = "package: name='{}' versionCode='{}' versionName='{}' platformBuildVersionName='17'"
        good = badging.format("cn.anitabi.navigator.community", 7, "1.2.3")
        cases = ((good, 0), (good + "\napplication-debuggable", 1), ("", 1),
            (badging.format("cn.anitabi.navigator", 7, "1.2.3"), 1),
            (badging.format("cn.anitabi.navigator.community", 6, "1.2.3"), 1),
            (badging.format("cn.anitabi.navigator.community", 7, "1.2.30"), 1))
        for text, code in cases:
            with self.subTest(text=text):
                aapt.write_text(f"#!/usr/bin/env bash\ncat <<'END'\n{text}\nEND\n", encoding="ascii", newline="\n")
                aapt.chmod(0o755)
                result = self.run_script("audit-apk-identity.sh", aapt.as_posix(), aapt.as_posix(), "1.2.3", "7")
                self.assertEqual(code, result.returncode, result.stderr)

    def test_the_prefixes_the_app_checks_pasted_keys_for_are_no_tokens(self):
        self.audit(0, text="pk. sk. pk.test")

    def test_only_the_amap_location_sdk_may_ship(self):
        allowed = ("Lcom/amap/api/location/AMapLocationClient;", "Lcom/amap/api/fence/GeoFence;",
            "Lcom/amap/location/support/handler/AmapLooper;", "Lcom/autonavi/aps/amapapi/model/AMapLocationServer;")
        self.audit(0, text="\n".join(allowed))
        for name in ("Lcom/amap/api/maps/MapView;", "Lcom/amap/api/navi/AMapNavi;", "Lcom/amap/api/services/route/RouteSearch;",
                "Lcom/autonavi/amap/mapcore/MapCore;", "Lcom/google/android/libraries/navigation/Navigator;"):
            with self.subTest(forbidden=name):
                self.audit(1, text=name)

    def test_key_files_are_refused(self):
        self.audit(1, files={"assets/test-only.jks": "TEST_ONLY"})

    def test_the_region_data_has_to_be_the_approved_one(self):
        self.audit(1, REGION_SHA, region=False)
        self.audit(1, "b" * 64)
        self.audit(2, "invalid")
        self.audit(2, "")

    def test_the_signature_audit_waits_for_the_certificate_to_be_recorded(self):
        scripts = self.root / "repository/.github/scripts"
        scripts.mkdir(parents=True)
        shutil.copy(DIRECTORY / "audit-apk-signature.sh", scripts)
        certificate = scripts.parent / "release-certificate.sha256"
        digest = "c" * 64
        signer = self.root / "apksigner"
        signer.write_text(
            "#!/usr/bin/env bash\n"
            "echo 'Number of signers: 1'\n"
            f"echo 'Signer #1 certificate SHA-256 digest: {digest}'\n"
            "echo 'Signer #1 certificate public key algorithm: RSA'\n"
            "echo 'Signer #1 certificate key size (bits): 4096'\n", encoding="ascii", newline="\n")
        signer.chmod(0o755)
        for recorded, code in (("PENDING\n", 1), ("d" * 64 + "\n", 1), (digest + "\n", 0)):
            with self.subTest(recorded=recorded[:8]):
                certificate.write_text(recorded, encoding="ascii")
                result = subprocess.run(
                    [BASH, (scripts / "audit-apk-signature.sh").as_posix(), signer.as_posix(), signer.as_posix()],
                    capture_output=True, timeout=60, encoding="utf-8", errors="replace")
                self.assertEqual(code, result.returncode, result.stderr)


if __name__ == "__main__":
    unittest.main()
