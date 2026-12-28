# Gestion des stages et du suivi des étudiants

Mini-projet Spring Boot, IIT 2026/2027. L'application permet à un établissement de gérer les étudiants en stage, les entreprises d'accueil, les enseignants encadrants et le suivi des stages.

## Prérequis

- JDK 21
- Docker Desktop, démarré (base de données et tests)

Maven n'est pas à installer : le projet contient le Maven Wrapper.

## Lancer l'application

1. La première fois, copier `.env.example` vers `.env`, puis choisir un mot de passe pour `DB_PASSWORD`. Pour une base sans données de démonstration, renseigner aussi `ADMIN_EMAIL` et `ADMIN_PASSWORD`.
2. À la racine du projet, démarrer la base de données :

   ```powershell
   docker compose up -d --wait
   ```

3. Démarrer l'application :

   ```powershell
   cd backend
   .\mvnw.cmd spring-boot:run
   ```

   Sous Linux ou macOS : `cd backend && ./mvnw spring-boot:run`

L'application répond sur <http://localhost:8080>. Les tables sont créées au premier démarrage. Les ports se changent dans `.env`.

### Se connecter

La page d'accueil demande un email et un mot de passe, puis ouvre l'espace de la personne : `/admin`, `/enseignant` ou `/etudiant`.

- **Premier administrateur** : créé au démarrage avec `ADMIN_EMAIL` et `ADMIN_PASSWORD`, si la base n'a pas encore d'administrateur. L'application lui demande de remplacer ce mot de passe à la première connexion.
- **Étudiants et enseignants** : l'administrateur ajoute la personne, ouvre sa fiche avec « Modifier », puis choisit « Créer un mot de passe provisoire ». Ce mot de passe s'affiche une seule fois et doit être remplacé à la première connexion.
- **Mot de passe oublié** : l'administrateur en crée un autre de la même façon.

### Données de démonstration

Pour voir l'interface avec des données fictives, choisir un mot de passe pour `DEMO_PASSWORD` dans `.env`, puis démarrer avec le profil `demo` :

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"
```

Les données sont ajoutées seulement si la base ne contient aucun utilisateur. Elles restent ensuite dans la base, même sans le profil.

Trois comptes reçoivent le mot de passe `DEMO_PASSWORD` :

| Email | Espace |
|---|---|
| `nadia.ferchichi@iit.test` | Administration : statistiques, stages et affectations, étudiants, enseignants, entreprises |
| `leila.mansour@iit.test` | Enseignant : étudiants suivis, étapes, réunions, remarques |
| `yasmine.gharbi@etudiant.test` | Étudiant : avancement, livrables, réunions, observations |

Les autres comptes de démonstration n'ont pas de mot de passe. L'administrateur peut leur en créer un. Modifier `DEMO_PASSWORD` plus tard ne change pas un mot de passe déjà donné.

PostgreSQL enregistre le mot de passe à la création de la base. Modifier `DB_PASSWORD` plus tard ne change donc pas celui de la base existante.

Pour arrêter la base sans perdre les données : `docker compose stop`

## Lancer les tests

```powershell
cd backend
.\mvnw.cmd test
```

Les tests démarrent leur propre base temporaire. Ils ne touchent pas aux données de l'application et n'ont pas besoin de `.env`.

## Structure

| Dossier | Contenu |
|---|---|
| `backend/` | Application Spring Boot (pages Thymeleaf et API REST) |
| `compose.yaml` | Base de données PostgreSQL |
| `docs/` | Architecture, diagrammes UML et rapport |

Les couches et leurs règles sont décrites dans [docs/architecture.md](docs/architecture.md).

## Travailler à trois

1. Partir de `main` à jour et créer une branche : `feature/<sujet>` ou `fix/<sujet>`.
2. Faire de petits commits, chacun avec son propre compte Git.
3. Lancer les tests, puis ouvrir une Pull Request vers `main`.
4. Faire relire la Pull Request par un autre membre avant la fusion.

Ne jamais versionner le fichier `.env` ni un mot de passe.
