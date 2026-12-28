# Gestion des stages et du suivi des étudiants

Mini-projet Spring Boot, IIT 2026/2027. L'application permet à un établissement de gérer les étudiants en stage, les entreprises d'accueil, les enseignants encadrants et le suivi des stages.

## Prérequis

- JDK 21

Maven n'est pas à installer : le projet contient le Maven Wrapper.

## Lancer l'application

Sous Windows (PowerShell) :

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Sous Linux ou macOS : `cd backend && ./mvnw spring-boot:run`

L'application répond sur <http://localhost:8080>. Pour changer de port, copier `.env.example` vers `.env` et modifier `SERVER_PORT`.

## Lancer les tests

```powershell
cd backend
.\mvnw.cmd test
```

## Structure

| Dossier | Contenu |
|---|---|
| `backend/` | Application Spring Boot (pages Thymeleaf et API REST) |
| `docs/` | Architecture, diagrammes UML et rapport |

Les couches et leurs règles sont décrites dans [docs/architecture.md](docs/architecture.md).

## Travailler à trois

1. Partir de `main` à jour et créer une branche : `feature/<sujet>` ou `fix/<sujet>`.
2. Faire de petits commits, chacun avec son propre compte Git.
3. Lancer les tests, puis ouvrir une Pull Request vers `main`.
4. Faire relire la Pull Request par un autre membre avant la fusion.

Ne jamais versionner le fichier `.env` ni un mot de passe.
