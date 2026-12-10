"""Rete dimostrativa (avvio con --demo): per provare l'app e per le schermate, senza mostrare la propria rete.
© Roberto Di Flumeri
"""
from __future__ import annotations

import ipaddress
import random

from .network import Device, Network
from .vendors import guess_type, is_random_mac, vendor_of

DEMO_NET = Network("192.168.1.5", ipaddress.ip_network("192.168.1.0/24"), "192.168.1.1")

# ip, mac, nome. I MAC usano prefissi reali dei produttori, così il riconoscimento è quello vero.
_DEVICES = [
    ("192.168.1.1", "50:c7:bf:1a:22:01", "Router"),
    ("192.168.1.5", "00:06:5b:3c:9a:10", "PC-Studio"),
    ("192.168.1.8", "f0:18:98:42:aa:31", "iPhone"),
    ("192.168.1.12", "8c:79:f5:21:0c:5e", "Galaxy-S23"),
    ("192.168.1.20", "a8:23:fe:65:73:90", "SmartTV-Salotto"),
    ("192.168.1.25", "00:04:1f:88:12:4f", "PlayStation"),
    ("192.168.1.30", "00:68:eb:5d:61:02", "Stampante"),
    ("192.168.1.34", "00:17:88:11:3e:77", "Luce-Smart"),
    ("192.168.1.48", "00:9e:c8:aa:10:3b", "Telecamera-Esterno"),
    ("192.168.1.50", "00:12:fe:9b:47:20", "Tablet"),
    ("192.168.1.58", "00:71:47:3e:21:0c", "Alexa"),
    ("192.168.1.60", "00:0c:6e:6c:0e:19", "PC-Ufficio"),
    ("192.168.1.62", "00:1a:11:4e:7d:05", "Google-Home"),
]
BLOCKED_DEMO = "00:0c:6e:6c:0e:19"  # nella demo PC-Ufficio risulta bloccato ma ancora connesso
_INTRUDER = ("192.168.1.45", "36:8b:1e:c2:5d:9f", "")
_LATE = ("192.168.1.56", "3a:1c:d2:4e:21:aa", "")


def scan(net: Network = DEMO_NET, progress=None, step: int = 0) -> list[Device]:
    """Il primo giro trova solo i dispositivi di casa; dal secondo compare un intruso, poi un secondo."""
    rows = list(_DEVICES)
    if step >= 1:
        rows.append(_INTRUDER)
    if step >= 2:
        rows.append(_LATE)
    out = []
    for i, (ip, mac, name) in enumerate(rows):
        if progress:
            progress(i + 1, len(rows))
        if step >= 2 and name == "Tablet" and random.random() < 0.2:
            continue  # come nella realtà: un dispositivo in standby salta qualche giro
        short, full = vendor_of(mac)
        rnd = is_random_mac(mac)
        d = Device(ip=ip, mac=mac, name=name, vendor=short, vendor_full=full, random_mac=rnd,
                   is_gateway=ip == net.gateway, is_self=ip == net.local_ip)
        d.type = guess_type(name, short, is_gateway=d.is_gateway, is_self=d.is_self, random_mac=rnd)
        out.append(d)
    out.sort(key=lambda d: ipaddress.ip_address(d.ip))
    return out


def prepare(store) -> None:
    """Prima apertura in modalità demo: casa già configurata, con storico credibile e un dispositivo bloccato."""
    import time
    if not store.is_empty():
        return
    now = time.time()
    store.apply_scan(scan(step=0), now=now - 6 * 86400)
    store.trust_all()
    store.set_status(BLOCKED_DEMO, "blocked")
    # il blocco è di qualche giorno fa (nello storico deve comparire prima degli avvisi)
    store.db.execute("UPDATE devices SET blocked_at = ? WHERE mac = ?", (now - 3 * 86400, BLOCKED_DEMO))
    store.db.execute("UPDATE events SET ts = ? WHERE kind IN ('blocked', 'trusted') AND ts > ?", (now - 3 * 86400, now - 60))
    store.db.commit()
    store.apply_scan(scan(step=0), now=now - 600)
