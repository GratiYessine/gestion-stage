import { java, layer } from './code.mjs';
import { boxHeight, COLOR, Drawing, measure } from './kit.mjs';

const typed = (name, type) => [[name, COLOR.ink], [type && type !== 'void' ? ` : ${type}` : '', COLOR.muted]];
const upper = (text) => text[0].toUpperCase() + text.slice(1);

/** Attributes, without the identifier that every entity has. */
const attributes = (type) =>
  type.fields.filter((field) => field.name !== 'id' && !/^(List<|Internship$|Student$|Teacher$|Company$|AttachedFile$|FileContent$)/.test(field.type))
    .map((field) => ({ sign: '-', text: typed(field.name, field.type) }));

/** Methods, without the simple accessors. (…) stands for the parameters. */
const operations = (type, { returns = true } = {}) => {
  const accessors = new Set(type.fields.flatMap(({ name }) => [`get${upper(name)}`, `is${upper(name)}`]));
  const seen = new Set();
  return type.methods.filter((method) => !accessors.has(method.name) && !seen.has(method.name + method.type) && seen.add(method.name + method.type))
    .map((method) => ({ sign: method.sign, isStatic: method.isStatic, italic: method.isAbstract, text: typed(`${method.name}(${method.parameters ? '…' : ''})`, returns ? method.type : '') }));
};

const entity = (name, options = {}) => {
  const type = java(name);
  return { name, italic: type.isAbstract, sections: [{ rows: attributes(type) }, { rows: operations(type) }], ...options };
};

/** The services and repositories received by the constructor. */
const uses = (type) => {
  const known = new Set([...layer('service'), ...layer('repository')]);
  return { title: 'utilise', rows: type.fields.filter((field) => known.has(field.type)).map((field) => ({ text: field.type })) };
};

const service = (name, options = {}) => {
  const type = java(name);
  return { name, stereotype: '@Service', sections: [uses(type), { rows: operations(type).filter(({ sign }) => sign === '+') }], ...options };
};

/** A controller: its address, then its actions with their HTTP methods. */
const controller = (name, stereotype) => {
  const type = java(name);
  const actions = new Map();
  for (const method of type.methods) {
    for (const [, verb] of method.annotations.matchAll(/@(Get|Post|Put|Delete)Mapping/g)) {
      actions.set(method.name, [...(actions.get(method.name) ?? []), verb.toUpperCase()]);
    }
  }
  const path = type.path?.replace(/^\/api\/teacher(?=\/)/, '…') ?? '/ et /connexion';
  return { name, stereotype, sections: [uses(type), { title: path, rows: [...actions].map(([action, verbs]) => ({ text: `${action}()`, tag: verbs.join(', ') })) }] };
};

const PANEL = { side: 14, top: 45, bottom: 16, gap: 16 };
const stacked = (specs, gap = PANEL.gap) => specs.reduce((sum, spec) => sum + boxHeight(spec) + gap, -gap);

/** A package whose boxes are placed in columns of the same width and end on the same line. */
function panel(d, { x, y, w, name, note, columns, width, gap, head = 0, height = 0 }) {
  const space = gap ?? (columns.length > 1 ? (w - 2 * PANEL.side - columns.length * width) / (columns.length - 1) : 0);
  const inner = Math.max(height, ...columns.map((specs) => stacked(specs)));
  const at = d.group(x, y, w, PANEL.top + head + inner + PANEL.bottom, name, { note });
  at.inner = inner;
  at.boxes = {};
  columns.forEach((specs, i) => {
    const missing = inner - stacked(specs);
    const filled = specs.length === 1 || missing < 40 ? [...specs.slice(0, -1), { ...specs.at(-1), height: boxHeight(specs.at(-1)) + missing }] : specs;
    const placed = column(d, x + PANEL.side + i * (width + space), y + PANEL.top + head, width, PANEL.gap, filled);
    specs.forEach((spec, j) => { at.boxes[spec.name] = placed[j]; });
  });
  return at;
}

