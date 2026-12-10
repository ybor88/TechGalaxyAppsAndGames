"""Produttore dal MAC e tipo di dispositivo. © Roberto Di Flumeri

Il produttore viene dai primi 24 bit del MAC (o 28/36 per i blocchi piccoli), con il database
pubblico "manuf" di Wireshark salvato in data/manuf.tsv.gz. Il tipo è una deduzione: nome del
dispositivo, produttore e ruolo in rete (il router è il gateway).
"""
from __future__ import annotations

import gzip
import re
from functools import lru_cache
from pathlib import Path

DATA = Path(__file__).resolve().parent.parent / "data" / "manuf.tsv.gz"

# Tipi mostrati nell'app (chiave interna -> etichetta)
TYPES = {
    "router": "Router",
    "repeater": "Ripetitore / AP",
    "computer": "Computer",
    "smartphone": "Smartphone",
    "tablet": "Tablet",
    "tv": "Smart TV",
    "console": "Console",
    "printer": "Stampante",
    "camera": "Telecamera IP",
    "speaker": "Smart speaker",
    "iot": "IoT / Smart home",
    "nas": "NAS",
    "unknown": "Sconosciuto",
}


@lru_cache(maxsize=1)
def _db() -> dict[int, dict[str, tuple[str, str]]]:
    """{bit: {prefisso_hex: (nome breve, nome completo)}}"""
    out: dict[int, dict[str, tuple[str, str]]] = {24: {}, 28: {}, 36: {}}
    if not DATA.exists():
        return out
    with gzip.open(DATA, "rt", encoding="utf-8") as f:
        for line in f:
            if line.startswith("#"):
                continue
            parts = line.rstrip("\n").split("\t")
            if len(parts) < 4:
                continue
            hexs, bits, short, full = parts[0], int(parts[1]), parts[2], parts[3]
            out.setdefault(bits, {})[hexs[: bits // 4]] = (short, full)
    return out


def normalize_mac(mac: str) -> str:
    h = re.sub(r"[^0-9a-fA-F]", "", mac or "").lower()
    return ":".join(h[i:i + 2] for i in range(0, 12, 2)) if len(h) == 12 else ""


def is_random_mac(mac: str) -> bool:
    """MAC "privato" (amministrato localmente): telefoni e PC moderni ne usano uno casuale per ogni Wi-Fi."""
    m = normalize_mac(mac)
    return bool(m) and bool(int(m[:2], 16) & 0x02)


def vendor_of(mac: str) -> tuple[str, str]:
    """(nome breve, nome completo) del produttore, oppure ("", "")."""
    m = normalize_mac(mac).replace(":", "")
    if not m:
        return "", ""
    db = _db()
    for bits in (36, 28, 24):
        hit = db.get(bits, {}).get(m[: bits // 4])
        if hit:
            return _pretty(hit[0], hit[1]), hit[1]
    return "", ""


_NICE = {
    "apple": "Apple", "samsung": "Samsung", "tp-link": "TP-Link", "tplink": "TP-Link", "xiaomi": "Xiaomi",
    "huawei": "Huawei", "honor": "Honor", "sony": "Sony", "lg": "LG", "lgelectr": "LG", "google": "Google",
    "amazon": "Amazon", "intel": "Intel", "dell": "Dell", "hp": "HP", "hewlettp": "HP", "lenovo": "Lenovo",
    "asus": "ASUS", "asustek": "ASUS", "microsoft": "Microsoft", "nintendo": "Nintendo", "avm": "AVM (FRITZ!)",
    "philips": "Philips", "signify": "Philips Hue", "espressif": "Espressif (IoT)", "raspberr": "Raspberry Pi",
    "netgear": "Netgear", "zte": "ZTE", "technico": "Technicolor", "sagemcom": "Sagemcom", "epson": "Epson",
    "seikoeps": "Epson", "canon": "Canon", "brother": "Brother", "oneplus": "OnePlus", "oppo": "OPPO",
    "realme": "realme", "motorola": "Motorola", "hikvisio": "Hikvision", "synology": "Synology",
    "sonos": "Sonos", "tuya": "Tuya", "shelly": "Shelly", "ubiquiti": "Ubiquiti", "murata": "Murata",
    "vantiva": "Vantiva (Technicolor)", "arcadyan": "Arcadyan", "askey": "Askey", "fritz": "AVM (FRITZ!)",
}


def _pretty(short: str, full: str) -> str:
    key = re.sub(r"[^a-z\-]", "", short.lower())
    for k, v in _NICE.items():
        if key.startswith(k):
            return v
    name = re.sub(r"\b(Co|Corp|Corporation|Inc|Ltd|LLC|GmbH|Limited|Technologies|Technology|Electronics|Communication[s]?)\b\.?,?", "", full).strip(" ,.")
    name = re.sub(r"\s+", " ", name)
    return name[:24] if name else short


# Parole chiave nel nome del dispositivo (o del produttore) -> tipo. L'ordine conta.
_NAME_RULES = [
    ("repeater", r"\b(tl-wa|re[0-9]{3}|repeater|extender|ripetitore|mesh|deco|-ap-|\bap\b|access ?point)"),
    ("printer", r"(printer|stampante|epson|canon|brother|^brn|^npi|officejet|laserjet|deskjet|envy)"),
    ("camera", r"(cam\b|camera|ipcam|ezviz|hikvision|imou|reolink|tapo-?c|dahua|yi-?home)"),
    ("console", r"(playstation|ps4|ps5|xbox|nintendo|switch)"),
    ("tv", r"(\btv\b|smart-?tv|bravia|webos|tizen|chromecast|fire-?tv|firestick|roku|androidtv|google-?tv|\[tv\])"),
    ("speaker", r"(echo|alexa|google-?home|nest-?(mini|audio|hub)|sonos|homepod)"),
    ("tablet", r"(ipad|tablet|galaxy-?tab|\btab\b|mediapad|matepad)"),
    ("smartphone", r"(iphone|android|galaxy|honor|redmi|xiaomi|poco|oppo|realme|huawei|pixel|oneplus|motorola|moto-|nokia|smartphone)"),
    ("nas", r"(nas\b|synology|diskstation|qnap)"),
    ("iot", r"(esp[-_0-9]|luce|light|lamp|tuya|shelly|sonoff|hue|tapo-?p|smart-?plug|presa|lampadina|bulb|tasmota|meross|ring-)"),
    ("computer", r"(desktop-|laptop-|^pc-|-pc\b|\bpc\b|macbook|imac|mac-?mini|notebook|workstation|thinkpad|surface)"),
]

_VENDOR_TYPES = [
    ("printer", ("Epson", "Canon", "Brother")),
    ("camera", ("Hikvision",)),
    ("console", ("Nintendo",)),
    ("iot", ("Espressif (IoT)", "Philips Hue", "Tuya", "Shelly")),
    ("speaker", ("Sonos",)),
    ("nas", ("Synology",)),
    ("computer", ("Intel", "Dell", "Lenovo", "Raspberry Pi")),
    ("smartphone", ("Honor", "OnePlus", "OPPO", "realme", "Motorola")),
]


def guess_type(name: str, vendor: str, *, is_gateway: bool = False, is_self: bool = False, random_mac: bool = False) -> str:
    if is_gateway:
        return "router"
    if is_self:
        return "computer"
    n = (name or "").lower()
    for kind, rx in _NAME_RULES:
        if n and re.search(rx, n):
            return kind
    for kind, vendors in _VENDOR_TYPES:
        if vendor in vendors:
            return kind
    # Un MAC casuale senza nome non dice nulla: di solito è un telefono o un tablet, ma non lo indoviniamo.
    return "unknown"
