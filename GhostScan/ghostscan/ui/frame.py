"""Barra del titolo "Matrix" su Windows: nera con titolo verde neon, al posto della barra grigia di sistema.
Usa le API DWM di Windows 11 (resta la barra vera: Snap, trascinamento e pulsanti funzionano come sempre).
Su Windows 10 si ottiene almeno la barra scura. © Roberto Di Flumeri
"""
from __future__ import annotations

import sys

from PySide6.QtCore import QEvent, QObject
from PySide6.QtWidgets import QWidget

from . import theme

DWMWA_USE_IMMERSIVE_DARK_MODE = 20
DWMWA_BORDER_COLOR = 34
DWMWA_CAPTION_COLOR = 35
DWMWA_TEXT_COLOR = 36


def _colorref(hex_color: str) -> int:
    h = hex_color.lstrip("#")
    r, g, b = int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16)
    return (b << 16) | (g << 8) | r   # COLORREF = 0x00BBGGRR


def style_window(w: QWidget) -> None:
    if sys.platform != "win32":
        return
    import ctypes
    from ctypes import wintypes
    try:
        hwnd = wintypes.HWND(int(w.winId()))
        dwm = ctypes.windll.dwmapi
        for attr, value in ((DWMWA_USE_IMMERSIVE_DARK_MODE, 1), (DWMWA_CAPTION_COLOR, _colorref(theme.BG)),
                            (DWMWA_TEXT_COLOR, _colorref(theme.GREEN)), (DWMWA_BORDER_COLOR, _colorref(theme.GREEN_DIM))):
            v = ctypes.c_int(value)
            dwm.DwmSetWindowAttribute(hwnd, attr, ctypes.byref(v), ctypes.sizeof(v))
    except (OSError, AttributeError):
        pass  # versione di Windows senza queste API: resta la barra standard


class FrameStyler(QObject):
    """Applica la barra Matrix a ogni finestra che si apre (principale, dialoghi, messaggi)."""

    def eventFilter(self, obj, ev) -> bool:
        if ev.type() == QEvent.Show and isinstance(obj, QWidget) and obj.isWindow() and not obj.property("_gs_framed"):
            obj.setProperty("_gs_framed", True)
            style_window(obj)
        return False
