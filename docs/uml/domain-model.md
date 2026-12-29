# Modèle du domaine

Diagramme de classes de la couche `domain`. Il décrit les entités JPA du paquetage `tn.iit.stages.domain`. Les noms sont en anglais, comme dans le code.

## Diagramme de classes

![Modèle du domaine](classes-domain.svg)

L'identifiant de chaque entité et les méthodes de lecture ne sont pas dessinés. L'image est produite à partir du code ([comment la modifier](README.md#modifier-un-diagramme)).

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
| `AttachedFile`, `FileContent` | Fichier joint à un livrable (ajout au cahier des charges) |

## Pourquoi cette conception

| Choix | Raison | Alternative écartée |
|---|---|---|
| L'encadrant est lié au stage, pas directement à l'étudiant | Un étudiant peut faire plusieurs stages avec des encadrants différents, et l'historique est conservé. Affecter un enseignant à un étudiant revient à l'affecter à son stage courant. | Lien `Student`–`Teacher` : plus direct, mais l'ancien encadrant est perdu à chaque changement |
| `User` est abstraite, avec une sous-classe par acteur | Les données de connexion sont écrites une seule fois et chaque acteur garde ses propres attributs. Le rôle découle de la classe, il ne peut donc pas la contredire. | Une seule classe avec un champ `role` et des attributs souvent vides |
| Composition entre le stage et son suivi | Une étape, une réunion, une remarque ou un livrable n'existe pas sans son stage. Le stage les crée donc lui-même, avec ses méthodes `add…`. | Simple association : elle autoriserait des éléments orphelins |
| Le statut d'une étape est calculé | Il découle de `completionPercent` et de `validatedAt`. Une étape ne peut pas être à la fois « à faire » et complète à 100 %. | Statut enregistré, à synchroniser à la main |
| Une seule classe pour les observations et les recommandations | Elles ont les mêmes attributs ; seul le type change. | Deux classes identiques |
| L'auteur est enregistré sur chaque remarque | La remarque garde son auteur si l'encadrant du stage change. | Déduire l'auteur de l'encadrant actuel |
| Un livrable contient un texte, un lien facultatif et un fichier facultatif | Le cahier des charges demande « les informations ou liens ». Le fichier est un ajout, pour un rapport qui n'est pas en ligne. | Lien seul : l'étudiant devrait publier son rapport ailleurs |
| Le nom et la taille du fichier (`AttachedFile`) sont séparés de son contenu (`FileContent`) | La page d'un stage affiche tous les livrables sans lire leurs fichiers. | Contenu dans `Deliverable`, relu à chaque affichage |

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
8. Un compte désactivé ne peut pas être choisi pour un nouveau stage ou un nouvel encadrement.
9. Un stage ne passe à `COMPLETED` que s'il a au moins une étape et que toutes ses étapes sont validées. Un stage `COMPLETED` ou `CANCELLED` n'est plus modifiable.
10. L'encadrant définit les étapes du stage. Une étape déjà commencée n'est plus supprimable.
11. L'étudiant déclare son avancement et dépose ses livrables seulement quand le stage est `IN_PROGRESS`.
12. Le compte rendu s'écrit après l'heure de la réunion, et jamais pour une réunion annulée.
13. Un nouveau compte n'a pas de mot de passe. L'administrateur en donne un provisoire, que la personne remplace à la première connexion.
14. Un compte désactivé ou sans mot de passe ne peut pas se connecter.
15. Le nouveau mot de passe a au moins 12 caractères et diffère de l'actuel.
16. Un livrable a au plus un fichier, PDF ou Excel (`.xlsx`, `.xls`), de 10 Mo au maximum. Son contenu correspond à son extension.
17. Seuls l'étudiant du stage, son encadrant et l'administration téléchargent ce fichier.
18. Une personne qui a oublié son mot de passe le signale à l'administration. L'ancien reste valable jusqu'à son remplacement.

| Règle | Service ou formulaire | Entité | Base de données |
|---|---|---|---|
| 1. Dates du stage | `InternshipForm` | `Internship` | `ck_internships_dates` |
| 2. Un seul stage courant | `InternshipAdminService` | | `uq_internships_current_student` |
| 3. Encadrant obligatoire pour démarrer | `InternshipAdminService` | `Internship.start` | `ck_internships_supervised` |
| 4. Droits de l'étudiant | `StudentWorkService` | | |
| 5. Droits de l'encadrant | `SupervisionService` | | |
| 6. Validation à 100 %, puis verrouillage | `SupervisionService`, `StudentWorkService` | `ProgressStep` | `ck_progress_steps_validated` pour les 100 % |
| 7. Pas de suppression d'un élément lié | `PeopleService`, `CompanyService` | | clés étrangères sans cascade |
| 8. Compte désactivé | `InternshipAdminService` | | |
| 9. Clôture, puis verrouillage | `InternshipAdminService`, `SupervisionService` | `Internship.complete` | |
| 10. Suppression d'une étape | `SupervisionService` | `Internship.removeStep` | |
| 11. Stage en cours | `StudentWorkService` | | |
| 12. Compte rendu | `SupervisionService` | `Meeting.report` pour l'annulation | |
| 13. Mot de passe provisoire | `AccountService`, `AccountSessionFilter` | `User.passwordState` | `ck_users_password_date` |
| 14. Accès au compte | `AccountService`, Spring Security | | |
| 15. Nouveau mot de passe | `PasswordForm`, `AccountService` | | |
| 16. Fichier d'un livrable | `StudentWorkService` | `FileFormat`, `Deliverable.attachFile` pour la taille | `ck_deliverables_file_complete`, `ck_deliverables_file_format`, `ck_deliverables_file_size` |
| 17. Droit de télécharger | `DeliverableFileService` | | |
| 18. Mot de passe oublié | `PasswordRequestForm`, `AccountService` | `User.requestPassword` | |

Les droits (règles 4, 5 et 17) dépendent de la personne connectée. Les services reçoivent son identifiant depuis la session. Le détail est dans [l'architecture](../architecture.md#connexion-et-droits).

## Couverture du cahier des charges

| Acteur | Fonctionnalité | Classes utilisées |
|---|---|---|
| Administrateur | Gérer les étudiants et les enseignants | `Student`, `Teacher` |
| Administrateur | Gérer les entreprises d'accueil | `Company` |
| Administrateur | Affecter un enseignant à un étudiant | `Internship.assignSupervisor` |
| Administrateur | Consulter les stages et leurs statistiques | `Internship` et ses liens ; les statistiques sont calculées, pas enregistrées |
| Enseignant | Consulter les étudiants affectés | `Teacher` → `Internship` → `Student` |
| Enseignant | Gérer les réunions de suivi | `Meeting.reschedule`, `cancel`, `report` |
| Enseignant | Ajouter des observations et des recommandations | `Observation` |
| Enseignant | Valider les étapes de progression | `ProgressStep.validate` |
| Étudiant | Consulter les informations de son stage | `Internship`, `Company`, `Teacher` |
| Étudiant | Déclarer l'avancement de ses travaux | `ProgressStep.declareProgress` |
| Étudiant | Déposer les informations ou liens vers ses livrables | `Deliverable`, `AttachedFile` |
| Étudiant | Consulter les observations de son encadrant | `Observation` |
