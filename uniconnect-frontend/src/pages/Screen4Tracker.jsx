import { useCallback, useEffect, useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { CalendarCheck, LifeBuoy, LogOut, Mail, MapPin } from 'lucide-react';
import ActionKit from '../components/ActionKit.jsx';
import ContextCapsule from '../components/ContextCapsule.jsx';
import ProgressIndicator from '../components/ProgressIndicator.jsx';
import ResolutionCard from '../components/ResolutionCard.jsx';
import { useCase } from '../context/CaseContext.jsx';
import { completeAppointment, confirmAppointment } from '../services/appointmentService.js';
import { claimCase, getMyCases, updateCaseNote } from '../services/caseService.js';
import { simulate24h } from '../services/resolutionService.js';
import { getErrorMessage } from '../services/api.js';
import { formatSlotDate } from '../utils/dates.js';

// Opens the SOS modal that lives in the header. See SOSButton.jsx for the listener.
function openSos() {
  window.dispatchEvent(new CustomEvent('uniconnect:open-sos'));
}

const STATUS_LABELS = { RESERVED: 'Reserved', CONFIRMED: 'Confirmed', COMPLETED: 'Completed', CANCELLED: 'Cancelled' };
const ROLE_LABELS = { PRIMARY: 'Primary need', SECONDARY: 'Secondary need' };

/**
 * One appointment on the timeline. Reserved ones get Confirm. Confirmed ones get the demo "Mark Completed" control.
 * Completed ones get the demo "+24h" control once every appointment on the case is completed.
 */
function AppointmentItem({ appointment, onUpdated, canSimulate, onSimulate }) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  async function run(action) {
    setBusy(true);
    setError('');
    try {
      await action();
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setBusy(false);
    }
  }

  const handleConfirm = () => run(async () => onUpdated(await confirmAppointment(appointment.appointmentId)));
  const handleComplete = () => run(async () => onUpdated(await completeAppointment(appointment.appointmentId)));
  const handleSimulate = () => run(onSimulate);

  const { department } = appointment;
  return (
    <li className="timeline-item">
      <span className={`timeline-dot status-${appointment.status.toLowerCase()}`} aria-hidden="true" />
      <div className="timeline-card">
        <div className="dept-head">
          <strong>{department.name}</strong>
          <span className={`pill status-pill status-${appointment.status.toLowerCase()}`}>
            {STATUS_LABELS[appointment.status] ?? appointment.status}
          </span>
        </div>
        <p className="dept-need">
          {ROLE_LABELS[appointment.needRole] ?? appointment.needRole} · {appointment.appointmentId}
        </p>
        <p className="timeline-when">
          <CalendarCheck size={15} aria-hidden="true" /> {formatSlotDate(appointment.date)}, {appointment.timeWindow}
        </p>
        <ul className="dept-meta">
          {department.location && <li><MapPin size={14} aria-hidden="true" /> {department.location}</li>}
          {department.contactEmail && (
            <li><Mail size={14} aria-hidden="true" /> <a href={`mailto:${department.contactEmail}`}>{department.contactEmail}</a></li>
          )}
        </ul>
        {appointment.status === 'RESERVED' && (
          <button type="button" className="btn-primary" disabled={busy} onClick={handleConfirm}>
            {busy ? 'Confirming…' : 'Confirm Appointment'}
          </button>
        )}
        {appointment.status === 'CONFIRMED' && (
          <div className="demo-controls">
            <span className="demo-label">Demo</span>
            <button type="button" className="btn-secondary" disabled={busy} onClick={handleComplete}>
              {busy ? 'Saving…' : 'Mark Completed'}
            </button>
          </div>
        )}
        {appointment.status === 'COMPLETED' && appointment.completedAt && (
          <p className="field-hint">Completed {new Date(appointment.completedAt).toLocaleString()}.</p>
        )}
        {appointment.status === 'COMPLETED' && canSimulate && (
          <div className="demo-controls">
            <span className="demo-label">Demo</span>
            <button type="button" className="btn-secondary" disabled={busy} onClick={handleSimulate}>
              {busy ? 'Saving…' : 'Simulate +24h Elapsed'}
            </button>
          </div>
        )}
        {error && <p className="error-text" role="alert">{error}</p>}
      </div>
    </li>
  );
}

