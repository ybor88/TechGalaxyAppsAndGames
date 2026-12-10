"""Tema di GhostScan: nero e verde neon. © Roberto Di Flumeri"""

GREEN = "#39ff6a"
GREEN_DIM = "#1f9e45"
RED = "#ff4d5e"
AMBER = "#ffc94d"
BG = "#030806"
PANEL = "#07120b"
LINE = "#14381f"
TEXT = "#d9ffe4"
MUTED = "#7fae8d"

ICON_FONT = "Segoe Fluent Icons, Segoe MDL2 Assets"

# Glifi del font di sistema di Windows (Segoe MDL2 / Fluent Icons)
GLYPH = {
    "dashboard": "", "devices": "", "blocks": "", "settings": "", "log": "",
    "scan": "", "copy": "", "check": "", "block": "", "router": "",
    "open": "", "warning": "", "info": "", "edit": "", "delete": "",
    "router_t": "", "repeater": "", "computer": "", "smartphone": "", "tablet": "",
    "tv": "", "console": "", "printer": "", "camera": "", "speaker": "",
    "iot": "", "nas": "", "unknown": "",
}

STYLESHEET = f"""
* {{ font-family: "Segoe UI", sans-serif; font-size: 10pt; color: {TEXT}; }}
QMainWindow, QDialog, #central {{ background: {BG}; }}
QToolTip {{ background: {PANEL}; color: {TEXT}; border: 1px solid {GREEN_DIM}; padding: 4px; }}

#sidebar {{ background: #020604; border-right: 1px solid {LINE}; }}
#brand {{ font-size: 17pt; font-weight: 800; font-style: italic; color: {TEXT}; }}
#brandSub {{ font-size: 7.5pt; color: {MUTED}; letter-spacing: 1px; }}
QPushButton#nav {{
    text-align: left; padding: 10px 14px; border: 1px solid transparent; border-radius: 8px;
    background: transparent; font-size: 10.5pt;
}}
QPushButton#nav:hover {{ background: #0b1d11; }}
QPushButton#nav:checked {{ background: #0d2a16; border-color: {GREEN_DIM}; color: {GREEN}; font-weight: 600; }}

#card {{ background: {PANEL}; border: 1px solid {LINE}; border-radius: 10px; }}
#cardValue {{ font-size: 22pt; font-weight: 700; }}
#cardLabel {{ color: {MUTED}; font-size: 9pt; }}
#title {{ font-size: 15pt; font-weight: 700; }}
#subtitle {{ color: {MUTED}; }}
#muted {{ color: {MUTED}; }}
#danger {{ color: {RED}; font-weight: 600; }}
#ok {{ color: {GREEN}; font-weight: 600; }}

QPushButton {{
    background: #0b1d11; border: 1px solid {LINE}; border-radius: 7px; padding: 7px 14px;
}}
QPushButton:hover {{ border-color: {GREEN_DIM}; }}
QPushButton:disabled {{ color: #3e5c47; border-color: #0d2214; }}
QPushButton#primary {{
    background: qlineargradient(x1:0, y1:0, x2:0, y2:1, stop:0 #2bd65a, stop:1 #158a37);
    border: 1px solid {GREEN}; color: #00140a; font-weight: 700; padding: 9px 18px;
}}
QPushButton#primary:hover {{ background: {GREEN}; }}
QPushButton#danger {{ background: #4a0d16; border: 1px solid {RED}; color: #ffd6da; font-weight: 700; }}
QPushButton#danger:hover {{ background: #6b1220; }}
QPushButton#rowBlock {{ background: #c62838; border: 0; color: white; font-weight: 700; padding: 3px 10px; }}
QPushButton#rowUnblock {{ background: #1c7a3b; border: 0; color: white; font-weight: 700; padding: 3px 10px; }}

QTableWidget {{
    background: {PANEL}; alternate-background-color: #091710; border: 1px solid {LINE}; border-radius: 8px;
    gridline-color: {LINE}; selection-background-color: #11402073; selection-color: {TEXT};
}}
QTableWidget::item {{ padding: 4px; border-bottom: 1px solid #0c2214; }}
QTableWidget::item:selected {{ background: #124a24; }}
QHeaderView::section {{
    background: #0a1a10; color: {MUTED}; border: 0; border-bottom: 1px solid {LINE}; padding: 6px; font-weight: 600;
}}
QTableCornerButton::section {{ background: #0a1a10; border: 0; }}

QLineEdit, QComboBox, QSpinBox {{
    background: #04100a; border: 1px solid {LINE}; border-radius: 6px; padding: 6px 8px; selection-background-color: {GREEN_DIM};
}}
QLineEdit:focus, QComboBox:focus {{ border-color: {GREEN}; }}
QComboBox QAbstractItemView {{ background: {PANEL}; border: 1px solid {LINE}; selection-background-color: #124a24; }}
QCheckBox::indicator {{ width: 16px; height: 16px; border: 1px solid {GREEN_DIM}; border-radius: 4px; background: #04100a; }}
QCheckBox::indicator:checked {{ background: {GREEN}; }}

QProgressBar {{
    background: #04100a; border: 1px solid {GREEN_DIM}; border-radius: 6px; height: 14px; text-align: center; color: {TEXT};
}}
QProgressBar::chunk {{ background: qlineargradient(x1:0, y1:0, x2:1, y2:0, stop:0 #158a37, stop:1 {GREEN}); border-radius: 5px; }}

QScrollBar:vertical {{ background: {BG}; width: 10px; }}
QScrollBar::handle:vertical {{ background: {LINE}; border-radius: 5px; min-height: 30px; }}
QScrollBar::add-line, QScrollBar::sub-line {{ height: 0; }}
QScrollBar::add-page, QScrollBar::sub-page {{ background: none; }}
#clear {{ background: transparent; }}
QFrame#sep {{ background: {LINE}; max-height: 1px; }}
#stepNum {{ background: {GREEN}; color: #00140a; font-weight: 800; border-radius: 13px; min-width: 26px; max-width: 26px; min-height: 26px; max-height: 26px; }}
"""
