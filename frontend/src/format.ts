/**
 * The API sends dates without time zone, already in the local time of the university.
 * A date alone would be read as midnight in London, so its hour is always given.
 */
const read = (value: string) => new Date(value.includes('T') ? value : `${value}T00:00`);

const formatter = (options: Intl.DateTimeFormatOptions) => {
  const format = new Intl.DateTimeFormat('fr-FR', options);
  return (value: string) => format.format(read(value));
};

/** 08/12/2026 */
export const shortDate = formatter({ day: '2-digit', month: '2-digit', year: 'numeric' });

/** 8 décembre 2026 */
export const longDate = formatter({ day: 'numeric', month: 'long', year: 'numeric' });

/** mardi 8 décembre 2026 */
export const fullDate = formatter({ weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });

/** mardi 8 décembre */
export const dayAndMonth = formatter({ weekday: 'long', day: 'numeric', month: 'long' });

/** 14:30 */
export const time = formatter({ hour: '2-digit', minute: '2-digit' });

export const dayNumber = formatter({ day: 'numeric' });

/** déc. */
export const shortMonth = formatter({ month: 'short' });

export function fileSize(bytes: number) {
  const kilo = 1024;
  return bytes < kilo * kilo
    ? `${Math.max(1, Math.round(bytes / kilo))} Ko`
    : `${(bytes / kilo / kilo).toFixed(1).replace('.', ',')} Mo`;
}

/** First letters of the first two names. */
export function initials(name: string) {
  return name
    .split(' ')
    .slice(0, 2)
    .map((part) => part.charAt(0))
    .join('');
}
