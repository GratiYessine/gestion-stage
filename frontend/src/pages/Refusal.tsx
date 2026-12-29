import { Link } from 'react-router';
import { Icon, useTitle } from '../components/ui';

/** Full page for an address that does not exist or belongs to another role. */
export function Refusal({ title, text }: { title: string; text: string }) {
  useTitle(title);
  return (
    <div className="error-page" style={{ minHeight: '100vh' }}>
      <main className="entrance">
        <Icon name="mark" className="mark" />
        <h1>{title}</h1>
        <p>{text}</p>
        <p>
          <Link className="button" to="/">
            Revenir à l'accueil
          </Link>
        </p>
      </main>
    </div>
  );
}

export const NotFound = () => <Refusal title="Page introuvable" text="Cette adresse n'existe pas." />;
