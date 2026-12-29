// Drawing kit shared by all the diagrams: colours of the application, class boxes, packages and links.
import { readFileSync } from 'node:fs';

export const COLOR = {
  night: '#10213f', blue: '#2453b8', blueStrong: '#1a3f90', blueSoft: '#e7eefb', saffron: '#d98a00', saffronSoft: '#fff1d3',
  ink: '#16213a', muted: '#55617a', line: '#d3dcea', border: '#a9b8d0', surface: '#ffffff', page: '#f3f6fb', neutral: '#e9edf4',
};
const FONT = {
  regular: ["'Segoe UI', 'Noto Sans', Helvetica, Arial, sans-serif", 400],
  semibold: ["'Segoe UI', 'Noto Sans', Helvetica, Arial, sans-serif", 600],
  display: ["Bahnschrift, 'DIN Alternate', 'Segoe UI', Arial, sans-serif", 600],
};
const WIDTHS = JSON.parse(readFileSync(new URL('widths.json', import.meta.url), 'utf8'));

export function measure(text, size = 14, font = 'regular') {
  let total = 0;
  for (const char of text) total += WIDTHS[font][WIDTHS.chars.indexOf(char)] ?? 600;
  return (total * size) / 1000;
}

const escape = (text) => String(text).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
const round = (value) => Math.round(value * 10) / 10;
const ROW = 21;
const PAD = 14;

/** Height of a class box: see Drawing.box for its description. */
export function boxHeight({ stereotype, sections = [] }) {
  const header = stereotype ? 50 : 36;
  return sections.filter((section) => section.rows.length).reduce((sum, { title, rows }) => sum + 14 + (title ? 18 : 0) + rows.length * ROW, header);
}

export class Drawing {
  constructor(name, { title, lead, width, height }) {
    Object.assign(this, { name, title, width, height });
    this.layers = { back: [], links: [], front: [], top: [] };
    this.text(40, 48, title, { size: 27, font: 'display', fill: COLOR.night });
    this.text(40, 74, lead, { size: 15, fill: COLOR.muted });
  }

  add(layer, markup) {
    this.layers[layer].push(markup);
  }

  /** Text is a string, or a list of [string, colour] pieces. */
  text(x, y, text, { size = 14, font = 'regular', fill = COLOR.ink, anchor = 'start', italic, underline, spacing, layer = 'front' } = {}) {
    const [family, weight] = FONT[font];
    const pieces = Array.isArray(text) ? text.map(([piece, colour]) => `<tspan fill="${colour}">${escape(piece)}</tspan>`).join('') : escape(text);
    const extra = (italic ? ' font-style="italic"' : '') + (underline ? ' text-decoration="underline"' : '') + (spacing ? ` letter-spacing="${spacing}"` : '');
    this.add(layer, `<text x="${round(x)}" y="${round(y)}" font-family="${family}" font-weight="${weight}" font-size="${size}" fill="${fill}" text-anchor="${anchor}" xml:space="preserve"${extra}>${pieces}</text>`);
  }

  rect(x, y, w, h, { fill = COLOR.surface, stroke = COLOR.border, radius = 6, dash, layer = 'front', thickness = 1.2 } = {}) {
    this.add(layer, `<rect x="${round(x)}" y="${round(y)}" width="${round(w)}" height="${round(h)}" rx="${radius}" fill="${fill}" stroke="${stroke}" stroke-width="${thickness}"${dash ? ` stroke-dasharray="${dash}"` : ''}/>`);
  }

  path(d, { fill = 'none', stroke = COLOR.border, thickness = 1.2, dash, layer = 'front' } = {}) {
    this.add(layer, `<path d="${d}" fill="${fill}" stroke="${stroke}" stroke-width="${thickness}" stroke-linejoin="round"${dash ? ` stroke-dasharray="${dash}"` : ''}/>`);
  }

