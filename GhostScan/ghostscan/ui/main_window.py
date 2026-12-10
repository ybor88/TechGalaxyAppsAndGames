"""Finestra principale di GhostScan. © Roberto Di Flumeri"""
from __future__ import annotations

import csv
import sys
import time
from datetime import datetime
from pathlib import Path

from PySide6.QtCore import QSize, Qt, QTimer, Signal
from PySide6.QtGui import QAction, QColor, QIcon, QPixmap
from PySide6.QtWidgets import (QAbstractItemView, QApplication, QCheckBox, QComboBox, QFileDialog, QFormLayout, QFrame,
                               QHBoxLayout, QHeaderView, QLabel, QLineEdit, QMainWindow, QMenu, QMessageBox,
                               QProgressBar, QPushButton, QScrollArea, QSpinBox, QStackedWidget, QSystemTrayIcon,
                               QTableWidget, QTableWidgetItem, QVBoxLayout, QWidget)

from .. import APP_NAME, COPYRIGHT, SLOGAN, TAGLINE, VERSION, routers
from ..store import Store, display_name, display_type
from . import theme
from .controller import Controller
from .widgets import (ASSETS, BlockDialog, DetailPanel, FirstRunDialog, NavButton, RenameDialog, StatCard, glyph_icon,
                      is_online, label, separator, status_of, when)

RUN_KEY = r"Software\Microsoft\Windows\CurrentVersion\Run"


# --------------------------------------------------------------------------- tabella dispositivi

class DeviceTable(QTableWidget):
    selected = Signal(str)
    action = Signal(str, str)   # (mac, "block" | "unblock")

    COLS = ("#", "Indirizzo IP", "Nome", "Produttore", "Tipo", "Stato", "Azioni")

    def __init__(self):
        super().__init__(0, len(self.COLS))
        self.setHorizontalHeaderLabels(self.COLS)
        self.verticalHeader().setVisible(False)
        self.setSelectionBehavior(QAbstractItemView.SelectRows)
        self.setSelectionMode(QAbstractItemView.SingleSelection)
        self.setEditTriggers(QAbstractItemView.NoEditTriggers)
        self.setAlternatingRowColors(True)
        self.setShowGrid(False)
        self.setIconSize(QSize(18, 18))
        self.verticalHeader().setDefaultSectionSize(40)
        h = self.horizontalHeader()
        h.setHighlightSections(False)
        h.setDefaultAlignment(Qt.AlignLeft | Qt.AlignVCenter)
        for i, mode in enumerate((QHeaderView.Fixed, QHeaderView.Fixed, QHeaderView.Stretch, QHeaderView.Interactive,
                                  QHeaderView.Interactive, QHeaderView.Fixed, QHeaderView.Fixed)):
            h.setSectionResizeMode(i, mode)
        for i, wdt in ((0, 34), (1, 108), (3, 104), (4, 128), (5, 118), (6, 88)):
            self.setColumnWidth(i, wdt)
        self.setTextElideMode(Qt.ElideRight)
        self.macs: list[str] = []
        self.itemSelectionChanged.connect(self._sel)

    def fill(self, rows) -> None:
        keep = self.current()
        self.blockSignals(True)
        self.setRowCount(0)
        self.macs = []
        for i, d in enumerate(rows):
            self.insertRow(i)
            self.macs.append(d["mac"])
            text, color = status_of(d)
            danger = d["status"] != "trusted"
            cells = [str(i + 1), d["ip"], display_name(d), d["vendor"] or "Sconosciuto", display_type(d), "● " + text]
            for c, v in enumerate(cells):
                it = QTableWidgetItem(v)
                if c == 2 and danger:
                    it.setForeground(QColor(theme.RED))
                if c == 4:
                    it.setIcon(glyph_icon(d["custom_type"] or d["type"], theme.RED if danger else theme.GREEN, 16))
                if c == 5:
                    it.setForeground(QColor(color))
                if c in (0, 1):
                    it.setForeground(QColor(theme.MUTED if c == 0 else theme.TEXT))
                if not is_online(d) and c != 5:
                    it.setForeground(QColor("#4d6f57"))
                self.setItem(i, c, it)
            if d["is_gateway"] or d["is_self"]:
                self.setCellWidget(i, 6, self._cell(label("Tuo" if d["is_self"] else "Router", "muted")))
            elif d["status"] == "trusted":
                pass  # come nel poster: "Blocca" solo sugli sconosciuti (gli autorizzati si bloccano dal pannello)
            elif d["status"] == "blocked":
                b = QPushButton("Sblocca")
                b.setObjectName("rowUnblock")
                b.clicked.connect(lambda _=False, m=d["mac"]: self.action.emit(m, "unblock"))
                self.setCellWidget(i, 6, self._cell(b))
            else:
                b = QPushButton("Blocca")
                b.setObjectName("rowBlock")
                b.clicked.connect(lambda _=False, m=d["mac"]: self.action.emit(m, "block"))
                self.setCellWidget(i, 6, self._cell(b))
        self.blockSignals(False)
        if keep in self.macs:
            self.selectRow(self.macs.index(keep))
        elif self.macs:
            # preseleziona il primo sconosciuto, altrimenti il primo della lista
            rows = list(rows)
            first = next((k for k, d in enumerate(rows) if d["status"] != "trusted" and is_online(d)), 0)
            self.selectRow(first)
        else:
            self.selected.emit("")

    @staticmethod
    def _cell(w) -> QWidget:
        box = QWidget()
        lay = QHBoxLayout(box)
        lay.setContentsMargins(6, 4, 6, 4)
        lay.addWidget(w)
        return box

    def current(self) -> str:
        r = self.currentRow()
        return self.macs[r] if 0 <= r < len(self.macs) else ""

    def select_mac(self, mac: str) -> None:
        if mac in self.macs:
            self.selectRow(self.macs.index(mac))

    def _sel(self) -> None:
        self.selected.emit(self.current())


