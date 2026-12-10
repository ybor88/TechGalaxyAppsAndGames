"""Componenti dell'interfaccia di GhostScan. © Roberto Di Flumeri"""
from __future__ import annotations

import time
import webbrowser
from datetime import datetime
from pathlib import Path

from PySide6.QtCore import QRectF, QSize, Qt, Signal
from PySide6.QtGui import QColor, QFont, QGuiApplication, QIcon, QPainter, QPixmap
from PySide6.QtWidgets import (QComboBox, QDialog, QFrame, QGridLayout, QHBoxLayout, QLabel, QLineEdit, QPushButton,
                               QVBoxLayout, QWidget)

from .. import routers
from ..store import OFFLINE_AFTER, display_name, display_type
from ..vendors import TYPES
from . import theme

ASSETS = Path(__file__).resolve().parents[2] / "assets"


def glyph_icon(key: str, color: str = theme.GREEN, size: int = 20) -> QIcon:
    """Icona disegnata con il font di sistema di Windows (nessun file immagine da distribuire)."""
    ch = theme.GLYPH.get("router_t" if key == "router" else key, theme.GLYPH["unknown"])
    pm = QPixmap(size * 2, size * 2)
    pm.fill(Qt.transparent)
    p = QPainter(pm)
    p.setRenderHint(QPainter.TextAntialiasing)
    f = QFont()
    f.setFamilies([x.strip() for x in theme.ICON_FONT.split(",")])
    f.setPixelSize(int(size * 1.5))
    p.setFont(f)
    p.setPen(QColor(color))
    p.drawText(QRectF(0, 0, size * 2, size * 2), Qt.AlignCenter, ch)
    p.end()
    return QIcon(pm)


def when(ts: float | None) -> str:
    if not ts:
        return "—"
    d = datetime.fromtimestamp(ts)
    today = datetime.now().date()
    if d.date() == today:
        return f"Oggi, {d:%H:%M}"
    if (today - d.date()).days == 1:
        return f"Ieri, {d:%H:%M}"
    return f"{d:%d/%m/%Y, %H:%M}"


def ago(ts: float) -> str:
    s = max(0, int(time.time() - ts))
    if s < 60:
        return "pochi secondi fa"
    if s < 3600:
        return f"{s // 60} min fa"
    return when(ts)


def is_online(d) -> bool:
    return d["last_seen"] >= time.time() - OFFLINE_AFTER


def status_of(d) -> tuple[str, str]:
    """(testo, colore) dello stato come lo vede l'utente."""
    online = is_online(d)
    if d["status"] == "blocked":
        return ("Bloccato · connesso!" if online else "Bloccato"), (theme.RED if online else theme.AMBER)
    if d["status"] == "unknown":
        return ("Sconosciuto" if online else "Sconosciuto · offline"), theme.RED
    return ("Connesso" if online else "Non connesso"), (theme.GREEN if online else theme.MUTED)


def details_text(d) -> str:
    return "\n".join([
        f"Nome: {display_name(d)}",
        f"Indirizzo IP: {d['ip']}",
        f"MAC: {d['mac'].upper()}" + (" (casuale/privato)" if d["random_mac"] else ""),
        f"Produttore: {d['vendor_full'] or d['vendor'] or 'Sconosciuto'}",
        f"Tipo: {display_type(d)}",
        f"Stato: {status_of(d)[0]}",
        f"Prima rilevazione: {when(d['first_seen'])}",
        f"Ultima attività: {when(d['last_seen'])}",
    ])


def label(text: str = "", name: str = "", wrap: bool = False) -> QLabel:
    lb = QLabel(text)
    if name:
        lb.setObjectName(name)
    lb.setWordWrap(wrap)
    return lb


def separator() -> QFrame:
    f = QFrame()
    f.setObjectName("sep")
    f.setFixedHeight(1)
    return f


class StatCard(QFrame):
    def __init__(self, icon: str, title: str, color: str):
        super().__init__()
        self.setObjectName("card")
        self.color = color
        lay = QHBoxLayout(self)
        lay.setContentsMargins(16, 12, 16, 12)
        ic = QLabel()
        ic.setPixmap(glyph_icon(icon, color, 22).pixmap(QSize(40, 40)))
        lay.addWidget(ic)
        box = QVBoxLayout()
        box.setSpacing(0)
        self.value = label("0", "cardValue")
        self.value.setStyleSheet(f"color: {color};")
        box.addWidget(self.value)
        box.addWidget(label(title, "cardLabel"))
        lay.addLayout(box, 1)

    def set(self, value, color: str | None = None) -> None:
        self.value.setText(str(value))
        self.value.setStyleSheet(f"color: {color or self.color};")


