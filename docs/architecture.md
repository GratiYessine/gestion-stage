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
| Son rôle ouvre-t-il cette adresse ? | `SecurityConfig` : `/admin`, `/enseignant` et `/etudiant` ont chacun un seul rôle |
| Ce stage est-il le sien ? | Les services, avec l'identifiant de la personne connectée |
| Son compte est-il toujours valable ? | `AccountSessionFilter`, à chaque requête |

- `CurrentUser` est la personne connectée, gardée dans la session. Un contrôleur la reçoit avec `@AuthenticationPrincipal`, jamais depuis un paramètre de la requête.
- La session s'arrête dès que le compte est désactivé ou que son mot de passe change.
- L'application n'enregistre que l'empreinte des mots de passe. Un mot de passe donné par l'administration est provisoire : aucune autre page ne s'ouvre avant son remplacement.
- Un refus de connexion affiche toujours le même message, pour ne pas révéler quels emails existent.
- Chaque formulaire contient un jeton contre les requêtes forgées (CSRF). Il est ajouté par `th:action` : un formulaire `POST` écrit avec `action` seul serait refusé.
- La politique de contenu (CSP) n'accepte que les fichiers du site. Un script écrit dans une page ne s'exécute pas : il va dans `static/js`.
- Une nouvelle adresse se place sous l'espace de son rôle, ou reçoit sa propre règle dans `SecurityConfig`, avec un cas dans `AccessTests`.

Limites connues : le nombre d'essais de connexion n'est pas limité, et l'application est prévue derrière HTTPS dès qu'elle quitte le poste de développement.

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
- La page d'un stage (`internship.html`) est commune aux trois rôles. Un enseignant qui demande un stage qu'il n'encadre pas reçoit une erreur 404.
- Un formulaire a sa propre page. Après un succès, le contrôleur redirige : recharger la page ne répète pas l'action. Après un refus, la page réaffiche la saisie et la raison (classe `Forms`).
- `static/js/app.js` demande une confirmation avant une action définitive, évite le double envoi et permet d'afficher un mot de passe. Les pages fonctionnent sans lui.
- Les couleurs sont définies une seule fois, au début de `static/css/app.css` : bleu nuit pour la structure, bleu pour les actions, safran pour l'endroit où l'on se trouve. Le vert, l'orange et le rouge sont réservés aux états.
- Le parcours d'un stage se présente partout de la même façon : un rond par étape, dont l'anneau montre l'avancement déclaré. La page de connexion reprend les mêmes états.
- Les polices sont celles du système. Rien n'est chargé depuis un autre site.

## Choix techniques

| Choix | Raison |
|---|---|
| Java 21, Spring Boot 4.2 | Version LTS de Java et version stable courante de Spring Boot |
| Monolithe plutôt que microservices | Une équipe de trois, un seul domaine, un déploiement simple |
| Maven Wrapper | Même version de Maven pour toute l'équipe, sans installation |
| ArchUnit | Les règles de couches sont testées, pas seulement documentées |
| Flyway | Le schéma est versionné avec le code et identique chez toute l'équipe |
| Session et formulaire de connexion | Adaptés aux pages rendues par le serveur ; la session s'arrête immédiatement si besoin |
| Pas d'inscription libre ni d'envoi d'email | L'administration connaît les comptes ; aucun serveur d'email n'est demandé |
| Testcontainers | Les tests utilisent un vrai PostgreSQL temporaire, pas une base simulée au comportement différent |

## Diagrammes UML

- [Modèle du domaine](uml/domain-model.md) : diagramme de classes de la couche `domain`
