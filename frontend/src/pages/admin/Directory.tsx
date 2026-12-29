import { Link } from 'react-router';
import type { CompanySummary, StudentSummary, TeacherSummary } from '../../api/types';
import { useApi, type Request } from '../../api/useApi';
import { Avatar, Icon, InternshipStatusLabel, Loaded, PageHead } from '../../components/ui';
import type { ReactNode } from 'react';

/** Frame of the three lists: title, button to add, then the table or why it is empty. */
function List<T>({ title, subtitle, add, request, empty, columns, children }: {
  title: string;
  subtitle: string;
  add: { to: string; label: string };
  request: Request<T[]>;
  empty: string;
  /** A column of numbers starts with "#". */
  columns: string[];
  children: (item: T) => ReactNode;
}) {
  return (
    <>
      <PageHead title={title} subtitle={subtitle}>
        <Link className="button" to={add.to}>
          <Icon name="plus" />
          {add.label}
        </Link>
      </PageHead>
      <Loaded request={request}>
        {(items) => (
          <section className="card table-wrap">
            {items.length === 0 ? (
              <p className="empty">{empty}</p>
            ) : (
              <table>
                <thead>
                  <tr>
                    {columns.map((column) => (
                      <th key={column} scope="col" className={column.startsWith('#') ? 'number' : undefined}>
                        {column.replace('#', '')}
                      </th>
                    ))}
                    <th scope="col">
                      <span className="visually-hidden">Modifier</span>
                    </th>
                  </tr>
                </thead>
                <tbody>{items.map(children)}</tbody>
              </table>
            )}
          </section>
        )}
      </Loaded>
    </>
  );
}

function EditCell({ to, name }: { to: string; name: string }) {
  return (
    <td className="row-link">
      <Link to={to}>
        Modifier<span className="visually-hidden"> {name}</span>
      </Link>
    </td>
  );
}

const Disabled = () => <span className="muted"> (compte désactivé)</span>;

export function StudentList() {
  return (
    <List
      title="Étudiants"
      subtitle="Chaque étudiant avec son stage planifié ou en cours"
      add={{ to: '/admin/etudiants/nouveau', label: 'Ajouter un étudiant' }}
      request={useApi<StudentSummary[]>('/api/admin/students')}
      empty="Aucun étudiant enregistré."
      columns={['Étudiant', 'Filière', 'Stage actuel', 'Encadrant', 'État']}
    >
      {({ id, name, studentNumber, email, program, enabled, internship }) => (
        <tr key={id}>
          <td>
            <div className="person">
              <Avatar name={name} />
              <div>
                <strong>{name}</strong>
                {!enabled && <Disabled />}
                <span className="sub">
                  {studentNumber}, {email}
                </span>
              </div>
            </div>
          </td>
          <td>{program}</td>
          {internship ? (
            <>
              <td>
                <Link to={`/admin/stages/${internship.id}`}>{internship.title}</Link>
                <span className="sub">{internship.companyName}</span>
              </td>
              <td data-label="Encadrant">
                {internship.supervisorName ?? <span className="muted">Non affecté</span>}
              </td>
              <td className="status-cell">
                <InternshipStatusLabel status={internship.status} />
              </td>
            </>
          ) : (
            <td colSpan={3} className="muted">
              Aucun stage actuel
            </td>
          )}
          <EditCell to={`/admin/etudiants/${id}`} name={name} />
        </tr>
      )}
    </List>
  );
}

export function TeacherList() {
  return (
    <List
      title="Enseignants"
      subtitle="Stages planifiés ou en cours suivis par chaque encadrant"
      add={{ to: '/admin/enseignants/nouveau', label: 'Ajouter un enseignant' }}
      request={useApi<TeacherSummary[]>('/api/admin/teachers')}
      empty="Aucun enseignant enregistré."
      columns={['Enseignant', 'Département', '#Stages suivis']}
    >
      {({ id, name, email, department, enabled, currentInternships }) => (
        <tr key={id}>
          <td>
            <div className="person">
              <Avatar name={name} />
              <div>
                <Link to={`/admin/stages?supervisorId=${id}`}>{name}</Link>
                {!enabled && <Disabled />}
                <span className="sub">{email}</span>
              </div>
            </div>
          </td>
          <td>{department}</td>
          <td className="number" data-label="Stages suivis">
            {currentInternships}
          </td>
          <EditCell to={`/admin/enseignants/${id}`} name={name} />
        </tr>
      )}
    </List>
  );
}

export function CompanyList() {
  return (
    <List
      title="Entreprises"
      subtitle="Entreprises d'accueil et nombre de stagiaires"
      add={{ to: '/admin/entreprises/nouveau', label: 'Ajouter une entreprise' }}
      request={useApi<CompanySummary[]>('/api/admin/companies')}
      empty="Aucune entreprise enregistrée."
      columns={['Entreprise', 'Contact', '#Stages actuels', '#Total']}
    >
      {(company) => (
        <tr key={company.id}>
          <td>
            <div className="person">
              <span className="avatar">
                <Icon name="company" />
              </span>
              <div>
                <Link to={`/admin/stages?q=${encodeURIComponent(company.name)}`}>{company.name}</Link>
                <span className="sub">{company.sector}</span>
                <span className="sub">{company.address}</span>
              </div>
            </div>
          </td>
          <td>
            <span>{company.contactName}</span>
            <span className="sub">{company.contactEmail}</span>
            <span className="sub">{company.contactPhone}</span>
          </td>
          <td className="number" data-label="Stages actuels">
            {company.currentInternships}
          </td>
          <td className="number" data-label="Total">
            {company.totalInternships}
          </td>
          <EditCell to={`/admin/entreprises/${company.id}`} name={company.name} />
        </tr>
      )}
    </List>
  );
}
