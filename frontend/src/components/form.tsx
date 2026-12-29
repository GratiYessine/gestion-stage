import { useState, type FormEvent, type ReactNode } from 'react';
import { Link } from 'react-router';
import { ApiError } from '../api/client';
import type { FormValues } from '../api/types';
import { Icon } from './ui';

/** Rules that concern several values are shown under the field to correct. */
const FIELD_OF_RULE: Record<string, string> = {
  endDateAfterStartDate: 'endDate',
  confirmationIdentical: 'confirmation',
  newPasswordShortEnough: 'newPassword',
};

export interface FormState {
  values: Record<string, string>;
  set: (name: string, value: string) => void;
  errors: Record<string, string[]>;
  /** Why the whole form was refused. */
  problem: string | null;
  sending: boolean;
  submit: (event: FormEvent) => void;
}

/**
 * What the user types, then the reasons given by the API if it refuses. The rules
 * themselves are only on the server: the browser checks what HTML can, no more.
 */
export function useForm(initial: FormValues, send: (values: FormValues) => Promise<void>): FormState {
  const [values, setValues] = useState<Record<string, string>>(() =>
    Object.fromEntries(Object.entries(initial).map(([name, value]) => [name, value === null ? '' : String(value)])),
  );
  const [errors, setErrors] = useState<Record<string, string[]>>({});
  const [problem, setProblem] = useState<string | null>(null);
  const [sending, setSending] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault();
    if (sending) {
      return;
    }
    setSending(true);
    setErrors({});
    setProblem(null);
    try {
      await send(Object.fromEntries(Object.entries(values).map(([name, value]) => [name, value === '' ? null : value])));
    } catch (error) {
      if (!(error instanceof ApiError)) {
        throw error;
      }
      const reasons: Record<string, string[]> = {};
      for (const [name, texts] of Object.entries(error.fields)) {
        const field = FIELD_OF_RULE[name] ?? name;
        reasons[field] = [...(reasons[field] ?? []), ...texts];
      }
      setErrors(reasons);
      setProblem(error.message);
    } finally {
      setSending(false);
    }
  }

  return {
    values,
    set: (name, value) => setValues((current) => ({ ...current, [name]: value })),
    errors,
    problem,
    sending,
    submit,
  };
}

interface FieldProps {
  form: FormState;
  name: string;
  label: string;
  required?: boolean;
  max?: number;
  hint?: string;
}

function describe({ form, name, hint }: FieldProps) {
  const refused = form.errors[name] !== undefined;
  return {
    id: name,
    name,
    value: form.values[name] ?? '',
    'aria-invalid': refused || undefined,
    'aria-describedby': refused ? `${name}-error` : hint ? `${name}-hint` : undefined,
  };
}

function Wrapper({ wide, children, ...field }: FieldProps & { wide?: boolean; children: ReactNode }) {
  const { form, name, label, required, hint } = field;
  const reasons = form.errors[name];
  return (
    <div className={wide ? 'field is-wide' : 'field'}>
      <label htmlFor={name}>
        {label}
        {!required && ' (facultatif)'}
      </label>
      {children}
      {hint && (
        <p className="hint" id={`${name}-hint`}>
          {hint}
        </p>
      )}
      {reasons && (
        <p className="field-error" id={`${name}-error`}>
          {reasons.join(' ')}
        </p>
      )}
    </div>
  );
}

export function Field({ type = 'text', wide, autoComplete, min, maxValue, ...field }: FieldProps & {
  type?: string;
  wide?: boolean;
  autoComplete?: string;
  min?: number;
  maxValue?: number;
}) {
  return (
    <Wrapper {...field} wide={wide}>
      <input
        {...describe(field)}
        type={type}
        required={field.required}
        maxLength={field.max}
        min={min}
        max={maxValue}
        autoComplete={autoComplete}
        onChange={(event) => field.form.set(field.name, event.target.value)}
      />
    </Wrapper>
  );
}

export function Area(field: FieldProps) {
  return (
    <Wrapper {...field} wide>
      <textarea
        {...describe(field)}
        rows={6}
        required={field.required}
        maxLength={field.max}
        onChange={(event) => field.form.set(field.name, event.target.value)}
      />
    </Wrapper>
  );
}

export function Choice({ empty, options, ...field }: FieldProps & {
  /** Text of the choice without value. */
  empty: string;
  options: { value: number; label: string }[];
}) {
  return (
    <Wrapper {...field}>
      <select
        {...describe(field)}
        required={field.required}
        onChange={(event) => field.form.set(field.name, event.target.value)}
      >
        <option value="">{empty}</option>
        {options.map((option) => (
          <option key={option.value} value={option.value}>
            {option.label}
          </option>
        ))}
      </select>
    </Wrapper>
  );
}

/** Password field: the user can read what they type. */
export function Secret({ autoComplete, ...field }: FieldProps & { autoComplete: string }) {
  const [visible, setVisible] = useState(false);
  const action = visible ? 'Masquer' : 'Afficher';
  return (
    <Wrapper {...field} required>
      <div className="reveal">
        <input
          {...describe(field)}
          // Hidden again while sending, so that the browser does not keep the text
          type={visible && !field.form.sending ? 'text' : 'password'}
          required
          autoComplete={autoComplete}
          onChange={(event) => field.form.set(field.name, event.target.value)}
        />
        <button type="button" aria-label={`${action} : ${field.label}`} onClick={() => setVisible(!visible)}>
          {action}
        </button>
      </div>
    </Wrapper>
  );
}

/** Why the form was refused, announced by screen readers. */
export function Problem({ form }: { form: FormState }) {
  return (
    form.problem && (
      <div className="notice is-critical is-wide" role="alert">
        <Icon name="alert" />
        <p>{form.problem}</p>
      </div>
    )
  );
}

export function Buttons({ form, label, back }: { form: FormState; label: string; back: string }) {
  return (
    <div className="form-buttons is-wide">
      <button className="button" type="submit" disabled={form.sending}>
        {label}
      </button>
      <Link className="button is-quiet" to={back}>
        Abandonner
      </Link>
    </div>
  );
}
