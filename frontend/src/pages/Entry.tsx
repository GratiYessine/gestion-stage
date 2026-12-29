import { useState, type ReactNode } from 'react';
import { Link, Navigate, useLocation } from 'react-router';
import { api } from '../api/client';
import { Field, Secret, useForm } from '../components/form';
import { Icon, useTitle } from '../components/ui';
import { homes, useSession, type Ending } from '../session';

/** The steps of an internship, with the same states and colours as in the application. */
const STAIRS = [
  { x: 98, y: 350, tone: 'is-good', drawing: 'M-7 .5l5 5 9-10', title: 'Cahier des charges', state: "Validée par l'encadrant" },
  { x: 282, y: 265, tone: 'is-good', drawing: 'M-7 .5l5 5 9-10', title: 'Conception', state: "Validée par l'encadrant" },
  { x: 457, y: 180, tone: 'is-warning', drawing: 'M0-8V0l5 4', title: 'Développement', state: "Déclarée par l'étudiant" },
  { x: 632, y: 95, tone: '', drawing: null, title: 'Rapport final', state: 'À faire' },
];

const LINE = 'M0 350H183q12 0 12-12V277q0-12 12-12H358q12 0 12-12V192q0-12 12-12';

/** Frame of the pages open without login. */
function EntryPage({ title, children }: { title: string; children: ReactNode }) {
  useTitle(title);
  return (
    <div className="login">
      <header className="login-panel">
        <p className="brand">
          <Icon name="mark" className="mark" />
          <span>
            Gestion des stages<small>Suivi des étudiants</small>
          </span>
        </p>
        <div className="login-message">
          <p className="login-title">
            Le stage,
            <br />
            étape par étape
          </p>
          <p>Les étudiants déclarent leur avancement, les encadrants valident, l'administration suit l'ensemble.</p>
        </div>
        <svg
          className="stairs"
          viewBox="0 60 720 370"
          role="img"
          aria-label="Exemple : deux étapes validées par l'encadrant, une étape déclarée par l'étudiant, une étape à faire"
        >
          <path className="stairs-body" d={`${LINE}H533q12 0 12-12V107q0-12 12-12H720V430H0Z`} />
          <path className="stairs-line" d={`${LINE}H533q12 0 12-12V107q0-12 12-12H720`} />
          <path className="stairs-done" pathLength={1} d={`${LINE}H457`} />
          {STAIRS.map((step) => (
            <g key={step.title} className={step.tone || undefined} transform={`translate(${step.x} ${step.y})`}>
              <circle r="19" />
              {step.drawing && <path d={step.drawing} />}
              <text className="stairs-step" y="46">
                {step.title}
              </text>
              <text y="67">{step.state}</text>
            </g>
          ))}
        </svg>
      </header>
      <main className="login-main">
        <div className="login-box">
          <h1>{title}</h1>
          {children}
        </div>
      </main>
    </div>
  );
}

function Message({ tone, icon, children }: { tone: string; icon: 'alert' | 'clock' | 'check'; children: ReactNode }) {
  return (
    <div className={`notice ${tone}`} role={tone === 'is-critical' ? 'alert' : 'status'}>
      <Icon name={icon} />
      <p>{children}</p>
    </div>
  );
}

const ENDINGS: Record<Ending, ReactNode> = {
  logout: <Message tone="is-good" icon="check">Vous êtes déconnecté.</Message>,
  expired: <Message tone="is-info" icon="clock">Votre session est terminée. Connectez-vous de nouveau.</Message>,
  password: <Message tone="is-good" icon="check">Mot de passe modifié. Connectez-vous avec le nouveau.</Message>,
};

export function LoginPage() {
  const { user, ending, login } = useSession();
  const asked: string | undefined = useLocation().state?.from;
  const form = useForm({ email: '', password: '' }, async ({ email, password }) => {
    await login(String(email ?? ''), String(password ?? ''));
  });

  if (user) {
    // Back to the page asked before the login, unless it belongs to another role
    const home = homes[user.role];
    return <Navigate to={asked?.startsWith(home) ? asked : home} replace />;
  }
  return (
    <EntryPage title="Connexion">
      {form.problem ? (
        <Message tone="is-critical" icon="alert">{form.problem}</Message>
      ) : (
        ending && ENDINGS[ending]
      )}
      <form className="login-form" onSubmit={form.submit}>
        <Field form={form} name="email" label="Email" type="email" autoComplete="username" required />
        <Secret form={form} name="password" label="Mot de passe" autoComplete="current-password" />
        <button className="button" type="submit" disabled={form.sending}>
          Se connecter
        </button>
      </form>
      <div className="login-help">
        <Icon name="key" />
        <p>
          <Link to="/mot-de-passe-oublie">Mot de passe oublié ?</Link> L'administration peut vous en donner un provisoire.
        </p>
      </div>
    </EntryPage>
  );
}

export function ForgottenPasswordPage() {
  const { user } = useSession();
  const [sent, setSent] = useState(false);
  const form = useForm({ email: '' }, async (values) => {
    await api.post('/api/password-requests', values);
    setSent(true);
  });

  if (user) {
    return <Navigate to="/" replace />;
  }
  return (
    <EntryPage title="Mot de passe oublié">
      {sent ? (
        <Message tone="is-good" icon="check">
          Demande envoyée. Si un compte existe avec cet email, l'administration vous donnera un mot de passe provisoire.
        </Message>
      ) : (
        <>
          {form.problem && <Message tone="is-critical" icon="alert">{form.problem}</Message>}
          <p className="muted">
            Indiquez l'email de votre compte. L'administration recevra votre demande et vous donnera un mot de passe
            provisoire.
          </p>
          <form className="login-form" onSubmit={form.submit}>
            <Field form={form} name="email" label="Email" type="email" max={254} autoComplete="username" required />
            <button className="button" type="submit" disabled={form.sending}>
              Envoyer la demande
            </button>
          </form>
        </>
      )}
      <div className="login-help">
        <Icon name="key" />
        <p>
          <Link to="/connexion">Retour à la connexion</Link> Votre mot de passe actuel fonctionne jusqu'à son
          remplacement.
        </p>
      </div>
    </EntryPage>
  );
}