function NoteEditor({ studentCase, onSaved }) {
  const [note, setNote] = useState(studentCase.studentNote ?? '');
  const [state, setState] = useState({ busy: false, error: '', saved: false });

  async function handleSave() {
    setState({ busy: true, error: '', saved: false });
    try {
      const updated = await updateCaseNote(studentCase.caseId, note);
      onSaved(updated.studentNote);
      setState({ busy: false, error: '', saved: true });
    } catch (err) {
      setState({ busy: false, error: getErrorMessage(err), saved: false });
    }
  }

  return (
    <div className="field">
      <label className="field-label" htmlFor={`note-${studentCase.caseId}`}>Note for your case</label>
      <textarea id={`note-${studentCase.caseId}`} className="textarea" rows={2} maxLength={500} value={note}
                onChange={(e) => { setNote(e.target.value); setState((s) => ({ ...s, saved: false })); }}
                placeholder="Anything you want to remember or tell the team." />
      <div className="note-actions">
        <button type="button" className="btn-secondary" disabled={state.busy} onClick={handleSave}>
          {state.busy ? 'Saving…' : 'Save note'}
        </button>
        {state.saved && <span className="field-hint" role="status">Saved.</span>}
        <span className="field-hint">{note.length}/500</span>
      </div>
      {state.error && <p className="error-text" role="alert">{state.error}</p>}
    </div>
  );
}

function CaseCard({ studentCase, student, onChange }) {
  const urgent = studentCase.priorityBadge === 'URGENT_SAME_DAY';
  const appointments = [...studentCase.appointments].sort((a, b) =>
    `${a.date} ${a.timeWindow}`.localeCompare(`${b.date} ${b.timeWindow}`));

  // The +24h demo control is offered once, on the last completed appointment, when every live one is completed.
  const live = appointments.filter((a) => a.status !== 'CANCELLED');
  const allCompleted = live.length > 0 && live.every((a) => a.status === 'COMPLETED');
  const canSimulate = allCompleted && !studentCase.resolutionEligible && !studentCase.resolution;
  const lastLiveId = live[live.length - 1]?.appointmentId;

  return (
    <section className="panel case-card" aria-label={`Case ${studentCase.caseId}`}>
      <div className="case-card-head">
        <span className="case-badge">Case <strong>{studentCase.caseId}</strong></span>
        <span className="pill pill-calm">{studentCase.isAnonymous ? 'Anonymous' : 'Linked to your account'}</span>
        <span className={`pill ${urgent ? 'pill-urgent' : 'pill-calm'}`}>{studentCase.priorityLabel}</span>
      </div>

      {studentCase.urgentEscalation && (
        <div className="alert-banner" role="alert">
          <div className="alert-head"><LifeBuoy size={20} aria-hidden="true" /><h2>This case is marked urgent</h2></div>
          <p>If you need help right now, please reach a person. UniConnect cannot call anyone for you.</p>
          <button type="button" className="sos-button" onClick={openSos}>SOS · Get help now</button>
        </div>
      )}

      <dl className="summary-grid">
        <div><dt>Primary need</dt><dd>{studentCase.primaryNeed?.label ?? 'Not set yet'}</dd></div>
        <div><dt>Secondary need</dt><dd>{studentCase.secondaryNeed?.label ?? 'None'}</dd></div>
      </dl>

      {studentCase.triage && (
        <p className="summary-explanation">
          {studentCase.triage.needsReview && <span className="pill pill-review">Needs Review</span>}{' '}
          {studentCase.triage.explanation}
        </p>
      )}
      {!studentCase.triage && (
        <p className="field-hint">The triage questions have not been answered for this case yet.</p>
      )}

      <h3 className="timeline-title">Appointments</h3>
      {appointments.length === 0 ? (
        <p className="field-hint">No appointments are reserved for this case.</p>
      ) : (
        <ol className="timeline">
          {appointments.map((a) => (
            <AppointmentItem
              key={a.appointmentId}
              appointment={a}
              // Completing an appointment can change resolutionEligible, so reload the whole case from the server.
              onUpdated={() => onChange(null)}
              canSimulate={canSimulate && a.appointmentId === lastLiveId}
              onSimulate={async () => onChange(await simulate24h(studentCase.caseId))}
            />
          ))}
        </ol>
      )}

      <ResolutionCard
        studentCase={studentCase}
        onSubmitted={(resolution) => onChange({
          ...studentCase,
          resolution,
          resolutionEligible: false,
          escalatedToTier2: resolution.escalatedToTier2,
          resolutionStatus: resolution.outcome,
        })}
      />

      <ContextCapsule caseId={studentCase.caseId} />

      {!studentCase.resolution && <ActionKit student={student} studentCase={studentCase} />}

      <NoteEditor studentCase={studentCase} onSaved={(studentNote) => onChange({ ...studentCase, studentNote })} />
    </section>
  );
}

