import { LifeBuoy, ArrowRight } from 'lucide-react';
import { SOURCE_LABELS } from '../data/triageOptions.js';

// Opens the SOS modal that lives in the header. See SOSButton.jsx for the listener.
function openSos() {
  window.dispatchEvent(new CustomEvent('uniconnect:open-sos'));
}

/** The structured result card shown after the assessment. It does not book anything. */
export default function TriageSummary({ result, onContinue, onRetake }) {
  const urgent = result.priorityBadge === 'URGENT_SAME_DAY';

  return (
    <div className="summary-stack">
      {result.urgentEscalation && result.humanSupport && (
        <section className="alert-banner" role="alert">
          <div className="alert-head">
            <LifeBuoy size={22} aria-hidden="true" />
            <h2>{result.humanSupport.headline}</h2>
          </div>
          <p>{result.humanSupport.message}</p>
          <ul>
            {result.humanSupport.steps.map((step) => (
              <li key={step}>{step}</li>
            ))}
          </ul>
          <button type="button" className="sos-button" onClick={openSos}>
            SOS · Get help now
          </button>
        </section>
      )}

      <section className="panel summary-card" aria-labelledby="summary-title">
        <p className="eyebrow">Your triage summary</p>
        <h2 id="summary-title" className="check-in-title">Here is what we understood</h2>

        <dl className="summary-grid">
          <div>
            <dt>Primary need</dt>
            <dd>{result.primaryNeedLabel}</dd>
          </div>
          <div>
            <dt>Secondary need</dt>
            <dd>{result.secondaryNeedLabel ?? 'None'}</dd>
          </div>
          <div>
            <dt>Priority</dt>
            <dd>
              <span className={`pill ${urgent ? 'pill-urgent' : 'pill-calm'}`}>{result.priorityLabel}</span>
            </dd>
          </div>
          <div>
            <dt>Suggested first stop</dt>
            <dd>
              {result.needsReview ? (
                <span className="pill pill-review">Needs Review</span>
              ) : (
                <>
                  {result.primaryDepartment?.name}
                  {result.secondaryDepartment && (
                    <span className="summary-sub"> then {result.secondaryDepartment.name}</span>
                  )}
                </>
              )}
            </dd>
          </div>
        </dl>

        <p className="summary-explanation">{result.explanation}</p>
        <p className="disclaimer">
          {SOURCE_LABELS[result.source] ?? 'Guidance'}. This is a suggestion to help route you. It is not a
          diagnosis or medical advice, and no appointment has been booked.
        </p>

        <div className="continue-bar">
          <button type="button" className="btn-secondary" onClick={onRetake}>
            Change my answers
          </button>
          <button type="button" className="btn-primary" onClick={onContinue}>
            Continue <ArrowRight size={16} aria-hidden="true" style={{ verticalAlign: 'text-bottom' }} />
          </button>
        </div>
      </section>
    </div>
  );
}
