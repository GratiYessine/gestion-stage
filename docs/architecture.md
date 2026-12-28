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

## Choix techniques

| Choix | Raison |
|---|---|
| Java 21, Spring Boot 4.2 | Version LTS de Java et version stable courante de Spring Boot |
| Monolithe plutôt que microservices | Une équipe de trois, un seul domaine, un déploiement simple |
| Maven Wrapper | Même version de Maven pour toute l'équipe, sans installation |
| ArchUnit | Les règles de couches sont testées, pas seulement documentées |

## Diagrammes UML

- [Modèle du domaine](uml/domain-model.md) : diagramme de classes de la couche `domain`