/** Inheritance of several boxes from the one above them. */
function inherits(d, parent, children) {
  const y = parent.bottom + 38;
  for (const child of children) d.link([[child.center, child.y], [child.center, y], [parent.center, y], [parent.center, parent.bottom]], { end: 'triangle' });
}

const footnote = (d, y, text) => {
  d.text(40, y + 30, text, { size: 13.5, fill: COLOR.muted });
  d.height = y + 52;
  return d;
};

/** Boxes side by side with the same height. */
function row(d, x, y, gap, boxes, minimum = 0) {
  const height = Math.max(minimum, ...boxes.map(([, spec]) => boxHeight(spec)));
  let left = x;
  return boxes.map(([w, spec]) => {
    const at = d.box(left, y, w, { ...spec, height });
    left += w + gap;
    return at;
  });
}

/** Boxes under each other. */
function column(d, x, y, w, gap, specs) {
  let top = y;
  return specs.map((spec) => {
    const at = d.box(x, top, w, spec);
    top = at.bottom + gap;
    return at;
  });
}

export function domain() {
  const d = new Drawing('classes-domain', {
    title: 'Couche domain',
    lead: 'Le stage relie un étudiant, une entreprise et un encadrant, et contient tout son suivi',
    width: 1340, height: 1130,
  });
  const top = 104;
  const user = d.box(40, top, 300, entity('User', { stereotype: 'abstract' }));
  const internship = d.box(730, top, 300, entity('Internship', { tone: 'main' }));
  const people = [entity('Administrator'), entity('Student'), entity('Teacher')];
  const free = internship.bottom - top - people.reduce((sum, spec) => sum + boxHeight(spec), 0);
  const [administrator, student, teacher] = column(d, 400, top, 210, Math.min(60, free / 2), people);
  const company = d.box(1120, top, 180, entity('Company'));

  // Inheritance
  const trunk = 372;
  for (const at of [administrator, student, teacher]) d.link([[at.x, at.y + 18], [trunk, at.y + 18], [trunk, user.y + 18 + 60], [user.right, user.y + 78]], { end: 'triangle' });

  // Parts of the internship
  const bus = internship.bottom + 46;
  const parts = row(d, 40, bus + 44, 26, [[220, entity('Observation')], [240, entity('ProgressStep')], [250, entity('Meeting')], [210, entity('Deliverable')]]);
  for (const [i, role] of ['remarques', 'étapes', 'réunions', 'livrables'].entries()) {
    const x = i === 0 ? parts[0].right - 60 : parts[i].center;
    d.link([[internship.center, internship.bottom], [internship.center, bus], [x, bus], [x, parts[i].y]], { start: 'diamond', end: null });
    d.label(x + 8, parts[i].y - 9, `0..*  ${role}`, { anchor: 'start', fill: COLOR.ink });
  }
  const [observation, , , deliverable] = parts;
  const file = d.box(1120, deliverable.y, 180, entity('AttachedFile', { stereotype: 'value', sections: [{ rows: attributes(java('AttachedFile')) }] }));
  const content = d.box(1120, file.bottom + 26, 180, entity('FileContent', { sections: [{ rows: attributes(java('FileContent')) }] }));
  for (const at of [file, content]) {
    d.link([[deliverable.right, at.y + 18], [at.x, at.y + 18]], { start: 'diamond', end: null });
    d.label(at.x - 5, at.y + 11, '0..1', { anchor: 'end', fill: COLOR.ink });
  }

  // Who takes part
  const ends = (y, from, to, name, left, right) => {
    d.link([[from, y], [to, y]], { end: null, stroke: COLOR.blue, thickness: 2 });
    d.label((from + to) / 2, y - 9, name, { fill: COLOR.ink, font: 'semibold' });
    d.label(from + 6, y + 19, left, { anchor: 'start', fill: COLOR.ink });
    d.label(to - 6, y + 19, right, { anchor: 'end', fill: COLOR.ink });
  };
  ends(student.middle, student.right, internship.x, 'effectue', '1', '0..*');
  ends(teacher.middle, teacher.right, internship.x, 'encadre', '0..1', '0..*');
  ends(company.y + 80, internship.right, company.x, 'accueille', '0..*', '1');
  d.link([[teacher.center, teacher.bottom], [teacher.center, bus - 26], [110, bus - 26], [110, observation.y]], { end: null, stroke: COLOR.blue, thickness: 2 });
  d.label(240, bus - 35, 'rédige', { fill: COLOR.ink, font: 'semibold' });
  d.label(teacher.center + 8, teacher.bottom + 17, '1', { anchor: 'start', fill: COLOR.ink });
  d.label(102, observation.y - 9, '0..*', { anchor: 'end', fill: COLOR.ink });

  // Enumerations: the types of the attributes name them, no arrow is needed
  const enums = layer('domain').map(java).filter((type) => type.kind === 'enum');
  const y = Math.max(...parts.map((at) => at.bottom), content.bottom) + 34;
  const boxes = enums.map((type) => [164, { name: type.name, stereotype: 'enumeration', tone: 'values', sections: [{ rows: type.literals.map((text) => ({ text })) }] }]);
  const values = row(d, 40, y, (1260 - boxes.length * 164) / (boxes.length - 1), boxes);
  d.text(40, values[0].bottom + 30, "Non dessinés : l'identifiant id de chaque entité, les accesseurs simples et les paramètres, remplacés par (…).", { size: 13.5, fill: COLOR.muted });
  d.height = values[0].bottom + 50;
  return d;
}

