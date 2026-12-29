import { COLOR, Drawing, measure } from './kit.mjs';
import { java } from './code.mjs';

const HEAD = 136;
const MARGIN = 70;

/** Draws a sequence from top to bottom: every call moves the current line down. */
class Sequence {
  constructor(name, title, lead, participants, [first, last]) {
    this.d = new Drawing(name, { title, lead, width: 1460, height: 0 });
    this.participants = participants;
    this.x = participants.map(([x]) => x);
    this.application = { first, last, left: this.x[first] - MARGIN, right: this.x[last] + MARGIN };
    this.y = HEAD + 84;
    this.count = 0;
    this.bars = new Map();
    this.frames = [];
  }

  /** Spring Boot has a tinted background. */
  back(x) {
    return x > this.application.left && x < this.application.right ? COLOR.page : '#ffffff';
  }

  /** Middle of the first free part of an arrow: a text never covers a bar or the border of Spring Boot. */
  place(from, to, width) {
    const [low, high] = [Math.min(from, to), Math.max(from, to)];
    const stops = [...this.bars.keys()].flatMap((column) => [this.x[column] - 6, this.x[column] + 6]).concat(this.application.left, this.application.right);
    const points = [low, ...stops.filter((x) => x > low && x < high).sort((a, b) => a - b), high];
    const i = points.findIndex((x, k) => points[k + 1] - x >= width + 10);
    if (i < 0) throw new Error(`${this.d.name}: no room for a text of ${Math.round(width)} px`);
    return (points[i] + points[i + 1]) / 2;
  }

  phase(title) {
    this.y += this.count ? 26 : 0;
    this.d.rect(40, this.y, 1380, 30, { fill: COLOR.blueSoft, stroke: 'none', layer: 'top' });
    this.d.text(56, this.y + 20, title, { font: 'semibold', fill: COLOR.night, layer: 'top' });
    this.y += 38;
  }

  message(from, to, text, { reply = false, detail, opens, transaction } = {}) {
    this.y += detail ? 54 : 38;
    if (opens) this.bars.set(to, { from: this.y, transaction });
    const way = Math.sign(this.x[to] - this.x[from]);
    const edge = (column, side) => this.x[column] + side * (this.bars.has(column) ? 6 : 0);
    const [start, end] = [edge(from, way), edge(to, -way)];
    this.d.link([[start, this.y], [end, this.y]], { dash: reply, stroke: reply ? COLOR.muted : COLOR.blue, thickness: reply ? 1.5 : 1.9 });
    const middle = this.place(start, end, Math.max(this.width(text), detail ? measure(detail, 12.5) : 0));
    this.write(middle, this.y - (detail ? 25 : 8), text, this.back(middle));
    if (detail) this.d.label(middle, this.y - 8, detail, { back: this.back(middle), size: 12.5 });
  }

  /** A message that puts its receiver to work, until stop(). */
  call(from, to, text, options) {
    this.message(from, to, text, { ...options, opens: true });
  }

  reply(from, to, text) {
    this.message(from, to, text, { reply: true });
  }

  /** Width of a text with its number. */
  width(text) {
    return measure(text, 13.5) + measure('00', 12, 'semibold') + 8;
  }

  /** Work done by one participant. */
  own(at, text) {
    this.y += 34;
    const x = this.x[at] + 6;
    this.d.link([[x, this.y - 10], [x + 26, this.y - 10], [x + 26, this.y + 8], [x, this.y + 8]], { stroke: COLOR.blue, thickness: 1.9 });
    this.write(x + 36, this.y + 4, text, this.back(x + 60), 'start');
    this.y += 10;
  }

  write(x, y, text, back, anchor = 'middle') {
    const number = String(++this.count);
    const gap = measure(number, 12, 'semibold') + 8;
    const width = measure(text, 13.5) + gap;
    const left = anchor === 'middle' ? x - width / 2 : x;
    this.d.rect(left - 4, y - 13, width + 8, 18, { fill: back, stroke: 'none', radius: 3, layer: 'top' });
    this.d.text(left, y, number, { size: 12, font: 'semibold', fill: COLOR.blue, layer: 'top' });
    this.d.text(left + gap, y, text, { size: 13.5, layer: 'top' });
  }

  stop(...columns) {
    for (const column of columns) {
      const { from, transaction } = this.bars.get(column);
      this.bars.delete(column);
      this.d.rect(this.x[column] - 6, from, 12, this.y - from + 8, { fill: transaction ? COLOR.saffronSoft : '#ffffff', stroke: transaction ? COLOR.saffron : COLOR.blue, radius: 2 });
    }
  }

