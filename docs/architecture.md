# Architecture

## Style retenu

L'application est un monolithe en couches. Les pages Thymeleaf (SSR) et l'API REST (CSR) sont deux entrées web qui partagent les mêmes services : une règle métier n'est donc écrite qu'une fois.

## Couches

| Paquetage (`tn.iit.stages`) | Rôle | Peut utiliser |
|---|---|---|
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

## Persistance

- PostgreSQL 16, lancé avec Docker (`compose.yaml`).
- Flyway crée et fait évoluer le schéma avec les scripts de `backend/src/main/resources/db/migration`. Un script déjà partagé ne se modifie plus : on en ajoute un nouveau.
- Hibernate ne modifie pas le schéma. Il vérifie au démarrage que les entités lui correspondent (`ddl-auto: validate`).
- L'héritage de `User` utilise une table commune `users` et une table par type d'utilisateur (stratégie `JOINED`) : les colonnes propres à chaque type restent obligatoires.
- Les relations vers un stage, une personne ou une entreprise sont chargées à la demande (`LAZY`). Les requêtes de liste précisent ce qu'elles chargent avec `@EntityGraph`.
- Les contraintes importantes sont aussi dans la base, pour refuser une donnée incohérente même hors de l'application.

## Choix techniques

| Choix | Raison |
|---|---|
| Java 21, Spring Boot 4.2 | Version LTS de Java et version stable courante de Spring Boot |
| Monolithe plutôt que microservices | Une équipe de trois, un seul domaine, un déploiement simple |
| Maven Wrapper | Même version de Maven pour toute l'équipe, sans installation |
| ArchUnit | Les règles de couches sont testées, pas seulement documentées |
| Flyway | Le schéma est versionné avec le code et identique chez toute l'équipe |
| Testcontainers | Les tests utilisent un vrai PostgreSQL temporaire, pas une base simulée au comportement différent |

## Diagrammes UML

- [Modèle du domaine](uml/domain-model.md) : diagramme de classes de la couche `domain`
