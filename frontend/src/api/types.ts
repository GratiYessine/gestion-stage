/** What the API sends and receives. Same names as the records of the Java package `dto`. */

export type Role = 'ADMIN' | 'TEACHER' | 'STUDENT';
export type InternshipStatus = 'PLANNED' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED';
export type StepStatus = 'TODO' | 'IN_PROGRESS' | 'DONE' | 'VALIDATED';
export type MeetingStatus = 'PLANNED' | 'HELD' | 'CANCELLED';
export type ObservationType = 'OBSERVATION' | 'RECOMMENDATION';
export type AttentionKind = 'NO_SUPERVISOR' | 'LATE_STEP' | 'STEP_TO_VALIDATE';
export type PasswordState = 'NONE' | 'TEMPORARY' | 'CHOSEN';

export interface SessionUser {
  name: string;
  email: string;
  role: Role;
  passwordTemporary: boolean;
}

export interface InternshipSummary {
  id: number;
  title: string;
  studentName: string;
  studentNumber: string;
  program: string;
  companyName: string;
  supervisorName: string | null;
  startDate: string;
  endDate: string;
  status: InternshipStatus;
  progressPercent: number;
}

export interface Step {
  id: number;
  position: number;
  title: string;
  dueDate: string | null;
  completionPercent: number;
  comment: string | null;
  status: StepStatus;
  validatedAt: string | null;
  late: boolean;
}

export interface Meeting {
  id: number;
  internshipId: number;
  studentName: string;
  scheduledAt: string;
  location: string;
  agenda: string;
  summary: string | null;
  status: MeetingStatus;
  past: boolean;
}

export interface Observation {
  type: ObservationType;
  authorName: string;
  content: string;
  createdAt: string;
}

export interface Deliverable {
  id: number;
  title: string;
  description: string | null;
  url: string | null;
  file: { name: string; format: string; size: number } | null;
  submittedAt: string;
}

export interface Internship {
  summary: InternshipSummary;
  description: string | null;
  studentEmail: string;
  companySector: string | null;
  companyAddress: string | null;
  companyContact: string | null;
  companyEmail: string | null;
  companyPhone: string | null;
  supervisorEmail: string | null;
  supervisorDepartment: string | null;
  steps: Step[];
  meetings: Meeting[];
  observations: Observation[];
  deliverables: Deliverable[];
}

export interface AttentionItem {
  kind: AttentionKind;
  internshipId: number;
  studentName: string;
  companyName: string;
  detail: string | null;
}

export interface LabelCount {
  label: string;
  count: number;
}

export interface PasswordRequest {
  userId: number;
  name: string;
  email: string;
  role: Role;
  requestedAt: string;
}

export interface AdminDashboard {
  inProgress: number;
  planned: number;
  unsupervised: number;
  lateSteps: number;
  total: number;
  byStatus: LabelCount[];
  byProgram: LabelCount[];
  attention: AttentionItem[];
  current: InternshipSummary[];
  passwordRequests: PasswordRequest[];
}

export interface TeacherDashboard {
  students: number;
  stepsToValidate: number;
  lateSteps: number;
  attention: AttentionItem[];
  upcomingMeetings: Meeting[];
  current: InternshipSummary[];
}

export interface StudentSummary {
  id: number;
  name: string;
  studentNumber: string;
  email: string;
  program: string;
  enabled: boolean;
  internship: InternshipSummary | null;
}

export interface TeacherSummary {
  id: number;
  name: string;
  email: string;
  department: string;
  enabled: boolean;
  currentInternships: number;
}

export interface CompanySummary {
  id: number;
  name: string;
  sector: string | null;
  address: string | null;
  contactName: string | null;
  contactEmail: string | null;
  contactPhone: string | null;
  currentInternships: number;
  totalInternships: number;
}

/** Values of a form, as the API sends them: a field without value is null. */
export type FormValues = Record<string, string | number | boolean | null>;

export interface Account {
  form: FormValues;
  passwordState: PasswordState;
  deletable: boolean;
}
