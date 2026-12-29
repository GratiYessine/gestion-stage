import { useEffect, useRef } from 'react';
import { Link, Outlet, useLocation } from 'react-router';
import type { Role } from '../api/types';
import { useNotices } from '../notices';
import { useSession } from '../session';
import { Avatar, Icon, type IconName } from './ui';

interface Entry {
  to: string;
  icon: IconName;
  label: string;
  /** Other addresses for which this entry is the current one. */
  covers?: string;
}

const SPACES: Record<Role, { name: string; menu: { title: string; entries: Entry[] }[] }> = {
  ADMIN: {
    name: 'Administration pédagogique',
    menu: [
      {
        title: 'Pilotage',
        entries: [
          { to: '/admin', icon: 'dashboard', label: 'Tableau de bord' },
          { to: '/admin/stages', icon: 'internship', label: 'Stages', covers: '/admin/stages/' },
        ],
      },
      {
        title: 'Annuaire',
        entries: [
          { to: '/admin/etudiants', icon: 'student', label: 'Étudiants', covers: '/admin/etudiants/' },
          { to: '/admin/enseignants', icon: 'teacher', label: 'Enseignants', covers: '/admin/enseignants/' },
          { to: '/admin/entreprises', icon: 'company', label: 'Entreprises', covers: '/admin/entreprises/' },
        ],
      },
    ],
  },
  TEACHER: {
    name: 'Espace enseignant',
    menu: [
      {
        title: 'Suivi',
        entries: [
          { to: '/enseignant', icon: 'dashboard', label: 'Tableau de bord' },
          { to: '/enseignant/etudiants', icon: 'student', label: 'Mes étudiants', covers: '/enseignant/stages/' },
          { to: '/enseignant/reunions', icon: 'calendar', label: 'Réunions' },
        ],
      },
    ],
  },
  STUDENT: {
    name: 'Espace étudiant',
    menu: [
      {
        title: 'Mon stage',
        entries: [
          { to: '/etudiant', icon: 'steps', label: 'Étapes', covers: '/etudiant/etapes/' },
          { to: '/etudiant?onglet=reunions', icon: 'calendar', label: 'Réunions' },
          { to: '/etudiant?onglet=observations', icon: 'message', label: 'Observations' },
          { to: '/etudiant?onglet=livrables', icon: 'file', label: 'Livrables', covers: '/etudiant/livrables/' },
        ],
      },
    ],
  },
};

/** The menu, then the page and the result of the last action. */
export function Layout() {
  const { user, logout } = useSession();
  const { notice } = useNotices();
  const { pathname, search, hash } = useLocation();
  const main = useRef<HTMLElement>(null);
  const firstPage = useRef(true);

  // The browser does this on its own between two pages of a server
  useEffect(() => {
    if (firstPage.current) {
      firstPage.current = false;
    } else if (!hash) {
      window.scrollTo(0, 0);
      main.current?.focus({ preventScroll: true });
    }
  }, [pathname, search, hash]);

  if (!user) {
    return null;
  }
  const space = SPACES[user.role];
  // A filter in the address of a list does not change the current entry
  const address = user.role === 'STUDENT' ? pathname + search : pathname;
  const isCurrent = ({ to, covers }: Entry) => address === to || (covers !== undefined && pathname.startsWith(covers));

  return (
    <>
      <a className="skip-link" href="#contenu">
        Aller au contenu
      </a>
      <div className="shell">
        <header className="sidebar">
          <Link className="brand" to="/">
            <Icon name="mark" className="mark" />
            <span>
              Gestion des stages <small>{space.name}</small>
            </span>
          </Link>
          {/* With a temporary password, every page leads back to its replacement */}
          {!user.passwordTemporary && (
            <nav className="nav" aria-label="Menu principal">
              {space.menu.map(({ title, entries }) => (
                <div key={title}>
                  <p className="nav-title">{title}</p>
                  <ul>
                    {entries.map((entry) => (
                      <li key={entry.to}>
                        <Link to={entry.to} aria-current={isCurrent(entry) ? 'page' : undefined}>
                          <Icon name={entry.icon} />
                          <span>{entry.label}</span>
                        </Link>
                      </li>
                    ))}
                  </ul>
                </div>
              ))}
            </nav>
          )}
          <div className="sidebar-foot">
            <p className="person">
              <Avatar name={user.name} />
              <span className="account-name">{user.name}</span>
            </p>
            {!user.passwordTemporary && (
              <Link to="/mot-de-passe" aria-current={pathname === '/mot-de-passe' ? 'page' : undefined}>
                <Icon name="key" />
                <span>Mot de passe</span>
              </Link>
            )}
            <LogoutButton run={logout} />
          </div>
        </header>
        <div>
          {notice && (
            <div className={`notice is-${notice.tone}`} role={notice.tone === 'good' ? 'status' : 'alert'}>
              <Icon name={notice.tone === 'good' ? 'check' : 'alert'} />
              <p>{notice.text}</p>
            </div>
          )}
          <main id="contenu" className="content" ref={main} tabIndex={-1} style={{ outline: 'none' }}>
            <Outlet />
          </main>
        </div>
      </div>
    </>
  );
}

function LogoutButton({ run }: { run: () => Promise<void> }) {
  const { show } = useNotices();
  return (
    <button
      className="link-button"
      type="button"
      onClick={() => run().catch(() => show("La déconnexion n'a pas abouti. Réessayez.", 'critical'))}
    >
      <Icon name="logout" />
      <span>Se déconnecter</span>
    </button>
  );
}
