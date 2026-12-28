# ScoutTable Basket (Android)

© Roberto Di Flumeri

Versione di [ScoutTable](../ScoutTable) dedicata solo alla pallacanestro: stesse funzioni e stessa grafica, con due
sezioni, **Basket** e **Basket giovanile**. Il calcio non c'è. L'app completa resta in `ScoutTable/` e su AIForge.

- ID applicazione `com.scouttable.basket`: si installa accanto a ScoutTable e ha un database tutto suo.
- **Basket giovanile** è la sezione che in ScoutTable si chiama "Basket regionale": giocatori letti dalle schede di
  playbasket.it, con una lista separata.
- Un backup esportato da ScoutTable si può importare qui: restano i giocatori di basket, quelli di calcio vengono
  scartati.
- `Sport.ACTIVE` (`data/Player.kt`) elenca le sezioni attive. I lettori delle fonti del calcio sono ancora nel codice,
  ma nessuna schermata li raggiunge.

## Compilare

- `start.bat`: build, emulatore e avvio (copia l'APK in `ScoutTableBasket.apk`).
- `gradlew assembleRelease`: APK firmato con la chiave di AIForge (`../AIForgeApp/keystore.properties`), da copiare in
  `release/ScoutTableBasket.apk`.

Le funzioni sono descritte nel README di ScoutTable.
