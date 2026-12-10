"""Archivio locale di GhostScan (SQLite in %APPDATA%\\GhostScan). © Roberto Di Flumeri

Ogni dispositivo è identificato dal MAC. Stati:
- trusted  = autorizzato (uno dei tuoi dispositivi)
- unknown  = mai autorizzato: viene mostrato in rosso come possibile intruso
- blocked  = lo hai bloccato dal router; se ricompare, GhostScan ti avvisa
"""
from __future__ import annotations

import os
import sqlite3
import time
from dataclasses import dataclass
from pathlib import Path

from .network import Device

OFFLINE_AFTER = 5 * 60  # un dispositivo non visto da 5 minuti è "non connesso" (i telefoni in standby saltano qualche scansione)

DEFAULTS = {
    "interval": "60",          # secondi tra una scansione e l'altra con la protezione attiva
    "monitor": "1",            # protezione continua attiva
    "notify": "1",             # notifiche sul desktop
    "close_to_tray": "1",      # chiudendo la finestra resta attivo vicino all'orologio
    "network": "",             # rete da scansionare (vuoto = automatica)
    "router_url": "",          # pagina del router (vuoto = http://<gateway>)
    "operator": "auto",        # operatore per la guida al blocco
}

SCHEMA = """
CREATE TABLE IF NOT EXISTS devices (
    mac TEXT PRIMARY KEY,
    ip TEXT NOT NULL,
    name TEXT NOT NULL DEFAULT '',
    custom_name TEXT NOT NULL DEFAULT '',
    vendor TEXT NOT NULL DEFAULT '',
    vendor_full TEXT NOT NULL DEFAULT '',
    type TEXT NOT NULL DEFAULT 'unknown',
    custom_type TEXT NOT NULL DEFAULT '',
    random_mac INTEGER NOT NULL DEFAULT 0,
    is_gateway INTEGER NOT NULL DEFAULT 0,
    is_self INTEGER NOT NULL DEFAULT 0,
    status TEXT NOT NULL DEFAULT 'unknown',
    first_seen REAL NOT NULL,
    last_seen REAL NOT NULL,
    seen_count INTEGER NOT NULL DEFAULT 1,
    blocked_at REAL NULL
);
CREATE TABLE IF NOT EXISTS events (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    ts REAL NOT NULL,
    kind TEXT NOT NULL,
    mac TEXT NOT NULL DEFAULT '',
    text TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_events_ts ON events(ts);
CREATE TABLE IF NOT EXISTS settings (key TEXT PRIMARY KEY, value TEXT NOT NULL);
"""


def default_path() -> Path:
    base = os.environ.get("GHOSTSCAN_HOME") or os.path.join(os.environ.get("APPDATA", str(Path.home())), "GhostScan")
    return Path(base) / "ghostscan.db"


@dataclass
class Alert:
    kind: str       # "new" (dispositivo sconosciuto entrato) o "blocked_back" (un bloccato è di nuovo connesso)
    mac: str
    title: str
    text: str


