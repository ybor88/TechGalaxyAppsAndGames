"""Scansione della rete locale. © Roberto Di Flumeri

Come trova i dispositivi, senza privilegi di amministratore né driver aggiuntivi:
1. ricava IP del PC, maschera di rete e gateway dalla tabella di routing di Windows (`route print`);
2. manda una richiesta ARP a ogni indirizzo della rete con SendARP di Windows (iphlpapi):
   risponde anche chi ignora il ping, come molti telefoni;
3. aggiunge quello che Windows conosce già (`arp -a`);
4. cerca il nome di ogni dispositivo: DNS del router, poi NetBIOS (PC Windows), poi mDNS (Apple, Android, TV).

Legge soltanto: non modifica nulla sulla rete e sui dispositivi.
"""
from __future__ import annotations

import ctypes
import ipaddress
import re
import socket
import struct
import subprocess
import sys
import time
from concurrent.futures import ThreadPoolExecutor
from dataclasses import dataclass, field

from .vendors import guess_type, is_random_mac, normalize_mac, vendor_of

MAX_HOSTS = 1024  # oltre (reti /21 e più grandi) si scansiona solo la /24 del PC
_NO_WINDOW = 0x08000000 if sys.platform == "win32" else 0  # niente finestre nere dei comandi


@dataclass
class Network:
    local_ip: str
    network: ipaddress.IPv4Network
    gateway: str

    @property
    def cidr(self) -> str:
        return str(self.network)


@dataclass
class Device:
    ip: str
    mac: str
    name: str = ""
    vendor: str = ""
    vendor_full: str = ""
    type: str = "unknown"
    random_mac: bool = False
    is_gateway: bool = False
    is_self: bool = False
    extra: dict = field(default_factory=dict)


def _run(args: list[str], timeout: float = 10) -> str:
    try:
        out = subprocess.run(args, capture_output=True, timeout=timeout, creationflags=_NO_WINDOW)
        return out.stdout.decode("cp850", errors="replace")
    except (OSError, subprocess.SubprocessError):
        return ""


def local_ip() -> str:
    """IP del PC verso Internet (il connect UDP non invia pacchetti)."""
    s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        s.connect(("10.255.255.255", 1))
        return s.getsockname()[0]
    except OSError:
        return "127.0.0.1"
    finally:
        s.close()


_ROUTE = re.compile(r"^\s*(\d+\.\d+\.\d+\.\d+)\s+(\d+\.\d+\.\d+\.\d+)\s+(\S+)\s+(\d+\.\d+\.\d+\.\d+)\s+\d+", re.M)


def detect_network(override: str = "") -> Network:
    """Rete del PC. Le righe di `route print` sono numeriche: funziona con Windows in qualsiasi lingua."""
    ip = local_ip()
    routes = _ROUTE.findall(_run(["route", "print", "-4"]))
    gateway = ""
    net = None
    for dest, mask, gw, iface in routes:
        if iface != ip:
            continue
        if dest == "0.0.0.0" and mask == "0.0.0.0" and not gateway:
            gateway = gw
        elif mask not in ("255.255.255.255", "0.0.0.0") and not dest.startswith(("224.", "255.")):
            cand = ipaddress.ip_network(f"{dest}/{mask}", strict=False)
            if ipaddress.ip_address(ip) in cand and (net is None or cand.prefixlen > net.prefixlen):
                net = cand
    if override:
        net = ipaddress.ip_network(override, strict=False)
    if net is None:
        net = ipaddress.ip_network(f"{ip}/24", strict=False)
    if net.num_addresses > MAX_HOSTS + 2:
        net = ipaddress.ip_network(f"{ip}/24", strict=False)
    return Network(ip, net, gateway)


# ---------------------------------------------------------------- ARP

def _send_arp(ip: str) -> str:
    """MAC di un IP della rete locale con SendARP (Windows), "" se non risponde (attesa massima circa 3 s)."""
    if sys.platform != "win32":
        return ""
    buf = (ctypes.c_ubyte * 8)()
    ln = ctypes.c_ulong(6)
    dest = struct.unpack("<L", socket.inet_aton(ip))[0]
    if ctypes.windll.iphlpapi.SendARP(ctypes.c_ulong(dest), ctypes.c_ulong(0), buf, ctypes.byref(ln)) != 0:
        return ""
    mac = ":".join(f"{b:02x}" for b in buf[: ln.value])
    return normalize_mac(mac)


def arp_table(local: str) -> dict[str, str]:
    """Voci già note a Windows (`arp -a`) per l'interfaccia del PC: {ip: mac}."""
    out, section = {}, False
    for line in _run(["arp", "-a"]).splitlines():
        head = re.search(r":\s*(\d+\.\d+\.\d+\.\d+)\s+---", line)
        if head:
            section = head.group(1) == local
            continue
        m = re.match(r"\s*(\d+\.\d+\.\d+\.\d+)\s+([0-9a-fA-F]{2}(?:-[0-9a-fA-F]{2}){5})\s", line)
        if section and m:
            out[m.group(1)] = normalize_mac(m.group(2))
    return out


