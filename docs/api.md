# API REST

L'API sert l'interface CSR. Elle utilise les mêmes services que les pages Thymeleaf : les règles métier, les droits et les données sont donc identiques.

- Adresse de base : `http://localhost:8080/api`. L'interface React y accède par sa propre adresse, `/api`, grâce à un proxy.
- Les données sont en JSON, avec des noms de champs en anglais. Les objets reçus et renvoyés sont ceux du paquetage `dto`.
- Une date s'écrit `2027-03-15`, une date avec heure `2027-03-15T10:30` (heure de Tunis).
- Un texte est enregistré sans les espaces qui l'entourent, et un texte vide devient `null`. Les mots de passe sont gardés tels quels.

Le test `ApiDocumentationTests` échoue si une adresse manque dans ce document ou n'existe plus.

## Connexion

L'API utilise la même session que les pages, dans un cookie que les scripts ne peuvent pas lire.

1. `GET /api/session` : la réponse donne le cookie `XSRF-TOKEN`, même si elle est 401.
2. `POST /api/session` : l'email et le mot de passe sont envoyés comme un formulaire (`email=…&password=…`), pas en JSON.
3. Chaque requête `POST`, `PUT` ou `DELETE` recopie la valeur actuelle du cookie `XSRF-TOKEN` dans l'en-tête `X-XSRF-TOKEN`. Cette valeur change à la connexion.

```js
const token = () => document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]+)/)?.[1] ?? '';

await fetch('/api/session'); // donne le jeton
await fetch('/api/session', {
  method: 'POST',
  headers: { 'X-XSRF-TOKEN': token() },
  body: new URLSearchParams({ email, password }),
});
```

L'interface et l'API doivent avoir la même origine, grâce à un proxy : aucune règle CORS n'ouvre l'API à un autre site.

| Adresse | Rôle | Réponse |
|---|---|---|
| `GET /api/session` | Personne connectée : `name`, `email`, `role`, `passwordTemporary` | 200 |
| `POST /api/session` | Se connecter | 204, ou 401 `BAD_CREDENTIALS` |
| `DELETE /api/session` | Se déconnecter | 204 |
| `POST /api/password-requests` | Signaler un mot de passe oublié (`PasswordRequestForm`), sans être connecté. La réponse est la même si l'email n'a pas de compte | 204 |
| `PUT /api/password` | Changer son mot de passe (`PasswordForm`). Toutes les sessions du compte s'arrêtent | 204 |

Avec un mot de passe provisoire, seules `/api/session` et `/api/password` répondent. Les autres renvoient 403 `PASSWORD_CHANGE_REQUIRED`.

## Administrateur

