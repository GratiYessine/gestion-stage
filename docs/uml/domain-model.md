# Modèle du domaine

Diagramme de classes de la couche `domain`. Il décrit les entités JPA du paquetage `tn.iit.stages.domain`. Les noms sont en anglais, comme dans le code.

## Diagramme de classes

```mermaid
classDiagram
    direction TB

    class User {
        <<abstract>>
        -Long id
        -String firstName
        -String lastName
        -String email
        -String passwordHash
        -boolean enabled
        +role()* Role
    }
    class Administrator
    class Teacher {
        -String department
    }
    class Student {
        -String studentNumber
        -String program
    }
    class Internship {
        -Long id
        -String title
        -String description
        -LocalDate startDate
        -LocalDate endDate
        -InternshipStatus status
        +assignSupervisor(Teacher)
        +progressPercent() int
        +addStep(int, String, LocalDate) ProgressStep
        +addMeeting(LocalDateTime, String, String) Meeting
        +addObservation(Teacher, ObservationType, String, Instant) Observation
        +addDeliverable(String, String, String, Instant) Deliverable
    }
    class Company {
        -Long id
        -String name
        -String sector
        -String address
        -String contactName
        -String contactEmail
        -String contactPhone
    }
    class ProgressStep {
        -Long id
        -int position
        -String title
        -LocalDate dueDate
        -int completionPercent
        -String progressComment
        -Instant validatedAt
        +declareProgress(int, String)
        +validate(Instant)
        +status() StepStatus
    }
    class Meeting {
        -Long id
        -LocalDateTime scheduledAt
        -String location
        -String agenda
        -String summary
        -MeetingStatus status
    }
    class Observation {
        -Long id
        -ObservationType type
        -String content
        -Instant createdAt
    }
    class Deliverable {
        -Long id
        -String title
        -String description
        -String url
        -Instant submittedAt
    }

    class Role {
        <<enumeration>>
        ADMIN
        TEACHER
        STUDENT
    }
    class InternshipStatus {
        <<enumeration>>
        PLANNED
        IN_PROGRESS
        COMPLETED
        CANCELLED
    }
    class StepStatus {
        <<enumeration>>
        TODO
        IN_PROGRESS
        DONE
        VALIDATED
    }
    class MeetingStatus {
        <<enumeration>>
        PLANNED
        HELD
        CANCELLED
    }
    class ObservationType {
        <<enumeration>>
        OBSERVATION
        RECOMMENDATION
    }

    User <|-- Administrator
    User <|-- Teacher
    User <|-- Student
    User ..> Role

    Teacher "1" -- "0..*" Observation : rédige
    Teacher "0..1" -- "0..*" Internship : encadre
    Student "1" -- "0..*" Internship : effectue
    Company "1" -- "0..*" Internship : accueille

    Internship "1" *-- "0..*" Observation : remarques
    Internship "1" *-- "0..*" ProgressStep : étapes
    Internship "1" *-- "0..*" Meeting : réunions
    Internship "1" *-- "0..*" Deliverable : livrables

    Internship ..> InternshipStatus
    ProgressStep ..> StepStatus
    Meeting ..> MeetingStatus
    Observation ..> ObservationType
```

## Ce que le diagramme représente

Le stage (`Internship`) est au centre. Il relie un étudiant, une entreprise d'accueil et un enseignant encadrant, et il contient tout le suivi : étapes, réunions, remarques et livrables.

| Classe | Terme du cahier des charges |
|---|---|
| `Administrator`, `Teacher`, `Student` | Administrateur pédagogique, enseignant encadrant, étudiant stagiaire |
| `Company` | Entreprise d'accueil |
| `Internship` | Stage |
| `ProgressStep` | Étape de progression |
| `Meeting` | Réunion de suivi |
| `Observation` | Observation ou recommandation |
| `Deliverable` | Livrable (information ou lien) |

## Pourquoi cette conception

