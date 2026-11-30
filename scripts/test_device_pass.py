import os
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

import device_pass


class DevicePassTest(unittest.TestCase):
    def test_sdk_root_from_local_properties(self):
        # This is a path-parsing unit test, not an environment/device test.
        # It must remain deterministic on CI machines without Android SDKs.
        with tempfile.TemporaryDirectory() as tmp:
            repo_root = Path(tmp)
            sdk = repo_root / "fake-android-sdk"
            (repo_root / "local.properties").write_text(
                f"sdk.dir={sdk}" + "\\n", encoding="utf-8"
            )
            with patch.object(device_pass, "ROOT", repo_root), patch.dict(
                os.environ, {"ANDROID_HOME": "", "ANDROID_SDK_ROOT": ""}
            ):
                self.assertEqual(device_pass.sdk_root(), sdk)

    def test_attached_devices_parses_only_online_devices(self):
        output = "List of devices attached\nemulator-5554\tdevice\noffline-1\toffline\n\n"
        with patch.object(device_pass, "run", return_value=type("R", (), {"stdout": output})()):
            self.assertEqual(device_pass.attached_devices(Path("adb")), ["emulator-5554"])

    def test_boot_completed(self):
        with patch.object(device_pass, "run", return_value=type("R", (), {"stdout": "1\n"})()):
            self.assertTrue(device_pass.boot_completed(Path("adb"), "emulator-5554"))
        with patch.object(device_pass, "run", return_value=type("R", (), {"stdout": ""})()):
            self.assertFalse(device_pass.boot_completed(Path("adb"), "emulator-5554"))

    def test_wait_for_boot_times_out(self):
        with patch.object(device_pass, "attached_devices", return_value=[]), \
                patch.object(device_pass.time, "sleep"):
            with self.assertRaises(TimeoutError):
                device_pass.wait_for_boot(Path("adb"), 0)


if __name__ == "__main__":
    unittest.main()
