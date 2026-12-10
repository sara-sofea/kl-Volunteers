import { readFileSync, writeFileSync } from 'node:fs';
const p = 'web/js/app.js';
let s = readFileSync(p, 'utf8');
const OLD = "const API = 'http://localhost:3000';";
const NEW = "// Use the same origin the page is served from (works locally AND on Render)\nconst API = location.origin;";
if (s.includes(OLD)) {
  s = s.replace(OLD, NEW);
  writeFileSync(p, s, 'utf8');
  console.log('patched OK');
} else if (s.includes('location.origin')) {
  console.log('already patched');
} else {
  console.log('WARN: needle not found');
}
