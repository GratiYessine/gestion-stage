import { Link } from 'react-router';
import { Icon, type IconName } from './ui';

/** A number of a dashboard, which leads to what it counts. */
export function Figure({ to, icon, value, label, tone = '' }: {
  to: string;
  icon: IconName;
  value: number;
  label: string;
  tone?: string;
}) {
  const content = (
    <>
      <span className="figure-icon">
        <Icon name={icon} />
      </span>
      <span className="figure-value">{value}</span>
      <span className="figure-label">{label}</span>
    </>
  );
  // The browser itself scrolls to a part of the page
  return to.startsWith('#') ? (
    <a className={`figure ${tone}`} href={to}>
      {content}
    </a>
  ) : (
    <Link className={`figure ${tone}`} to={to}>
      {content}
    </Link>
  );
}
