# LION – Code like a king

Linguaggio di programmazione per scrivere backend e frontend nello stesso progetto. © Roberto Di Flumeri

- **Compilatore**: sorgente `.lion` → controllo dei tipi → bytecode `.lionc`.
- **Macchina virtuale**: la stessa sul server e nel browser.
- **lion.ui**: libreria grafica per il web. **lion.service**: microservizi. **lion.db**: archivi JSON e SQLite.
- **IDE** incluso, sul computer e online.

## Avvio

Doppio clic su `Avvia LION.cmd`, oppure:

```
lion ide
lion run esempi/ciao/main.lion
lion build esempi/attivita/main.lion
```

Dal codice sorgente serve Node.js 22.13 o successivo; il pacchetto per Windows lo contiene già.

## Cartelle

| Cartella | Contenuto |
|---|---|
| `src` | lexer, parser, controllo dei tipi, generazione del bytecode, macchina virtuale, pagine |
| `lib` | librerie scritte in LION |
| `node` | riga di comando, server, microservizi, server dell'IDE |
| `ide` | ambiente di sviluppo |
| `esempi` | sette progetti pronti |
| `manuale` | manuale in italiano |
| `test` | `node test/prova.js` |
| `strumenti` | `node strumenti/pacchetto.mjs` crea il pacchetto Windows e la versione online |