  /** Two possible outcomes, between two columns. The conditions are written beside a third one. */
  either(from, to, beside, first, second) {
    const [left, right] = [this.x[from] - 36, this.x[to] + 44];
    const top = this.y + 22;
    const condition = (y, text) => this.d.label(this.x[beside] + 18, y, `[${text}]`, { anchor: 'start', font: 'semibold', fill: COLOR.night, back: this.back(this.x[beside] + 18) });
    this.y = top + 14;
    condition(top + 18, first.when);
    first.then();
    this.y += 20;
    const split = this.y;
    this.d.path(`M${left} ${split}H${right}`, { stroke: COLOR.border, dash: '5 4', layer: 'top' });
    condition(split + 19, second.when);
    this.y += 14;
    second.then();
    this.y += 18;
    this.d.rect(left, top, right - left, this.y - top, { fill: 'none', stroke: '#7f8fae', radius: 4, layer: 'top' });
    this.d.add('top', `<path d="M${left} ${top}h46v16l-8 8h-38z" fill="${COLOR.neutral}" stroke="#7f8fae" stroke-width="1.2"/>`);
    this.d.text(left + 12, top + 17, 'alt', { size: 13, font: 'semibold', fill: COLOR.night, layer: 'top' });
  }

  end(note) {
    const { d } = this;
    const bottom = this.y + 34;
    const { first, last, left, right } = this.application;
    d.group(left, HEAD - 34, right - left, bottom - HEAD + 34, 'Application Spring Boot');
    this.participants.forEach(([x, name, kind], i) => {
      d.path(`M${x} ${HEAD + 60}V${bottom - 12}`, { stroke: '#9fb0cb', dash: '5 5', layer: 'back' });
      const inside = i >= first && i <= last;
      const y = HEAD + 8;
      if (kind === 'actor') {
        d.path(`M${x} ${y + 17}v15m-12-8h24m-12 8l-9 13m9-13l9 13`, { stroke: COLOR.night, thickness: 1.8 });
        d.add('front', `<circle cx="${x}" cy="${y + 9}" r="7.5" fill="${COLOR.blueSoft}" stroke="${COLOR.night}" stroke-width="1.8"/>`);
        d.text(x, y + 62, name, { size: 13.5, font: 'semibold', fill: COLOR.night, anchor: 'middle' });
        return;
      }
      if (kind === 'database') {
        d.path(`M${x - 48} ${y + 12}v32c0 14 96 14 96 0v-32`, { fill: COLOR.saffronSoft, stroke: '#d9b46a' });
        d.path(`M${x - 48} ${y + 12}c0-14 96-14 96 0c0 14-96 14-96 0z`, { fill: '#ffe6b3', stroke: '#d9b46a' });
        d.text(x, y + 40, name, { size: 13.5, font: 'semibold', fill: '#5c3700', anchor: 'middle' });
        return;
      }
      const lines = name.split('\n');
      d.rect(x - 62, y + 4, 124, 46, { fill: inside ? '#ffffff' : COLOR.blueSoft, stroke: '#7f9bd0' });
      lines.forEach((line, k) => d.text(x, y + (lines.length > 1 ? 23 + k * 17 : 32), line, { size: 13.5, font: 'semibold', fill: COLOR.night, anchor: 'middle' }));
    });
    d.rect(40, bottom + 21, 12, 18, { fill: COLOR.saffronSoft, stroke: COLOR.saffron, radius: 2 });
    d.text(62, bottom + 35, `Transaction : en cas de refus, rien n'est enregistré. ${note}`, { size: 13.5, fill: COLOR.muted });
    d.height = bottom + 60;
    return d;
  }
}

const USER = 0;
const DATABASE = 7;
const [CONTROLLERS, SERVICES, REPOSITORY] = [4, 5, 6];

/** Stops if a method named in the diagrams no longer exists. */
function check(...names) {
  for (const name of names) {
    const [type, method] = name.split('.');
    if (method && !java(type).methods.some((candidate) => candidate.name === method)) throw new Error(`${name} no longer exists`);
  }
}
check('SupervisionController.validateStep', 'TeacherController.internship', 'SupervisionRestController.validateStep', 'TeacherRestController.internship',
  'InternshipService.getSupervised', 'SupervisionService.validateStep', 'ProgressStep.validate', 'BusinessRuleException.getRule');

/** InternshipService.getSupervised, called by both interfaces. */
function readInternship(s) {
  s.call(CONTROLLERS, SERVICES, 'getSupervised(7, enseignant)');
  s.call(SERVICES, REPOSITORY, 'findById(7)');
  s.message(REPOSITORY, DATABASE, 'SELECT');
  s.stop(REPOSITORY);
  s.reply(SERVICES, CONTROLLERS, 'InternshipDetails');
  s.stop(SERVICES);
}

