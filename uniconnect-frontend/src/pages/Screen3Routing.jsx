import { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { LifeBuoy, ClipboardList } from 'lucide-react';
import AppointmentCard from '../components/AppointmentCard.jsx';
import ProgressIndicator from '../components/ProgressIndicator.jsx';
import { useCase } from '../context/CaseContext.jsx';
import { reserveAppointments } from '../services/appointmentService.js';
import { getRoutingPlan } from '../services/routingService.js';
import { getErrorMessage } from '../services/api.js';

// Opens the SOS modal that lives in the header. See SOSButton.jsx for the listener.
function openSos() {
  window.dispatchEvent(new CustomEvent('uniconnect:open-sos'));
}

export default function Screen3Routing() {
  const navigate = useNavigate();
  const { caseId, accessToken, setAppointments } = useCase();

  const [plan, setPlan] = useState(null);
  const [loadError, setLoadError] = useState(null); // { message, needsTriage }
  const [selected, setSelected] = useState({}); // { PRIMARY: 'SLOT0007', SECONDARY: 'SLOT0012' }
  const [reserving, setReserving] = useState(false);
  const [reserveError, setReserveError] = useState('');

  const loadPlan = useCallback(async () => {
    try {
      const data = await getRoutingPlan({ caseId, accessToken });
      setPlan(data);
      setLoadError(null);
      return data;
    } catch (err) {
      // 409 means the triage questions were not finished.
      setLoadError({ message: getErrorMessage(err), needsTriage: err.response?.status === 409 });
      return null;
    }
  }, [caseId, accessToken]);

  useEffect(() => {
    loadPlan();
  }, [loadPlan]);

  const departments = plan?.departments ?? [];
  const alreadyHeld = departments.filter((d) => d.reservation).map((d) => d.reservation);
  const chosenRoles = Object.keys(selected).filter((role) => selected[role]);
  const allReserved = departments.length > 0 && alreadyHeld.length === departments.length;

  function chooseSlot(role, slotId) {
    setReserveError('');
    setSelected((prev) => ({ ...prev, [role]: slotId }));
  }

  function goToTracker(reservations) {
    setAppointments(reservations);
    navigate('/tracker');
  }

  async function handleReserve() {
    setReserving(true);
    setReserveError('');
    try {
      const result = await reserveAppointments({
        caseId,
        accessToken,
        selectedSlots: chosenRoles.map((role) => ({ slotId: selected[role], needRole: role.toLowerCase() })),
      });
      goToTracker([...alreadyHeld, ...result.appointments]);
    } catch (err) {
      setReserveError(getErrorMessage(err));
      // After a conflict, reload so taken times disappear, and clear the picks that no longer exist.
      const fresh = await loadPlan();
      if (fresh) {
        setSelected((prev) => {
          const next = {};
          for (const role of Object.keys(prev)) {
            const dept = fresh.departments.find((d) => d.needRole === role);
            if (dept && dept.slots.some((s) => s.slotId === prev[role])) next[role] = prev[role];
          }
          return next;
        });
      }
      setReserving(false);
    }
  }

  return (
    <div className="screen">
      <ProgressIndicator currentStep={2} />

      <header className="case-header">
        <div>
          <p className="eyebrow">Your next step</p>
          <h1 className="check-in-title">Where to go for support</h1>
        </div>
        <span className="case-badge">Case <strong>{caseId}</strong></span>
      </header>

      {loadError && (
        <section className="panel">
          <p className="error-text" role="alert">{loadError.message}</p>
          <button
            type="button"
            className="btn-secondary"
            onClick={() => (loadError.needsTriage ? navigate('/triage') : loadPlan())}
          >
            {loadError.needsTriage ? 'Back to the questions' : 'Try again'}
          </button>
        </section>
      )}

      {!loadError && !plan && <p className="check-in-help">Finding the right teams…</p>}

      {/* Path 1: urgent. Guidance first. Standard booking is not offered as a substitute. */}
      {plan?.path === 'URGENT' && (
        <section className="alert-banner" role="alert">
          <div className="alert-head">
            <LifeBuoy size={22} aria-hidden="true" />
            <h2>{plan.onCallGuidance.headline}</h2>
          </div>
          <p>{plan.onCallGuidance.message}</p>
          {plan.onCallGuidance.contact && <p className="oncall-contact">{plan.onCallGuidance.contact}</p>}
          <ul>
            {plan.onCallGuidance.steps.map((step) => (
              <li key={step}>{step}</li>
            ))}
          </ul>
          <div className="continue-bar">
            <button type="button" className="sos-button" onClick={openSos}>SOS · Get help now</button>
            <button type="button" className="btn-secondary" onClick={() => goToTracker([])}>
              Continue to Case Tracker
            </button>
          </div>
        </section>
      )}

      {/* Path 2: no clear match. Never blocks the student. */}
      {plan?.path === 'NEEDS_REVIEW' && (
        <section className="panel review-card">
          <div className="alert-head review-head">
            <ClipboardList size={22} aria-hidden="true" />
            <h2>Needs Review</h2>
          </div>
          <p className="check-in-help">{plan.message}</p>
          {plan.triageExplanation && <p className="summary-explanation">{plan.triageExplanation}</p>}
          <div className="continue-bar">
            <button type="button" className="btn-secondary" onClick={() => navigate('/triage')}>
              Change my answers
            </button>
            <button type="button" className="btn-primary" onClick={() => goToTracker([])}>
              Continue to Case Tracker
            </button>
          </div>
        </section>
      )}

      {/* Path 3: one or two recommended departments with open times. */}
      {plan?.path === 'STANDARD' && (
        <>
          <p className="check-in-help">{plan.message}</p>
          <div className="dept-grid">
            {departments.map((item) => (
              <AppointmentCard
                key={item.needRole}
                item={item}
                selectedSlotId={selected[item.needRole] ?? null}
                onSelect={(slotId) => chooseSlot(item.needRole, slotId)}
                disabled={reserving}
              />
            ))}
          </div>

          <div className="continue-bar">
            <button type="button" className="btn-secondary" disabled={reserving} onClick={() => goToTracker(alreadyHeld)}>
              {allReserved ? 'Continue to Case Tracker' : 'Skip booking for now'}
            </button>
            {!allReserved && (
              <button
                type="button"
                className="btn-primary"
                disabled={chosenRoles.length === 0 || reserving}
                onClick={handleReserve}
              >
                {reserving ? 'Reserving…' : 'Reserve Appointments & Continue'}
              </button>
            )}
          </div>
          {reserveError && <p className="error-text" role="alert">{reserveError}</p>}
        </>
      )}
    </div>
  );
}
