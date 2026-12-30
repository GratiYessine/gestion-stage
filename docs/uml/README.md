# Diagrammes UML

Chaque diagramme est suivi de deux commentaires : ce qu'il représente, et pourquoi cette conception a été retenue. Les noms sont ceux du code.

| Diagramme | Question à laquelle il répond |
|---|---|
| [Paquetages](#diagramme-de-paquetages) | Quelles sont les parties de l'application, et laquelle utilise laquelle ? |
| [Domaine](#couche-domain) | Quelles données et quels états l'application gère-t-elle ? |
| [Repositories](#couche-repository) | Comment les données sont-elles lues et enregistrées ? |
| [Services](#couche-service) | Où sont les règles métier ? |
| [Contrôleurs des pages](#couche-web--contrôleurs-des-pages) | Qui répond à l'interface SSR ? |
| [Contrôleurs REST](#couche-web--contrôleurs-rest) | Qui répond à l'interface CSR ? |
| [DTO reçus](#couche-dto--données-reçues) et [envoyés](#couche-dto--données-envoyées) | Quelles données passent entre le web et les services ? |
| [Configuration](#configuration-et-sécurité) | Comment la sécurité et le démarrage sont-ils organisés ? |
| [Déploiement](#diagramme-de-déploiement) | Où s'exécute chaque partie ? |
| [Séquences SSR et CSR](#diagrammes-de-séquence) | Que se passe-t-il pour une même action dans les deux interfaces ? |

Tous les diagrammes suivent les mêmes règles :

| Élément | Sens |
|---|---|
| En-tête bleu nuit | Élément central du diagramme |
| En-tête gris | Classe d'aide, ou type qui vient d'une autre couche |
| Jaune | Énumération, donnée enregistrée ou transaction |
| `+`, `#`, `~`, `-` | Public, protégé, visible dans le paquetage, privé |
| Nom souligné, nom en italique | Statique, abstrait |
| `(…)` | Méthode avec des paramètres |
| « utilise » | Classes d'autres couches reçues par le constructeur. Une flèche pour chacune rendrait le dessin illisible. |

Pour garder l'essentiel, les diagrammes ne montrent pas les éléments techniques (horloge, encodeur de mots de passe, textes) ni les cinq classes qui servent seulement au démarrage, à l'affichage ou à la lecture d'une requête : `GestionStagesApplication`, `InternshipTab`, `FileTransfer`, `TextDeserializer` et `UnknownAddressAdvice`.

## Diagramme de paquetages

![Paquetages de l'application](packages.svg)

**Ce qu'il représente.** Les deux programmes du projet : l'interface React (`frontend/src`) et l'application Spring Boot (`tn.iit.stages`). Une flèche signifie « utilise ». Les flèches de l'application viennent des `import` du code. L'interface React ne connaît que l'API : elle n'a aucun lien avec les services ni avec la base.

**Pourquoi cette conception.**

- Les pages (`web.mvc`) et l'API (`web.api`) sont deux entrées indépendantes vers les mêmes services. Une règle métier est écrite une fois et s'applique aux deux interfaces.
- Les appels vont dans un seul sens : `web` → `service` → `repository`. On peut changer une page sans toucher aux règles, et tester les règles sans page.
- `web.mvc` utilise `domain` pour une seule énumération, `InternshipStatus`, qui remplit une liste de choix. Aucune entité ne sort des services.
- `config` atteint `repository` dans une seule classe, `DemoDataLoader`, qui ajoute les données de démonstration à une base vide.

`LayerRulesTests` vérifie les règles principales à chaque lancement des tests. Elles sont détaillées dans [l'architecture](../architecture.md).

## Diagrammes de classes par couche

### Couche domain

![Modèle du domaine](classes-domain.svg)

**Ce qu'il représente.** Les entités enregistrées dans la base, leurs liens et leurs états. Le stage est au centre : il relie un étudiant, une entreprise et un encadrant, et contient tout le suivi.

**Pourquoi cette conception.** Les choix principaux sont le lien de l'encadrant avec le stage plutôt qu'avec l'étudiant, une sous-classe de `User` par acteur, et la composition entre le stage et son suivi. [Le modèle du domaine](domain-model.md) les explique avec les alternatives écartées et les règles métier.

### Couche repository

![Couche repository](classes-repository.svg)

**Ce qu'il représente.** Une interface par entité consultée directement. Toutes héritent de `JpaRepository`, qui fournit la lecture, l'enregistrement et la suppression. Seules les méthodes ajoutées par le projet sont détaillées.

**Pourquoi cette conception.**

- Spring Data écrit les requêtes à partir du nom des méthodes : il y a peu de SQL à écrire et à corriger.
- La recherche de stages combine des critères facultatifs (texte, statut, encadrant). `InternshipSpecifications` définit chaque critère une fois et la recherche assemble ceux qui sont remplis. Une méthode par combinaison aurait été nécessaire autrement.
- Les étapes, réunions, remarques et livrables sont enregistrés à travers leur stage (composition). Leurs repositories servent seulement à les lire.

### Couche service

![Couche service](classes-service.svg)

**Ce qu'il représente.** Les classes qui contiennent les règles métier et ouvrent les transactions, avec leurs méthodes publiques. `InternshipMapper` transforme les entités en DTO. Un refus est une exception du paquetage `exception`.

**Pourquoi cette conception.**

- Les services sont découpés par responsabilité, et non par table. `SupervisionService` réunit ce que fait un encadrant, `StudentWorkService` ce que fait un étudiant et `InternshipAdminService` ce que fait l'administration. Les droits de chacun se lisent à un seul endroit.
- La consultation (`InternshipService`, `DirectoryService`, `DashboardService`) est séparée des modifications.
- Les actions d'un encadrant ou d'un étudiant reçoivent son identifiant. Le service vérifie ainsi que le stage est bien le sien, quelle que soit l'interface.
- `BusinessRuleException` porte une valeur de `BusinessRule`, pas une phrase. Les pages et l'API choisissent chacune leur présentation, avec le même texte français.

### Couche web : contrôleurs des pages

![Contrôleurs des pages](classes-web-mvc.svg)

**Ce qu'il représente.** Les contrôleurs Spring MVC de l'interface SSR. Pour chacun : les services utilisés, le début de son adresse et ses actions, avec les méthodes HTTP acceptées. Une action `GET, POST` affiche un formulaire, puis le reçoit.

**Pourquoi cette conception.**

- Chaque rôle a son espace (`/admin`, `/enseignant`, `/etudiant`) et ses contrôleurs. La règle de sécurité tient en une ligne par espace.
- `AdminPages` et `TeacherPages` fournissent ce que toutes les pages d'un espace affichent : le menu et la personne connectée.
- `Forms` applique le même déroulement à tous les formulaires : réafficher la saisie en cas de refus, rediriger en cas de succès. `MvcAdvice` traite les autres erreurs. Les contrôleurs restent courts.

### Couche web : contrôleurs REST

![Contrôleurs REST](classes-web-api.svg)

**Ce qu'il représente.** Les contrôleurs de l'API appelée par React, avec leurs services, leurs adresses et leurs méthodes HTTP. `ApiAdvice` donne le code HTTP de chaque erreur. La connexion et la déconnexion n'apparaissent pas : elles sont traitées par les filtres de Spring Security.

**Pourquoi cette conception.**

- Ces contrôleurs appellent les mêmes services que ceux des pages. Ajouter une interface n'a demandé aucune nouvelle règle métier.
- La méthode HTTP indique l'intention : `GET` lit, `POST` crée ou déclenche une action, `PUT` remplace, `DELETE` supprime.
- `ApiAdvice` donne à toutes les erreurs la même forme (RFC 9457), avec un `code` stable pour le programme et un `detail` en français pour la personne.

Les adresses complètes sont dans [la documentation de l'API](../api.md).

### Couche dto : données reçues

![Données reçues et validées](classes-dto-input.svg)

**Ce qu'il représente.** Les objets remplis par un formulaire ou par un corps JSON. L'étoile marque une valeur obligatoire et l'étiquette à droite la longueur, le format ou les valeurs acceptées. Ces contrôles sont faits avant d'appeler le service. `InternshipFilter` contient les critères de recherche et `FileUpload` un fichier reçu.

**Pourquoi cette conception.**

- Un formulaire contient seulement les champs que la personne a le droit de remplir. Avec une entité, un champ ajouté à la requête pourrait modifier un rôle ou un statut.
- Les contrôles sont écrits sur l'objet, avec Jakarta Validation : ils valent pour les pages et pour l'API.
- Ce sont des `record` : ils ne changent plus après leur création.

### Couche dto : données envoyées

![Données envoyées](classes-dto-output.svg)

**Ce qu'il représente.** Ce que les services renvoient aux deux interfaces. `Summary` désigne une ligne de tableau et `Details` une fiche complète. `CurrentUser` est la personne connectée, gardée dans la session.

**Pourquoi cette conception.**

- Les entités ne sortent pas des services. Une page ne peut donc pas déclencher de requête SQL pendant son affichage, et l'API ne révèle aucun champ par accident.
- `SessionUser` est la partie de `CurrentUser` envoyée au navigateur, sans l'empreinte du mot de passe.
- Les valeurs à calculer (avancement, retard, réunion passée) sont déjà prêtes : les deux interfaces affichent les mêmes.

### Configuration et sécurité

![Configuration et sécurité](classes-config.svg)

**Ce qu'il représente.** Les deux chaînes de filtres de sécurité, le filtre qui vérifie le compte à chaque requête, l'horloge et les classes utilisées au démarrage.

**Pourquoi cette conception.**

- Les pages et l'API ont chacune leur chaîne, car elles refusent différemment : une page redirige vers la connexion, l'API répond 401 ou 403 en JSON (`ApiProblems`). Les comptes et la session sont communs.
- `AccountSessionFilter` arrête immédiatement la session d'un compte désactivé ou dont le mot de passe a changé.
- L'heure vient toujours de `ClockConfig`. Un test peut ainsi fixer la date, et le fuseau reste celui de Tunis dans un conteneur.
- `DemoDataLoader` existe seulement avec le profil `demo`. Une installation réelle ne peut pas recevoir de données fictives par erreur.
- `DemoReset` demande en plus le réglage `DEMO_RESET`. Il vide la base de la démonstration en ligne à chaque démarrage : les modifications des visiteurs ne durent pas.

## Diagramme de déploiement

![Déploiement avec Docker Compose](deployment.svg)

**Ce qu'il représente.** Les trois conteneurs lancés par `compose.yaml`, leurs échanges et le volume qui garde les données. Le navigateur ouvre l'interface SSR sur le port 8080 ou l'interface CSR sur le port 8081. nginx envoie les fichiers de React et transmet à Spring Boot les adresses `/api`, les styles et les icônes.

**Pourquoi cette conception.**

- React et l'API ont la même adresse pour le navigateur, grâce à nginx. Le cookie de session suffit : ni règle CORS, ni jeton à garder dans le navigateur.
- Chaque conteneur a un seul rôle et se reconstruit séparément.
- Les données sont dans un volume. Recréer les conteneurs ne les efface pas.
- Les ports ne sont ouverts que sur la machine elle-même (`127.0.0.1`). Celui de la base (5435) sert seulement au développement ; il n'est pas dessiné.
- Un conteneur démarre quand celui dont il dépend est prêt, et non seulement lancé.

Un seul ordinateur peut jouer les deux rôles du diagramme : c'est le cas pendant le développement et la démonstration.

## Diagrammes de séquence

Les deux diagrammes montrent la même action : un enseignant valide l'étape 3 du stage 7. On peut ainsi comparer les deux interfaces. La validation est refusée si l'étape n'est pas à 100 % ou si elle est déjà validée.

### Interface SSR

![Séquence SSR](sequence-ssr.svg)

**Ce qu'il représente.** Le navigateur envoie un formulaire, reçoit une redirection, puis demande une nouvelle page. Thymeleaf construit le HTML complet sur le serveur.

**Pourquoi cette conception.**

- La redirection après l'envoi évite de répéter l'action si la personne recharge la page.
- Le contrôleur charge d'abord le stage avec l'identifiant de l'enseignant. Pour le stage d'un collègue, la réponse est une page 404, sans autre traitement.
- Le service charge de nouveau le stage dans sa propre transaction : il vérifie les règles sur l'état actuel, sans faire confiance au contrôleur.

### Interface CSR

![Séquence CSR](sequence-csr.svg)

**Ce qu'il représente.** React envoie une requête JSON à travers nginx, puis redemande les données du stage. Il met à jour la partie concernée de la page, qui n'est jamais rechargée.

**Pourquoi cette conception.**

- Après une action, React relit le stage au lieu de deviner le résultat : l'écran montre ce qui est réellement enregistré.
- Un refus métier arrive en JSON avec le code 409. React affiche la phrase reçue et garde la page telle quelle.

### Comparaison

| | SSR | CSR |
|---|---|---|
| Réponse à l'action | 302, puis une page HTML complète | 204, puis les données en JSON |
| Où l'affichage est construit | Sur le serveur, par Thymeleaf | Dans le navigateur, par React |
| Jeton CSRF | Champ du formulaire | Cookie recopié dans un en-tête |
| Refus métier | Message dans la page rechargée | Réponse 409 affichée par React |
| Sans JavaScript | Fonctionne | Ne fonctionne pas |
| Partie commune | `SupervisionService`, les règles, la transaction et la base | Identique |

## Modifier un diagramme

Les images `.svg` sont produites par les fichiers de `source/`. Il faut seulement Node 22, sans installation. À la racine du projet :

```powershell
node docs/uml/source/build.mjs
```

Les attributs, les méthodes, les adresses et les contrôles sont lus dans le code Java : après un changement dans une classe, relancer la commande suffit le plus souvent. Elle s'arrête si une classe dessinée n'existe plus ou si un texte ne tient plus dans son cadre.

| Fichier | Contenu |
|---|---|
| `packages.mjs`, `deployment.mjs`, `classes.mjs`, `sequences.mjs` | Place des éléments dans chaque diagramme |
| `kit.mjs` | Couleurs, cadres et flèches communs |
| `code.mjs` | Lecture des classes Java |
| `widths.json` | Largeur des caractères, pour placer les textes |

La source et les images changent dans la même Pull Request que le code.