  /** A UML package: a tab with its name, and a body. */
  group(x, y, w, h, name, { note, fill = COLOR.page, stroke = COLOR.line, tab = COLOR.night, ink = '#ffffff', layer = 'back' } = {}) {
    const at = frame(x, y, w, h);
    const width = measure(name, 14, 'semibold') + 28;
    this.add(layer, `<path d="M${x} ${y + 27}V${y + 6}q0-6 6-6h${round(width - 12)}q6 0 6 6v21z" fill="${tab}"/>`);
    const body = () => `<path d="M${x} ${y + 27}h${w - 8}q8 0 8 8v${round(at.h - 43)}q0 8-8 8h${16 - w}q-8 0-8-8z" fill="${fill}" stroke="${stroke}" stroke-width="1.2"/>`;
    this.add(layer, { toString: body });
    this.text(x + 14, y + 19, name, { font: 'semibold', fill: ink, layer });
    if (note) this.text(x + width + 12, y + 18, note, { size: 13.5, fill: COLOR.muted, layer });
    return at;
  }

  /** Extends a package down to a line, once its content is placed. */
  resize(at, bottom) {
    Object.assign(at, frame(at.x, at.y, at.w, bottom - at.y));
  }

  /**
   * A class box. Each section has rows { sign, text, tag, isStatic, italic }: text is a string or
   * coloured pieces, tag is shown on the right. Stops if a text is wider than the box.
   */
  box(x, y, w, spec) {
    const { name, stereotype, sections = [], tone = 'plain', italic, height } = spec;
    const h = Math.max(boxHeight(spec), height ?? 0);
    const tones = {
      plain: [COLOR.blueSoft, COLOR.night, COLOR.muted],
      main: [COLOR.night, '#ffffff', '#bccae2'],
      shared: [COLOR.neutral, COLOR.night, COLOR.muted],
      values: [COLOR.saffronSoft, '#5c3700', '#8a5a00'],
    };
    const [fill, ink, soft] = tones[tone];
    const header = stereotype ? 50 : 36;
    const fits = (width, text) => {
      if (width > w - 2 * PAD + 2) throw new Error(`${this.name}: "${text}" is ${Math.ceil(width - w + 2 * PAD)} px too wide in ${name}`);
    };
    this.rect(x, y, w, h);
    this.add('front', `<path d="M${x + 0.6} ${y + header}V${y + 6}q0-5.4 5.4-5.4h${w - 12}q5.4 0 5.4 5.4v${header - 6}z" fill="${fill}"/>`);
    if (stereotype) this.text(x + w / 2, y + 19, `«${stereotype}»`, { size: 12.5, fill: soft, anchor: 'middle' });
    fits(measure(name, 15, 'semibold'), name);
    this.text(x + w / 2, y + (stereotype ? 38 : 23.5), name, { size: 15, font: 'semibold', fill: ink, anchor: 'middle', italic });

    let top = y + header;
    for (const { title, rows } of sections.filter((section) => section.rows.length)) {
      this.path(`M${x} ${top}h${w}`, { stroke: top === y + header ? COLOR.border : COLOR.line });
      if (title) this.text(x + PAD, top + 19, title, { size: 12.5, fill: COLOR.muted, italic: true });
      let line = top + 7 + (title ? 18 : 0);
      for (const row of rows) {
        const pieces = Array.isArray(row.text) ? row.text : [[row.text, COLOR.ink]];
        const shift = row.sign ? 13 : 0;
        const tag = row.tag ? measure(row.tag, 11.5, 'semibold') + 14 : 0;
        const plain = pieces.map(([piece]) => piece).join('');
        fits(shift + measure(plain) + (tag ? tag + 8 : 0), plain);
        if (row.sign) this.text(x + PAD, line + 15, row.sign, { fill: COLOR.muted });
        this.text(x + PAD + shift, line + 15, pieces, { underline: row.isStatic, italic: row.italic });
        if (row.tag) {
          const write = !/^GET$/.test(row.tag) && row.tone !== 'soft';
          this.rect(x + w - PAD - tag + 4, line + 2, tag, 17, { fill: write ? COLOR.blueSoft : COLOR.neutral, stroke: 'none', radius: 8.5 });
          this.text(x + w - PAD + 4 - tag / 2, line + 14.5, row.tag, { size: 11.5, font: 'semibold', fill: write ? COLOR.blueStrong : COLOR.muted, anchor: 'middle' });
        }
        line += ROW;
      }
      top = line + 7;
    }
    return frame(x, y, w, h);
  }