def _usable(mac: str) -> bool:
    return bool(mac) and mac not in ("ff:ff:ff:ff:ff:ff", "00:00:00:00:00:00") and not mac.startswith("01:00:5e")


# ---------------------------------------------------------------- nomi

def _reverse_dns(ip: str) -> str:
    try:
        name = socket.gethostbyaddr(ip)[0]
    except OSError:
        return ""
    return _clean_name(name)


def _clean_name(name: str) -> str:
    name = name.strip().rstrip(".")
    # dominio del router (es. .homenet.telecomitalia.it, .lan, .home, .local): non serve
    return name.split(".")[0] if name and not re.fullmatch(r"[\d.]+", name) else ""


def _netbios(ip: str, timeout: float = 0.8) -> str:
    """Nome NetBIOS (PC Windows, NAS, stampanti) con una richiesta "node status" sulla porta UDP 137."""
    q = struct.pack(">HHHHHH", 0x4753, 0, 1, 0, 0, 0) + b"\x20" + b"CKAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" + b"\x00" + struct.pack(">HH", 0x21, 1)
    s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    s.settimeout(timeout)
    try:
        s.sendto(q, (ip, 137))
        data, _ = s.recvfrom(1024)
        n = data[56]
        for i in range(n):
            entry = data[57 + i * 18: 57 + (i + 1) * 18]
            nm, suffix, flags = entry[:15].decode("ascii", "replace").strip(), entry[15], struct.unpack(">H", entry[16:18])[0]
            if suffix == 0x00 and not flags & 0x8000:  # nome del computer, non di gruppo
                return nm
    except (OSError, IndexError, struct.error):
        return ""
    finally:
        s.close()
    return ""


def _mdns(ip: str, timeout: float = 0.8) -> str:
    """Nome mDNS/Bonjour (iPhone, Mac, Android, TV): domanda PTR "unicast" direttamente al dispositivo."""
    rev = ".".join(reversed(ip.split("."))) + ".in-addr.arpa"
    qname = b"".join(bytes([len(p)]) + p.encode() for p in rev.split(".")) + b"\x00"
    q = struct.pack(">HHHHHH", 0, 0, 1, 0, 0, 0) + qname + struct.pack(">HH", 12, 0x8001)
    s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    s.settimeout(timeout)
    try:
        s.sendto(q, (ip, 5353))
        data, _ = s.recvfrom(2048)
        an = struct.unpack(">H", data[6:8])[0]
        if not an:
            return ""
        pos = 12 + len(qname) + 4 if struct.unpack(">H", data[4:6])[0] else 12
        pos = _skip_name(data, pos) + 10
        return _clean_name(_read_name(data, pos))
    except (OSError, IndexError, struct.error):
        return ""
    finally:
        s.close()


def _skip_name(d: bytes, p: int) -> int:
    while d[p]:
        if d[p] & 0xC0 == 0xC0:
            return p + 2
        p += d[p] + 1
    return p + 1


def _read_name(d: bytes, p: int, depth: int = 0) -> str:
    parts = []
    while d[p] and depth < 10:
        if d[p] & 0xC0 == 0xC0:
            return ".".join(parts + [_read_name(d, ((d[p] & 0x3F) << 8) | d[p + 1], depth + 1)])
        parts.append(d[p + 1: p + 1 + d[p]].decode("utf-8", "replace"))
        p += d[p] + 1
    return ".".join(parts)


def resolve_name(ip: str) -> str:
    return _reverse_dns(ip) or _netbios(ip) or _mdns(ip)


# ---------------------------------------------------------------- scansione completa

def scan(net: Network, progress=None, workers: int = 128) -> list[Device]:
    """Scansione della rete. progress(fatto, totale) viene chiamata durante la ricerca."""
    hosts = [str(h) for h in net.network.hosts()]
    found: dict[str, str] = {}
    done = 0
    total = len(hosts) + 1
    with ThreadPoolExecutor(workers) as ex:
        for ip, mac in zip(hosts, ex.map(_send_arp, hosts)):
            done += 1
            if _usable(mac):
                found[ip] = mac
            if progress and done % 8 == 0:
                progress(done, total)
    for ip, mac in arp_table(net.local_ip).items():
        if ip not in found and _usable(mac) and ipaddress.ip_address(ip) in net.network:
            found[ip] = mac

    with ThreadPoolExecutor(32) as ex:
        names = dict(zip(found, ex.map(resolve_name, found)))
    if progress:
        progress(total, total)

    devices = []
    for ip, mac in found.items():
        short, full = vendor_of(mac)
        rnd = is_random_mac(mac)
        d = Device(ip=ip, mac=mac, name=names.get(ip, ""), vendor=short, vendor_full=full, random_mac=rnd,
                   is_gateway=ip == net.gateway, is_self=ip == net.local_ip)
        d.type = guess_type(d.name, d.vendor, is_gateway=d.is_gateway, is_self=d.is_self, random_mac=rnd)
        devices.append(d)
    devices.sort(key=lambda d: ipaddress.ip_address(d.ip))
    return devices


def measure(net: Network) -> float:
    """Durata indicativa di una scansione (secondi), per dimensionare il controllo continuo."""
    t = time.time()
    scan(net)
    return time.time() - t