export function repository() {
  const d = new Drawing('classes-repository', { title: 'Couche repository', lead: 'Une interface par entité ; Spring Data écrit les requêtes à partir du nom des méthodes', width: 1080, height: 0 });
  const spring = (name, methods, options) => ({ name, stereotype: 'interface Spring Data', sections: [{ rows: methods.map(([method, type]) => ({ sign: '+', text: typed(method, type) })) }], ...options });
  const all = spring('JpaRepository<T, Long>', [['findById(…)', 'Optional<T>'], ['findAll()', 'List<T>'], ['save(…)', 'T'], ['delete(…)']], { tone: 'main' });
  const search = spring('JpaSpecificationExecutor<T>', [['findAll(…)', 'List<T>']], { tone: 'shared' });

  /** The longest names continue on a second line. */
  const queries = (name, stereotype) => {
    const rows = operations(java(name), { returns: false }).flatMap((line) => {
      const text = line.text[0][0];
      if (measure(text) < 380) return [line];
      const cut = text.indexOf('OrderBy');
      return [{ ...line, text: text.slice(0, cut) }, { sign: ' ', text: `    ${text.slice(cut)}` }];
    });
    return { name, stereotype, sections: [{ rows }] };
  };
  const of = (entityName) => queries(`${entityName}Repository`, `T = ${entityName}`);

  const parent = d.box(390, 104, 300, all);
  const top = parent.bottom + 58;
  const left = column(d, 40, top, 440, 24, [of('Internship'), queries('InternshipSpecifications', 'utility'), of('Student'), of('ProgressStep')]);
  const right = column(d, 600, top, 440, 24, [of('User'), of('Deliverable'), of('Meeting'), of('Observation')]);
  const executor = d.box(40, 104, 270, search);
  const last = Math.max(left.at(-1).bottom, right.at(-1).bottom) + 48;
  const plain = row(d, 40, last, 20, ['Administrator', 'Teacher', 'Company'].map((name) => [320, of(name)]));

  const trunk = parent.center;
  for (const at of [left[0], left[2], left[3]]) d.link([[at.right, at.y + 25], [trunk, at.y + 25], [trunk, parent.bottom]], { end: 'triangle' });
  for (const at of right) d.link([[at.x, at.y + 25], [trunk, at.y + 25], [trunk, parent.bottom]], { end: 'triangle' });
  d.link([[trunk, plain[1].y], [trunk, parent.bottom]], { end: 'triangle' });
  for (const at of [plain[0], plain[2]]) d.link([[at.center, at.y], [at.center, last - 24], [trunk, last - 24], [trunk, parent.bottom]], { end: 'triangle' });
  d.link([[executor.center, left[0].y], [executor.center, executor.bottom]], { end: 'triangle' });
  d.link([[left[0].center, left[0].bottom], [left[0].center, left[1].y]], { dash: true });
  return footnote(d, plain[0].bottom, "T est l'entité de chaque repository. InternshipSpecifications fournit les critères de la recherche de stages.");
}

