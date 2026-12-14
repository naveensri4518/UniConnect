import { useState } from 'react';
import { CheckCircle2, LifeBuoy } from 'lucide-react';
import { submitResolution } from '../services/resolutionService.js';
import { getErrorMessage } from '../services/api.js';

function openSos() {
  window.dispatchEvent(new CustomEvent('uniconnect:open-sos'));
}

/**
 * The post-appointment check-in. Shows the result once submitted, the question once the case is eligible,
 * and nothing before that.
 */
export default function ResolutionCard({ studentCase, onSubmitted }) {
  const [feedback, setFeedback] = useState('');
  const [state, setState] = useState({ busy: false, error: '' });
  const { resolution } = studentCase;

  if (resolution?.outcome === 'RESOLVED') {
    return (
      <div className="banner-info" role="status">
        <CheckCircle2 size={20} aria-hidden="true" />
        <p>You said you got the help you needed, so this case is marked resolved. You can start a new check-in any time.</p>
      </div>
    );
  }

  if (resolution?.outcome === 'STILL_STUCK') {
    const tier2 = resolution.tier2;
    return (
      <div className="alert-banner tier2-card" role="status">
        <div className="alert-head"><LifeBuoy size={20} aria-hidden="true" /><h2>Tier-2 Escalation Active</h2></div>
        <p><span className="pill pill-urgent">Status: {tier2?.status ?? 'ESCALATED'}</span> · {tier2?.coordinatorRole}</p>
        <p>{tier2?.message}</p>
        {tier2?.contact && <p className="oncall-contact">{tier2.contact}</p>}
        {tier2?.nextSteps?.length > 0 && (
          <ul>{tier2.nextSteps.map((step) => <li key={step}>{step}</li>)}</ul>
        )}
        <button type="button" className="sos-button" onClick={openSos}>SOS · Get help now</button>
      </div>
    );
  }

  if (!studentCase.resolutionEligible) return null;

  async function submit(outcome) {
    setState({ busy: true, error: '' });
    try {
      const result = await submitResolution(studentCase.caseId, { outcome, feedback: feedback.trim() || null });
      onSubmitted(result.resolution);
    } catch (err) {
      setState({ busy: false, error: getErrorMessage(err) });
    }
  }

  return (
    <div className="panel resolution-card">
      <p className="eyebrow">Resolution check-in</p>
      <h3 className="step-title">Did you receive the help you needed?</h3>
      <div className="field">
        <label className="field-label" htmlFor={`feedback-${studentCase.caseId}`}>Anything to add? (optional)</label>
        <textarea id={`feedback-${studentCase.caseId}`} className="textarea" rows={2} maxLength={1000}
                  value={feedback} onChange={(e) => setFeedback(e.target.value)}
                  placeholder="What helped, or what is still unresolved." />
      </div>
      <div className="note-actions">
        <button type="button" className="btn-primary" disabled={state.busy} onClick={() => submit('RESOLVED')}>
          Resolved
        </button>
        <button type="button" className="btn-secondary" disabled={state.busy} onClick={() => submit('STILL_STUCK')}>
          Still Stuck
        </button>
      </div>
      <p className="field-hint">You can answer once per case.</p>
      {state.error && <p className="error-text" role="alert">{state.error}</p>}
    </div>
  );
}
