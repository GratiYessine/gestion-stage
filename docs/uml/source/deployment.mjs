import { COLOR, Drawing, frame, measure } from './kit.mjs';

/** Containers started by compose.yaml. */
export function deployment() {
  const d = new Drawing('deployment', {
    title: 'Déploiement avec Docker Compose',
    lead: "Trois conteneurs sur une machine, deux adresses pour l'utilisateur",
    width: 1240, height: 690,
  });

  /** A UML node: a box with some depth. */
  const node = (x, y, w, h, stereotype, name, { fill = COLOR.page, side = COLOR.neutral, stroke = COLOR.border, depth = 12, layer = 'back' } = {}) => {
    d.path(`M${x} ${y}l${depth} ${-depth}h${w}l${-depth} ${depth}z`, { fill: side, stroke, layer });
    d.path(`M${x + w} ${y}l${depth} ${-depth}v${h}l${-depth} ${depth}z`, { fill: side, stroke, layer });
    d.path(`M${x} ${y}h${w}v${h}h${-w}z`, { fill, stroke, layer });
    d.text(x + 16, y + 22, `«${stereotype}»`, { size: 12.5, fill: COLOR.muted, layer });
    d.text(x + 16, y + 42, name, { size: 15, font: 'semibold', fill: COLOR.night, layer });
    return frame(x, y, w, h);
  };
  const container = (x, y, w, h, name, image) => {
    const at = node(x, y, w, h, 'container', name, { fill: '#ffffff', side: COLOR.blueSoft, stroke: '#7f9bd0', depth: 10 });
    d.text(at.right - 14, y + 42, image, { size: 13, fill: COLOR.muted, anchor: 'end' });
    return at;
  };
  const artifact = (x, y, w, name, text) => {
    d.rect(x, y, w, 50, { fill: COLOR.blueSoft, stroke: 'none' });
    d.path(`M${x + w - 24} ${y + 9}h9l5 5v11h-14zm9 0v5h5`, { stroke: COLOR.blue });
    d.text(x + 12, y + 21, name, { font: 'semibold', fill: COLOR.night });
    d.text(x + 12, y + 40, text, { size: 13, fill: COLOR.muted });
    return frame(x, y, w, 50);
  };
  /** An open port, on the edge of its container. */
  const port = (at, y, number) => {
    d.rect(at.x - 7, y - 7, 14, 14, { fill: COLOR.blue, stroke: '#ffffff', radius: 2, thickness: 2 });
    d.label(at.x - 16, y - 12, String(number), { anchor: 'end', font: 'semibold', fill: COLOR.blueStrong, back: COLOR.page });
  };

  const client = node(40, 126, 270, 490, 'device', "Poste de l'utilisateur");
  const browser = node(58, 196, 224, 396, 'execution environment', 'Navigateur', { fill: '#ffffff' });
  const react = artifact(74, 268, 192, 'Interface CSR', 'Application React');
  const pages = artifact(74, 484, 192, 'Interface SSR', 'Pages HTML reçues');

  node(430, 126, 758, 490, 'device', 'Machine Docker');
  node(450, 196, 566, 396, 'execution environment', 'Réseau Compose « gestion-stages »', { fill: '#ffffff' });
  const web = container(490, 266, 252, 122, 'frontend', 'nginx 1.28');
  artifact(web.x + 16, web.y + 54, web.w - 32, 'React et nginx.conf', 'Envoie React, relaie le reste');
  const app = container(490, 446, 252, 122, 'backend', 'Java 21');
  artifact(app.x + 16, app.y + 54, app.w - 32, 'Application Spring Boot', 'Pages Thymeleaf et API REST');
  const db = container(812, 446, 180, 122, 'db', 'PostgreSQL 16');
  artifact(db.x + 16, db.y + 54, db.w - 32, 'Base', 'gestion_stages');
  const volume = frame(1056, 460, 112, 92);
  d.path(`M${volume.x} ${volume.y + 12}v${volume.h - 24}c0 16 ${volume.w} 16 ${volume.w} 0v${24 - volume.h}`, { fill: COLOR.saffronSoft, stroke: '#d9b46a' });
  d.path(`M${volume.x} ${volume.y + 12}c0-16 ${volume.w}-16 ${volume.w} 0c0 16-${volume.w} 16-${volume.w} 0z`, { fill: '#ffe6b3', stroke: '#d9b46a' });
  d.text(volume.center, volume.y + 50, 'Volume', { size: 13, fill: '#8a5a00', anchor: 'middle' });
  d.text(volume.center, volume.y + 70, 'db-data', { font: 'semibold', fill: '#5c3700', anchor: 'middle' });

  const flow = { stroke: COLOR.blue, thickness: 2.4 };
  d.link([[react.right, 293], [web.x - 8, 293]], flow);
  d.link([[pages.right, 509], [app.x - 8, 509]], flow);
  d.link([[web.center, web.bottom], [web.center, app.y - 10]], flow);
  d.link([[app.right + 10, 509], [db.x, 509]], flow);
  d.link([[db.right + 10, 509], [volume.x, 509]], flow);
  d.label(366, 284, 'HTTP', { fill: COLOR.ink });
  d.label(366, 500, 'HTTP', { fill: COLOR.ink });
  port(web, 293, 8081);
  port(app, 509, 8080);
  d.label(web.center + 12, 418, '/api, /css, icônes', { anchor: 'start', fill: COLOR.ink });
  d.label(782, 500, 'JDBC', { fill: COLOR.ink });
  d.text(40, 656, "Les ports sont ouverts seulement sur la machine (127.0.0.1). Celui de la base, 5435, sert au développement et n'est pas dessiné.", { size: 13.5, fill: COLOR.muted });
  return d;
}
