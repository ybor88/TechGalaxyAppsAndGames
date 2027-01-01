// Riduce i triangoli tenendo bordi, normali e colori. node semplifica.mjs cartella_meshoptimizer in out   © Roberto Di Flumeri
import { readFileSync, writeFileSync } from 'fs'; import { pathToFileURL } from 'url';
const [, , mo, a, b] = process.argv, { MeshoptSimplifier: M } = await import(pathToFileURL(mo + '/node_modules/meshoptimizer/index.js')); await M.ready;
const B = readFileSync(a), d = new DataView(B.buffer, B.byteOffset), nv = d.getUint32(0, true), nt = d.getUint32(4, true), tt = d.getUint32(8, true), er = d.getFloat32(12, true), F = new Float32Array(B.buffer.slice(B.byteOffset + 16, B.byteOffset + 16 + nv * 36)), I = new Uint32Array(B.buffer.slice(B.byteOffset + 16 + nv * 36, B.byteOffset + 16 + nv * 36 + nt * 12));
const P = new Float32Array(nv * 3), A = new Float32Array(nv * 6); for (let i = 0; i < nv; i++) { for (let j = 0; j < 3; j++) P[i * 3 + j] = F[i * 9 + j]; for (let j = 0; j < 6; j++) A[i * 6 + j] = F[i * 9 + 3 + j]; }
const [r] = M.simplifyWithAttributes(I, P, 3, A, 6, [.25, .25, .25, .5, .5, .5], null, tt * 3, er, []); writeFileSync(b, Buffer.from(r.buffer, r.byteOffset, r.byteLength));