/** SupervisionService.validateStep, called by both interfaces. */
function validateStep(s, { from, beside, done = () => {}, refused = () => {} }) {
  s.call(CONTROLLERS, SERVICES, 'validateStep(enseignant, 7, 3)', { transaction: true });
  s.call(SERVICES, REPOSITORY, 'findById(7)');
  s.message(REPOSITORY, DATABASE, 'SELECT');
  s.stop(REPOSITORY);
  s.own(SERVICES, 'vérifie les règles métier');
  s.either(from, DATABASE, beside, {
    when: 'règles respectées',
    then: () => {
      s.own(SERVICES, 'step.validate(maintenant)');
      s.message(SERVICES, DATABASE, 'UPDATE progress_steps');
      s.reply(SERVICES, CONTROLLERS, 'terminé');
      done();
    },
  }, {
    when: 'règle non respectée',
    then: () => {
      s.reply(SERVICES, CONTROLLERS, 'BusinessRuleException');
      s.stop(SERVICES);
      refused();
    },
  });
}

const SERVER = [[1050, 'Services'], [1220, 'Internship-\nRepository'], [1370, 'PostgreSQL', 'database']];

export function ssr() {
  const [BROWSER, SECURITY, THYMELEAF] = [1, 2, 3];
  const s = new Sequence('sequence-ssr', 'Interface SSR : un enseignant valide une étape', 'Le serveur répond par une redirection, puis par une page complète',
    [[96, 'Enseignant', 'actor'], [236, 'Navigateur'], [530, 'Spring Security'], [680, 'Thymeleaf'], [830, 'Contrôleurs\nMVC'], ...SERVER], [SECURITY, REPOSITORY]);
  s.phase("1.  L'action");
  s.message(USER, BROWSER, "Valider l'étape");
  s.call(BROWSER, SECURITY, 'POST …/etapes/3/validation', { detail: 'cookie de session, champ _csrf' });
  s.own(SECURITY, 'jeton, compte et rôle');
  s.call(SECURITY, CONTROLLERS, 'SupervisionController');
  readInternship(s);
  validateStep(s, { from: CONTROLLERS, beside: CONTROLLERS });
  s.own(CONTROLLERS, 'garde le résultat pour la page suivante');
  s.reply(CONTROLLERS, BROWSER, '302 vers /enseignant/stages/7');
  s.stop(CONTROLLERS, SECURITY);

  s.phase('2.  La nouvelle page');
  s.call(BROWSER, SECURITY, 'GET /enseignant/stages/7');
  s.call(SECURITY, CONTROLLERS, 'TeacherController');
  readInternship(s);
  s.call(CONTROLLERS, THYMELEAF, 'vue et modèle');
  s.stop(CONTROLLERS);
  s.reply(THYMELEAF, BROWSER, '200, page HTML complète');
  s.stop(THYMELEAF, SECURITY);
  s.reply(BROWSER, USER, 'nouvelle page');
  return s.end("Le stage d'un autre enseignant donne une page 404.");
}

export function csr() {
  const [REACT, NGINX, SECURITY] = [1, 2, 3];
  const s = new Sequence('sequence-csr', 'Interface CSR : un enseignant valide une étape', 'React envoie une requête, puis met à jour la page déjà affichée',
    [[96, 'Enseignant', 'actor'], [236, 'Application\nReact'], [486, 'nginx'], [680, 'Spring Security'], [830, 'Contrôleurs\nREST'], ...SERVER], [SECURITY, REPOSITORY]);
  s.phase("1.  L'action");
  s.call(USER, REACT, "Valider l'étape");
  s.call(REACT, NGINX, 'POST …/steps/3/validate', { detail: 'cookie de session, X-XSRF-TOKEN' });
  s.call(NGINX, SECURITY, 'transmet');
  s.own(SECURITY, 'jeton, compte, rôle');
  s.call(SECURITY, CONTROLLERS, 'validateStep()');
  validateStep(s, {
    from: USER,
    beside: REACT,
    done: () => s.reply(CONTROLLERS, REACT, '204, sans contenu'),
    refused: () => {
      s.reply(CONTROLLERS, REACT, '409, raison du refus en JSON');
      s.reply(REACT, USER, 'raison du refus');
    },
  });
  s.stop(CONTROLLERS, SECURITY, NGINX);

  s.phase('2.  Les données à jour');
  s.call(REACT, NGINX, 'GET …/internships/7');
  s.call(NGINX, SECURITY, 'transmet');
  s.call(SECURITY, CONTROLLERS, 'internship()');
  readInternship(s);
  s.reply(CONTROLLERS, REACT, '200, stage en JSON');
  s.stop(CONTROLLERS, SECURITY, NGINX);
  s.reply(REACT, USER, 'page à jour');
  s.stop(REACT);
  return s.end("Le stage d'un autre enseignant donne une réponse 404.");
}
