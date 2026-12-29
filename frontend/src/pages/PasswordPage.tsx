import { Link } from 'react-router';
import { api } from '../api/client';
import { Problem, Secret, useForm } from '../components/form';
import { PageHead } from '../components/ui';
import { useSession } from '../session';

/** Each person chooses their own password. The server then ends all their sessions. */
export function PasswordPage() {
  const { user, passwordChanged } = useSession();
  const form = useForm({ currentPassword: '', newPassword: '', confirmation: '' }, async (values) => {
    await api.put('/api/password', values);
    passwordChanged();
  });
  const temporary = user?.passwordTemporary;

  return (
    <>
      <PageHead
        title={temporary ? 'Choisissez votre mot de passe' : 'Changer de mot de passe'}
        subtitle={
          <>
            {temporary && 'Votre mot de passe est provisoire. Remplacez-le pour ouvrir votre espace. '}
            Après le changement, vous devrez vous reconnecter sur tous vos appareils.
          </>
        }
      />
      <section className="card">
        <form className="form is-narrow" onSubmit={form.submit}>
          <Problem form={form} />
          <input type="email" autoComplete="username" hidden readOnly value={user?.email ?? ''} />
          <Secret form={form} name="currentPassword" label="Mot de passe actuel" autoComplete="current-password" />
          <Secret
            form={form}
            name="newPassword"
            label="Nouveau mot de passe"
            autoComplete="new-password"
            hint="Au moins 12 caractères. Une phrase est facile à retenir."
          />
          <Secret
            form={form}
            name="confirmation"
            label="Nouveau mot de passe, encore une fois"
            autoComplete="new-password"
          />
          <div className="form-buttons">
            <button className="button" type="submit" disabled={form.sending}>
              Changer le mot de passe
            </button>
            {!temporary && (
              <Link className="button is-quiet" to="/">
                Abandonner
              </Link>
            )}
          </div>
        </form>
      </section>
    </>
  );
}