export function services() {
  const d = new Drawing('classes-service', { title: 'Couche service', lead: 'Les règles métier et les transactions, regroupées par usage', width: 1380, height: 0 });
  const width = 280;
  const refusal = (name, rows = []) => ({ name: java(name).name, tone: 'shared', sections: [{ rows }] });
  const refusals = [refusal('BusinessRuleException', [{ sign: '+', text: typed('getRule()', java('BusinessRule').name) }]), refusal('ResourceNotFoundException')];

  const admin = panel(d, { x: 40, y: 104, w: 964, name: 'Administration', width, columns: [[service('InternshipAdminService')], [service('CompanyService')], [service('PeopleService')]] });
  const accounts = panel(d, { x: 1032, y: 104, w: 308, name: 'Comptes', width, columns: [[service('AccountService')]], height: admin.inner });
  const { PeopleService: people } = admin.boxes;
  d.link([[people.right, people.y + 25], [accounts.boxes.AccountService.x, people.y + 25]]);

  const y = admin.bottom + 24;
  const work = panel(d, { x: 40, y, w: 964, name: 'Suivi du stage', width, columns: [[service('SupervisionService')], [service('StudentWorkService')], [service('DeliverableFileService')]] });
  const errors = panel(d, { x: 1032, y, w: 308, name: 'exception', width, columns: [refusals], height: work.inner });
  ['Un service refuse une action', 'avec une de ces exceptions.', 'BusinessRule a une valeur', 'pour chaque règle métier.'].forEach((text, i) =>
    d.text(errors.x + PANEL.side, errors.boxes.ResourceNotFoundException.bottom + 34 + i * 22 + (i > 1 ? 10 : 0), text, { fill: COLOR.muted }));

  const reading = d.group(40, work.bottom + 24, 1300, 0, 'Consultation');
  const type = java('InternshipMapper');
  const [dashboard, directory, internships, mapper] = row(d, 54, reading.y + PANEL.top, 14, [
    [290, service('DashboardService')], [309, service('DirectoryService')], [343, service('InternshipService')],
    [288, { name: type.name, stereotype: '@Component', tone: 'main', sections: [{ rows: operations(type) }] }],
  ]);
  const bus = mapper.bottom + 34;
  for (const at of [dashboard, directory, internships]) d.link([[at.center, at.bottom], [at.center, bus], [mapper.center, bus], [mapper.center, mapper.bottom]]);
  d.label((internships.center + mapper.center) / 2, bus + 5, 'transforme les entités en DTO', { fill: COLOR.ink, back: COLOR.page });
  d.resize(reading, bus + 24);
  return footnote(d, reading.bottom, 'Les paramètres sont remplacés par (…).');
}

