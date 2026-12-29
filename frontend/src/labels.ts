import type { AttentionKind, InternshipStatus, MeetingStatus, ObservationType, PasswordState, StepStatus } from './api/types';

/** Same words as messages.properties, used by the server-rendered pages. */
export const internshipStatus: Record<InternshipStatus, string> = {
  PLANNED: 'Planifié',
  IN_PROGRESS: 'En cours',
  COMPLETED: 'Terminé',
  CANCELLED: 'Annulé',
};

export const stepStatus: Record<StepStatus, string> = {
  TODO: 'À faire',
  IN_PROGRESS: 'En cours',
  DONE: 'À valider',
  VALIDATED: 'Validée',
};

export const LATE_STEP = 'En retard';

export const meetingStatus: Record<MeetingStatus, string> = { PLANNED: 'Prévue', HELD: 'Tenue', CANCELLED: 'Annulée' };

export const observationType: Record<ObservationType, string> = {
  OBSERVATION: 'Observation',
  RECOMMENDATION: 'Recommandation',
};

export const attentionKind: Record<AttentionKind, string> = {
  NO_SUPERVISOR: 'Sans encadrant',
  LATE_STEP: 'Étape en retard',
  STEP_TO_VALIDATE: 'Étape à valider',
};

export const passwordState: Record<PasswordState, string> = {
  NONE: "Ce compte n'a pas de mot de passe. Personne ne peut l'utiliser pour se connecter.",
  TEMPORARY: "Le mot de passe provisoire n'a pas encore été remplacé. S'il est perdu, créez-en un autre.",
  CHOSEN: "Cette personne a choisi son mot de passe. S'il est oublié, créez-en un provisoire.",
};
