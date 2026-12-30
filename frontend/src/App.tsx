import { useEffect, useState } from 'react';
import { Navigate, Outlet, Route, Routes, useLocation } from 'react-router';
import type { Role } from './api/types';
import { Layout } from './components/Layout';
import { NoticesProvider } from './notices';
import { ForgottenPasswordPage, LoginPage } from './pages/Entry';
import { PasswordPage } from './pages/PasswordPage';
import { NotFound, Refusal } from './pages/Refusal';
import { AdminDashboard } from './pages/admin/AdminDashboard';
import { CompanyList, StudentList, TeacherList } from './pages/admin/Directory';
import { COMPANY, EditAccount, EditCompany, NewEntry, STUDENT, TEACHER } from './pages/admin/DirectoryForms';
import { AdminInternship, EditInternship, InternshipList, NewInternship } from './pages/admin/Internships';
import { EditDeliverable, MyInternship, NewDeliverable, ProgressPage } from './pages/student/Student';
import { MeetingPage, ObservationPage, ReportPage, StepPage } from './pages/teacher/SupervisionForms';
import { MyMeetings, MyStudents, TeacherDashboard, TeacherInternship } from './pages/teacher/Teacher';
import { homes, SessionProvider, useSession } from './session';

/** Same addresses as the server-rendered pages. */
export function App() {
  return (
    <SessionProvider>
      <NoticesProvider>
        <Routes>
          <Route path="/connexion" element={<LoginPage />} />
          <Route path="/mot-de-passe-oublie" element={<ForgottenPasswordPage />} />
          <Route element={<LoggedIn />}>
            <Route path="/" element={<Home />} />
            <Route element={<Layout />}>
              <Route path="/mot-de-passe" element={<PasswordPage />} />
            </Route>
            <Route path="/admin" element={<Space role="ADMIN" />}>
              <Route index element={<AdminDashboard />} />
              <Route path="stages" element={<InternshipList />} />
              <Route path="stages/nouveau" element={<NewInternship />} />
              <Route path="stages/:id" element={<AdminInternship />} />
              <Route path="stages/:id/modifier" element={<EditInternship />} />
              <Route path="etudiants" element={<StudentList />} />
              <Route path="etudiants/nouveau" element={<NewEntry kind={STUDENT} />} />
              <Route path="etudiants/:id" element={<EditAccount kind={STUDENT} />} />
              <Route path="enseignants" element={<TeacherList />} />
              <Route path="enseignants/nouveau" element={<NewEntry kind={TEACHER} />} />
              <Route path="enseignants/:id" element={<EditAccount kind={TEACHER} />} />
              <Route path="entreprises" element={<CompanyList />} />
              <Route path="entreprises/nouveau" element={<NewEntry kind={COMPANY} />} />
              <Route path="entreprises/:id" element={<EditCompany />} />
            </Route>
            <Route path="/enseignant" element={<Space role="TEACHER" />}>
              <Route index element={<TeacherDashboard />} />
              <Route path="etudiants" element={<MyStudents />} />
              <Route path="reunions" element={<MyMeetings />} />
              <Route path="stages/:id" element={<TeacherInternship />} />
              <Route path="stages/:id/etapes/nouveau" element={<StepPage />} />
              <Route path="stages/:id/etapes/:itemId" element={<StepPage />} />
              <Route path="stages/:id/reunions/nouveau" element={<MeetingPage />} />
              <Route path="stages/:id/reunions/:itemId" element={<MeetingPage />} />
              <Route path="stages/:id/reunions/:itemId/compte-rendu" element={<ReportPage />} />
              <Route path="stages/:id/observations/nouveau" element={<ObservationPage />} />
            </Route>
            <Route path="/etudiant" element={<Space role="STUDENT" />}>
              <Route index element={<MyInternship />} />
              <Route path="etapes/:id" element={<ProgressPage />} />
              <Route path="livrables/nouveau" element={<NewDeliverable />} />
              <Route path="livrables/:id" element={<EditDeliverable />} />
            </Route>
            <Route path="*" element={<NotFound />} />
          </Route>
        </Routes>
      </NoticesProvider>
    </SessionProvider>
  );
}

/** Without login, leads to the login page, which then leads back here. */
function LoggedIn() {
  const { user } = useSession();
  const { pathname, search } = useLocation();
  if (user === undefined) {
    return <Waiting />;
  }
  if (user === null) {
    return <Navigate to="/connexion" replace state={{ from: pathname + search }} />;
  }
  if (user.passwordTemporary && pathname !== '/mot-de-passe') {
    return <Navigate to="/mot-de-passe" replace />;
  }
  return <Outlet />;
}

/**
 * The server answers at once, unless it sleeps: the free hosting of the demonstration
 * stops it when nobody uses it.
 */
function Waiting() {
  const [slow, setSlow] = useState(false);
  useEffect(() => {
    const timer = setTimeout(() => setSlow(true), 2_000);
    return () => clearTimeout(timer);
  }, []);
  return (
    <p className="waiting" role="status">
      {slow && 'Le serveur démarre. La première page peut prendre une à deux minutes.'}
    </p>
  );
}

function Home() {
  const { user } = useSession();
  return user && <Navigate to={homes[user.role]} replace />;
}

/** Only hides the pages of the other roles. What protects the data is the API. */
function Space({ role }: { role: Role }) {
  const { user } = useSession();
  return user?.role === role ? (
    <Layout />
  ) : (
    <Refusal title="Accès refusé" text="Cette page ne fait pas partie de votre espace." />
  );
}