class DetailPanel(QFrame):
    """Scheda del dispositivo selezionato, come nel pannello a destra del poster."""
    block = Signal(str)
    unblock = Signal(str)
    trust = Signal(str, bool)
    rename = Signal(str)
    forget = Signal(str)

    def __init__(self):
        super().__init__()
        self.setObjectName("card")
        self.mac = ""
        lay = QVBoxLayout(self)
        lay.setContentsMargins(18, 18, 18, 18)
        lay.setSpacing(10)
        lay.addWidget(label("DETTAGLI DISPOSITIVO", "muted"))
        head = QHBoxLayout()
        self.icon = QLabel()
        head.addWidget(self.icon)
        names = QVBoxLayout()
        names.setSpacing(2)
        self.name = label("", "title", wrap=True)
        self.state = label("")
        names.addWidget(self.name)
        names.addWidget(self.state)
        head.addLayout(names, 1)
        lay.addLayout(head)
        lay.addWidget(separator())
        grid = QGridLayout()
        grid.setVerticalSpacing(8)
        self.fields: dict[str, QLabel] = {}
        for i, key in enumerate(("Indirizzo IP", "MAC", "Produttore", "Tipo", "Prima rilevazione", "Ultima attività", "Rilevamenti")):
            grid.addWidget(label(key, "muted"), i, 0, Qt.AlignTop)
            v = label("", wrap=True)
            v.setTextInteractionFlags(Qt.TextSelectableByMouse)
            grid.addWidget(v, i, 1)
            self.fields[key] = v
        grid.setColumnStretch(1, 1)
        lay.addLayout(grid)
        self.note = label("", wrap=True)
        lay.addWidget(self.note)
        lay.addStretch(1)
        self.btn_block = QPushButton(glyph_icon("block", "#ffd6da", 14), "  Blocca dalla rete")
        self.btn_block.setObjectName("danger")
        self.btn_block.clicked.connect(lambda: self.block.emit(self.mac))
        self.btn_unblock = QPushButton(glyph_icon("check", theme.TEXT, 14), "  Rimuovi dai bloccati")
        self.btn_unblock.clicked.connect(lambda: self.unblock.emit(self.mac))
        self.btn_trust = QPushButton(glyph_icon("check", "#00140a", 14), "  Segna come autorizzato")
        self.btn_trust.setObjectName("primary")
        self.btn_trust.clicked.connect(lambda: self.trust.emit(self.mac, True))
        self.btn_untrust = QPushButton("Togli dagli autorizzati")
        self.btn_untrust.clicked.connect(lambda: self.trust.emit(self.mac, False))
        row = QHBoxLayout()
        self.btn_copy = QPushButton(glyph_icon("copy", theme.TEXT, 14), " Copia dettagli")
        self.btn_copy.clicked.connect(self._copy)
        self.btn_rename = QPushButton(glyph_icon("edit", theme.TEXT, 14), " Rinomina")
        self.btn_rename.clicked.connect(lambda: self.rename.emit(self.mac))
        row.addWidget(self.btn_copy)
        row.addWidget(self.btn_rename)
        self.btn_forget = QPushButton(glyph_icon("delete", theme.MUTED, 14), " Dimentica dispositivo")
        self.btn_forget.setToolTip("Lo cancella dall'elenco: se si riconnette verrà trattato come nuovo")
        self.btn_forget.clicked.connect(lambda: self.forget.emit(self.mac))
        for w in (self.btn_block, self.btn_unblock, self.btn_trust, self.btn_untrust):
            lay.addWidget(w)
        lay.addLayout(row)
        lay.addWidget(self.btn_forget)
        self._row = None
        self.show_device(None)

    def show_device(self, d) -> None:
        self._row = d
        self.mac = d["mac"] if d else ""
        self.btn_copy.setText(" Copia dettagli")
        for w in self.findChildren(QPushButton):
            w.setVisible(bool(d))
        if not d:
            self.icon.clear()
            self.name.setText("Nessun dispositivo selezionato")
            self.state.setText("")
            for v in self.fields.values():
                v.setText("—")
            self.note.setText("Seleziona un dispositivo nella tabella per vederne i dettagli.")
            self.note.setObjectName("muted")
            return
        text, color = status_of(d)
        self.icon.setPixmap(glyph_icon(d["custom_type"] or d["type"], color, 26).pixmap(QSize(52, 52)))
        self.name.setText(display_name(d))
        self.state.setText(f"● {text}")
        self.state.setStyleSheet(f"color: {color}; font-weight: 600;")
        f = self.fields
        f["Indirizzo IP"].setText(d["ip"])
        f["MAC"].setText(d["mac"].upper())
        f["Produttore"].setText(d["vendor_full"] or d["vendor"] or "Sconosciuto")
        f["Tipo"].setText(display_type(d))
        f["Prima rilevazione"].setText(when(d["first_seen"]))
        f["Ultima attività"].setText(ago(d["last_seen"]) if is_online(d) else when(d["last_seen"]))
        f["Rilevamenti"].setText(str(d["seen_count"]))
        notes = []
        if d["is_gateway"]:
            notes.append("È il tuo router: è lui che decide chi entra nella rete.")
        if d["is_self"]:
            notes.append("È questo computer.")
        if d["random_mac"]:
            notes.append("Usa un MAC casuale (privato): è normale per telefoni e tablet recenti, ma il produttore non si può riconoscere.")
        if d["status"] == "unknown":
            notes.append("Non l'hai mai autorizzato. Se non sai cos'è, bloccalo dal router.")
        if d["status"] == "blocked" and is_online(d):
            notes.append("È bloccato ma è ancora connesso: controlla il blocco nel router e cambia la password del Wi-Fi.")
        self.note.setText("\n\n".join(notes))
        self.note.setStyleSheet(f"color: {theme.RED if d['status'] != 'trusted' else theme.MUTED};")
        own = bool(d["is_gateway"] or d["is_self"])
        self.btn_block.setVisible(d["status"] != "blocked" and not own)
        self.btn_unblock.setVisible(d["status"] == "blocked")
        self.btn_trust.setVisible(d["status"] != "trusted")
        self.btn_untrust.setVisible(d["status"] == "trusted" and not own)
        self.btn_forget.setVisible(not own)

    def _copy(self) -> None:
        if self._row:
            QGuiApplication.clipboard().setText(details_text(self._row))
            self.btn_copy.setText(" Copiato!")