export function webMvc() {
  const d = new Drawing('classes-web-mvc', { title: 'Couche web : contrôleurs des pages', lead: 'Interface SSR : chaque rôle a son espace, son adresse et ses contrôleurs', width: 1440, height: 0 });
  const width = 240;
  const page = (name) => controller(name, '@Controller');
  const parent = (name) => ({ name, italic: true, stereotype: 'abstract', tone: 'shared', sections: [{ rows: java(name).methods.map((method) => ({ text: typed(`${method.name}()`, method.type) })) }] });
  const helper = (name, stereotype) => ({ name, stereotype, tone: 'shared', sections: [{ rows: java(name).methods.map((method) => ({ isStatic: method.isStatic, text: `${method.name}(…)` })) }] });
  const head = 172;

  const admin = panel(d, { x: 40, y: 104, w: 1360, name: 'Administration', head, width, columns: ['AdminController', 'AdminInternshipController', 'AdminStudentController', 'AdminTeacherController', 'AdminCompanyController'].map((name) => [page(name)]) });
  const adminPages = d.box(admin.center - 120, admin.y + PANEL.top, width, parent('AdminPages'));
  inherits(d, adminPages, Object.values(admin.boxes));

  const y = admin.bottom + 24;
  const teacher = panel(d, { x: 40, y, w: 524, name: 'Enseignant', head, width, columns: [[page('TeacherController')], [page('SupervisionController')]] });
  const teacherPages = d.box(teacher.center - 120, teacher.y + PANEL.top, width, parent('TeacherPages'));
  inherits(d, teacherPages, Object.values(teacher.boxes));
  panel(d, { x: 586, y, w: 268, name: 'Étudiant', width, columns: [[page('StudentController')]], height: teacher.inner + head });
  panel(d, {
    x: 876, y, w: 524, name: 'Commun', width, height: teacher.inner + head,
    columns: [[page('PasswordController'), page('PasswordRequestController'), page('HomeController')], [helper('Forms', 'utility'), helper('MvcAdvice', '@ControllerAdvice')]],
  });
  return footnote(d, teacher.bottom, 'GET affiche une page ou un fichier, POST envoie un formulaire.');
}

export function webApi() {
  const d = new Drawing('classes-web-api', { title: 'Couche web : contrôleurs REST', lead: 'Interface CSR : les mêmes services que les pages, avec des réponses JSON', width: 1480, height: 0 });
  const width = 250;
  const rest = (name) => controller(name, '@RestController');
  const admin = panel(d, { x: 40, y: 104, w: 1400, name: 'Administration', width, columns: ['AdminInternshipRestController', 'AdminStudentRestController', 'AdminTeacherRestController', 'AdminCompanyRestController', 'AdminOverviewRestController'].map((name) => [rest(name)]) });
  const y = admin.bottom + 24;
  const teacher = panel(d, { x: 40, y, w: 544, name: 'Enseignant', width, columns: [[rest('SupervisionRestController')], [rest('TeacherRestController')]] });
  panel(d, { x: 601, y, w: 278, name: 'Étudiant', width, columns: [[rest('StudentRestController')]], height: teacher.inner });
  for (const name of ['ApiAdvice', 'Created', 'ResourceNotFoundException', 'BusinessRuleException']) java(name);
  panel(d, {
    x: 896, y, w: 544, name: 'Commun', width, height: teacher.inner,
    columns: [
      [rest('SessionRestController'), { name: 'Created', stereotype: 'utility', tone: 'shared', sections: [{ rows: [{ text: typed('at(…)', 'ResponseEntity'), isStatic: true }] }] }],
      [{ name: 'ApiAdvice', stereotype: '@RestControllerAdvice', tone: 'shared', sections: [{ title: 'transforme en réponse', rows: [['Champ invalide', '400'], ['ResourceNotFoundException', '404'], ['BusinessRuleException', '409'], ['Erreur imprévue', '500']].map(([text, tag]) => ({ text, tag, tone: 'soft' })) }] }],
    ],
  });
  return footnote(d, teacher.bottom, 'La connexion et la déconnexion (/api/session) sont traitées par les filtres de Spring Security.');
}

const RULES = [[/@Email/, 'email'], [/https\?/, 'http(s)'], [/@Min\(0\)\s*@Max\(100\)/, '0 à 100']];

/** A form: a star for a required value, then the other checks. */
const form = (name) => {
  const type = java(name);
  const rows = type.fields.map(({ name: field, type: of, annotations }) => {
    const required = /@NotBlank|@NotNull|required = true/.test(annotations);
    const least = annotations.match(/min = (\d+)/);
    const most = annotations.match(/max = (\d+)/);
    const checks = [...RULES.filter(([rule]) => rule.test(annotations)).map(([, text]) => text), least && `≥ ${least[1]}`, most && `≤ ${most[1]}`].filter(Boolean);
    return { text: [[field, COLOR.ink], [required ? ' *' : '', COLOR.saffron], [` : ${of}`, COLOR.muted]], tag: checks.join(', ') || undefined, tone: 'soft' };
  });
  const checks = type.methods.filter(({ annotations }) => /@AssertTrue/.test(annotations)).map((method) => ({ text: typed(`${method.name}()`, method.type) }));
  return { name, stereotype: 'record', sections: [{ rows }, { rows: checks }] };
};

