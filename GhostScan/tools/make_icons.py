"""GhostScan — crea assets/logo.png (256 px) e assets/ghostscan.ico dal logo SVG. © Roberto Di Flumeri"""
import sys
from pathlib import Path

from PySide6.QtCore import QSize, Qt
from PySide6.QtGui import QGuiApplication, QImage, QPainter
from PySide6.QtSvg import QSvgRenderer

ROOT = Path(__file__).resolve().parent.parent
app = QGuiApplication(sys.argv)
renderer = QSvgRenderer(str(ROOT / "assets" / "logo.svg"))


def render(size: int) -> QImage:
    img = QImage(QSize(size, size), QImage.Format_ARGB32)
    img.fill(Qt.transparent)
    p = QPainter(img)
    p.setRenderHint(QPainter.Antialiasing)
    renderer.render(p)
    p.end()
    return img


render(256).save(str(ROOT / "assets" / "logo.png"))
render(256).save(str(ROOT / "assets" / "ghostscan.ico"))
print("Icone create in assets/")