class BlockDialog(QDialog):
    """Blocco guidato dal router: GhostScan non attacca nessuno, il blocco lo fa il router."""

    def __init__(self, parent, d, operator: str, router_url: str):
        super().__init__(parent)
        self.setWindowTitle("Blocca dalla rete — GhostScan")
        self.setMinimumWidth(560)
        self.mac = d["mac"].upper()
        self.router_url = router_url
        QGuiApplication.clipboard().setText(self.mac)
        lay = QVBoxLayout(self)
        lay.setContentsMargins(22, 20, 22, 20)
        lay.setSpacing(12)
        head = QHBoxLayout()
        ic = QLabel()
        ic.setPixmap(glyph_icon("block", theme.RED, 22).pixmap(QSize(44, 44)))
        head.addWidget(ic)
        t = QVBoxLayout()
        t.addWidget(label(f"Blocca {display_name(d)}", "title"))
        t.addWidget(label(f"{d['ip']} · MAC {self.mac} · {d['vendor'] or 'produttore sconosciuto'}", "muted"))
        head.addLayout(t, 1)
        lay.addLayout(head)
        op = routers.OPERATORS.get(operator, "il tuo router")
        lay.addWidget(label(f"Il blocco si fa dal router ({op}): è l'unico che può davvero tenere fuori un dispositivo. "
                            "Il MAC è già stato copiato negli appunti.", wrap=True))
        lay.addWidget(separator())
        for i, (title, text) in enumerate(routers.guide(operator, self.mac, router_url, bool(d["random_mac"])), 1):
            row = QHBoxLayout()
            n = label(str(i), "stepNum")
            n.setAlignment(Qt.AlignCenter)
            row.addWidget(n, 0, Qt.AlignTop)
            col = QVBoxLayout()
            col.setSpacing(2)
            tl = label(title)
            tl.setStyleSheet("font-weight: 700;" + (f"color: {theme.AMBER};" if "Attenzione" in title else ""))
            col.addWidget(tl)
            col.addWidget(label(text, "muted", wrap=True))
            row.addLayout(col, 1)
            lay.addLayout(row)
        lay.addWidget(separator())
        btns = QHBoxLayout()
        b_copy = QPushButton(glyph_icon("copy", theme.TEXT, 14), " Copia MAC")
        b_copy.clicked.connect(lambda: (QGuiApplication.clipboard().setText(self.mac), b_copy.setText(" MAC copiato")))
        b_open = QPushButton(glyph_icon("open", theme.TEXT, 14), " Apri il router")
        b_open.clicked.connect(lambda: webbrowser.open(self.router_url))
        b_done = QPushButton(glyph_icon("check", "#00140a", 14), " Ho bloccato il dispositivo")
        b_done.setObjectName("primary")
        b_done.clicked.connect(self.accept)
        b_cancel = QPushButton("Annulla")
        b_cancel.clicked.connect(self.reject)
        btns.addWidget(b_copy)
        btns.addWidget(b_open)
        btns.addStretch(1)
        btns.addWidget(b_cancel)
        btns.addWidget(b_done)
        lay.addLayout(btns)


