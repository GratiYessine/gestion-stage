# Architecture

## Style retenu

L'application est un monolithe en couches. Les pages Thymeleaf (SSR) et l'API REST, appelée par l'interface React (CSR), sont deux entrées web qui partagent les mêmes services : une règle métier n'est donc écrite qu'une fois.

Le [diagramme de paquetages](uml/README.md#diagramme-de-paquetages) montre le découpage logique, et le [diagramme de déploiement](uml/README.md#diagramme-de-déploiement) le découpage physique.

## Couches

| Paquetage (`tn.iit.stages`) | Rôle | Peut utiliser |
|---|---|---|
| `web` | Réception et envoi des fichiers, communs aux pages et à l'API | `dto` |
| `web.mvc` | Contrôleurs MVC, pages Thymeleaf | `service`, `dto`, `exception` |
| `web.api` | Contrôleurs REST, réponses JSON | `service`, `dto`, `exception` |
| `service` | Règles métier et transactions | `repository`, `domain`, `dto`, `exception` |
| `repository` | Accès aux données (Spring Data JPA) | `domain` |
| `domain` | Entités JPA et énumérations | aucune autre couche |
| `dto` | Données échangées avec le web, validées | énumérations de `domain` |
| `exception` | Exceptions métier | aucune autre couche |
| `config` | Configuration Spring | selon le besoin |

## Règles vérifiées par les tests

La classe `LayerRulesTests` fait échouer les tests si :

- `domain` dépend de `repository`, `service`, `dto`, `web` ou `config` ;
- `service` dépend de `web` ;
- `web` utilise un repository ou une entité JPA ;
- `web.mvc` et `web.api` dépendent l'un de l'autre ;
- un contrôleur n'est pas dans le bon paquetage.

Les autres lignes du tableau se vérifient en relecture de Pull Request.

## Règles métier

| Où | Quoi |
|---|---|
| Objets `...Form` de `dto` | Forme des données saisies : champ obligatoire, longueur, email, dates, lien web |
| Services | Règles qui dépendent de l'utilisateur, de l'heure ou de plusieurs enregistrements |
| Entités | Changements d'état impossibles, refusés même si un service oublie de les vérifier |
| Base de données | Dernière protection, aussi contre deux enregistrements simultanés |

Un service refuse une action avec `BusinessRuleException` et une valeur de `BusinessRule`. Le texte français de chaque règle est dans `messages.properties`. Un stage qui appartient à quelqu'un d'autre est traité comme introuvable (`ResourceNotFoundException`). La liste des règles est dans [le modèle du domaine](uml/domain-model.md#règles-métier-proposées).

## Connexion et droits

Spring Security protège toutes les adresses. Une page est refusée par défaut : seuls la page de connexion, les styles, le script, les icônes, le logo et `/actuator/health` sont publics.

| Question | Où elle est vérifiée |
|---|---|
| Qui est cette personne ? | `AccountService`, avec l'email et l'empreinte BCrypt du mot de passe |
| Son rôle ouvre-t-il cette adresse ? | `SecurityConfig` pour les pages (`/admin`, `/enseignant`, `/etudiant`), `ApiSecurityConfig` pour l'API (`/api/admin`, `/api/teacher`, `/api/student`) : un seul rôle pour chacune |
| Ce stage est-il le sien ? | Les services, avec l'identifiant de la personne connectée |
| Son compte est-il toujours valable ? | `AccountSessionFilter`, à chaque requête |

- `CurrentUser` est la personne connectée, gardée dans la session. Un contrôleur la reçoit avec `@AuthenticationPrincipal`, jamais depuis un paramètre de la requête.
- La session s'arrête dès que le compte est désactivé ou que son mot de passe change.
- L'application n'enregistre que l'empreinte des mots de passe. Un mot de passe donné par l'administration est provisoire : aucune autre page ne s'ouvre avant son remplacement.
- Un refus de connexion affiche toujours le même message, pour ne pas révéler quels emails existent.
- La page « Mot de passe oublié » (`/mot-de-passe-oublie`) est publique. Elle donne toujours la même réponse et ne change aucun mot de passe : elle ajoute une demande au tableau de bord de l'administration. La demande d'un administrateur est ignorée, car aucune page ne permet de lui donner un mot de passe.
- Chaque formulaire contient un jeton contre les requêtes forgées (CSRF). Il est ajouté par `th:action` : un formulaire `POST` écrit avec `action` seul serait refusé.
- La politique de contenu (CSP) n'accepte que les fichiers du site. Un script écrit dans une page ne s'exécute pas : il va dans `static/js`.
- Une nouvelle adresse se place sous l'espace de son rôle, ou reçoit sa propre règle dans `SecurityConfig` ou `ApiSecurityConfig`, avec un cas dans `AccessTests` ou `ApiAccessTests`.

Limites connues : le nombre d'essais de connexion n'est pas limité, les fichiers déposés ne passent pas par un antivirus, et l'application est prévue derrière HTTPS dès qu'elle quitte le poste de développement.

## API REST

Les adresses, les données et les erreurs sont décrites dans [api.md](api.md).

- Un contrôleur REST appelle un service et renvoie son résultat. Il ne contient aucune règle métier.
- Les pages et l'API ont chacune leur chaîne de filtres Spring Security, car leurs refus sont différents : une page redirige vers la connexion, l'API répond 401 ou 403 en JSON. Les comptes, les rôles et la session sont communs.
- Le jeton CSRF des pages est dans la session et dans chaque formulaire. Celui de l'API est dans un cookie que le script recopie dans un en-tête : un autre site ne peut pas lire ce cookie.
- `ApiAdvice` transforme les exceptions en réponses JSON (RFC 9457), avec les mêmes textes français que les pages. `UnknownAddressAdvice` fait de même pour une adresse ou une méthode inconnue sous `/api`.
- `TextDeserializer` nettoie les textes reçus en JSON comme `MvcAdvice` nettoie ceux des formulaires.
- Les actions sur l'état d'un stage (démarrer, terminer, annuler, valider) ont leur propre adresse. Une modification ordinaire ne peut donc pas changer un état par erreur.

## Fichiers des livrables

Un étudiant peut joindre un fichier PDF ou Excel à un livrable, en plus ou à la place d'un lien.

- Le fichier est dans PostgreSQL, dans la table `file_contents`. Une seule sauvegarde contient ainsi toutes les données, et supprimer un livrable supprime son fichier. Afficher un stage lit le nom et la taille, jamais le contenu.
- `FileFormat` compare l'extension et le début du contenu, puis cherche le classeur dans un fichier Excel. Renommer un programme en `.pdf` ne suffit donc pas. Ce contrôle ne garantit pas qu'un fichier est sans danger : un `.xls` peut contenir des macros.
- Un fichier est toujours téléchargé, jamais ouvert comme une page du site (`FileTransfer`).
- `DeliverableFileService` réserve le téléchargement à l'étudiant, à l'encadrant du stage et à l'administration.
- La limite de 10 Mo est vérifiée par le script de la page, par le serveur (`application.yaml`), par le service et par la base. Un envoi trop gros n'est pas lu : son jeton CSRF non plus. `SecurityConfig` répond alors 413, pas 403.

## Persistance

- PostgreSQL 16, lancé avec Docker (`compose.yaml`).
- Flyway crée et fait évoluer le schéma avec les scripts de `backend/src/main/resources/db/migration`. Un script déjà partagé ne se modifie plus : on en ajoute un nouveau.
- Hibernate ne modifie pas le schéma. Il vérifie au démarrage que les entités lui correspondent (`ddl-auto: validate`).
- L'héritage de `User` utilise une table commune `users` et une table par type d'utilisateur (stratégie `JOINED`) : les colonnes propres à chaque type restent obligatoires.
- Les relations vers un stage, une personne ou une entreprise sont chargées à la demande (`LAZY`). Les requêtes de liste précisent ce qu'elles chargent avec `@EntityGraph`.
- Les contraintes importantes sont aussi dans la base, pour refuser une donnée incohérente même hors de l'application.

## Interface (pages Thymeleaf)

- Le menu, l'en-tête et le pied de page sont dans `templates/fragments/layout.html`. Les éléments répétés (état, barre d'avancement, tableau des stages) sont dans `templates/fragments/components.html`.
- Dans un modèle, `th:replace` s'exécute avant `th:if`, `th:unless` et `th:case`. La condition se place donc sur un `<th:block>` autour de l'élément remplacé, jamais sur le même élément.
- Les libellés des états sont dans `messages.properties`. Un état a toujours une icône et un texte, jamais une couleur seule.
- La page d'un stage (`internship.html`) est commune aux trois rôles. L'enseignant et l'administrateur changent de section avec des onglets, l'étudiant avec son menu. Un enseignant qui demande un stage qu'il n'encadre pas reçoit une erreur 404.
- Un formulaire a sa propre page. Après un succès, le contrôleur redirige : recharger la page ne répète pas l'action. Après un refus, la page réaffiche la saisie et la raison (classe `Forms`).
- `static/js/app.js` demande une confirmation avant une action définitive, évite le double envoi, signale un fichier trop gros avant l'envoi et permet d'afficher un mot de passe. Les pages fonctionnent sans lui.
- Les couleurs sont définies une seule fois, au début de `static/css/app.css` : bleu nuit pour la structure, bleu pour les actions, safran pour l'endroit où l'on se trouve. Le vert, l'orange et le rouge sont réservés aux états.
- Le parcours d'un stage se présente partout de la même façon : un rond par étape, dont l'anneau montre l'avancement déclaré. La page de connexion reprend les mêmes états.
- Les polices sont celles du système. Rien n'est chargé depuis un autre site.

## Interface React

Le code est dans `frontend/src`. L'interface couvre les trois rôles, avec les mêmes actions que les pages Thymeleaf.

| Dossier ou fichier | Rôle |
|---|---|
| `api/` | Tous les appels à l'API (`client.ts`), les types des données reçues (`types.ts`) et le chargement d'une page (`useApi.ts`) |
| `session.tsx` | Personne connectée, connexion et déconnexion |
| `components/` | Éléments partagés : menu, formulaires, tableaux, états |
| `pages/` | Un dossier par rôle, et les pages communes |
| `test/` | Tests avec un serveur simulé |

- Aucun composant n'appelle `fetch` directement. `client.ts` ajoute le jeton CSRF et transforme chaque refus de l'API en une erreur qui contient le texte français à afficher.
- L'interface ne répète pas les règles métier. Elle propose les actions possibles, mais seul le serveur accepte ou refuse.
- Cacher une page selon le rôle est un confort, pas une protection : l'API vérifie le rôle à chaque requête.
- Après une modification, la page relit les données au lieu de deviner le résultat.
- La feuille de styles et les icônes sont celles des pages Thymeleaf, fournies par Spring Boot : les deux interfaces gardent la même apparence.
- Un formulaire dont une liste n'a pas pu être chargée ne s'affiche pas : il montre l'erreur et permet de réessayer.

## Déploiement avec Docker

`compose.yaml` décrit trois conteneurs : `db` (PostgreSQL), `backend` (Spring Boot) et `frontend` (nginx avec React).

- **Une seule origine.** nginx envoie les fichiers de React et transmet `/api`, `/css` et les icônes au conteneur `backend`. Pour le navigateur, l'interface et l'API ont la même adresse : le cookie de session suffit, sans règle CORS. Pendant le développement, Vite joue ce rôle.
- **Images construites en deux étapes.** La première contient les outils (JDK et Maven, ou Node.js). La seconde garde seulement le résultat : un JRE et l'application, ou nginx et des fichiers. Ni le code source, ni les outils, ni les mots de passe ne sont dans les images finales.
- **Les secrets restent dans `.env`.** Compose les donne au conteneur à son démarrage. Il refuse de démarrer sans `DB_PASSWORD`.
- **L'ordre de démarrage est vérifié.** Chaque conteneur a un contrôle de santé, et celui qui en dépend attend sa réussite.
- **Les données sont dans le volume `db-data`**, indépendant des conteneurs.
- **Les ports sont ouverts seulement sur la machine** (`127.0.0.1`).
- **Les tests ne sont pas lancés pendant la construction**, car ils ont eux-mêmes besoin de Docker. Ils se lancent avant.
- **Construire puis démarrer sont deux commandes.** Avec Compose 2.38, `docker compose up --build` a parfois gardé l'ancien conteneur après une modification.

## Démonstration en ligne

`render.yaml` décrit la version publique. Elle utilise le même code et la même image Spring Boot.

- **React est un site de fichiers**, toujours disponible. Render transmet `/api` à Spring Boot, comme nginx avec Docker : la session et le jeton CSRF fonctionnent de la même façon.
- **HTTPS est assuré par Render**, qui transmet ensuite les requêtes en HTTP. Spring Boot lit les en-têtes `X-Forwarded-*` pour construire les bonnes adresses et ne laisse partir le cookie de session qu'en HTTPS.
- **Le démarrage est accéléré.** L'offre gratuite donne un dixième de processeur et arrête le serveur sans visiteur. L'image contient donc une archive des classes déjà chargées (CDS), créée pendant sa construction.
- **Les modifications des visiteurs ne durent pas.** `DemoReset` vide la base à chaque démarrage, puis `DemoDataLoader` la remplit. Il faut à la fois le profil `demo` et `DEMO_RESET` : aucun des deux seul n'efface quoi que ce soit.
- **La base est chez Neon**, car la base gratuite de Render est supprimée après 30 jours.

## Choix techniques

| Choix | Raison |
|---|---|
| Java 21, Spring Boot 4.2 | Version LTS de Java et version stable courante de Spring Boot |
| Monolithe plutôt que microservices | Une équipe de trois, un seul domaine, un déploiement simple |
| Maven Wrapper | Même version de Maven pour toute l'équipe, sans installation |
| ArchUnit | Les règles de couches sont testées, pas seulement documentées |
| Flyway | Le schéma est versionné avec le code et identique chez toute l'équipe |
| Session et formulaire de connexion | Adaptés aux pages rendues par le serveur ; la session s'arrête immédiatement si besoin |
| API avec la session et un cookie CSRF, sans jeton JWT | Rien à garder dans le navigateur à la portée d'un script, et un compte désactivé est arrêté immédiatement |
| Fichiers dans PostgreSQL plutôt que dans un dossier | Une seule sauvegarde, et jamais de fichier sans livrable. Au-delà de quelques Go, un stockage dédié serait préférable |
| Pas d'inscription libre ni d'envoi d'email | L'administration connaît les comptes ; aucun serveur d'email n'est demandé |
| React plutôt qu'Angular ou Vue | Le cahier des charges laisse le choix. React suffit pour des pages qui affichent et modifient des données, sans autre bibliothèque que son routeur |
| TypeScript | Un champ mal écrit ou une valeur absente est signalé avant l'exécution |
| nginx devant React | Fichiers servis rapidement, et une seule adresse pour l'interface et l'API |
| Testcontainers | Les tests utilisent un vrai PostgreSQL temporaire, pas une base simulée au comportement différent |

## Diagrammes UML

Tous les diagrammes et leurs commentaires sont dans [uml/README.md](uml/README.md) : paquetages, classes de chaque couche, déploiement et séquences SSR et CSR. La couche `domain` a [son propre document](uml/domain-model.md), avec les règles métier.
