// Solenmar — build: sceglie e verifica i percorsi delle prove a tempo, poi unisce i sorgenti in web/solenmar.js.
// Uso: node tools/build.js   (i livelli si rigenerano con: python tools/levels.py)
// © Roberto Di Flumeri
const fs = require('fs'), path = require('path');
const { SM, solve } = require('./flight_lib');
const F = SM.Flight, root = path.join(__dirname, '..');

// ---------- prove a tempo: percorsi fissi, uguali per tutti, verificati dal bot ----------
const SPEC = {
  r1: { base: 1101, opt: { len: 5200, theme: 'bells', movers: 0.25, gap: 640, ringR: 30 } },
  r2: { base: 2203, opt: { len: 6000, theme: 'grove', movers: 0.45, wind: -35, gap: 640, ringR: 30 } },
  r3: { base: 3307, opt: { len: 6800, theme: 'storm', storm: true, movers: 0.55, drones: 0.6, wind: -50, gap: 640, ringR: 30 } },
};
const coursesFile = path.join(root, 'web', 'data', 'courses.json');
let courses = {};
if (fs.existsSync(coursesFile) && !process.argv.includes('--courses')) courses = JSON.parse(fs.readFileSync(coursesFile, 'utf8'));
for (const r in SPEC) {
  if (courses[r]) continue;
  for (let k = 0; k < 60; k++) {
    const seed = SPEC[r].base + k * 17, c = F.generate(seed, SPEC[r].opt), res = solve(c, {}, 200);
    if (res && res.st.missed === 0) {
      courses[r] = Object.assign({ id: r, seed }, c);
      console.log(`${r}: seme ${seed}, bot ${F.timeMs(res.st)} ms, anelli ${c.rings.length}`);
      break;
    }
  }
  if (!courses[r]) throw new Error('nessun percorso risolvibile per ' + r);
}
fs.mkdirSync(path.dirname(coursesFile), { recursive: true });
fs.writeFileSync(coursesFile, JSON.stringify(courses));

// ---------- unione dei sorgenti ----------
const src = path.join(root, 'web', 'src');
const files = fs.readdirSync(src).filter(f => /^\d\d_.*\.js$/.test(f)).sort();
let out = '/*! Solenmar — un gioco di Roberto Di Flumeri per AIForge. © Roberto Di Flumeri. Tutti i diritti riservati. */\n';
for (const f of files) {
  if (f.startsWith('09_')) out += '\n// ---- prove a tempo (generato da tools/build.js) ----\nwindow.SM.TRIALS = ' + JSON.stringify(courses) + ';\n';
  out += '\n// ---- ' + f + ' ----\n' + fs.readFileSync(path.join(src, f), 'utf8');
}
fs.writeFileSync(path.join(root, 'web', 'solenmar.js'), out);
console.log('web/solenmar.js:', (out.length / 1024).toFixed(1), 'KB da', files.length, 'file');

// ---------- copia nel portale AIForge (versione giocabile online) ----------
const aif = path.join(root, '..', 'AIForge');
if (fs.existsSync(aif)) {
  const dst = path.join(aif, 'assets', 'games', 'solenmar');
  fs.mkdirSync(path.join(dst, 'img'), { recursive: true });
  for (const f of ['solenmar.js', 'solenmar.css', 'img/logo.webp']) fs.copyFileSync(path.join(root, 'web', f), path.join(dst, f));
  fs.copyFileSync(coursesFile, path.join(aif, 'src', 'Games', 'solenmar_courses.json'));
  console.log('copiato in AIForge/assets/games/solenmar');
}