  /**
   * A link along horizontal and vertical segments. Ends: arrow (uses), triangle (inherits from)
   * and diamond (is made of).
   */
  link(route, { start, end = 'arrow', dash, stroke = COLOR.muted, thickness = 1.5, layer = 'links' } = {}) {
    const points = route.filter((point, i) => i === 0 || point[0] !== route[i - 1][0] || point[1] !== route[i - 1][1]);
    const trimmed = points.map((point) => [...point]);
    const shape = (at, from, kind) => {
      const [dx, dy] = [Math.sign(at[0] - from[0]), Math.sign(at[1] - from[1])];
      const to = (back, side) => `${round(at[0] - dx * back - dy * side)} ${round(at[1] - dy * back + dx * side)}`;
      if (kind === 'arrow') this.path(`M${to(9, 5)}L${to(0.8, 0)}L${to(9, -5)}`, { stroke, thickness, layer });
      if (kind === 'triangle') this.path(`M${to(13, 7)}L${to(0.8, 0)}L${to(13, -7)}z`, { stroke, thickness, layer, fill: '#ffffff' });
      if (kind === 'diamond') this.path(`M${to(0, 0)}L${to(9, 6)}L${to(18, 0)}L${to(9, -6)}z`, { stroke, thickness, layer, fill: stroke });
      const cut = { arrow: 1, triangle: 13, diamond: 18 }[kind] ?? 0;
      return [at[0] - dx * cut, at[1] - dy * cut];
    };
    trimmed[0] = shape(points[0], points[1], start);
    trimmed[points.length - 1] = shape(points.at(-1), points.at(-2), end);
    let d = `M${trimmed[0].map(round).join(' ')}`;
    for (let i = 1; i < trimmed.length - 1; i++) {
      const [before, corner, after] = [trimmed[i - 1], trimmed[i], trimmed[i + 1]];
      const near = (other) => {
        const length = Math.hypot(other[0] - corner[0], other[1] - corner[1]);
        const radius = Math.min(8, length / 2);
        return corner.map((value, axis) => round(value + ((other[axis] - value) / length) * radius)).join(' ');
      };
      d += `L${near(before)}Q${corner.map(round).join(' ')} ${near(after)}`;
    }
    this.path(`${d}L${trimmed.at(-1).map(round).join(' ')}`, { stroke, thickness, dash: dash ? '6 4' : undefined, layer });
  }

  /** A short text on a link, readable thanks to its background. */
  label(x, y, text, { anchor = 'middle', fill = COLOR.muted, back = '#ffffff', size = 13, font = 'regular' } = {}) {
    const width = measure(text, size, font) + 8;
    const left = { start: x - 4, middle: x - width / 2, end: x - width + 4 }[anchor];
    this.rect(left, y - 13, width, 18, { fill: back, stroke: 'none', radius: 3, layer: 'top' });
    this.text(x, y, text, { size, font, fill, anchor, layer: 'top' });
  }

  toString() {
    const { back, links, front, top } = this.layers;
    return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${this.width} ${this.height}" width="${this.width}" height="${this.height}" role="img" aria-label="${escape(this.title)}">\n`
      + `<rect width="${this.width}" height="${this.height}" fill="#ffffff"/>\n${[...back, ...links, ...front, ...top].join('\n')}\n</svg>\n`;
  }
}

/** Position of a drawn element, with the points where links can start. */
export function frame(x, y, w, h) {
  return { x, y, w, h, right: x + w, bottom: y + h, center: x + w / 2, middle: y + h / 2 };
}
