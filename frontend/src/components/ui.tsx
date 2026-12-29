import { useEffect, useState, type ReactNode } from 'react';
import { ApiError } from '../api/client';
import type { InternshipStatus, MeetingStatus, Step } from '../api/types';
import type { Request } from '../api/useApi';
import { dayNumber, initials, shortMonth } from '../format';
import * as labels from '../labels';
import { useNotices } from '../notices';

export type IconName =
  | 'mark' | 'plus' | 'dashboard' | 'internship' | 'student' | 'teacher' | 'company' | 'calendar' | 'message' | 'file'
  | 'steps' | 'check' | 'clock' | 'progress' | 'alert' | 'circle' | 'cross' | 'search' | 'download' | 'external' | 'key'
  | 'logout';

/** A drawing of the icon file shared with the server-rendered pages. */
export function Icon({ name, className = 'icon' }: { name: IconName; className?: string }) {
  return (
    <svg className={className} aria-hidden="true">
      <use href={`/icons.svg#${name}`} />
    </svg>
  );
}

type Tone = '' | 'is-active' | 'is-good' | 'is-warning' | 'is-critical';

export function Status({ tone, icon, label }: { tone: Tone; icon: IconName; label: string }) {
  return (
    <span className={`status ${tone}`}>
      <Icon name={icon} />
      <span>{label}</span>
    </span>
  );
}

export function InternshipStatusLabel({ status }: { status: InternshipStatus }) {
  const [tone, icon] = (
    {
      PLANNED: ['', 'clock'],
      IN_PROGRESS: ['is-active', 'progress'],
      COMPLETED: ['is-good', 'check'],
      CANCELLED: ['', 'cross'],
    } as const
  )[status];
  return <Status tone={tone} icon={icon} label={labels.internshipStatus[status]} />;
}

/** How a step is drawn everywhere: being late matters more than its state. */
export function stepLook(step: Step): { tone: Tone; icon: IconName; label: string } {
  if (step.late) {
    return { tone: 'is-critical', icon: 'alert', label: labels.LATE_STEP };
  }
  const [tone, icon] = (
    {
      TODO: ['', 'circle'],
      IN_PROGRESS: ['is-active', 'progress'],
      DONE: ['is-warning', 'clock'],
      VALIDATED: ['is-good', 'check'],
    } as const
  )[step.status];
  return { tone, icon, label: labels.stepStatus[step.status] };
}

export function MeetingStatusLabel({ status }: { status: MeetingStatus }) {
  const [tone, icon] = (
    { PLANNED: ['is-active', 'calendar'], HELD: ['is-good', 'check'], CANCELLED: ['', 'cross'] } as const
  )[status];
  return <Status tone={tone} icon={icon} label={labels.meetingStatus[status]} />;
}

/** Initials of a person. The full name is always written next to them. */
export function Avatar({ name }: { name: string }) {
  return (
    <span className="avatar" aria-hidden="true">
      {initials(name)}
    </span>
  );
}

/** Day and month of a meeting. The full date is always written next to them. */
export function Day({ moment }: { moment: string }) {
  return (
    <span className="day" aria-hidden="true">
      <strong>{dayNumber(moment)}</strong>
      <span>{shortMonth(moment)}</span>
    </span>
  );
}

export function Bar({ percent }: { percent: number }) {
  return (
    <span className="bar" aria-hidden="true">
      <span style={{ width: `${percent}%` }} />
    </span>
  );
}

/** Name of the page in the browser tab. */
export function useTitle(title: string) {
  useEffect(() => {
    document.title = `${title} · Gestion des stages`;
  }, [title]);
}

export function PageHead({ title, subtitle, trail, children }: {
  title: string;
  subtitle?: ReactNode;
  trail?: ReactNode;
  children?: ReactNode;
}) {
  useTitle(title);
  return (
    <div className="page-head">
      <div>
        {trail && (
          <nav className="breadcrumb" aria-label="Fil d'Ariane">
            {trail}
          </nav>
        )}
        <h1>{title}</h1>
        {subtitle && <p>{subtitle}</p>}
      </div>
      {children}
    </div>
  );
}

/** Shows what an address of the API answered: the wait, the refusal or the data. */
export function Loaded<T>({ request, children }: { request: Request<T>; children: (data: T) => ReactNode }) {
  if (request.data !== undefined) {
    return children(request.data);
  }
  if (!request.error) {
    return (
      <p className="muted" role="status">
        Chargement…
      </p>
    );
  }
  return (
    <>
      <PageHead title={request.error.status === 404 ? 'Page introuvable' : "La page n'a pas pu s'afficher"} />
      <div className="notice is-critical" role="alert">
        <Icon name="alert" />
        <p>{request.error.message}</p>
      </div>
      {request.error.status !== 404 && (
        <p>
          <button className="button" type="button" onClick={request.reload}>
            Réessayer
          </button>
        </p>
      )}
    </>
  );
}

/** A button that acts at once. A refusal is shown above the page. */
export function ActionButton({ label, about, style = '', question, run }: {
  label: string;
  /** Completes the name of the button for screen readers. */
  about?: string;
  style?: string;
  /** Asked before an action that cannot be undone. */
  question?: string;
  run: () => Promise<void>;
}) {
  const [running, setRunning] = useState(false);
  const { show } = useNotices();

  async function act() {
    if (question && !window.confirm(question)) {
      return;
    }
    setRunning(true);
    try {
      await run();
    } catch (error) {
      if (!(error instanceof ApiError)) {
        throw error;
      }
      show(error.message, 'critical');
    } finally {
      setRunning(false);
    }
  }

  return (
    <button
      className={`button ${style}`}
      type="button"
      disabled={running}
      aria-label={about && `${label} : ${about}`}
      onClick={act}
    >
      {label}
    </button>
  );
}
