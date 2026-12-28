# Gestion des stages et du suivi des étudiants

Mini-projet Spring Boot, IIT 2026/2027. L'application permet à un établissement de gérer les étudiants en stage, les entreprises d'accueil, les enseignants encadrants et le suivi des stages.

## Prérequis

- JDK 21
- Docker Desktop, démarré (base de données et tests)

Maven n'est pas à installer : le projet contient le Maven Wrapper.

## Lancer l'application

1. La première fois, copier `.env.example` vers `.env`, puis choisir un mot de passe pour `DB_PASSWORD`.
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
