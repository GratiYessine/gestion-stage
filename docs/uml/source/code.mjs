// Reads the Java sources, so that the class diagrams show what the code really contains.
import { readdirSync, readFileSync } from 'node:fs';
import { dirname, join, relative } from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = join(dirname(fileURLToPath(import.meta.url)), '../../../backend/src/main/java/tn/iit/stages');
const MODIFIERS = ['public', 'protected', 'private', 'static', 'abstract', 'final', 'default'];

const withoutAnnotations = (text) =>
  text.replace(/@\w+(\((?:[^()]|\([^()]*\))*\))?\s*/g, '').replace(/\bfinal\s+/g, '').replace(/\s+/g, ' ').trim();

/** Splits on the commas that are not inside <> or (). */
function split(text) {
  const parts = [''];
  let depth = 0;
  for (const char of text) {
    if ('<('.includes(char)) depth++;
    if ('>)'.includes(char)) depth--;
    if (char === ',' && depth === 0) parts.push('');
    else parts[parts.length - 1] += char;
  }
  return parts.filter((part) => part.trim());
}

/** The text between the first parenthesis after an index and the one that closes it. */
function parenthesis(text, from) {
  const start = text.indexOf('(', from);
  let depth = 0;
  for (let i = start; ; i++) {
    if (text[i] === '(') depth++;
    if (text[i] === ')' && --depth === 0) return text.slice(start + 1, i);
  }
}

function read(file) {
  const source = readFileSync(file, 'utf8').replace(/\r/g, '').replace(/\/\*[\s\S]*?\*\//g, '').replace(/^\s*\/\/.*$/gm, '');
  const [declaration, modifiers, kind, name] = source.match(/^((?:public |abstract |final )*)(class|interface|record|enum) (\w+)/m);
  const start = source.indexOf(declaration) + declaration.length;
  const components = kind === 'record' ? split(parenthesis(source, start)) : [];
  const body = source.slice(source.indexOf('{', start + components.join(',').length));

  const fields = components.map((component) => {
    const [, type, field] = withoutAnnotations(component).match(/^(.*) (\w+)$/);
    return { type, name: field, annotations: component };
  });
  for (const [, type, field] of body.matchAll(/^\t(?:private|protected) (?!static)(?:final )?([\w<>, .[\]?]+?) (\w+)(?: =[^;]*)?;/gm)) {
    fields.push({ type, name: field });
  }

  const methods = [];
  const method = /^((?:\t@.*\n)*)\t((?:public |protected |static |abstract |default )*)(?:<[^>]+> )?([\w<>, .[\]?]+?) (\w+)\(((?:[^()]|\((?:[^()]|\([^()]*\))*\))*)\)[^;{=]*[;{]/gm;
  for (const [, annotations, before, type, called, parameters] of body.matchAll(method)) {
    if (MODIFIERS.includes(type.split(' ')[0]) || called === name) continue;
    methods.push({
      name: called,
      type,
      annotations,
      parameters: split(parameters).length,
      isStatic: before.includes('static'),
      isAbstract: before.includes('abstract'),
      sign: kind === 'interface' || before.includes('public') ? '+' : before.includes('protected') ? '#' : '~',
    });
  }

  const literals = kind === 'enum' ? split(body.slice(1).split(/;|\n}/)[0]).map((literal) => literal.match(/[A-Z][A-Z_]+/)[0]) : [];
  const path = source.match(/@RequestMapping\("([^"]+)"\)/)?.[1];
  return { name, kind, isAbstract: modifiers.includes('abstract'), fields, methods, literals, path, layer: relative(ROOT, dirname(file)).replace(/\\/g, '/').split('/')[0] };
}

const files = readdirSync(ROOT, { recursive: true }).map(String).filter((file) => file.endsWith('.java') && !file.endsWith('package-info.java'));
const classes = new Map(files.map((file) => read(join(ROOT, file))).map((type) => [type.name, type]));

/** A class of the application. Stops if the code no longer has it. */
export function java(name) {
  const type = classes.get(name);
  if (!type) throw new Error(`${name} is drawn but no longer exists in the code`);
  return type;
}

/** The names of all the classes of a layer: domain, dto, service… */
export const layer = (name) => [...classes.values()].filter((type) => type.layer === name).map((type) => type.name);
