import { Link } from 'react-router';
import type { AttentionItem, InternshipSummary } from '../api/types';
import { shortDate } from '../format';
import * as labels from '../labels';
import { Avatar, Bar, InternshipStatusLabel, Status } from './ui';

export function InternshipTable({ internships, base, withSupervisor }: {
  internships: InternshipSummary[];
  /** Address of the internship pages. */
  base: string;
  withSupervisor?: boolean;
}) {
  return (
    <div className="table-wrap">
      <table>
        <thead>
          <tr>
            <th scope="col">Étudiant</th>
            <th scope="col">Stage</th>
            {withSupervisor && <th scope="col">Encadrant</th>}
            <th scope="col">Période</th>
            <th scope="col">Avancement</th>
            <th scope="col">État</th>
          </tr>
        </thead>
        <tbody>
          {internships.map((internship) => (
            <tr key={internship.id}>
              <td>
                <div className="person">
                  <Avatar name={internship.studentName} />
                  <div>
                    <Link to={`${base}/${internship.id}`}>{internship.studentName}</Link>
                    <span className="sub">{internship.studentNumber}</span>
                  </div>
                </div>
              </td>
              <td>
                <span>{internship.title}</span>
                <span className="sub">{internship.companyName}</span>
              </td>
              {withSupervisor && (
                <td data-label="Encadrant">
                  {internship.supervisorName ?? <span className="muted">Non affecté</span>}
                </td>
              )}
              <td className="period">
                <span>{shortDate(internship.startDate)}</span>
                <span className="sub">au {shortDate(internship.endDate)}</span>
              </td>
              <td>
                <div className="progress">
                  <Bar percent={internship.progressPercent} />
                  <span className="number">{internship.progressPercent} %</span>
                </div>
              </td>
              <td className="status-cell">
                <InternshipStatusLabel status={internship.status} />
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

/** Things that need someone to act. */
export function Attention({ items, base, empty }: { items: AttentionItem[]; base: string; empty: string }) {
  return (
    <section className="card" id="a-traiter">
      <div className="card-head">
        <h2>À traiter</h2>
        <span className="count">{items.length}</span>
      </div>
      {items.length === 0 ? (
        <p className="empty">{empty}</p>
      ) : (
        <ul className="rows">
          {items.map((item) => (
            <li className="with-lead" key={`${item.kind} ${item.internshipId} ${item.detail}`}>
              <Avatar name={item.studentName} />
              <div className="row-top">
                <Link to={`${base}/${item.internshipId}`}>{item.studentName}</Link>
                <Status
                  tone={item.kind === 'STEP_TO_VALIDATE' ? 'is-warning' : 'is-critical'}
                  icon={item.kind === 'STEP_TO_VALIDATE' ? 'clock' : 'alert'}
                  label={labels.attentionKind[item.kind]}
                />
              </div>
              <p className="muted">{item.detail ? `${item.detail}, ${item.companyName}` : item.companyName}</p>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
