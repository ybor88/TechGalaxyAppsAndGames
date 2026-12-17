# SentinelAI — lingua dell'interfaccia (IT/EN). © Roberto Di Flumeri
"""Interface language: Italian or English, saved in data/language.txt.

The default follows the system locale (Italian -> "it", anything else -> "en").
Widgets are built once, so changing language rebuilds the main window.
"""
import locale

from .core.paths import DATA_DIR

_FILE = DATA_DIR / "language.txt"


def _system_default():
    try:
        code = (locale.getlocale()[0] or locale.getdefaultlocale()[0] or "").lower()
    except (ValueError, TypeError):
        code = ""
    return "it" if code.startswith("it") or code.startswith("italian") else "en"


def _load():
    try:
        value = _FILE.read_text(encoding="utf-8").strip()
        if value in ("it", "en"):
            return value
    except OSError:
        pass
    return _system_default()


lang = _load()


def set_lang(value):
    global lang
    if value not in ("it", "en"):
        return
    lang = value
    try:
        _FILE.write_text(value, encoding="utf-8")
    except OSError:
        pass


def is_it():
    return lang == "it"


def tr(en, it):
    """Returns the text in the current language."""
    return it if lang == "it" else en
