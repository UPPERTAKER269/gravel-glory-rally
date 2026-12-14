"""Packaging contract checks; no third-party modules or Android emulator needed."""
import pathlib
import sys
import unittest
import xml.etree.ElementTree as ET
import zipfile

ROOT = pathlib.Path(__file__).resolve().parent
APK = pathlib.Path(sys.argv.pop()) if len(sys.argv) > 1 else None
A = "{http://schemas.android.com/apk/res/android}"


class PackageRules(unittest.TestCase):
    def setUp(self):
        self.manifest = ET.parse(ROOT / "AndroidManifest.xml").getroot()

    def test_landscape(self):
        activity = self.manifest.find("application/activity")
        self.assertIsNotNone(activity)
        self.assertEqual(activity.get(A + "screenOrientation"), "sensorLandscape")

    def test_debug_package(self):
        self.assertEqual(self.manifest.get("package"), "com.vuka.racing")
        app = self.manifest.find("application")
        self.assertIsNotNone(app)
        self.assertEqual(app.get(A + "debuggable"), "true")

    def test_only_internet_permission(self):
        permissions = [p.get(A + "name") for p in self.manifest.findall("uses-permission")]
        self.assertEqual(permissions, ["android.permission.INTERNET"])

    def test_published_destination(self):
        java = (ROOT / "src/com/vuka/racing/MainActivity.java").read_text()
        self.assertIn('GAME_URL = "https://gravel-glory-rally.lovable.app/"', java)
        self.assertNotIn("addJavascriptInterface(", java)
        self.assertNotIn("handler.proceed(", java)

    def test_compiled_package(self):
        if APK is None:
            self.skipTest("Pass an APK to inspect its compiled entries")
        with zipfile.ZipFile(APK) as archive:
            self.assertIsNone(archive.testzip())
            self.assertIn("AndroidManifest.xml", archive.namelist())
            self.assertIn("resources.arsc", archive.namelist())
            self.assertIn("classes.dex", archive.namelist())
            self.assertTrue(archive.read("classes.dex").startswith(b"dex\n"))
            self.assertNotIn("debug.keystore", archive.namelist())


if __name__ == "__main__":
    unittest.main()
