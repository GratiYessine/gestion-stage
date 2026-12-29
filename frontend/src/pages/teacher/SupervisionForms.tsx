import type { ReactNode } from 'react';
import { Link, useParams } from 'react-router';
import { api } from '../../api/client';
import type { FormValues, Internship } from '../../api/types';
import { useApi } from '../../api/useApi';
import { Area, Buttons, Field, Problem, useForm, type FormState } from '../../components/form';
import { Loaded, PageHead } from '../../components/ui';
import * as labels from '../../labels';
import { useNotices } from '../../notices';

/** Reads the internship of the address, needed by every form of the teacher. */
function useSupervised() {
  const { id, itemId } = useParams();
  const source = `/api/teacher/internships/${id}`;
  return { base: `/enseignant/stages/${id}`, source, itemId, request: useApi<Internship>(source) };
}

function Frame({ form, internship, back, title, subtitle, button, children }: {
  form: FormState;
  internship: Internship;
  back: string;
  title: string;
  subtitle: string;
  button: string;
  children: ReactNode;
}) {
  return (
    <>
      <PageHead title={title} subtitle={subtitle} trail={<Link to={back}>{internship.summary.studentName}</Link>} />
      <section className="card">
        <form className="form" onSubmit={form.submit}>
          <Problem form={form} />
          {children}
          <Buttons form={form} label={button} back={back} />
        </form>
      </section>
    </>
  );
}

interface FormProps {
  internship: Internship;
  base: string;
  source: string;
  itemId?: string;
  initial: FormValues;
}

function StepForm({ internship, base, source, itemId, initial }: FormProps) {
  const { leave } = useNotices();
  const form = useForm(initial, async (values) => {
    if (itemId) {
      await api.put(`${source}/steps/${itemId}`, values);
    } else {
      await api.post(`${source}/steps`, values);
    }
    leave(base, itemId ? 'Étape modifiée.' : 'Étape ajoutée.');
  });
  return (
    <Frame
      form={form}
      internship={internship}
      back={base}
      title={itemId ? 'Modifier une étape' : 'Ajouter une étape'}
      subtitle={internship.summary.title}
      button={itemId ? 'Enregistrer' : 'Ajouter l’étape'}
    >
      <Field form={form} name="title" label="Intitulé" max={200} required />
      <Field form={form} name="dueDate" label="Échéance" type="date" />
    </Frame>
  );
}

function MeetingForm({ internship, base, source, itemId, initial }: FormProps) {
  const { leave } = useNotices();
  const back = `${base}?onglet=reunions`;
  const form = useForm(initial, async (values) => {
    if (itemId) {
      await api.put(`${source}/meetings/${itemId}`, values);
    } else {
      await api.post(`${source}/meetings`, values);
    }
    leave(back, itemId ? 'Réunion modifiée.' : 'Réunion planifiée.');
  });
  return (
    <Frame
      form={form}
      internship={internship}
      back={back}
      title={itemId ? 'Modifier la réunion' : 'Planifier une réunion'}
      subtitle={internship.summary.title}
      button={itemId ? 'Enregistrer' : 'Planifier la réunion'}
    >
      <Field form={form} name="scheduledAt" label="Date et heure" type="datetime-local" required />
      <Field form={form} name="location" label="Lieu ou visioconférence" max={255} required />
      <Field form={form} name="agenda" label="Objet" max={500} wide required />
    </Frame>
  );
}

/** The same page adds a step or a meeting, or changes it when the address names one. */
export function StepPage() {
  const { base, source, itemId, request } = useSupervised();
  return (
    <Loaded request={request}>
      {(internship) =>
        itemId ? (
          <Existing url={`${source}/steps/${itemId}`}>
            {(initial) => <StepForm {...{ internship, base, source, itemId, initial }} />}
          </Existing>
        ) : (
          <StepForm {...{ internship, base, source }} initial={{ title: null, dueDate: null }} />
        )
      }
    </Loaded>
  );
}

export function MeetingPage() {
  const { base, source, itemId, request } = useSupervised();
  return (
    <Loaded request={request}>
      {(internship) =>
        itemId ? (
          <Existing url={`${source}/meetings/${itemId}`}>
            {(initial) => <MeetingForm {...{ internship, base, source, itemId, initial }} />}
          </Existing>
        ) : (
          <MeetingForm
            {...{ internship, base, source }}
            initial={{ scheduledAt: null, location: null, agenda: null }}
          />
        )
      }
    </Loaded>
  );
}

function Existing({ url, children }: { url: string; children: (initial: FormValues) => ReactNode }) {
  return <Loaded request={useApi<FormValues>(url)}>{children}</Loaded>;
}

export function ReportPage() {
  const { base, source, itemId, request } = useSupervised();
  return (
    <Loaded request={request}>
      {(internship) => {
        const meeting = internship.meetings.find(({ id }) => String(id) === itemId);
        return (
          <ReportForm {...{ internship, base, source, itemId }} initial={{ summary: meeting?.summary ?? null }} />
        );
      }}
    </Loaded>
  );
}

function ReportForm({ internship, base, source, itemId, initial }: FormProps) {
  const { leave } = useNotices();
  const back = `${base}?onglet=reunions`;
  const form = useForm(initial, async (values) => {
    await api.put(`${source}/meetings/${itemId}/report`, values);
    leave(back, 'Compte rendu enregistré.');
  });
  return (
    <Frame
      form={form}
      internship={internship}
      back={back}
      title="Compte rendu de réunion"
      subtitle="L’étudiant peut lire ce compte rendu."
      button="Enregistrer le compte rendu"
    >
      <Area form={form} name="summary" label="Compte rendu" max={5000} required />
    </Frame>
  );
}

export function ObservationPage() {
  const { base, source, request } = useSupervised();
  return (
    <Loaded request={request}>
      {(internship) => (
        <ObservationForm {...{ internship, base, source }} initial={{ type: 'OBSERVATION', content: null }} />
      )}
    </Loaded>
  );
}

function ObservationForm({ internship, base, source, initial }: FormProps) {
  const { leave } = useNotices();
  const back = `${base}?onglet=observations`;
  const form = useForm(initial, async (values) => {
    await api.post(`${source}/observations`, values);
    leave(back, 'Remarque ajoutée.');
  });
  return (
    <Frame
      form={form}
      internship={internship}
      back={back}
      title="Ajouter une remarque"
      subtitle="L’étudiant peut lire cette remarque."
      button="Ajouter la remarque"
    >
      <fieldset className="choices is-wide">
        <legend>Type</legend>
        {Object.entries(labels.observationType).map(([type, label]) => (
          <label className="check" key={type}>
            <input
              type="radio"
              name="type"
              value={type}
              checked={form.values.type === type}
              onChange={() => form.set('type', type)}
            />
            <span>{label}</span>
          </label>
        ))}
      </fieldset>
      <Area form={form} name="content" label="Texte" max={5000} required />
    </Frame>
  );
}