export default function Screen4Tracker() {
  const navigate = useNavigate();
  const location = useLocation();
  const { caseId, accessToken, student, signOut } = useCase();

  const [cases, setCases] = useState(null);
  const [loadError, setLoadError] = useState('');
  const [linking, setLinking] = useState({ busy: false, error: '' });

  const load = useCallback(async () => {
    try {
      setCases(await getMyCases());
      setLoadError('');
    } catch (err) {
      setLoadError(getErrorMessage(err));
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  // A case started in this browser that is not on the account yet. Offer to link it.
  const unlinkedCaseId = cases && caseId && !cases.some((c) => c.caseId === caseId) ? caseId : null;

  async function handleLink() {
    setLinking({ busy: true, error: '' });
    try {
      await claimCase({ caseId: unlinkedCaseId, accessToken });
      await load();
      setLinking({ busy: false, error: '' });
    } catch (err) {
      setLinking({ busy: false, error: getErrorMessage(err) });
    }
  }

  // null means "reload everything from the server", used when one change can affect other fields.
  function replaceCase(updated) {
    if (!updated) {
      load();
      return;
    }
    setCases((prev) => prev.map((c) => (c.caseId === updated.caseId ? updated : c)));
  }

  function handleSignOut() {
    signOut();
    navigate('/', { replace: true });
  }

  // The link attempt made during sign-in. A failed link never blocks sign-in, so say what happened.
  const linkNotice = location.state?.caseLink;

  return (
    <div className="screen">
      <ProgressIndicator currentStep={3} />

      <header className="case-header">
        <div>
          <p className="eyebrow">Case Tracker</p>
          <h1 className="check-in-title">{student ? `${student.name} · ${student.studentId}` : 'Your cases'}</h1>
          {student?.program && (
            <p className="check-in-help">{student.program}{student.year ? `, year ${student.year}` : ''}</p>
          )}
        </div>
        <button type="button" className="btn-secondary" onClick={handleSignOut}>
          <LogOut size={14} aria-hidden="true" style={{ verticalAlign: 'text-bottom' }} /> Sign out
        </button>
      </header>

      {linkNotice && (
        <p className={linkNotice.linked ? 'banner-info' : 'error-text'} role="status">
          {linkNotice.message}
        </p>
      )}

      {unlinkedCaseId && (
        <section className="banner-info" role="status">
          <p>
            Your anonymous case <strong className="case-id">{unlinkedCaseId}</strong> is not on your account yet.
          </p>
          <button type="button" className="btn-primary" disabled={linking.busy} onClick={handleLink}>
            {linking.busy ? 'Linking…' : 'Link this case to my account'}
          </button>
          {linking.error && <span className="error-text" role="alert">{linking.error}</span>}
        </section>
      )}

      {loadError && (
        <section className="panel">
          <p className="error-text" role="alert">{loadError}</p>
          <button type="button" className="btn-secondary" onClick={load}>Try again</button>
        </section>
      )}

      {!loadError && !cases && <p className="check-in-help">Loading your cases…</p>}

      {cases && cases.length === 0 && !unlinkedCaseId && (
        <section className="panel">
          <p className="check-in-help">You have no cases yet. Start one from the first screen.</p>
          <button type="button" className="btn-primary" onClick={() => navigate('/')}>Start a check-in</button>
        </section>
      )}

      {cases && cases.map((c) => (
        <CaseCard key={c.caseId} studentCase={c} student={student} onChange={replaceCase} />
      ))}
    </div>
  );
}
