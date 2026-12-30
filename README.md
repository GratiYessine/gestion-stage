# Gestion des stages et du suivi des étudiants

**[Ouvrir l'application en ligne](https://gestion-stages-iit-react.onrender.com)** · [version Thymeleaf](https://gestion-stages-iit.onrender.com)

Mini-projet Spring Boot, IIT 2026/2027. L'application permet à un établissement de gérer les étudiants en stage, les entreprises d'accueil, les enseignants encadrants et le suivi des stages.

Elle a deux interfaces, avec les mêmes comptes, les mêmes données et les mêmes règles :

| Interface | Technologie | En ligne | Avec Docker |
|---|---|---|---|
| Pages construites par le serveur (SSR) | Spring MVC et Thymeleaf | <https://gestion-stages-iit.onrender.com> | <http://localhost:8080> |
| Application dans le navigateur (CSR) | React, qui appelle l'API REST | <https://gestion-stages-iit-react.onrender.com> | <http://localhost:8081> |

La version en ligne contient des données fictives, remises à zéro à chaque démarrage. Sans visiteur, le serveur s'arrête : la première page peut alors prendre une à deux minutes. Les [trois comptes de démonstration](#données-de-démonstration) ouvrent les trois espaces ; leur mot de passe est à demander à l'équipe.

## Lancer l'application avec Docker

Seul Docker Desktop est nécessaire, démarré.

1. La première fois, copier `.env.example` vers `.env`, puis choisir un mot de passe pour `DB_PASSWORD`. Choisir aussi le contenu de départ :
   - avec des données fictives : `SPRING_PROFILES_ACTIVE=demo` et un mot de passe pour `DEMO_PASSWORD` ;
   - avec une base vide : `ADMIN_EMAIL` et `ADMIN_PASSWORD`, pour le premier administrateur.
2. À la racine du projet, construire les images, puis démarrer les trois conteneurs :

   ```powershell
   docker compose build
   ```

   ```powershell
   docker compose up -d --wait
   ```

La première construction télécharge les outils et dure plusieurs minutes. La seconde commande se termine quand tout répond. Les tables sont créées au premier démarrage. Les ports se changent dans `.env`.

| Pour | Commande |
|---|---|
| Voir l'état des conteneurs | `docker compose ps` |
| Lire les messages de l'application | `docker compose logs backend` |
| Arrêter, en gardant les données | `docker compose stop` |
| Prendre en compte une modification du code | les deux commandes de l'étape 2 |

`docker compose down` supprime les conteneurs et garde les données. Avec l'option `-v`, il supprime aussi la base : les données sont perdues.

PostgreSQL enregistre le mot de passe à la création de la base. Modifier `DB_PASSWORD` plus tard ne change donc pas celui de la base existante.

## Utiliser l'application

### Se connecter

La page d'accueil demande un email et un mot de passe, puis ouvre l'espace de la personne : `/admin`, `/enseignant` ou `/etudiant`.

- **Premier administrateur** : créé au démarrage avec `ADMIN_EMAIL` et `ADMIN_PASSWORD`, si la base n'a pas encore d'administrateur. L'application lui demande de remplacer ce mot de passe à la première connexion.
- **Étudiants et enseignants** : l'administrateur ajoute la personne, ouvre sa fiche avec « Modifier », puis choisit « Créer un mot de passe provisoire ». Ce mot de passe s'affiche une seule fois et doit être remplacé à la première connexion.
- **Mot de passe oublié** : la personne clique sur « Mot de passe oublié ? » dans la page de connexion et indique son email. Sa demande apparaît dans le tableau de bord de l'administrateur, qui crée un autre mot de passe de la même façon et le lui transmet. L'application n'envoie pas d'email.

### API REST

L'API répond sous <http://localhost:8080/api>, avec les mêmes comptes que les pages. Une fois connecté dans le navigateur, ouvrir par exemple <http://localhost:8080/api/session>. Toutes les adresses sont dans [docs/api.md](docs/api.md).

### Données de démonstration

Le profil `demo` ajoute des données fictives, seulement si la base ne contient aucun utilisateur. Elles restent ensuite dans la base, même sans le profil.

Chaque livrable a un fichier PDF ou Excel à télécharger. Ces documents fictifs sont dans `backend/src/main/resources/db/demo/files`.

Trois comptes reçoivent le mot de passe `DEMO_PASSWORD` :

| Email | Espace |
|---|---|
| `nadia.ferchichi@iit.test` | Administration : statistiques, stages et affectations, étudiants, enseignants, entreprises |
| `leila.mansour@iit.test` | Enseignant : étudiants suivis, étapes, réunions, remarques |
| `yessine.grati@etudiant.test` | Étudiant : avancement, livrables, réunions, observations |

Les autres comptes de démonstration n'ont pas de mot de passe. L'administrateur peut leur en créer un. Modifier `DEMO_PASSWORD` plus tard ne change pas un mot de passe déjà donné.

## Développer

Il faut en plus JDK 21 et, pour l'interface React, Node.js 22 ou plus récent. Maven n'est pas à installer : le projet contient le Maven Wrapper.

Seule la base reste dans Docker. Si les trois conteneurs sont démarrés, arrêter d'abord ceux de l'application, car ils utilisent le même port : `docker compose stop frontend backend`.

1. À la racine du projet, démarrer la base :

   ```powershell
   docker compose up -d --wait db
   ```

2. Dans `backend/`, démarrer l'application Spring Boot, sur <http://localhost:8080> :

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

   Avec les données fictives : `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"`. Sous Linux ou macOS, remplacer `.\mvnw.cmd` par `./mvnw`.

3. Dans `frontend/`, installer les bibliothèques la première fois, puis démarrer l'interface React, sur <http://localhost:5174> :

   ```powershell
   npm ci
   ```

   ```powershell
   npm run dev
   ```

## Lancer les tests

Dans `backend/`, avec Docker démarré :

```powershell
.\mvnw.cmd test
```

Dans `frontend/` :

```powershell
npm test
```

Les tests de Spring Boot démarrent leur propre base temporaire, et ceux de React un serveur simulé. Ils ne touchent pas aux données de l'application et n'ont pas besoin de `.env`. La construction des images Docker ne lance pas les tests.

## Mettre en ligne

`render.yaml` décrit une démonstration publique et gratuite : l'application chez [Render](https://render.com), la base chez [Neon](https://neon.com). Les offres gratuites suffisent.

1. **Neon** : créer un projet PostgreSQL 16 dans la région Frankfurt. Dans « Connect », décocher « Connection pooling », puis noter l'hôte, le nom de la base, l'utilisateur et le mot de passe.
2. **Render** : choisir « New », puis « Blueprint », et sélectionner ce dépôt. Render lit `render.yaml` et demande ces valeurs :

   | Valeur | Contenu |
   |---|---|
   | `DB_HOST`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` | Celles de Neon |
   | `DEMO_PASSWORD` | Le mot de passe des trois comptes de démonstration, connu de tous les visiteurs : ne jamais reprendre un mot de passe utilisé ailleurs |

3. Attendre la fin de la construction, puis ouvrir les deux adresses affichées par Render.

Si Render ajoute un suffixe à l'adresse de `gestion-stages-iit`, reporter la nouvelle adresse dans la règle `/api/*` de `render.yaml`.

- **Réveil** : sans visiteur pendant 15 minutes, le serveur s'arrête. La visite suivante le redémarre, en une à deux minutes.
- **Données** : la base est vidée puis remplie de données fictives à chaque démarrage (`DEMO_RESET`). Ne jamais activer ce réglage sur une base à conserver.

## Structure

| Dossier | Contenu |
|---|---|
| `backend/` | Application Spring Boot (pages Thymeleaf et API REST) |
| `frontend/` | Application React |
| `compose.yaml` | Les trois conteneurs : PostgreSQL, Spring Boot, nginx avec React |
| `render.yaml` | La démonstration en ligne |
| `docs/` | Documentation |

- [Architecture](docs/architecture.md) : couches, sécurité, déploiement et raisons des choix
- [Diagrammes UML](docs/uml/README.md) : paquetages, classes, déploiement et séquences, avec leurs commentaires
- [API REST](docs/api.md) : adresses, données et erreurs

## Travailler à trois

1. Partir de `main` à jour et créer une branche : `feature/<sujet>` ou `fix/<sujet>`.
2. Faire de petits commits, chacun avec son propre compte Git.
3. Lancer les tests, puis ouvrir une Pull Request vers `main`.
4. Faire relire la Pull Request par un autre membre avant la fusion.

Ne jamais versionner le fichier `.env` ni un mot de passe.
