# Copyright (c) Roberto Di Flumeri
from PySide6.QtCore import Qt
from PySide6.QtWidgets import (
    QCheckBox, QFileDialog, QHBoxLayout, QLabel, QMessageBox, QScrollArea,
    QSlider, QVBoxLayout, QWidget,
)

from ..core import database, startup, sync
from ..widgets import make_pill_button
from ..i18n import tr


class SettingsPage(QWidget):
    def __init__(self, main_window, parent=None):
        super().__init__(parent)
        self.main_window = main_window

        outer_layout = QVBoxLayout(self)
        outer_layout.setContentsMargins(0, 0, 0, 0)

        scroll_area = QScrollArea()
        scroll_area.setWidgetResizable(True)
        scroll_area.setFrameShape(QScrollArea.NoFrame)
        outer_layout.addWidget(scroll_area)

        content = QWidget()
        scroll_area.setWidget(content)

        layout = QVBoxLayout(content)
        layout.setContentsMargins(32, 28, 32, 28)
        layout.setSpacing(18)

        title = QLabel(tr("Settings", "Impostazioni"))
        title.setObjectName("pageTitle")
        subtitle = QLabel(tr("Predictive Defense, automatic start and cross-platform sync", "Difesa Predittiva, avvio automatico e sincronizzazione multipiattaforma"))
        subtitle.setObjectName("pageSubtitle")
        layout.addWidget(title)
        layout.addWidget(subtitle)

        predictive_title = QLabel(tr("Predictive Defense", "Difesa Predittiva"))
        predictive_title.setObjectName("sectionTitle")
        layout.addWidget(predictive_title)

        predictive_note = QLabel(
            tr("Files with a risk score equal to or above the chosen threshold are "
            "quarantined automatically by real-time protection, even before "
            "a cloud confirmation.",
            "I file con un punteggio di rischio pari o superiore alla soglia scelta vengono "
            "messi in quarantena automaticamente dalla protezione in tempo reale, prima ancora "
            "di una conferma cloud.")
        )
        predictive_note.setObjectName("muted")
        predictive_note.setWordWrap(True)
        layout.addWidget(predictive_note)

        slider_row = QHBoxLayout()
        self.threshold_slider = QSlider(Qt.Horizontal)
        self.threshold_slider.setRange(30, 100)
        self.threshold_slider.setValue(int(database.get_setting("auto_quarantine_threshold", "70")))
        self.threshold_value_label = QLabel(str(self.threshold_slider.value()))
        self.threshold_slider.valueChanged.connect(self._on_threshold_changed)
        slider_row.addWidget(self.threshold_slider)
        slider_row.addWidget(self.threshold_value_label)
        layout.addLayout(slider_row)

        startup_title = QLabel(tr("Startup", "Avvio"))
        startup_title.setObjectName("sectionTitle")
        layout.addWidget(startup_title)

        self.startup_checkbox = QCheckBox(tr("Start SentinelAI when signing in to Windows", "Avvia SentinelAI all'accesso a Windows"))
        self.startup_checkbox.setChecked(startup.is_enabled())
        self.startup_checkbox.stateChanged.connect(self._on_startup_changed)
        layout.addWidget(self.startup_checkbox)

        sync_title = QLabel("📱 " + tr("Cross-Platform Security", "Sicurezza Multipiattaforma"))
        sync_title.setObjectName("sectionTitle")
        layout.addWidget(sync_title)

        sync_note = QLabel(
            tr("Export your protection profile to reuse it on another SentinelAI "
            "installation (desktop or, in the future, the Android app).",
            "Esporta il tuo profilo di protezione per riutilizzarlo su un'altra installazione "
            "di SentinelAI (desktop o, in futuro, l'app Android).")
        )
        sync_note.setObjectName("muted")
        sync_note.setWordWrap(True)
        layout.addWidget(sync_note)

        sync_row = QHBoxLayout()
        export_btn = make_pill_button(tr("Export profile", "Esporta profilo"), "secondary")
        export_btn.clicked.connect(self._export_profile)
        import_btn = make_pill_button(tr("Import profile", "Importa profilo"), "secondary")
        import_btn.clicked.connect(self._import_profile)
        sync_row.addWidget(export_btn)
        sync_row.addWidget(import_btn)
        sync_row.addStretch()
        layout.addLayout(sync_row)

        about_title = QLabel(tr("About", "Informazioni"))
        about_title.setObjectName("sectionTitle")
        layout.addWidget(about_title)

        about_label = QLabel("SentinelAI Desktop — Intelligent. Proactive. Protected.\n© Roberto Di Flumeri")
        about_label.setObjectName("muted")
        layout.addWidget(about_label)

        layout.addStretch()

    def _on_threshold_changed(self, value):
        self.threshold_value_label.setText(str(value))
        database.set_setting("auto_quarantine_threshold", value)
        self.main_window.realtime_monitor.auto_quarantine_threshold = value

    def _on_startup_changed(self, state):
        enabled = bool(state)
        try:
            startup.set_enabled(enabled)
            database.set_setting("start_on_login", "1" if enabled else "0")
        except OSError as exc:
            QMessageBox.warning(self, tr("Operation failed", "Operazione non riuscita"), str(exc))

    def _export_profile(self):
        path, _ = QFileDialog.getSaveFileName(self, tr("Export profile", "Esporta profilo"), "sentinelai_profile.json", "JSON (*.json)")
        if not path:
            return
        with open(path, "w", encoding="utf-8") as f:
            f.write(sync.export_profile_json())
        QMessageBox.information(self, tr("Exported", "Esportato"), tr("Profile exported successfully.", "Profilo esportato correttamente."))

    def _import_profile(self):
        path, _ = QFileDialog.getOpenFileName(self, tr("Import profile", "Importa profilo"), "", "JSON (*.json)")
        if not path:
            return
        try:
            with open(path, "r", encoding="utf-8") as f:
                sync.import_profile_json(f.read())
            self.threshold_slider.setValue(int(database.get_setting("auto_quarantine_threshold", "70")))
            QMessageBox.information(self, tr("Imported", "Importato"), tr("Profile imported successfully.", "Profilo importato correttamente."))
        except (OSError, ValueError) as exc:
            QMessageBox.warning(self, tr("Import failed", "Importazione non riuscita"), str(exc))