| Adresse | Rôle | Réponse |
|---|---|---|
| `GET /api/admin/dashboard` | Statistiques, points à traiter et mots de passe oubliés | 200 `AdminDashboard` |
| `DELETE /api/admin/password-requests/{userId}` | Ignorer la demande d'une personne qui a oublié son mot de passe | 204 |
| `GET /api/admin/internships` | Stages. Filtres facultatifs : `q`, `status`, `supervisorId`, `unsupervised` | 200, liste de `InternshipSummary` |
| `POST /api/admin/internships` | Créer un stage (`InternshipForm`) | 201 |
| `GET /api/admin/internships/{id}` | Stage complet : étapes, réunions, observations, livrables | 200 `InternshipDetails` |
| `GET /api/admin/internships/{id}/deliverables/{deliverableId}/file` | Télécharger le fichier d'un livrable | 200, le fichier |
| `GET /api/admin/internships/{id}/form` | Valeurs à modifier, avec les identifiants | 200 `InternshipForm` |
| `PUT /api/admin/internships/{id}` | Modifier (`InternshipForm`). L'étudiant et l'encadrant ne changent pas | 204 |
| `PUT /api/admin/internships/{id}/supervisor` | Affecter un encadrant (`SupervisorForm`) | 204 |
| `POST /api/admin/internships/{id}/start` | Démarrer | 204 |
| `POST /api/admin/internships/{id}/complete` | Terminer | 204 |
| `POST /api/admin/internships/{id}/cancel` | Annuler | 204 |
| `GET /api/admin/students` | Étudiants. `toPlace=true` : seulement ceux qui peuvent recevoir un stage | 200, liste de `StudentSummary` |
| `POST /api/admin/students` | Ajouter (`StudentForm`) | 201 |
| `GET /api/admin/students/{id}` | Valeurs à modifier (`form`), `passwordState`, `deletable` | 200 `AccountDetails` |
| `PUT /api/admin/students/{id}` | Modifier (`StudentForm`) | 204 |
| `DELETE /api/admin/students/{id}` | Supprimer, si l'étudiant n'a aucun stage | 204 |
| `POST /api/admin/students/{id}/temporary-password` | Créer un mot de passe provisoire, lisible une seule fois | 200 `TemporaryPassword` |
| `GET /api/admin/teachers` | Enseignants. `active=true` : seulement ceux qui peuvent encadrer | 200, liste de `TeacherSummary` |
| `POST /api/admin/teachers` | Ajouter (`TeacherForm`) | 201 |
| `GET /api/admin/teachers/{id}` | Valeurs à modifier (`form`), `passwordState`, `deletable` | 200 `AccountDetails` |
| `PUT /api/admin/teachers/{id}` | Modifier (`TeacherForm`) | 204 |
| `DELETE /api/admin/teachers/{id}` | Supprimer, si l'enseignant n'a encadré ni commenté aucun stage | 204 |
| `POST /api/admin/teachers/{id}/temporary-password` | Créer un mot de passe provisoire, lisible une seule fois | 200 `TemporaryPassword` |
| `GET /api/admin/companies` | Entreprises | 200, liste de `CompanySummary` |
| `POST /api/admin/companies` | Ajouter (`CompanyForm`) | 201 |
| `GET /api/admin/companies/{id}` | Valeurs à modifier | 200 `CompanyForm` |
| `PUT /api/admin/companies/{id}` | Modifier (`CompanyForm`) | 204 |
| `DELETE /api/admin/companies/{id}` | Supprimer, si aucun stage ne la concerne | 204 |

Pour un étudiant ou un enseignant, `enabled` est obligatoire : un oubli désactiverait le compte.

## Enseignant

Un stage encadré par quelqu'un d'autre est traité comme introuvable (404).

| Adresse | Rôle | Réponse |
|---|---|---|
| `GET /api/teacher/dashboard` | Points à traiter et prochaines réunions | 200 `TeacherDashboard` |
| `GET /api/teacher/meetings` | Toutes ses réunions | 200, liste de `MeetingDetails` |
| `GET /api/teacher/internships` | Stages encadrés, donc étudiants affectés | 200, liste de `InternshipSummary` |
| `GET /api/teacher/internships/{id}` | Stage complet | 200 `InternshipDetails` |
| `GET /api/teacher/internships/{id}/deliverables/{deliverableId}/file` | Télécharger le fichier d'un livrable | 200, le fichier |
| `POST /api/teacher/internships/{id}/steps` | Ajouter une étape (`StepForm`) | 201 |
| `GET /api/teacher/internships/{id}/steps/{stepId}` | Valeurs à modifier | 200 `StepForm` |
| `PUT /api/teacher/internships/{id}/steps/{stepId}` | Modifier (`StepForm`) | 204 |
| `DELETE /api/teacher/internships/{id}/steps/{stepId}` | Supprimer une étape non commencée | 204 |
| `POST /api/teacher/internships/{id}/steps/{stepId}/validate` | Valider une étape déclarée à 100 % | 204 |
| `POST /api/teacher/internships/{id}/meetings` | Planifier une réunion (`MeetingForm`) | 201 |
| `GET /api/teacher/internships/{id}/meetings/{meetingId}` | Valeurs à modifier | 200 `MeetingForm` |
| `PUT /api/teacher/internships/{id}/meetings/{meetingId}` | Modifier (`MeetingForm`) | 204 |
| `POST /api/teacher/internships/{id}/meetings/{meetingId}/cancel` | Annuler | 204 |
| `PUT /api/teacher/internships/{id}/meetings/{meetingId}/report` | Écrire le compte rendu (`MeetingReportForm`) | 204 |
| `POST /api/teacher/internships/{id}/observations` | Ajouter une observation ou une recommandation (`ObservationForm`) | 201 |

