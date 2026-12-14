import { Routes, Route, Navigate } from 'react-router-dom';
import Header from './components/Header.jsx';
import Screen1CheckIn from './pages/Screen1CheckIn.jsx';
import Screen2Triage from './pages/Screen2Triage.jsx';
import Screen3Routing from './pages/Screen3Routing.jsx';
import Screen4Tracker from './pages/Screen4Tracker.jsx';
import Login from './pages/Login.jsx';
import { useCase } from './context/CaseContext.jsx';

// Login and the full Case Tracker are added in Priority 5.
export default function App() {
  const { caseId, triageResult, isAuthenticated } = useCase();

  return (
    <div className="app-shell">
      <Header />
      <main className="app-main">
        <Routes>
          <Route path="/" element={<Screen1CheckIn />} />
          {/* Screen 2 needs a saved case. Without one, send the student back to Screen 1. */}
          <Route path="/triage" element={caseId ? <Screen2Triage /> : <Navigate to="/" replace />} />
          {/* Screen 3 needs a finished triage. Without one, go back a step. */}
          <Route
            path="/routing"
            element={
              caseId && triageResult
                ? <Screen3Routing />
                : <Navigate to={caseId ? '/triage' : '/'} replace />
            }
          />
          <Route path="/login" element={<Login />} />
          {/* The tracker is for signed-in students. Anyone else goes to /login, and any anonymous case in
              this browser stays saved so it can be linked there. */}
          <Route path="/tracker" element={isAuthenticated ? <Screen4Tracker /> : <Navigate to="/login" replace />} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </main>
    </div>
  );
}
