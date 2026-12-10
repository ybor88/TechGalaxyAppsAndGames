"""Guida al blocco di un dispositivo dal router. © Roberto Di Flumeri

GhostScan non butta fuori nessuno da solo: tecniche come ARP spoofing o deauth sono tecniche d'attacco,
instabili e illegali sulle reti altrui. Il blocco lo fa il router, che è l'unico ad avere l'autorità per farlo:
GhostScan riconosce l'operatore, apre la pagina del router, copia il MAC e spiega dove cercare.
"""
from __future__ import annotations

OPERATORS = {
    "auto": "Riconosci in automatico",
    "tim": "TIM",
    "vodafone": "Vodafone",
    "windtre": "WindTre",
    "fastweb": "Fastweb",
    "iliad": "Iliad",
    "fritz": "FRITZ!Box",
    "tplink": "TP-Link",
    "other": "Altro router",
}

# Dove si trovano di solito utente/password e come si chiama la funzione. I menu cambiano con i modelli:
# per questo i testi indicano le voci da cercare, non un percorso esatto.
_HINTS = {
    "tim": ("La password del modem è sull'etichetta sotto il modem TIM (voce \"Password\" o \"Admin\").",
            "Cerca la voce \"Dispositivi\", \"Controllo accessi\" o \"Filtro MAC\"."),
    "vodafone": ("La password della Vodafone Station è sull'etichetta sotto o dietro l'apparecchio.",
                 "Cerca \"Dispositivi connessi\" o \"Filtro MAC\" nella sezione Wi-Fi; con alcuni modelli si fa anche dall'app dell'operatore."),
    "windtre": ("La password del modem WindTre è sull'etichetta del modem.",
                "Cerca \"Filtro MAC\", \"Controllo accessi\" o \"Dispositivi\"."),
    "fastweb": ("Accedi con le credenziali del modem Fastweb (etichetta del modem o area clienti).",
                "Cerca \"Dispositivi connessi\" o \"Controllo accessi\"; con alcuni modelli si fa anche dall'app dell'operatore."),
    "iliad": ("L'iliadbox si gestisce dall'app o dall'area personale Iliad.",
              "Cerca la voce dei dispositivi connessi o il filtro MAC del Wi-Fi."),
    "fritz": ("La password del FRITZ!Box è sull'etichetta sotto il router.",
              "Vai in \"Rete domestica\" → \"Rete\" (o \"Collegamenti di rete\"), apri il dispositivo e attiva il blocco, oppure usa \"Filtri\" → \"Parental Control\"."),
    "tplink": ("La password è quella scelta alla prima configurazione del router TP-Link.",
               "Cerca \"Controllo accessi\" o \"Filtro MAC wireless\" (in \"Avanzate\" → \"Sicurezza\")."),
    "other": ("Usa utente e password del router: spesso sono sull'etichetta sotto il router.",
              "Cerca una voce come \"Filtro MAC\", \"Controllo accessi\", \"Dispositivi bloccati\" o \"Parental control\"."),
}


def detect_operator(gateway_name: str, gateway_vendor: str) -> str:
    s = f"{gateway_name} {gateway_vendor}".lower()
    for key, words in (
        ("tim", ("telecomitalia", "modemtim", "timhub", "tim-")),
        ("vodafone", ("vodafone", "station")),
        ("fastweb", ("fastweb", "fastgate")),
        ("iliad", ("iliad", "freebox")),
        ("windtre", ("windtre", "wind3", "infostrada")),
        ("fritz", ("fritz", "avm")),
        ("tplink", ("tp-link", "tplink", "archer")),
    ):
        if any(w in s for w in words):
            return key
    return "other"


def guide(operator: str, mac: str, router_url: str, random_mac: bool) -> list[tuple[str, str]]:
    """Passi della guida: [(titolo, testo)]."""
    login, where = _HINTS.get(operator, _HINTS["other"])
    steps = [
        ("Apri la pagina del router", f"Premi \"Apri il router\": si apre {router_url} nel browser. {login}"),
        ("Trova la funzione di blocco", where),
        ("Blocca questo MAC", f"Aggiungi l'indirizzo {mac.upper()} alla lista dei bloccati (è già copiato: incollalo con Ctrl+V) e salva."),
        ("Cambia la password del Wi-Fi", "È l'unica soluzione definitiva: chi conosce la password può rientrare con un altro dispositivo. "
         "Scegline una lunga, usa WPA2 o WPA3 e ridalla solo alle persone di fiducia."),
    ]
    if random_mac:
        steps.insert(3, ("Attenzione: MAC casuale", "Questo dispositivo usa un MAC privato (casuale): può cambiarlo e rientrare. "
                         "In questo caso il cambio della password del Wi-Fi non è facoltativo."))
    return steps
