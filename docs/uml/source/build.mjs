// Draws every UML diagram again: node docs/uml/source/build.mjs
import { writeFileSync } from 'node:fs';
import * as classes from './classes.mjs';
import { deployment } from './deployment.mjs';
import { packages } from './packages.mjs';
import { csr, ssr } from './sequences.mjs';

for (const draw of [packages, ...Object.values(classes), deployment, ssr, csr]) {
  const drawing = draw();
  writeFileSync(new URL(`../${drawing.name}.svg`, import.meta.url), String(drawing));
  console.log(`${drawing.name}.svg  ${drawing.width} x ${Math.round(drawing.height)}`);
}
