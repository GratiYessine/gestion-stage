import { COLOR, Drawing } from './kit.mjs';

/** Packages of the two programs. The arrows are the imports of the code. */
export function packages() {
  const d = new Drawing('packages', {
    title: "Paquetages de l'application",
    lead: 'Deux interfaces, une seule couche de règles métier',
    width: 1040, height: 930,
  });
  const pack = (x, y, w, h, name, text, options) => {
    const at = d.group(x, y, w, h, name, { fill: '#ffffff', stroke: COLOR.border, tab: COLOR.blueSoft, ink: COLOR.night, ...options });
    d.text(at.center, y + 27 + (h - 27) / 2 + 5, text, { anchor: 'middle', layer: 'front' });
    return at;
  };

  // React
  d.group(40, 104, 650, 156, 'frontend/src', { note: 'Interface CSR (React)' });
  const pages = pack(64, 146, 170, 76, 'pages', 'Écrans des trois rôles');
  const components = pack(280, 146, 170, 76, 'components', 'Menu, formulaires');
  const api = pack(496, 146, 170, 76, 'api', "Appels de l'API");
  d.link([[pages.right, 185], [components.x, 185]]);
  d.link([[components.right, 185], [api.x, 185]]);
  d.link([[pages.center, pages.bottom], [pages.center, 242], [api.x + 45, 242], [api.x + 45, api.bottom]]);

  // Spring Boot
  d.group(40, 312, 960, 556, 'backend', { note: 'Application Spring Boot' });
  const templates = pack(64, 390, 170, 76, 'templates', 'Pages Thymeleaf');
  const web = d.group(296, 354, 394, 158, 'web', { note: 'Envoi et réception des fichiers', fill: COLOR.blueSoft, stroke: COLOR.border });
  const mvc = pack(316, 398, 170, 90, 'web.mvc', 'Contrôleurs des pages');
  const rest = pack(500, 398, 170, 90, 'web.api', 'Contrôleurs REST');
  const service = pack(296, 554, 394, 76, 'service', 'Règles métier et transactions', { tab: COLOR.night, ink: '#ffffff' });
  const repository = pack(296, 672, 270, 76, 'repository', 'Accès aux données');
  const domain = pack(296, 780, 394, 68, 'domain', 'Entités et énumérations');
  const config = pack(64, 554, 170, 194, 'config', '');
  ['Sécurité', 'Horloge', 'Données de départ'].forEach((text, i) => d.text(config.center, 644 + i * 24, text, { anchor: 'middle' }));
  const dto = pack(786, 398, 190, 90, 'dto', 'Données échangées');
  const exception = pack(786, 554, 190, 76, 'exception', 'Refus métier');

  const flow = { stroke: COLOR.blue, thickness: 2.4 };
  const outside = { stroke: COLOR.saffron, thickness: 2.4 };
  d.link([[api.center + 4, api.bottom], [rest.center, rest.y + 27]], outside);
  d.link([[mvc.x, 440], [templates.right, 440]], outside);
  d.link([[service.center, web.bottom], [service.center, service.y + 27]], flow);
  d.link([[431, service.bottom], [431, repository.y + 27]], flow);
  d.link([[431, repository.bottom], [431, domain.y + 27]], { dash: true });
  d.link([[628, service.bottom], [628, domain.y + 27]], { dash: true });
  d.link([[config.right, 604], [service.x, 604]], { dash: true });
  d.link([[config.right, 722], [repository.x, 722]], { dash: true });

  // Both web and service use both dto and exception: one shared line says it four times
  d.link([[web.right, 450], [738, 450]], { dash: true, end: null });
  d.link([[service.right, 604], [738, 604]], { dash: true, end: null });
  d.link([[738, 450], [738, 604]], { dash: true, end: null });
  d.link([[738, 450], [dto.x, 450]], { dash: true });
  d.link([[738, 604], [exception.x, 604]], { dash: true });
  d.link([[dto.right - 95, dto.bottom], [dto.right - 95, 526], [990, 526], [990, 826], [domain.right, 826]], { dash: true });

  d.label(api.center + 12, 290, 'HTTP, JSON', { anchor: 'start', fill: COLOR.ink });
  d.label(266, 430, 'modèle', { fill: COLOR.ink, back: COLOR.page });

  // Legend
  [[flow, "Appel d'une couche à l'autre"], [outside, 'Échange hors du code Java'], [{ dash: true }, 'Utilise les types']].forEach(([style, text], i) => {
    d.link([[738, 150 + i * 30], [786, 150 + i * 30]], style);
    d.text(800, 155 + i * 30, text);
  });
  d.text(40, 898, 'Non dessiné : config utilise aussi dto et domain, et web.mvc une énumération de domain (InternshipStatus).', { size: 13.5, fill: COLOR.muted });
  return d;
}
