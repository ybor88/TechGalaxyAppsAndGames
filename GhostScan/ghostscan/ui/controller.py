"""Controllore di GhostScan: scansioni in background, protezione continua, avvisi. © Roberto Di Flumeri"""
from __future__ import annotations

import time

from PySide6.QtCore import QObject, QThread, QTimer, Signal

from .. import demo, network
from ..store import Alert, Store


class ScanWorker(QThread):
    progress = Signal(int, int)
    done = Signal(object, object)   # (lista Device, Network)
    failed = Signal(str)

    def __init__(self, store: Store, demo_mode: bool, demo_step: int):
        super().__init__()
        self.store, self.demo_mode, self.demo_step = store, demo_mode, demo_step

    def run(self) -> None:
        try:
            if self.demo_mode:
                net = demo.DEMO_NET
                for i in range(1, 21):  # la demo simula i tempi di una scansione vera
                    self.progress.emit(i, 20)
                    self.msleep(70)
                found = demo.scan(net, step=self.demo_step)
            else:
                net = network.detect_network(self.store.get("network"))
                found = network.scan(net, progress=lambda a, b: self.progress.emit(a, b))
            self.done.emit(found, net)
        except Exception as e:  # noqa: BLE001 - qualsiasi errore va mostrato, non deve chiudere l'app
            self.failed.emit(str(e))


class Controller(QObject):
    scan_started = Signal()
    scan_progress = Signal(int)          # 0-100
    scan_finished = Signal(list)         # lista di Alert
    scan_failed = Signal(str)
    data_changed = Signal()
    first_scan = Signal()                # prima scansione: chiedere quali dispositivi sono tuoi

    def __init__(self, store: Store, demo_mode: bool = False):
        super().__init__()
        self.store = store
        self.demo_mode = demo_mode
        self.demo_step = 1 if demo_mode else 0
        self.net: network.Network | None = demo.DEMO_NET if demo_mode else None
        self.last_scan: float = 0
        self.worker: ScanWorker | None = None
        self.timer = QTimer(self)
        self.timer.setSingleShot(True)
        self.timer.timeout.connect(self.scan)
        if demo_mode:
            demo.prepare(store)

    @property
    def scanning(self) -> bool:
        return self.worker is not None and self.worker.isRunning()

    def interval(self) -> int:
        return max(30, int(self.store.get("interval") or 60))

    def monitoring(self) -> bool:
        return self.store.get("monitor") == "1"

    def set_monitoring(self, on: bool) -> None:
        self.store.set("monitor", "1" if on else "0")
        self.store.log("monitor", "", "Protezione continua attivata" if on else "Protezione continua disattivata")
        self.store.db.commit()
        if on and not self.scanning:
            self.timer.start(1000)
        elif not on:
            self.timer.stop()
        self.data_changed.emit()

    def scan(self) -> None:
        if self.scanning:
            return
        self.timer.stop()
        self.worker = ScanWorker(self.store, self.demo_mode, self.demo_step)
        self.worker.progress.connect(lambda a, b: self.scan_progress.emit(int(a * 100 / max(1, b))))
        self.worker.done.connect(self._done)
        self.worker.failed.connect(self._failed)
        self.scan_started.emit()
        self.worker.start()

    def _done(self, found, net) -> None:
        first = self.store.is_empty()
        self.net = net
        alerts: list[Alert] = self.store.apply_scan(found)
        self.last_scan = time.time()
        if self.demo_mode:
            self.demo_step += 1
        self._schedule()
        self.data_changed.emit()
        if first and not self.demo_mode:
            self.first_scan.emit()   # alla prima scansione nessun avviso: si sceglie quali dispositivi sono tuoi
            self.scan_finished.emit([])
        else:
            self.scan_finished.emit(alerts)

    def _failed(self, msg: str) -> None:
        self._schedule()
        self.scan_failed.emit(msg)

    def _schedule(self) -> None:
        if self.monitoring():
            self.timer.start(self.interval() * 1000)
