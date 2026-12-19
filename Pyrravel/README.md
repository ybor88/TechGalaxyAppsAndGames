# Pyrravel – L'Ultimo Giuramento

Gioco d'azione 3D in terza persona fatto con **Godot 4.8** (GDScript, renderer Compatibility).
Il regno di Valdren è coperto di cenere: Aldric, l'ultimo cavaliere dell'Ordine del Giuramento,
sale il monte Pyrravel per affrontare il drago Vharzul.

© Roberto Di Flumeri

## Contenuto

- **6 capitoli**, ognuno con il suo boss:
  1. Borgo di Cenere (tutorial, Lupo di Brace)
  2. Foresta dei Rami Neri (arrampicate, torcia, Treant di Carbone)
  3. Palude dei Giuramenti Infranti (spiriti, arma benedetta, primo duello con il Cavaliere Cinereo)
  4. Fortezza di Grauhold (trappole, leve, arena a ondate, Golem d'Armatura)
  5. Gole di Lava (piattaforme mobili, colate, scudo ignifugo, ultimo duello con il Cinereo)
  6. Vetta di Pyrravel (Vharzul in 3 fasi: a terra, in volo con le baliste, furia con l'arena che crolla)
- Due finali a scelta, più un finale nascosto con tutti i 6 frammenti segreti.
- Combattimento: attacco leggero/pesante, parata, parata perfetta (stordisce), schivata con stamina,
  aggancio del bersaglio, Fiamme del Giuramento (scatto, spirale, aura).
- Fabbra Sera (potenziamenti di spada, scudo, armatura, fiaschette) e altari di Fra' Odone (checkpoint e salvataggio).
- Grafica, animazioni, musica ed effetti sonori sono **generati dal codice**: nessun modello o file audio esterno
  (l'unica immagine è il logo in `assets/`).
- Salvataggio automatico sul dispositivo (`user://pyrravel_save.json`).

## Comandi

| Azione | Tastiera e mouse | Gamepad | Touch |
|---|---|---|---|
| Muoversi | WASD | levetta sinistra | levetta a sinistra |
| Visuale | mouse | levetta destra | trascina a destra |
| Attacco / pesante | clic sinistro / F | X / Y o RT | Attacco / Pesante |
| Parata | clic destro o C | LB | Para |
| Schivata / salto | Shift / Spazio | B / A | Schiva / Salta |
| Usa, dialoghi | E (dialoghi anche Invio) | croce giù (dialoghi: A) | Usa, tocca lo schermo |
| Pozione / Fiamma / cambia Fiamma | R / Q / Z o rotellina | croce su / RB / croce destra | Pozione / Fiamma / Cambia |
| Torcia / mira | T / Tab o clic centrale | croce sinistra / clic levetta destra | Torcia / Mira |
| Pausa | Esc | Start | II |

## Aprire e provare il progetto

1. Scarica Godot 4.8 "Standard" da https://godotengine.org/download (non si installa: è un .exe).
2. Nel gestore progetti: **Importa** → `project.godot` → **Importa e modifica**.
3. **F5** per giocare.

Opzioni di prova da riga di comando (dopo `--`): `--level=N`, `--boss`, `--pos=x,y,z`, `--yaw`, `--pitch`,
`--cam=dx,dy,dz`, `--frames=N`, `--shot=file.png`, `--skipdialog`, `--god`, `--phase=N` (drago), `--smoke`, `--bot`.

```
Godot_v4.8-stable_win64.exe --path . -- --level=6 --boss --skipdialog
```

## Esportare

I preset sono in `export_presets.cfg` (servono i template di esportazione 4.8).

- **Web** (senza thread, funziona su qualunque hosting senza header speciali):
  `sh export_web.sh` esporta in `build_web/` e copia tutto, con `manifest.webmanifest`, `sw.js`
  (gioco disponibile offline dopo il primo avvio) e `.htaccess`, in `AIForge/pwa/Pyrravel` e `AIForge_upload/pwa/Pyrravel`.
- **Android** (APK armeabi-v7a + arm64-v8a, senza Gradle):
  impostare `GODOT_ANDROID_KEYSTORE_RELEASE_PATH`, `GODOT_ANDROID_KEYSTORE_RELEASE_USER`,
  `GODOT_ANDROID_KEYSTORE_RELEASE_PASSWORD` e lanciare
  `Godot_v4.8-stable_win64_console.exe --headless --path . --export-release "Android" release/Pyrravel.apk`.
  L'APK pubblicato è `release/Pyrravel.apk` (scaricabile da AIForge tramite `downloads/apk/github.json`).

## Struttura

- `scripts/game.gd`: salvataggio, dati di gioco, comandi (autoload `Game`)
- `scripts/sfx.gd`: suoni e musiche sintetizzati (autoload `Sfx`)
- `scripts/main.gd`: menu, storia, finali, opzioni di prova
- `scripts/player.gd`, `enemy.gd`, `dragon.gd`, `hazards.gd`, `props.gd`, `pickup.gd`: gameplay
- `scripts/knight_model.gd`, `creature_model.gd`: modelli 3D procedurali e animazioni
- `scripts/hud.gd`, `touch.gd`: interfaccia e comandi touch
- `scripts/level_base.gd`, `scripts/levels/level1..6.gd`: i sei capitoli