class RenameDialog(QDialog):
    def __init__(self, parent, d):
        super().__init__(parent)
        self.setWindowTitle("Rinomina dispositivo — GhostScan")
        self.setMinimumWidth(380)
        lay = QVBoxLayout(self)
        lay.setContentsMargins(20, 18, 20, 18)
        lay.addWidget(label("Nome", "muted"))
        self.name = QLineEdit(d["custom_name"] or d["name"])
        self.name.setPlaceholderText(display_name(d))
        self.name.setMaxLength(40)
        lay.addWidget(self.name)
        lay.addWidget(label("Tipo", "muted"))
        self.type = QComboBox()
        self.type.addItem(f"Automatico ({TYPES.get(d['type'], 'Sconosciuto')})", "")
        for k, v in TYPES.items():
            self.type.addItem(glyph_icon(k, theme.GREEN, 14), v, k)
        i = self.type.findData(d["custom_type"])
        self.type.setCurrentIndex(max(0, i))
        lay.addWidget(self.type)
        row = QHBoxLayout()
        row.addStretch(1)
        c = QPushButton("Annulla")
        c.clicked.connect(self.reject)
        ok = QPushButton("Salva")
        ok.setObjectName("primary")
        ok.clicked.connect(self.accept)
        row.addWidget(c)
        row.addWidget(ok)
        lay.addLayout(row)


class FirstRunDialog(QDialog):
    """Alla prima scansione GhostScan non sa quali dispositivi sono tuoi: lo chiede."""

    def __init__(self, parent, devices):
        super().__init__(parent)
        self.setWindowTitle("Benvenuto in GhostScan")
        self.setMinimumWidth(520)
        lay = QVBoxLayout(self)
        lay.setContentsMargins(24, 22, 24, 22)
        lay.setSpacing(12)
        logo = QLabel()
        logo.setPixmap(QPixmap(str(ASSETS / "logo.png")).scaled(72, 72, Qt.KeepAspectRatio, Qt.SmoothTransformation))
        lay.addWidget(logo, 0, Qt.AlignHCenter)
        t = label(f"Ho trovato {len(devices)} dispositivi sulla tua rete", "title")
        t.setAlignment(Qt.AlignCenter)
        lay.addWidget(t)
        names = ", ".join(display_name(d) for d in devices[:12]) + ("…" if len(devices) > 12 else "")
        lay.addWidget(label(names, "muted", wrap=True))
        lay.addWidget(label("Se in questo momento sulla rete ci sono solo i tuoi dispositivi, autorizzali tutti: da adesso "
                            "GhostScan ti avviserà solo quando entra qualcuno di nuovo. Altrimenti controllali uno per uno "
                            "e premi \"Segna come autorizzato\" su quelli che riconosci.", wrap=True))
        row = QHBoxLayout()
        later = QPushButton("Li controllo uno per uno")
        later.clicked.connect(self.reject)
        ok = QPushButton(glyph_icon("check", "#00140a", 14), " Sono tutti miei: autorizza tutti")
        ok.setObjectName("primary")
        ok.clicked.connect(self.accept)
        row.addWidget(later)
        row.addStretch(1)
        row.addWidget(ok)
        lay.addLayout(row)


class NavButton(QPushButton):
    def __init__(self, icon: str, text: str):
        super().__init__(f"   {text}")
        self.setObjectName("nav")
        self.setCheckable(True)
        self.setAutoExclusive(True)
        self.setIcon(glyph_icon(icon, theme.GREEN, 16))
        self.setIconSize(QSize(18, 18))
        self.setCursor(Qt.PointingHandCursor)


def hbox(*widgets, stretch_at: int | None = None) -> QWidget:
    w = QWidget()
    lay = QHBoxLayout(w)
    lay.setContentsMargins(0, 0, 0, 0)
    for i, x in enumerate(widgets):
        if stretch_at == i:
            lay.addStretch(1)
        lay.addWidget(x)
    return w
