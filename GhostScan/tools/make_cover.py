"""Copertina 1600x900 per la vetrina (AIForge, social). © Roberto Di Flumeri"""
import random
import sys
from pathlib import Path

from PySide6.QtCore import QPointF, QRectF, Qt
from PySide6.QtGui import QColor, QFont, QGuiApplication, QImage, QLinearGradient, QPainter, QPainterPath, QPen, QRadialGradient

ROOT = Path(__file__).resolve().parents[1]
W, H = 1600, 900


def main() -> None:
    app = QGuiApplication(sys.argv)  # noqa: F841
    img = QImage(W, H, QImage.Format_RGB32)
    img.fill(QColor("#020604"))
    p = QPainter(img)
    p.setRenderHint(QPainter.Antialiasing)
    p.setRenderHint(QPainter.SmoothPixmapTransform)
    rnd = random.Random(7)
    f = QFont("Consolas")
    f.setPixelSize(18)
    p.setFont(f)
    for col in range(0, W, 22):           # pioggia di caratteri "Matrix", leggera
        y0 = rnd.randint(-400, H)
        n = rnd.randint(6, 26)
        for k in range(n):
            a = int(10 + 60 * k / n)
            p.setPen(QColor(57, 255, 106, a))
            p.drawText(col, y0 + k * 22, rnd.choice("01アイウエオカキクケコ<>/{}#$"))
    glow = QRadialGradient(QPointF(380, 430), 520)
    glow.setColorAt(0, QColor(57, 255, 106, 60))
    glow.setColorAt(1, QColor(57, 255, 106, 0))
    p.fillRect(img.rect(), glow)

    logo = QImage(str(ROOT / "assets" / "logo.png")).scaled(250, 250, Qt.KeepAspectRatio, Qt.SmoothTransformation)
    p.drawImage(255, 120, logo)
    t = QFont("Segoe UI", 1, QFont.Black)
    t.setPixelSize(92)
    t.setItalic(True)
    p.setFont(t)
    p.setPen(QColor("#e9fff0"))
    p.drawText(QRectF(40, 380, 680, 110), Qt.AlignCenter, "GhostScan")
    s = QFont("Segoe UI", 1, QFont.DemiBold)
    s.setPixelSize(27)
    s.setLetterSpacing(QFont.AbsoluteSpacing, 3)
    p.setFont(s)
    p.setPen(QColor("#39ff6a"))
    p.drawText(QRectF(40, 490, 680, 40), Qt.AlignCenter, "SEE THE UNSEEN.")
    p.drawText(QRectF(40, 528, 680, 40), Qt.AlignCenter, "CONTROL YOUR NETWORK.")
    b = QFont("Segoe UI")
    b.setPixelSize(24)
    p.setFont(b)
    p.setPen(QColor("#a8d8b6"))
    for i, line in enumerate(("Chi è collegato al tuo Wi-Fi, in pochi secondi",
                              "Intrusi in rosso · avvisi sul desktop · blocco guidato dal router")):
        p.drawText(QRectF(40, 610 + i * 38, 680, 36), Qt.AlignCenter, line)
    small = QFont("Segoe UI")
    small.setPixelSize(19)
    p.setFont(small)
    p.setPen(QColor("#5f8f6c"))
    p.drawText(QRectF(40, 820, 680, 30), Qt.AlignCenter, "Network awareness for a safer tomorrow · Windows · © Roberto Di Flumeri")

    shot = QImage(str(ROOT / "screenshots" / "01-dashboard.png"))
    r = QRectF(760, 0, 800, 800 * shot.height() / shot.width())
    r.moveTop((H - r.height()) / 2)
    path = QPainterPath()
    path.addRoundedRect(r, 16, 16)
    p.save()
    p.setClipPath(path)
    p.drawImage(r, shot)
    fade = QLinearGradient(r.left(), 0, r.left() + 120, 0)
    fade.setColorAt(0, QColor(2, 6, 4, 120))
    fade.setColorAt(1, QColor(2, 6, 4, 0))
    p.fillRect(r, fade)
    p.restore()
    p.setPen(QPen(QColor("#39ff6a"), 2))
    p.drawPath(path)
    p.end()
    out = ROOT / "assets" / "cover.png"
    img.save(str(out))
    print(out)


if __name__ == "__main__":
    main()