export function dtoInput() {
  const d = new Drawing('classes-dto-input', { title: 'Couche dto : données reçues', lead: "Chaque formulaire porte ses contrôles, faits avant l'appel du service", width: 1280, height: 0 });
  const width = 275;
  const people = panel(d, { x: 40, y: 104, w: 886, name: 'Annuaire', width, columns: [[form('StudentForm')], [form('TeacherForm')], [form('CompanyForm')]] });
  const stage = panel(d, { x: 950, y: 104, w: 290, name: 'Stage', width: 262, columns: [[form('InternshipForm'), form('InternshipFilter'), form('SupervisorForm')]] });
  const y = people.bottom + 24;
  panel(d, { x: 40, y, w: 886, name: 'Comptes et fichiers', width, columns: [[form('PasswordForm')], [form('PasswordRequestForm')], [form('FileUpload')]], height: stage.bottom - y - PANEL.top - PANEL.bottom });
  const follow = panel(d, { x: 40, y: stage.bottom + 24, w: 1200, name: 'Suivi du stage', width, columns: [[form('ProgressForm'), form('StepForm')], [form('MeetingForm'), form('MeetingReportForm')], [form('DeliverableForm')], [form('ObservationForm')]] });
  return footnote(d, follow.bottom, '* Valeur obligatoire. À droite : longueur ou valeur acceptée.');
}

/** A record or class sent to the interfaces. */
const sent = (name, options = {}) => {
  const type = java(name);
  if (type.kind === 'enum') return { name, stereotype: 'enumeration', tone: 'values', sections: [{ rows: type.literals.map((text) => ({ text })) }], ...options };
  return { name, stereotype: type.kind, sections: [{ rows: type.fields.map((field) => ({ text: typed(field.name, field.type) })) }], ...options };
};

export function dtoOutput() {
  const d = new Drawing('classes-dto-output', { title: 'Couche dto : données envoyées', lead: 'Les mêmes objets servent aux pages et à l\'API ; aucune entité ne sort des services', width: 1360, height: 0 });
  const sheet = d.group(40, 104, 1280, 0, "Fiche d'un stage");
  const y = 104 + PANEL.top;
  const left = 442;
  const above = row(d, left, y, 40, [[260, sent('InternshipSummary')], [260, sent('ProgressStepDetails')], [264, sent('MeetingDetails')]]);
  const bus = above[0].bottom + 34;
  const below = row(d, left, bus + 34, 40, [[260, sent('ObservationDetails')], [260, sent('DeliverableDetails')], [264, sent('FileDetails')]]);
  const height = boxHeight(sent('InternshipDetails'));
  const details = d.box(54, Math.min(bus - height / 2, below[0].bottom - height), 318, sent('InternshipDetails', { tone: 'main' }));
  const parts = [[above[0], '1'], [above[1], '0..*'], [above[2], '0..*'], [below[0], '0..*'], [below[1], '0..*']];
  for (const [at, count] of parts) {
    const up = at.y < bus;
    const x = at.center + (up ? -40 : 40);
    d.link([[details.right, bus], [x, bus], [x, up ? at.bottom : at.y]], { start: 'diamond', end: null });
    d.label(x + 8, up ? at.bottom + 17 : at.y - 7, count, { anchor: 'start', fill: COLOR.ink, back: COLOR.page });
  }
  const [, deliverable, file] = below;
  d.link([[deliverable.right, file.y + 25], [file.x, file.y + 25]], { start: 'diamond', end: null });
  d.label(file.x - 4, file.y + 16, '0..1', { anchor: 'end', fill: COLOR.ink, back: COLOR.page });
  d.resize(sheet, Math.max(below[0].bottom, details.bottom) + PANEL.bottom);

  const boards = panel(d, {
    x: 40, y: below[0].bottom + PANEL.bottom + 24, w: 1280, name: 'Tableaux de bord', width: 302,
    columns: [[sent('AdminDashboard')], [sent('TeacherDashboard')], [sent('AttentionItem'), sent('LabelCount')], [sent('PasswordRequest'), sent('AttentionKind')]],
  });
  const people = panel(d, {
    x: 40, y: boards.bottom + 24, w: 1280, name: 'Annuaire', width: 302,
    columns: [[sent('StudentSummary')], [sent('TeacherSummary')], [sent('CompanySummary')], [sent('AccountDetails', { name: 'AccountDetails<F>' })]],
  });
  const last = panel(d, {
    x: 40, y: people.bottom + 24, w: 1280, name: 'Comptes et fichiers', width: 302,
    columns: [[sent('CurrentUser', { stereotype: 'UserDetails' })], [sent('SessionUser')], [sent('TemporaryPassword')], [sent('FileDownload')]],
  });
  return footnote(d, last.bottom, "Hors de la fiche d'un stage, le type de chaque attribut indique le lien avec un autre objet.");
}