def page_header(title: str, subtitle: str) -> QWidget:
    w = QWidget()
    lay = QVBoxLayout(w)
    lay.setContentsMargins(0, 0, 0, 0)
    lay.setSpacing(2)
    lay.addWidget(label(title, "title"))
    lay.addWidget(label(subtitle, "subtitle"))
    return w


# --------------------------------------------------------------------------- finestra

class MainWindow(QMainWindow):
    def __init__(self, store: Store, ctl: Controller):
        super().__init__()
        self.store, self.ctl = store, ctl
        self.quitting = False
        self.setWindowTitle(f"{APP_NAME} — {SLOGAN}" + ("  [DEMO]" if ctl.demo_mode else ""))
        self.setWindowIcon(QIcon(str(ASSETS / "ghostscan.ico")))
        self.resize(1400, 860)
        self.setMinimumSize(1180, 680)

        central = QWidget()
        central.setObjectName("central")
        root = QHBoxLayout(central)
        root.setContentsMargins(0, 0, 0, 0)
        root.setSpacing(0)
        root.addWidget(self._sidebar())
        self.stack = QStackedWidget()
        root.addWidget(self.stack, 1)
        self.setCentralWidget(central)

        self.pages = [self._dashboard(), self._scan_page(), self._devices_page(), self._blocks_page(),
                      self._settings_page(), self._log_page()]
        for p in self.pages:
            self.stack.addWidget(p)
        self.nav[0].setChecked(True)

        self._tray()
        ctl.scan_started.connect(self._on_scan_started)
        ctl.scan_progress.connect(self._on_progress)
        ctl.scan_finished.connect(self._on_scan_finished)
        ctl.scan_failed.connect(self._on_scan_failed)
        ctl.data_changed.connect(self.refresh)
        ctl.first_scan.connect(self._first_run)

        self.clock = QTimer(self)    # aggiorna "ultima scansione" e "connesso/non connesso" anche tra un giro e l'altro
        self.clock.timeout.connect(self._tick)
        self.clock.start(15000)
        self.refresh()

    # ------------------------------------------------------------------ struttura

    def _sidebar(self) -> QWidget:
        side = QFrame()
        side.setObjectName("sidebar")
        side.setFixedWidth(236)
        lay = QVBoxLayout(side)
        lay.setContentsMargins(16, 20, 16, 16)
        lay.setSpacing(6)
        logo = QLabel()
        logo.setPixmap(QPixmap(str(ASSETS / "logo.png")).scaled(84, 84, Qt.KeepAspectRatio, Qt.SmoothTransformation))
        lay.addWidget(logo, 0, Qt.AlignHCenter)
        b = label(APP_NAME, "brand")
        b.setAlignment(Qt.AlignCenter)
        lay.addWidget(b)
        s = label(SLOGAN.upper().replace(". ", ".\n"), "brandSub", wrap=True)
        s.setAlignment(Qt.AlignCenter)
        lay.addWidget(s)
        lay.addSpacing(18)
        self.nav: list[NavButton] = []
        for i, (icon, text) in enumerate((("dashboard", "Dashboard"), ("scan", "Scansione"), ("devices", "Dispositivi"),
                                          ("blocks", "Blocchi"), ("settings", "Impostazioni"), ("log", "Log"))):
            btn = NavButton(icon, text)
            btn.clicked.connect(lambda _=False, k=i: self.go(k))
            lay.addWidget(btn)
            self.nav.append(btn)
        lay.addStretch(1)
        box = QFrame()
        box.setObjectName("card")
        bl = QVBoxLayout(box)
        bl.setContentsMargins(12, 10, 12, 10)
        self.side_state = label("", wrap=True)
        self.side_net = label("", "muted", wrap=True)
        bl.addWidget(self.side_state)
        bl.addWidget(self.side_net)
        lay.addWidget(box)
        lay.addSpacing(6)
        f = label(f"{TAGLINE}\nv{VERSION} · {COPYRIGHT}", "muted", wrap=True)
        f.setStyleSheet("font-size: 8pt;")
        f.setAlignment(Qt.AlignCenter)
        lay.addWidget(f)
        return side

    @staticmethod
    def _scroll(w: QWidget, width: int = 0) -> QScrollArea:
        sc = QScrollArea()
        sc.setWidgetResizable(True)
        sc.setFrameShape(QFrame.NoFrame)
        sc.setHorizontalScrollBarPolicy(Qt.ScrollBarAlwaysOff)
        sc.viewport().setObjectName("clear")
        sc.setObjectName("clear")
        if width:
            sc.setFixedWidth(width)
        sc.setWidget(w)
        return sc

    @staticmethod
    def _page() -> tuple[QWidget, QVBoxLayout]:
        w = QWidget()
        lay = QVBoxLayout(w)
        lay.setContentsMargins(26, 22, 26, 22)
        lay.setSpacing(16)
        return w, lay

    def _scan_bar(self) -> tuple[QPushButton, QLabel, QProgressBar, QLabel]:
        btn = QPushButton(glyph_icon("scan", "#00140a", 16), "  Avvia scansione")
        btn.setObjectName("primary")
        btn.setCursor(Qt.PointingHandCursor)
        btn.clicked.connect(self.ctl.scan)
        last = label("", "muted")
        bar = QProgressBar()
        bar.setRange(0, 100)
        bar.setTextVisible(False)
        bar.setVisible(False)
        txt = label("", "ok")
        txt.setVisible(False)
        return btn, last, bar, txt

    def _dashboard(self) -> QWidget:
        w, lay = self._page()
        top = QHBoxLayout()
        top.addWidget(page_header("Dashboard", "Chi c'è sulla tua rete in questo momento"), 1)
        self.d_btn, self.d_last, self.d_bar, self.d_txt = self._scan_bar()
        col = QVBoxLayout()
        col.addWidget(self.d_btn)
        col.addWidget(self.d_last, 0, Qt.AlignRight)
        top.addLayout(col)
        lay.addLayout(top)
        cards = QHBoxLayout()
        self.c_online = StatCard("devices", "Dispositivi connessi", theme.GREEN)
        self.c_unknown = StatCard("warning", "Sconosciuti", theme.RED)
        self.c_blocked = StatCard("block", "Dispositivi bloccati", theme.AMBER)
        self.c_guard = StatCard("blocks", "Protezione continua", theme.GREEN)
        for c in (self.c_online, self.c_unknown, self.c_blocked, self.c_guard):
            cards.addWidget(c)
        lay.addLayout(cards)
        prog = QHBoxLayout()
        prog.addWidget(self.d_txt)
        prog.addWidget(self.d_bar, 1)
        lay.addLayout(prog)
        body = QHBoxLayout()
        body.setSpacing(16)
        self.d_table = DeviceTable()
        self.d_detail = DetailPanel()
        self._wire(self.d_table, self.d_detail)
        body.addWidget(self.d_table, 1)
        body.addWidget(self._scroll(self.d_detail, 312))
        lay.addLayout(body, 1)
        return w

    def _scan_page(self) -> QWidget:
        w, lay = self._page()
        lay.addWidget(page_header("Scansione", "Controlla la rete adesso o lascia lavorare la protezione continua"))
        card = QFrame()
        card.setObjectName("card")
        cl = QVBoxLayout(card)
        cl.setContentsMargins(22, 20, 22, 20)
        cl.setSpacing(12)
        self.s_info = label("", wrap=True)
        self.s_info.setTextFormat(Qt.RichText)
        cl.addWidget(self.s_info)
        cl.addWidget(separator())
        self.s_btn, self.s_last, self.s_bar, self.s_txt = self._scan_bar()
        row = QHBoxLayout()
        row.addWidget(self.s_btn)
        row.addWidget(self.s_last)
        row.addStretch(1)
        cl.addLayout(row)
        cl.addWidget(self.s_txt)
        cl.addWidget(self.s_bar)
        self.s_result = label("", wrap=True)
        cl.addWidget(self.s_result)
        lay.addWidget(card)
        card2 = QFrame()
        card2.setObjectName("card")
        c2 = QVBoxLayout(card2)
        c2.setContentsMargins(22, 18, 22, 18)
        c2.addWidget(label("Protezione continua", "title"))
        c2.addWidget(label("GhostScan controlla la rete in automatico e ti avvisa con una notifica sul desktop quando "
                           "entra un dispositivo sconosciuto o quando un dispositivo bloccato si ripresenta. "
                           "Chiudendo la finestra resta attivo vicino all'orologio.", "muted", wrap=True))
        self.s_monitor = QPushButton()
        self.s_monitor.clicked.connect(lambda: self.ctl.set_monitoring(not self.ctl.monitoring()))
        c2.addWidget(self.s_monitor, 0, Qt.AlignLeft)
        lay.addWidget(card2)
        card3 = QFrame()
        card3.setObjectName("card")
        c3 = QVBoxLayout(card3)
        c3.setContentsMargins(22, 18, 22, 18)
        c3.addWidget(label("Come funziona", "title"))
        c3.addWidget(label(
            "• Chiede a ogni indirizzo della rete \"chi sei?\" (ARP), come fa il router: nessun dispositivo viene disturbato.\n"
            "• Dal MAC riconosce il produttore (oltre 59.000 produttori) e prova a leggere il nome del dispositivo.\n"
            "• Confronta il risultato con i dispositivi che hai autorizzato: i nuovi sono in rosso.\n"
            "• Funziona solo sulla tua rete locale. Usalo solo su reti tue o che sei autorizzato a controllare.",
            "muted", wrap=True))
        lay.addWidget(card3)
        lay.addStretch(1)
        return w

    def _devices_page(self) -> QWidget:
        w, lay = self._page()
        top = QHBoxLayout()
        top.addWidget(page_header("Dispositivi", "Tutti i dispositivi visti sulla rete, anche quelli ora non connessi"), 1)
        self.v_filter = QComboBox()
        for k, v in (("all", "Tutti"), ("online", "Connessi"), ("trusted", "Autorizzati"), ("unknown", "Sconosciuti"),
                     ("blocked", "Bloccati")):
            self.v_filter.addItem(v, k)
        self.v_filter.currentIndexChanged.connect(self.refresh)
        self.v_search = QLineEdit()
        self.v_search.setPlaceholderText("Cerca per nome, IP, MAC o produttore…")
        self.v_search.setMinimumWidth(280)
        self.v_search.textChanged.connect(self.refresh)
        top.addWidget(self.v_search)
        top.addWidget(self.v_filter)
        lay.addLayout(top)
        body = QHBoxLayout()
        body.setSpacing(16)
        self.v_table = DeviceTable()
        self.v_detail = DetailPanel()
        self._wire(self.v_table, self.v_detail)
        body.addWidget(self.v_table, 1)
        body.addWidget(self._scroll(self.v_detail, 312))
        lay.addLayout(body, 1)
        return w

    def _blocks_page(self) -> QWidget:
        w, lay = self._page()
        lay.addWidget(page_header("Blocchi", "Dispositivi che hai bloccato dal router e storico dei blocchi"))
        self.b_table = QTableWidget(0, 6)
        self._plain_table(self.b_table, ("Dispositivo", "MAC", "Ultimo IP", "Bloccato il", "Ultima attività", "Situazione"))
        self.b_table.setMinimumHeight(180)
        lay.addWidget(self.b_table, 2)
        row = QHBoxLayout()
        self.b_unblock = QPushButton(glyph_icon("check", theme.TEXT, 14), " Rimuovi dai bloccati")
        self.b_unblock.clicked.connect(lambda: self._unblock(self._blocked_sel()))
        self.b_guide = QPushButton(glyph_icon("router", theme.TEXT, 14), " Rivedi la guida al blocco")
        self.b_guide.clicked.connect(lambda: self._block(self._blocked_sel(), already=True))
        row.addWidget(self.b_guide)
        row.addWidget(self.b_unblock)
        row.addStretch(1)
        lay.addLayout(row)
        lay.addWidget(label("Storico dei blocchi", "title"))
        self.b_hist = QTableWidget(0, 2)
        self._plain_table(self.b_hist, ("Data e ora", "Evento"))
        lay.addWidget(self.b_hist, 3)
        return w

    def _settings_page(self) -> QWidget:
        w, lay = self._page()
        lay.addWidget(page_header("Impostazioni", "Protezione, notifiche, rete e router"))
        inner = QWidget()
        inner.setObjectName("clear")
        il = QVBoxLayout(inner)
        il.setContentsMargins(0, 0, 0, 0)
        il.setSpacing(16)

        def section(title: str) -> QFormLayout:
            card = QFrame()
            card.setObjectName("card")
            cl = QVBoxLayout(card)
            cl.setContentsMargins(22, 18, 22, 18)
            cl.addWidget(label(title, "title"))
            form = QFormLayout()
            form.setHorizontalSpacing(18)
            form.setVerticalSpacing(10)
            form.setLabelAlignment(Qt.AlignLeft)
            cl.addLayout(form)
            il.addWidget(card)
            return form

        f1 = section("Protezione")
        self.o_monitor = QCheckBox("Controlla la rete in automatico")
        self.o_interval = QSpinBox()
        self.o_interval.setRange(30, 3600)
        self.o_interval.setSingleStep(30)
        self.o_interval.setSuffix(" secondi")
        self.o_notify = QCheckBox("Mostra una notifica quando entra un dispositivo sconosciuto")
        self.o_tray = QCheckBox("Chiudendo la finestra, resta attivo vicino all'orologio")
        self.o_autostart = QCheckBox("Avvia GhostScan all'accensione del PC (ridotto a icona)")
        f1.addRow("Protezione continua", self.o_monitor)
        f1.addRow("Controlla ogni", self.o_interval)
        f1.addRow("Notifiche", self.o_notify)
        f1.addRow("Chiusura", self.o_tray)
        f1.addRow("Avvio", self.o_autostart)

        f2 = section("Rete e router")
        self.o_network = QLineEdit()
        self.o_network.setPlaceholderText("Automatica (es. 192.168.1.0/24)")
        self.o_router = QLineEdit()
        self.o_router.setPlaceholderText("Automatica (http://indirizzo-del-router)")
        self.o_operator = QComboBox()
        for k, v in routers.OPERATORS.items():
            self.o_operator.addItem(v, k)
        f2.addRow("Rete da controllare", self.o_network)
        f2.addRow("Pagina del router", self.o_router)
        f2.addRow("Operatore / router", self.o_operator)
        f2.addRow("", label("L'operatore serve solo per la guida al blocco: indica dove trovare la password del router "
                            "e la voce del menu.", "muted", wrap=True))

        row = QHBoxLayout()
        save = QPushButton(glyph_icon("check", "#00140a", 14), " Salva impostazioni")
        save.setObjectName("primary")
        save.clicked.connect(self._save_settings)
        self.o_saved = label("", "ok")
        row.addWidget(save)
        row.addWidget(self.o_saved)
        row.addStretch(1)
        il.addLayout(row)
        il.addWidget(label("GhostScan controlla solo la rete a cui è collegato il PC e non interferisce con nessun "
                           "dispositivo: il blocco avviene dal router. Usalo solo su reti tue o che sei autorizzato a gestire.",
                           "muted", wrap=True))
        il.addStretch(1)
        lay.addWidget(self._scroll(inner), 1)
        self._load_settings()
        return w

    def _log_page(self) -> QWidget:
        w, lay = self._page()
        top = QHBoxLayout()
        top.addWidget(page_header("Log", "Prima e ultima rilevazione, avvisi, blocchi e modifiche (ultimi 6 mesi)"), 1)
        self.l_filter = QComboBox()
        for v, k in (("Tutti gli eventi", ()), ("Nuovi dispositivi", ("new",)), ("Riconnessioni", ("back",)),
                     ("Blocchi e avvisi", ("blocked", "unblocked", "blocked_back")),
                     ("Autorizzazioni", ("trusted", "untrusted", "forget")), ("Protezione", ("monitor",))):
            self.l_filter.addItem(v, k)
        self.l_filter.currentIndexChanged.connect(self.refresh)
        exp = QPushButton(glyph_icon("copy", theme.TEXT, 14), " Esporta CSV")
        exp.clicked.connect(self._export)
        top.addWidget(self.l_filter)
        top.addWidget(exp)
        lay.addLayout(top)
        self.l_table = QTableWidget(0, 3)
        self._plain_table(self.l_table, ("Data e ora", "Tipo", "Evento"))
        lay.addWidget(self.l_table, 1)
        return w

    @staticmethod
    def _plain_table(t: QTableWidget, cols) -> None:
        t.setHorizontalHeaderLabels(cols)
        t.verticalHeader().setVisible(False)
        t.setSelectionBehavior(QAbstractItemView.SelectRows)
        t.setSelectionMode(QAbstractItemView.SingleSelection)
        t.setEditTriggers(QAbstractItemView.NoEditTriggers)
        t.setAlternatingRowColors(True)
        t.setShowGrid(False)
        t.verticalHeader().setDefaultSectionSize(34)
        h = t.horizontalHeader()
        for i in range(len(cols)):
            h.setSectionResizeMode(i, QHeaderView.ResizeToContents)
        h.setSectionResizeMode(len(cols) - 1, QHeaderView.Stretch)

    def _wire(self, table: DeviceTable, panel: DetailPanel) -> None:
        table.selected.connect(lambda mac: panel.show_device(self.store.device(mac) if mac else None))
        table.action.connect(lambda mac, act: self._block(mac) if act == "block" else self._unblock(mac))
        panel.block.connect(self._block)
        panel.unblock.connect(self._unblock)
        panel.trust.connect(self._trust)
        panel.rename.connect(self._rename)
        panel.forget.connect(self._forget)

    # ------------------------------------------------------------------ tray e notifiche

    def _tray(self) -> None:
        self.tray = QSystemTrayIcon(QIcon(str(ASSETS / "ghostscan.ico")), self)
        self.tray.setToolTip(f"{APP_NAME} — {SLOGAN}")
        menu = QMenu()
        a_open = QAction("Apri GhostScan", self)
        a_open.triggered.connect(self.bring_up)
        a_scan = QAction("Scansiona adesso", self)
        a_scan.triggered.connect(self.ctl.scan)
        self.a_mon = QAction("Protezione continua", self)
        self.a_mon.setCheckable(True)
        self.a_mon.triggered.connect(self.ctl.set_monitoring)
        a_quit = QAction("Esci", self)
        a_quit.triggered.connect(self.quit)
        for a in (a_open, a_scan, self.a_mon):
            menu.addAction(a)
        menu.addSeparator()
        menu.addAction(a_quit)
        self.tray.setContextMenu(menu)
        self.tray.activated.connect(lambda r: self.bring_up() if r in (QSystemTrayIcon.Trigger, QSystemTrayIcon.DoubleClick) else None)
        self.tray.messageClicked.connect(self._alert_clicked)
        self.alert_mac = ""
        self.tray.show()

    def bring_up(self) -> None:
        self.showNormal()
        self.raise_()
        self.activateWindow()

    def _alert_clicked(self) -> None:
        self.bring_up()
        self.go(0)
        self.d_table.select_mac(self.alert_mac)

    def closeEvent(self, e) -> None:
        if not self.quitting and self.store.get("close_to_tray") == "1" and QSystemTrayIcon.isSystemTrayAvailable():
            e.ignore()
            self.hide()
            if self.store.get("tray_hint") != "1":
                self.store.set("tray_hint", "1")
                self.tray.showMessage(APP_NAME, "GhostScan continua a proteggere la rete da qui. Tasto destro sull'icona per uscire.",
                                      QSystemTrayIcon.Information, 5000)
            return
        self.quitting = True
        self.tray.hide()
        e.accept()
        QApplication.quit()

    def quit(self) -> None:
        self.quitting = True
        self.close()

    # ------------------------------------------------------------------ eventi della scansione

    def _on_scan_started(self) -> None:
        for btn, bar, txt in ((self.d_btn, self.d_bar, self.d_txt), (self.s_btn, self.s_bar, self.s_txt)):
            btn.setEnabled(False)
            btn.setText("  Scansione in corso…")
            bar.setValue(0)
            bar.setVisible(True)
            txt.setVisible(True)
        self._on_progress(0)

    def _on_progress(self, pct: int) -> None:
        for bar, txt in ((self.d_bar, self.d_txt), (self.s_bar, self.s_txt)):
            bar.setValue(pct)
            txt.setText(f"SCANSIONE RETE IN CORSO… {pct}%")

    def _scan_ended(self) -> None:
        for btn, bar, txt in ((self.d_btn, self.d_bar, self.d_txt), (self.s_btn, self.s_bar, self.s_txt)):
            btn.setEnabled(True)
            btn.setText("  Avvia scansione")
            bar.setVisible(False)
            txt.setVisible(False)

    def _on_scan_finished(self, alerts) -> None:
        self._scan_ended()
        c = self.store.counts()
        self.s_result.setText(f"Ultimo risultato: {c['online']} dispositivi connessi, "
                              f"{c['unknown']} sconosciuti." + ("" if not c["unknown"] else " Controllali nella Dashboard."))
        self.s_result.setStyleSheet(f"color: {theme.RED if c['unknown'] else theme.GREEN};")
        self.refresh()
        if not alerts or self.store.get("notify") != "1":
            return
        self.alert_mac = alerts[0].mac
        if len(alerts) == 1:
            title, text = alerts[0].title, alerts[0].text
        else:
            title = f"{len(alerts)} avvisi sulla tua rete"
            text = "\n".join(a.text for a in alerts[:3])
        self.tray.showMessage(f"{APP_NAME} · {title}", text, QSystemTrayIcon.Critical, 10000)

    def _on_scan_failed(self, msg: str) -> None:
        self._scan_ended()
        self.s_result.setText(f"Scansione non riuscita: {msg}")
        self.s_result.setStyleSheet(f"color: {theme.RED};")
        if self.isVisible():
            QMessageBox.warning(self, APP_NAME, f"Scansione non riuscita:\n{msg}\n\nControlla di essere collegato alla rete "
                                "(Wi-Fi o cavo). Se usi una VPN, prova a disattivarla.")

    def _first_run(self) -> None:
        devices = [d for d in self.store.devices() if d["status"] == "unknown"]
        if not devices:
            return
        self.bring_up()
        if FirstRunDialog(self, devices).exec():
            self.store.trust_all()
        self.refresh()

    def _tick(self) -> None:
        self._update_last()
        if self.isVisible() and not self.ctl.scanning:
            self.refresh()

    def _update_last(self) -> None:
        t = "Ultima scansione: " + (when(self.ctl.last_scan) if self.ctl.last_scan else "mai")
        if self.ctl.monitoring() and self.ctl.timer.isActive():
            t += f" · prossima tra {max(1, self.ctl.timer.remainingTime() // 1000)} s"
        self.d_last.setText(t)
        self.s_last.setText(t)

    # ------------------------------------------------------------------ azioni sui dispositivi

    def _router_url(self) -> str:
        url = self.store.get("router_url").strip()
        if url:
            return url if "://" in url else "http://" + url
        gw = self.ctl.net.gateway if self.ctl.net else ""
        return f"http://{gw}" if gw else "http://192.168.1.1"

    def _operator(self) -> str:
        op = self.store.get("operator")
        if op != "auto":
            return op
        gw = next((d for d in self.store.devices() if d["is_gateway"]), None)
        return routers.detect_operator(gw["name"], gw["vendor_full"]) if gw else "other"

    def _block(self, mac: str, already: bool = False) -> None:
        d = self.store.device(mac) if mac else None
        if not d:
            return
        if (d["is_gateway"] or d["is_self"]) and not already:
            QMessageBox.information(self, APP_NAME, "Questo è il tuo router o questo computer: non si può bloccare.")
            return
        if BlockDialog(self, d, self._operator(), self._router_url()).exec() and not already:
            self.store.set_status(mac, "blocked")
            self.refresh()

    def _unblock(self, mac: str) -> None:
        d = self.store.device(mac) if mac else None
        if not d:
            return
        box = QMessageBox(self)
        box.setWindowTitle(APP_NAME)
        box.setIcon(QMessageBox.Question)
        box.setText(f"Rimuovere {display_name(d)} dai bloccati?")
        box.setInformativeText(f"Ricordati di togliere il MAC {d['mac'].upper()} anche dalla lista dei bloccati nel router, "
                               "altrimenti continuerà a non potersi collegare.")
        trust = box.addButton("Rimuovi e autorizza", QMessageBox.AcceptRole)
        plain = box.addButton("Rimuovi soltanto", QMessageBox.ActionRole)
        box.addButton("Annulla", QMessageBox.RejectRole)
        box.exec()
        if box.clickedButton() is trust:
            self.store.set_status(mac, "trusted")
        elif box.clickedButton() is plain:
            self.store.set_status(mac, "unknown")
        self.refresh()

    def _trust(self, mac: str, on: bool) -> None:
        self.store.set_status(mac, "trusted" if on else "unknown")
        self.refresh()

    def _rename(self, mac: str) -> None:
        d = self.store.device(mac)
        if not d:
            return
        dlg = RenameDialog(self, d)
        if dlg.exec():
            self.store.rename(mac, dlg.name.text(), dlg.type.currentData() or "")
            self.refresh()

    def _forget(self, mac: str) -> None:
        d = self.store.device(mac)
        if d and QMessageBox.question(self, APP_NAME, f"Dimenticare {display_name(d)}?\n\nSparirà dall'elenco; se si "
                                      "ricollega verrà mostrato come nuovo dispositivo sconosciuto.") == QMessageBox.Yes:
            self.store.forget(mac)
            self.refresh()

    def _blocked_sel(self) -> str:
        r = self.b_table.currentRow()
        it = self.b_table.item(r, 1) if r >= 0 else None
        return it.data(Qt.UserRole) if it else ""

    # ------------------------------------------------------------------ impostazioni

    def _load_settings(self) -> None:
        g = self.store.get
        self.o_monitor.setChecked(g("monitor") == "1")
        self.o_interval.setValue(int(g("interval") or 60))
        self.o_notify.setChecked(g("notify") == "1")
        self.o_tray.setChecked(g("close_to_tray") == "1")
        self.o_autostart.setChecked(self._autostart_on())
        self.o_network.setText(g("network"))
        self.o_router.setText(g("router_url"))
        self.o_operator.setCurrentIndex(max(0, self.o_operator.findData(g("operator"))))

    def _save_settings(self) -> None:
        import ipaddress
        net = self.o_network.text().strip()
        if net:
            try:
                n = ipaddress.ip_network(net, strict=False)
                if not n.is_private:
                    raise ValueError
                net = str(n)
                self.o_network.setText(net)
            except ValueError:
                QMessageBox.warning(self, APP_NAME, "La rete deve essere una rete locale, per esempio 192.168.1.0/24.")
                return
        s = self.store
        s.set("interval", self.o_interval.value())
        s.set("notify", int(self.o_notify.isChecked()))
        s.set("close_to_tray", int(self.o_tray.isChecked()))
        s.set("network", net)
        s.set("router_url", self.o_router.text().strip())
        s.set("operator", self.o_operator.currentData())
        self._set_autostart(self.o_autostart.isChecked())
        if self.o_monitor.isChecked() != self.ctl.monitoring():
            self.ctl.set_monitoring(self.o_monitor.isChecked())
        elif self.ctl.monitoring() and not self.ctl.scanning:
            self.ctl.timer.start(self.ctl.interval() * 1000)
        self.o_saved.setText("Salvate ✓")
        QTimer.singleShot(2500, lambda: self.o_saved.setText(""))
        self.refresh()

    def _autostart_cmd(self) -> str:
        exe = Path(sys.executable)
        pyw = exe.with_name("pythonw.exe")
        main = Path(__file__).resolve().parents[2] / "main.py"
        return f'"{pyw if pyw.exists() else exe}" "{main}" --minimized'

    def _autostart_on(self) -> bool:
        if self.ctl.demo_mode or sys.platform != "win32":
            return False
        import winreg
        try:
            with winreg.OpenKey(winreg.HKEY_CURRENT_USER, RUN_KEY) as k:
                winreg.QueryValueEx(k, APP_NAME)
                return True
        except OSError:
            return False

    def _set_autostart(self, on: bool) -> None:
        if self.ctl.demo_mode or sys.platform != "win32" or on == self._autostart_on():
            return
        import winreg
        with winreg.OpenKey(winreg.HKEY_CURRENT_USER, RUN_KEY, 0, winreg.KEY_SET_VALUE) as k:
            if on:
                winreg.SetValueEx(k, APP_NAME, 0, winreg.REG_SZ, self._autostart_cmd())
            else:
                try:
                    winreg.DeleteValue(k, APP_NAME)
                except OSError:
                    pass

    # ------------------------------------------------------------------ aggiornamento

    def go(self, i: int) -> None:
        self.nav[i].setChecked(True)
        self.stack.setCurrentIndex(i)
        if i == 4:
            self._load_settings()
        self.refresh()

    def refresh(self) -> None:
        s = self.store
        c = s.counts()
        self.c_online.set(c["online"])
        self.c_unknown.set(c["unknown"], theme.RED if c["unknown"] else theme.GREEN)
        self.c_blocked.set(c["blocked"])
        mon = self.ctl.monitoring()
        self.c_guard.set("ATTIVA" if mon else "SPENTA", theme.GREEN if mon else theme.AMBER)
        self.a_mon.setChecked(mon)
        self.s_monitor.setText("  Disattiva la protezione continua" if mon else "  Attiva la protezione continua")
        self.s_monitor.setObjectName("" if mon else "primary")
        self.s_monitor.setStyle(self.s_monitor.style())
        if c["unknown"]:
            self.side_state.setText(f"● {c['unknown']} sconosciut{'o' if c['unknown'] == 1 else 'i'} sulla rete")
            self.side_state.setStyleSheet(f"color: {theme.RED}; font-weight: 700;")
            self.tray.setToolTip(f"{APP_NAME} — {c['unknown']} dispositivi sconosciuti")
        else:
            self.side_state.setText("● Rete sotto controllo" if mon else "● Protezione spenta")
            self.side_state.setStyleSheet(f"color: {theme.GREEN if mon else theme.AMBER}; font-weight: 700;")
            self.tray.setToolTip(f"{APP_NAME} — {c['online']} dispositivi connessi, nessuno sconosciuto")
        net = self.ctl.net
        self.side_net.setText(f"Rete {net.network}\nRouter {net.gateway}" if net else "Rete: in attesa della prima scansione")
        if net:
            self.s_info.setText(
                f"<b>Questo PC</b> {net.local_ip} &nbsp;·&nbsp; <b>Rete</b> {net.network} ({net.network.num_addresses - 2} indirizzi)"
                f" &nbsp;·&nbsp; <b>Router</b> {net.gateway}")
        else:
            self.s_info.setText("Rete non ancora rilevata: avvia una scansione.")
        self._update_last()

        page = self.stack.currentIndex()
        if page == 0:
            self.d_table.fill(s.devices(online_only=True))
            self.d_detail.show_device(s.device(self.d_table.current()) if self.d_table.current() else None)
        elif page == 2:
            self._fill_devices()
        elif page == 3:
            self._fill_blocks()
        elif page == 5:
            self._fill_log()

    def _fill_devices(self) -> None:
        f = self.v_filter.currentData()
        q = self.v_search.text().strip().lower()
        rows = []
        for d in self.store.devices():
            if f == "online" and not is_online(d):
                continue
            if f in ("trusted", "unknown", "blocked") and d["status"] != f:
                continue
            hay = f"{display_name(d)} {d['ip']} {d['mac']} {d['mac'].replace(':', '-')} {d['vendor_full']} {display_type(d)}".lower()
            if q and q not in hay:
                continue
            rows.append(d)
        self.v_table.fill(rows)
        self.v_detail.show_device(self.store.device(self.v_table.current()) if self.v_table.current() else None)

    def _fill_blocks(self) -> None:
        keep = self._blocked_sel()
        rows = [d for d in self.store.devices() if d["status"] == "blocked"]
        t = self.b_table
        t.setRowCount(0)
        for i, d in enumerate(rows):
            t.insertRow(i)
            online = is_online(d)
            vals = [display_name(d), d["mac"].upper(), d["ip"], when(d["blocked_at"]), when(d["last_seen"]),
                    "● Ancora connesso: controlla il router" if online else "● Non connesso"]
            for c, v in enumerate(vals):
                it = QTableWidgetItem(v)
                if c == 0:
                    it.setIcon(glyph_icon(d["custom_type"] or d["type"], theme.AMBER, 16))
                if c == 1:
                    it.setData(Qt.UserRole, d["mac"])
                if c == 5:
                    it.setForeground(QColor(theme.RED if online else theme.GREEN))
                t.setItem(i, c, it)
            if d["mac"] == keep:
                t.selectRow(i)
        if rows and t.currentRow() < 0:
            t.selectRow(0)
        self.b_unblock.setEnabled(bool(rows))
        self.b_guide.setEnabled(bool(rows))
        ev = self.store.events(200, ("blocked", "unblocked", "blocked_back"))
        h = self.b_hist
        h.setRowCount(0)
        if not ev:
            h.insertRow(0)
            h.setItem(0, 0, QTableWidgetItem("—"))
            h.setItem(0, 1, QTableWidgetItem("Nessun blocco finora."))
        for i, e in enumerate(ev):
            h.insertRow(i)
            h.setItem(i, 0, QTableWidgetItem(when(e["ts"])))
            it = QTableWidgetItem(e["text"])
            it.setForeground(QColor({"blocked": theme.AMBER, "unblocked": theme.GREEN}.get(e["kind"], theme.RED)))
            h.setItem(i, 1, it)

    KIND = {"new": ("Nuovo dispositivo", theme.RED), "back": ("Riconnesso", theme.TEXT), "blocked": ("Blocco", theme.AMBER),
            "unblocked": ("Sblocco", theme.GREEN), "blocked_back": ("Avviso", theme.RED), "trusted": ("Autorizzato", theme.GREEN),
            "untrusted": ("Non autorizzato", theme.AMBER), "forget": ("Dimenticato", theme.MUTED), "monitor": ("Protezione", theme.MUTED)}

    def _fill_log(self) -> None:
        ev = self.store.events(1000, self.l_filter.currentData() or ())
        t = self.l_table
        t.setRowCount(len(ev))
        for i, e in enumerate(ev):
            kind, color = self.KIND.get(e["kind"], (e["kind"], theme.TEXT))
            t.setItem(i, 0, QTableWidgetItem(datetime.fromtimestamp(e["ts"]).strftime("%d/%m/%Y %H:%M:%S")))
            k = QTableWidgetItem(kind)
            k.setForeground(QColor(color))
            t.setItem(i, 1, k)
            t.setItem(i, 2, QTableWidgetItem(e["text"]))

    def _export(self) -> None:
        path, _ = QFileDialog.getSaveFileName(self, "Esporta il log", str(Path.home() / f"ghostscan-log-{time.strftime('%Y%m%d')}.csv"),
                                              "CSV (*.csv)")
        if not path:
            return
        with open(path, "w", newline="", encoding="utf-8-sig") as f:
            w = csv.writer(f, delimiter=";")
            w.writerow(["Data e ora", "Tipo", "MAC", "Evento"])
            for e in self.store.events(100000):
                w.writerow([datetime.fromtimestamp(e["ts"]).strftime("%d/%m/%Y %H:%M:%S"),
                            self.KIND.get(e["kind"], (e["kind"],))[0], e["mac"].upper(), e["text"]])
        QMessageBox.information(self, APP_NAME, f"Log esportato in:\n{path}")
