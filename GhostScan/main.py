"""GhostScan — See the unseen. Control your network.
Avvio:  python main.py            (la tua rete)
        python main.py --demo     (rete dimostrativa, per provare l'app senza mostrare la propria rete)
        python main.py --minimized (parte ridotto a icona vicino all'orologio)
© Roberto Di Flumeri
"""
from __future__ import annotations

import argparse
import os
import sys
import tempfile
from pathlib import Path

from PySide6.QtCore import Qt
from PySide6.QtGui import QIcon
from PySide6.QtNetwork import QLocalServer, QLocalSocket
from PySide6.QtWidgets import QApplication

from ghostscan import APP_NAME
from ghostscan.store import Store, default_path
from ghostscan.ui import theme
from ghostscan.ui.controller import Controller
from ghostscan.ui.frame import FrameStyler
from ghostscan.ui.main_window import MainWindow
from ghostscan.ui.widgets import ASSETS


def main() -> int:
    ap = argparse.ArgumentParser(description="GhostScan")
    ap.add_argument("--demo", action="store_true", help="usa una rete dimostrativa")
    ap.add_argument("--minimized", action="store_true", help="parte ridotto a icona")
    args = ap.parse_args()

    if sys.platform == "win32":
        import ctypes
        ctypes.windll.shell32.SetCurrentProcessExplicitAppUserModelID("TechGalaxy.GhostScan")
    app = QApplication(sys.argv)
    app.setApplicationName(APP_NAME)
    app.setWindowIcon(QIcon(str(ASSETS / "ghostscan.ico")))
    app.setQuitOnLastWindowClosed(False)
    app.setStyleSheet(theme.STYLESHEET)
    styler = FrameStyler(app)
    app.installEventFilter(styler)   # barra del titolo nera e verde, mai quella grigia di Windows

    # Una sola copia per volta: se è già aperto, riporta in primo piano quella esistente.
    key = "GhostScan-demo" if args.demo else "GhostScan"
    probe = QLocalSocket()
    probe.connectToServer(key)
    if probe.waitForConnected(300):
        probe.write(b"show")
        probe.waitForBytesWritten(300)
        return 0
    QLocalServer.removeServer(key)
    server = QLocalServer()
    server.listen(key)

    if args.demo:
        path = Path(tempfile.gettempdir()) / "ghostscan-demo.db"
        path.unlink(missing_ok=True)   # la demo riparte sempre da capo
    else:
        path = default_path()
    store = Store(path)
    ctl = Controller(store, demo_mode=args.demo)
    win = MainWindow(store, ctl)
    server.newConnection.connect(lambda: (server.nextPendingConnection(), win.bring_up()))

    if not args.minimized:
        win.show()
    ctl.scan()   # prima scansione subito; poi ci pensa la protezione continua
    return app.exec()


if __name__ == "__main__":
    sys.exit(main())