export function configuration() {
  const d = new Drawing('classes-config', { title: 'Configuration et sécurité', lead: 'Une chaîne de filtres pour les pages, une autre pour l\'API, un seul contrôle du compte', width: 1200, height: 0 });
  const box = (name, stereotype, options = {}) => {
    const type = java(name);
    return { name, stereotype, sections: [uses(type), { rows: type.methods.filter((method) => method.name !== 'shouldNotFilter').map((method) => ({ sign: method.sign, isStatic: method.isStatic, text: typed(`${method.name}(${method.parameters ? '…' : ''})`, method.type) })) }], ...options };
  };
  const group = d.group(40, 104, 1120, 0, 'Sécurité');
  const [pages, api] = column(d, 54, 104 + PANEL.top, 320, 40, [box('SecurityConfig', '@Configuration'), box('ApiSecurityConfig', '@Configuration')]);
  const [filter, problems] = column(d, 468, 104 + PANEL.top, 290, 0, [box('AccountSessionFilter', 'OncePerRequestFilter', { tone: 'main' })]).concat(d.box(468, api.y, 290, box('ApiProblems', '@Component')));
  const accounts = d.box(866, filter.y, 280, { name: 'AccountService', stereotype: '@Service', tone: 'shared', sections: [{ rows: ['isStillValid', 'loadUserByUsername'].map((name) => ({ sign: '+', text: typed(`${name}(…)`, java('AccountService').methods.find((method) => method.name === name).type) })) }] });
  d.link([[pages.right, pages.y + 25], [filter.x, pages.y + 25]]);
  d.link([[api.right, api.y + 16], [420, api.y + 16], [420, filter.y + 74], [filter.x, filter.y + 74]]);
  d.link([[api.right, api.y + 38], [problems.x, api.y + 38]]);
  d.link([[filter.right, filter.y + 25], [accounts.x, filter.y + 25]]);
  d.label(421, pages.y + 17, 'crée', { fill: COLOR.ink, back: COLOR.page });
  d.label(812, filter.y + 17, 'demande', { fill: COLOR.ink, back: COLOR.page });
  const end = Math.max(api.bottom, problems.bottom, filter.bottom) + PANEL.bottom;
  d.resize(group, end);
  const start = panel(d, { x: 40, y: end + 24, w: 1120, name: 'Démarrage', width: 340, columns: [[box('DemoDataLoader', '@Profile("demo")')], [box('DemoReset', '@Profile("demo")'), box('ClockConfig', '@Configuration')], [box('FirstAdministratorLoader', '@Component')]] });
  return footnote(d, start.bottom, "DemoDataLoader n'existe qu'avec le profil demo. ClockConfig donne l'heure de Tunis à toute l'application.");
}