| Choix | Raison | Alternative écartée |
|---|---|---|
| L'encadrant est lié au stage, pas directement à l'étudiant | Un étudiant peut faire plusieurs stages avec des encadrants différents, et l'historique est conservé. Affecter un enseignant à un étudiant revient à l'affecter à son stage courant. | Lien `Student`–`Teacher` : plus direct, mais l'ancien encadrant est perdu à chaque changement |
| `User` est abstraite, avec une sous-classe par acteur | Les données de connexion sont écrites une seule fois et chaque acteur garde ses propres attributs. Le rôle découle de la classe, il ne peut donc pas la contredire. | Une seule classe avec un champ `role` et des attributs souvent vides |
| Composition entre le stage et son suivi | Une étape, une réunion, une remarque ou un livrable n'existe pas sans son stage. Le stage les crée donc lui-même, avec ses méthodes `add…`. | Simple association : elle autoriserait des éléments orphelins |
| Le statut d'une étape est calculé | Il découle de `completionPercent` et de `validatedAt`. Une étape ne peut pas être à la fois « à faire » et complète à 100 %. | Statut enregistré, à synchroniser à la main |
| Une seule classe pour les observations et les recommandations | Elles ont les mêmes attributs ; seul le type change. | Deux classes identiques |
| L'auteur est enregistré sur chaque remarque | La remarque garde son auteur si l'encadrant du stage change. | Déduire l'auteur de l'encadrant actuel |
| Un livrable contient un texte et un lien facultatif | Le cahier des charges demande « les informations ou liens », pas un dépôt de fichiers. | Stockage de fichiers |

Le statut calculé d'une étape suit cette règle :

| Condition | `StepStatus` |
|---|---|
| `validatedAt` renseigné | `VALIDATED` |
| sinon, `completionPercent` = 100 | `DONE` |
| sinon, `completionPercent` > 0 | `IN_PROGRESS` |
| sinon | `TODO` |

`progressPercent()` est la moyenne de `completionPercent` sur les étapes du stage, arrondie à l'entier inférieur, ou 0 s'il n'y en a aucune. Ainsi, 100 signifie que toutes les étapes sont terminées.

## Règles métier proposées

Le cahier des charges ne les précise pas. Le tableau qui suit la liste indique où chacune est vérifiée.

1. La date de fin d'un stage est postérieure à sa date de début.
2. Un étudiant a au plus un stage courant, c'est-à-dire au statut `PLANNED` ou `IN_PROGRESS`.
3. Un stage ne passe à `IN_PROGRESS` que s'il a un encadrant.
4. Seul l'étudiant du stage déclare l'avancement et dépose les livrables.
5. Seul l'encadrant du stage gère les réunions, rédige les remarques et valide les étapes.
6. Une étape n'est validée qu'à 100 %, puis elle n'est plus modifiable.
7. Une entreprise, un enseignant ou un étudiant lié à un stage n'est pas supprimé ; un compte peut être désactivé avec `enabled`.

| Règle | Entité | Base de données |
|---|---|---|
| 1. Dates du stage | constructeur d'`Internship` | `ck_internships_dates` |
| 2. Un seul stage courant | | `uq_internships_current_student` |
| 3. Encadrant obligatoire pour démarrer | | `ck_internships_supervised` |
| 4 et 5. Droits de l'étudiant et de l'encadrant | à faire avec les services et la connexion | |
| 6. Validation à 100 %, puis verrouillage | `ProgressStep` | `ck_progress_steps_validated` pour les 100 % |
| 7. Pas de suppression d'un élément lié | | clés étrangères sans cascade |

## Couverture du cahier des charges

| Acteur | Fonctionnalité | Classes utilisées |
|---|---|---|
| Administrateur | Gérer les étudiants et les enseignants | `Student`, `Teacher` |
| Administrateur | Gérer les entreprises d'accueil | `Company` |
| Administrateur | Affecter un enseignant à un étudiant | `Internship.assignSupervisor` |
| Administrateur | Consulter les stages et leurs statistiques | `Internship` et ses liens ; les statistiques sont calculées, pas enregistrées |
| Enseignant | Consulter les étudiants affectés | `Teacher` → `Internship` → `Student` |
| Enseignant | Gérer les réunions de suivi | `Meeting` |
| Enseignant | Ajouter des observations et des recommandations | `Observation` |
| Enseignant | Valider les étapes de progression | `ProgressStep.validate` |
| Étudiant | Consulter les informations de son stage | `Internship`, `Company`, `Teacher` |
| Étudiant | Déclarer l'avancement de ses travaux | `ProgressStep.declareProgress` |
| Étudiant | Déposer les informations ou liens vers ses livrables | `Deliverable` |
| Étudiant | Consulter les observations de son encadrant | `Observation` |
