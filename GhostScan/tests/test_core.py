"""Test del nucleo di GhostScan (senza rete e senza interfaccia). © Roberto Di Flumeri"""
import os
import sys
import tempfile
import time
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from ghostscan import demo, routers  # noqa: E402
from ghostscan.network import Device  # noqa: E402
from ghostscan.store import OFFLINE_AFTER, Store  # noqa: E402
from ghostscan.vendors import guess_type, is_random_mac, normalize_mac, vendor_of  # noqa: E402


class VendorTests(unittest.TestCase):
    def test_normalize(self):
        self.assertEqual(normalize_mac("50-C7-BF-1A-22-01"), "50:c7:bf:1a:22:01")

    def test_vendor(self):
        self.assertEqual(vendor_of("50:c7:bf:00:00:01")[0], "TP-Link")
        self.assertEqual(vendor_of("f0:18:98:00:00:01")[0], "Apple")
        self.assertEqual(vendor_of("36:8b:1e:c2:5d:9f")[0], "")

    def test_random_mac(self):
        self.assertTrue(is_random_mac("36:8b:1e:c2:5d:9f"))
        self.assertFalse(is_random_mac("50:c7:bf:1a:22:01"))

    def test_types(self):
        self.assertEqual(guess_type("", "TP-Link", is_gateway=True), "router")
        self.assertEqual(guess_type("iPhone", "Apple"), "smartphone")
        self.assertEqual(guess_type("", "", random_mac=True), "unknown")


class StoreTests(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.store = Store(Path(self.tmp.name) / "t.db")

    def tearDown(self):
        self.store.close()
        self.tmp.cleanup()

    def dev(self, ip, mac, **kw):
        return Device(ip=ip, mac=mac, **kw)

    def test_first_and_new(self):
        now = time.time()
        gw = self.dev("192.168.1.1", "50:c7:bf:1a:22:01", is_gateway=True)
        pc = self.dev("192.168.1.5", "00:06:5b:3c:9a:10", is_self=True)
        phone = self.dev("192.168.1.8", "f0:18:98:42:aa:31", name="iPhone")
        alerts = self.store.apply_scan([gw, pc, phone], now)
        self.assertEqual([a.mac for a in alerts], [phone.mac])          # router e PC non sono mai intrusi
        self.assertEqual(self.store.trust_all(), 1)
        intruder = self.dev("192.168.1.45", "36:8b:1e:c2:5d:9f")
        alerts = self.store.apply_scan([gw, pc, phone, intruder], now + 60)
        self.assertEqual([(a.kind, a.mac) for a in alerts], [("new", intruder.mac)])
        self.assertEqual(self.store.apply_scan([gw, pc, phone, intruder], now + 120), [])   # nessun avviso ripetuto
        c = self.store.counts(now + 120)
        self.assertEqual((c["online"], c["unknown"], c["blocked"]), (4, 1, 0))

    def test_blocked_comes_back(self):
        now = time.time()
        x = self.dev("192.168.1.45", "36:8b:1e:c2:5d:9f")
        self.store.apply_scan([x], now)
        self.store.set_status(x.mac, "blocked")
        a = self.store.apply_scan([x], now + 60)
        self.assertEqual([y.kind for y in a], ["blocked_back"])
        self.assertEqual(self.store.apply_scan([x], now + 120), [])     # al massimo un avviso ogni 30 minuti
        later = now + 120 + OFFLINE_AFTER + 10
        self.assertEqual([y.kind for y in self.store.apply_scan([x], later)], ["blocked_back"])
        self.store.set_status(x.mac, "trusted")
        kinds = [e["kind"] for e in self.store.events(kinds=("blocked", "unblocked", "blocked_back"))]
        self.assertIn("unblocked", kinds)
        self.assertIn("blocked", kinds)

    def test_rename_forget(self):
        x = self.dev("192.168.1.45", "36:8b:1e:c2:5d:9f")
        self.store.apply_scan([x])
        self.store.rename(x.mac, "Telefono di Anna", "smartphone")
        d = self.store.device(x.mac)
        self.assertEqual((d["custom_name"], d["custom_type"]), ("Telefono di Anna", "smartphone"))
        self.store.forget(x.mac)
        self.assertIsNone(self.store.device(x.mac))

    def test_demo_matches_poster(self):
        demo.prepare(self.store)
        for step in (1, 2):
            self.store.apply_scan([d for d in demo.scan(step=step)])
        c = self.store.counts()
        self.assertEqual(c["unknown"], 2)
        self.assertEqual(c["blocked"], 1)
        self.assertGreaterEqual(c["online"], 14)


class RouterTests(unittest.TestCase):
    def test_detect(self):
        self.assertEqual(routers.detect_operator("modemtim.homenet.telecomitalia.it", ""), "tim")
        self.assertEqual(routers.detect_operator("fritz.box", "AVM"), "fritz")
        self.assertEqual(routers.detect_operator("", "Sagemcom"), "other")

    def test_guide(self):
        steps = routers.guide("tim", "36:8b:1e:c2:5d:9f", "http://192.168.1.1", True)
        text = " ".join(t for _, t in steps)
        self.assertIn("36:8B:1E:C2:5D:9F", text)
        self.assertTrue(any("casuale" in t.lower() for t, _ in steps))
        self.assertIn("WPA", text)


if __name__ == "__main__":
    unittest.main()
