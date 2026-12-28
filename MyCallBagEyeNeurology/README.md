# Optools (Android + PWA)

Strumenti per ottica, oftalmologia e neurologia. Ideata da Antonio Di Somma. © Roberto Di Flumeri

- **Android**: app nativa Kotlin + Jetpack Compose (questa cartella), versione 1.0.0, Android 8.0 o superiore.
- **iPhone, iPad, PC**: web app in `AIForge/pwa/MyCallBagEyeNeurology/`, con gli stessi 37 strumenti, usabile offline.

## Strumenti

- **Optometria**: acuità visiva, distanza interpupillare, Amsler, duochrome, contrasto, Worth 4 dot, anisometropia, crowding bars, punto prossimo.
- **Oftalmologia**: lensometro (beta), quadrante astigmatico, test colori, Placido, esoftalmometro, refrazione al comodino, fundus, lampada a fessura, asse IOL toriche, Hirschberg.
- **Neurologia**: clock drawing, NIHSS, VOMS, penlight, OKN, dermatomeri.
- **Urgenza**: calibro pupillare, luce blu, vein finder, goniometro.
- **Calcolatori**: BMI, CHA2DS2-VASc, GCS, QTc, Cockcroft-Gault, CKD-EPI, Wells TVP, Wells EP.

## Compilare

```
./gradlew assembleRelease
```

L'APK esce in `app/build/outputs/apk/release/app-release.apk`. La firma è la stessa di AIForgeApp.
Chi aveva installato la vecchia versione di prova (firma debug) deve disinstallarla prima di installare questa.

Dopo ogni nuova versione copiare l'APK in `release/MyCallBagEyeNeurology.apk` e in `AIForge/downloads/apk/optools.apk`,
da cui lo scarica il portale. Se cambia la PWA, aumentare la versione della cache in `sw.js`.

## Note tecniche

- **Dimensioni reali**: gli strumenti a schermo usano la calibrazione con una tessera (85,6 mm). Senza calibrazione la misura è stimata e l'app lo segnala.
- **Distanza interpupillare**: si blocca l'immagine e si posizionano i marker; prima di spostarli non c'è risultato.
- **Test colori**: tavole generate dall'app, non quelle originali di Ishihara e non validate clinicamente.
- **Lensometro**: metodo di neutralizzazione con lettura manuale, non una misura automatica.

## Avvertenza regolatoria

Un'app che fornisce misure cliniche può rientrare tra i dispositivi medici software (Regolamento UE 2017/745, MDR), secondo l'uso previsto dichiarato.
Optools è presentata come strumento di supporto e studio, non certificato. Prima di un uso commerciale o clinico va sentito un consulente regolatorio.
Foto e misure restano sul dispositivo.