class Store:
    def __init__(self, path: Path | None = None):
        self.path = Path(path or default_path())
        self.path.parent.mkdir(parents=True, exist_ok=True)
        self.db = sqlite3.connect(str(self.path), check_same_thread=False)
        self.db.row_factory = sqlite3.Row
        self.db.executescript(SCHEMA)
        self.db.commit()

    # ------------------------------------------------------------ impostazioni

    def get(self, key: str) -> str:
        r = self.db.execute("SELECT value FROM settings WHERE key = ?", (key,)).fetchone()
        return r["value"] if r else DEFAULTS.get(key, "")

    def set(self, key: str, value) -> None:
        self.db.execute("INSERT INTO settings (key, value) VALUES (?, ?) ON CONFLICT(key) DO UPDATE SET value = excluded.value", (key, str(value)))
        self.db.commit()

    # ------------------------------------------------------------ dispositivi

    def devices(self, online_only: bool = False, now: float | None = None) -> list[sqlite3.Row]:
        now = now or time.time()
        sql = "SELECT * FROM devices"
        args: tuple = ()
        if online_only:
            sql += " WHERE last_seen >= ?"
            args = (now - OFFLINE_AFTER,)
        rows = self.db.execute(sql, args).fetchall()
        return sorted(rows, key=lambda r: tuple(int(x) for x in r["ip"].split(".")))

    def device(self, mac: str) -> sqlite3.Row | None:
        return self.db.execute("SELECT * FROM devices WHERE mac = ?", (mac,)).fetchone()

    def is_empty(self) -> bool:
        return self.db.execute("SELECT COUNT(*) FROM devices").fetchone()[0] == 0

    def counts(self, now: float | None = None) -> dict[str, int]:
        online = self.devices(online_only=True, now=now)
        return {
            "online": len(online),
            "unknown": sum(1 for d in online if d["status"] == "unknown"),
            "blocked": self.db.execute("SELECT COUNT(*) FROM devices WHERE status = 'blocked'").fetchone()[0],
            "known": self.db.execute("SELECT COUNT(*) FROM devices").fetchone()[0],
        }

    def apply_scan(self, found: list[Device], now: float | None = None) -> list[Alert]:
        """Salva il risultato di una scansione e restituisce gli avvisi da mostrare."""
        now = now or time.time()
        alerts: list[Alert] = []
        for d in found:
            old = self.device(d.mac)
            label = d.name or d.vendor or "Dispositivo senza nome"
            if old is None:
                # Router e questo PC sono tuoi per definizione: non sono mai intrusi.
                status = "trusted" if d.is_gateway or d.is_self else "unknown"
                self.db.execute(
                    "INSERT INTO devices (mac, ip, name, vendor, vendor_full, type, random_mac, is_gateway, is_self, status, first_seen, last_seen) "
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    (d.mac, d.ip, d.name, d.vendor, d.vendor_full, d.type, int(d.random_mac), int(d.is_gateway), int(d.is_self), status, now, now))
                self.log("new", d.mac, f"Nuovo dispositivo: {label} ({d.ip}, {d.mac})", now)
                if status == "unknown":
                    alerts.append(Alert("new", d.mac, "Dispositivo sconosciuto sulla rete",
                                        f"{label} · {d.ip} · {d.vendor or 'produttore sconosciuto'}"))
                continue
            was_offline = old["last_seen"] < now - OFFLINE_AFTER
            self.db.execute(
                "UPDATE devices SET ip = ?, name = CASE WHEN ? <> '' THEN ? ELSE name END, vendor = ?, vendor_full = ?, type = ?, random_mac = ?, "
                "is_gateway = ?, is_self = ?, last_seen = ?, seen_count = seen_count + 1 WHERE mac = ?",
                (d.ip, d.name, d.name, d.vendor, d.vendor_full, d.type, int(d.random_mac), int(d.is_gateway), int(d.is_self), now, d.mac))
            name = old["custom_name"] or d.name or old["name"] or d.vendor or d.mac
            if was_offline:
                self.log("back", d.mac, f"Di nuovo connesso: {name} ({d.ip})", now)
            if old["status"] == "blocked" and (was_offline or not self._warned_recently(d.mac, now)):
                self.log("blocked_back", d.mac, f"Un dispositivo bloccato è ancora sulla rete: {name} ({d.ip})", now)
                alerts.append(Alert("blocked_back", d.mac, "Dispositivo bloccato ancora connesso",
                                    f"{name} · {d.ip}. Controlla il blocco nel router e cambia la password del Wi-Fi."))
            elif old["status"] == "unknown" and was_offline:
                alerts.append(Alert("new", d.mac, "Dispositivo sconosciuto di nuovo connesso", f"{name} · {d.ip}"))
        self.db.commit()
        return alerts

    def _warned_recently(self, mac: str, now: float) -> bool:
        r = self.db.execute("SELECT MAX(ts) FROM events WHERE kind = 'blocked_back' AND mac = ?", (mac,)).fetchone()[0]
        return bool(r) and r > now - 30 * 60  # al massimo un avviso ogni 30 minuti per lo stesso dispositivo

    def set_status(self, mac: str, status: str) -> None:
        d = self.device(mac)
        if not d or status not in ("trusted", "unknown", "blocked"):
            return
        self.db.execute("UPDATE devices SET status = ?, blocked_at = ? WHERE mac = ?",
                        (status, time.time() if status == "blocked" else None, mac))
        name = display_name(d)
        text = {"trusted": f"Segnato come autorizzato: {name}", "unknown": f"Tolto dai dispositivi autorizzati: {name}",
                "blocked": f"Bloccato dal router: {name} ({mac})"}[status]
        kind = status if status != "unknown" else "untrusted"
        if d["status"] == "blocked" and status != "blocked":
            text, kind = f"Rimosso dai bloccati: {name} ({mac})", "unblocked"
        self.log(kind, mac, text)
        self.db.commit()

    def trust_all(self) -> int:
        n = self.db.execute("UPDATE devices SET status = 'trusted' WHERE status = 'unknown'").rowcount
        self.log("trusted", "", f"Prima scansione: {n} dispositivi segnati come autorizzati")
        self.db.commit()
        return n

    def rename(self, mac: str, name: str, type_: str = "") -> None:
        self.db.execute("UPDATE devices SET custom_name = ?, custom_type = ? WHERE mac = ?", (name.strip()[:40], type_, mac))
        self.db.commit()

    def forget(self, mac: str) -> None:
        d = self.device(mac)
        if d:
            self.log("forget", mac, f"Dimenticato: {display_name(d)} ({mac})")
            self.db.execute("DELETE FROM devices WHERE mac = ?", (mac,))
            self.db.commit()

    # ------------------------------------------------------------ registro

    def log(self, kind: str, mac: str, text: str, ts: float | None = None) -> None:
        self.db.execute("INSERT INTO events (ts, kind, mac, text) VALUES (?, ?, ?, ?)", (ts or time.time(), kind, mac, text))
        # Registro degli ultimi 6 mesi: basta per capire chi è entrato e quando.
        self.db.execute("DELETE FROM events WHERE ts < ?", (time.time() - 183 * 86400,))

    def events(self, limit: int = 500, kinds: tuple[str, ...] = ()) -> list[sqlite3.Row]:
        if kinds:
            marks = ",".join("?" * len(kinds))
            return self.db.execute(f"SELECT * FROM events WHERE kind IN ({marks}) ORDER BY ts DESC, id DESC LIMIT ?", (*kinds, limit)).fetchall()
        return self.db.execute("SELECT * FROM events ORDER BY ts DESC, id DESC LIMIT ?", (limit,)).fetchall()

    def close(self) -> None:
        self.db.close()


def display_name(d) -> str:
    return d["custom_name"] or d["name"] or (f"Dispositivo {d['vendor']}" if d["vendor"] else "Dispositivo senza nome")


def display_type(d) -> str:
    from .vendors import TYPES
    return TYPES.get(d["custom_type"] or d["type"], "Sconosciuto")