## Étudiant

| Adresse | Rôle | Réponse |
|---|---|---|
| `GET /api/student/internship` | Son stage complet, avec les observations | 200 `InternshipDetails`, ou 404 s'il n'en a pas |
| `PUT /api/student/steps/{stepId}/progress` | Déclarer l'avancement (`ProgressForm`) | 204 |
| `POST /api/student/deliverables` | Déposer un livrable (`DeliverableForm`) | 201 |
| `GET /api/student/deliverables/{deliverableId}` | Valeurs à modifier | 200 `DeliverableForm` |
| `PUT /api/student/deliverables/{deliverableId}` | Modifier (`DeliverableForm`) | 204 |
| `GET /api/student/deliverables/{deliverableId}/file` | Télécharger son fichier | 200, le fichier |
| `PUT /api/student/deliverables/{deliverableId}/file` | Joindre un fichier, ou remplacer l'actuel | 204 |
| `DELETE /api/student/deliverables/{deliverableId}/file` | Retirer le fichier | 204 |

### Fichier d'un livrable

Un livrable peut avoir un lien, un fichier, ou les deux. Le fichier s'envoie après la création du livrable, dans un formulaire `multipart/form-data` dont le champ s'appelle `file` :

```js
const body = new FormData();
body.append('file', input.files[0]);
await fetch(`/api/student/deliverables/${id}/file`, {
  method: 'PUT',
  headers: { 'X-XSRF-TOKEN': token() },
  body,
});
```

- Formats : PDF, `.xlsx` et `.xls`. Le contenu doit correspondre à l'extension, sinon la réponse est 409 `FILE_NOT_RECOGNIZED`.
- Taille : 10 Mo au maximum, sinon 413 `CONTENT_TOO_LARGE`.
- Dans `InternshipDetails`, chaque livrable donne `file` : `name`, `format` et `size` en octets, ou `null` sans fichier.
- Un téléchargement a toujours l'en-tête `Content-Disposition: attachment`. Sans fichier, ou si le livrable est celui de quelqu'un d'autre, la réponse est 404.

## Réponses

| Statut | Quand |
|---|---|
| 200 | Lecture réussie, ou mot de passe provisoire créé |
| 201 | Élément créé. L'en-tête `Location` donne son adresse, sauf pour une observation, qui se lit avec son stage |
| 204 | Action réussie, sans contenu |
| 400 | Données incorrectes |
| 401 | Pas de session, ou session terminée |
| 403 | Rôle non autorisé, jeton CSRF absent, ou mot de passe provisoire à remplacer |
| 404 | Élément ou adresse introuvable |
| 405, 415 | Méthode ou format non accepté |
| 409 | Action refusée par une règle métier |
| 413 | Fichier trop volumineux |
| 500 | Erreur inattendue. La cause est dans le journal du serveur, jamais dans la réponse |

### Format des erreurs

Toutes les erreurs suivent la norme RFC 9457 (`application/problem+json`). `detail` est une phrase à afficher. `code` est un nom stable pour le programme : pour un refus métier, c'est la valeur de `BusinessRule`.

```json
{
  "title": "Conflict",
  "status": 409,
  "detail": "Affectez un encadrant avant de démarrer le stage.",
  "instance": "/api/admin/internships/4/start",
  "code": "SUPERVISOR_REQUIRED"
}
```

Quand des champs sont incorrects, `fields` donne les raisons de chacun :

```json
{
  "title": "Bad Request",
  "status": 400,
  "detail": "Corrigez les champs signalés.",
  "instance": "/api/admin/students",
  "code": "INVALID_FIELDS",
  "fields": {
    "email": ["Saisissez une adresse email valide."],
    "firstName": ["Ce champ est obligatoire."]
  }
}
```

Trois règles portent sur plusieurs valeurs ou sur un calcul. Elles ont leur propre nom dans `fields` :

| Nom | Champ à signaler |
|---|---|
| `endDateAfterStartDate` | `endDate` |
| `confirmationIdentical` | `confirmation` |
| `newPasswordShortEnough` | `newPassword` |
