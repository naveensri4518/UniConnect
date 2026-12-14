import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import ProgressIndicator from '../components/ProgressIndicator.jsx';
import TriageSummary from '../components/TriageSummary.jsx';
import { useCase } from '../context/CaseContext.jsx';
import { ISSUE_LABELS, ISSUE_NEEDS } from '../data/issueNeeds.js';
import { DETAILS_MAX_CHARS, SAFETY_OPTIONS, URGENCY_OPTIONS } from '../data/triageOptions.js';
import { getCase } from '../services/caseService.js';
import { assessTriage } from '../services/triageService.js';
import { getErrorMessage } from '../services/api.js';

function Option({ name, value, checked, onChange, tone, children }) {
  return (
    <label className={`option-card ${tone ? `tone-${tone}` : ''} ${checked ? 'selected' : ''}`}>
      <input type="radio" name={name} value={value} checked={checked} onChange={() => onChange(value)} />
      {children}
    </label>
  );
}

export default function Screen2Triage() {
  const navigate = useNavigate();
  const { caseId, accessToken, triageResult, setTriageResult, clearCase } = useCase();

  const [caseData, setCaseData] = useState(null);
  const [loadError, setLoadError] = useState('');

  const [safety, setSafety] = useState(null);
  const [primaryCardId, setPrimaryCardId] = useState(null);
  const [urgency, setUrgency] = useState(null);
  const [details, setDetails] = useState('');
  const [showContext, setShowContext] = useState(false);

  const [submitting, setSubmitting] = useState(false);
  const [submitError, setSubmitError] = useState('');

  useEffect(() => {
    let active = true;
    getCase(caseId, accessToken)
      .then((data) => {
        if (!active) return;
        setCaseData(data);
        // With a single card there is nothing to choose.
        if (data.selectedNeeds.length === 1) setPrimaryCardId(data.selectedNeeds[0]);
      })
      .catch((err) => {
        if (active) setLoadError(getErrorMessage(err));
      });
    return () => {
      active = false;
    };
  }, [caseId, accessToken]);

  const selectedNeeds = caseData?.selectedNeeds ?? [];
  const selectedCards = ISSUE_NEEDS.filter((need) => selectedNeeds.includes(need.id));
  const needsHelp = safety === 'NEED_IMMEDIATE_HELP';
  const contextVisible = selectedNeeds.includes('unsure') || showContext;
  const canSubmit = Boolean(caseData) && !submitting && (needsHelp || (safety === 'SAFE' && primaryCardId && urgency));

  async function handleSubmit(event) {
    event.preventDefault();
    if (!canSubmit) return;
    setSubmitting(true);
    setSubmitError('');
    try {
      const result = await assessTriage({
        caseId,
        accessToken,
        safetyResponse: safety,
        // If the student asked for immediate help, they do not have to answer the rest.
        primaryCardId: primaryCardId ?? selectedNeeds[0],
        additionalDetails: details.trim(),
        urgencyResponse: urgency ?? 'URGENT_SAME_DAY',
      });
      setTriageResult(result);
    } catch (err) {
      setSubmitError(getErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  }

  function startOver() {
    clearCase();
    navigate('/');
  }

  return (
    <div className="screen">
      <ProgressIndicator currentStep={1} />

      <header className="case-header">
        <div>
          <p className="eyebrow">Your assessment</p>
          <h1 className="check-in-title">A few quick questions</h1>
        </div>
        <span className="case-badge">Case <strong>{caseId}</strong></span>
      </header>

      {loadError && (
        <section className="panel">
          <p className="error-text" role="alert">{loadError}</p>
          <button type="button" className="btn-secondary" onClick={startOver}>Start over</button>
        </section>
      )}

      {!loadError && !caseData && <p className="check-in-help">Loading your case…</p>}

      {caseData && (
        <>
          <ul className="chip-row" aria-label="Issues you selected">
            {selectedNeeds.map((id) => (
              <li key={id} className="chip">{ISSUE_LABELS[id] ?? id}</li>
            ))}
          </ul>

          {triageResult ? (
            <TriageSummary
              result={triageResult}
              onContinue={() => navigate('/routing')}
              onRetake={() => setTriageResult(null)}
            />
          ) : (
            <form className="step-stack" onSubmit={handleSubmit} noValidate>
              <p className="disclaimer">
                Your answers may be analyzed by an AI assistant to suggest a team. It does not diagnose, and nothing
                is booked on this screen. Please don't include your name or ID.
              </p>

              {/* Question 1: safety */}
              <section className="step-card" aria-labelledby="q1-title">
                <p className="step-label">Question 1 of 3</p>
                <h2 id="q1-title" className="step-title">Do you feel safe right now?</h2>
                <div className="option-grid two" role="radiogroup" aria-labelledby="q1-title">
                  {SAFETY_OPTIONS.map((option) => (
                    <Option
                      key={option.value}
                      name="safety"
                      value={option.value}
                      checked={safety === option.value}
                      onChange={setSafety}
                    >
                      <span className="option-title">{option.title}</span>
                      <span className="option-desc">{option.description}</span>
                    </Option>
                  ))}
                </div>
              </section>

              {!needsHelp && (
                <>
                  {/* Question 2: primary concern */}
                  <section className="step-card" aria-labelledby="q2-title">
                    <p className="step-label">Question 2 of 3</p>
                    <h2 id="q2-title" className="step-title">Which of these is affecting you most?</h2>
                    <div className="option-grid" role="radiogroup" aria-labelledby="q2-title">
                      {selectedCards.map((need) => (
                        <Option
                          key={need.id}
                          name="primary"
                          value={need.id}
                          tone={need.tone}
                          checked={primaryCardId === need.id}
                          onChange={setPrimaryCardId}
                        >
                          <span className="option-title">{need.title}</span>
                          <span className="option-desc">{need.description}</span>
                        </Option>
                      ))}
                    </div>

                    {contextVisible ? (
                      <div className="field">
                        <label htmlFor="details" className="field-label">
                          {selectedNeeds.includes('unsure') ? 'Tell us a little about what is going on' : 'Anything else we should know? (optional)'}
                        </label>
                        <textarea
                          id="details"
                          className="textarea"
                          rows={4}
                          maxLength={DETAILS_MAX_CHARS}
                          value={details}
                          onChange={(e) => setDetails(e.target.value)}
                          placeholder="A sentence or two is plenty."
                        />
                        <p className="field-hint">
                          {details.length}/{DETAILS_MAX_CHARS}
                          {primaryCardId === 'unsure' && details.trim() === '' &&
                            ' · Without details, we may mark this as Needs Review.'}
                        </p>
                      </div>
                    ) : (
                      <button type="button" className="link-button" onClick={() => setShowContext(true)}>
                        + Add a little context
                      </button>
                    )}
                  </section>

                  {/* Question 3: urgency */}
                  <section className="step-card" aria-labelledby="q3-title">
                    <p className="step-label">Question 3 of 3</p>
                    <h2 id="q3-title" className="step-title">How soon do you need support?</h2>
                    <div className="option-grid three" role="radiogroup" aria-labelledby="q3-title">
                      {URGENCY_OPTIONS.map((option) => (
                        <Option
                          key={option.value}
                          name="urgency"
                          value={option.value}
                          checked={urgency === option.value}
                          onChange={setUrgency}
                        >
                          <span className="option-title">{option.title}</span>
                          <span className={`pill ${option.value === 'URGENT_SAME_DAY' ? 'pill-urgent' : 'pill-calm'}`}>
                            {option.pill}
                          </span>
                          <span className="option-desc">{option.description}</span>
                        </Option>
                      ))}
                    </div>
                  </section>
                </>
              )}

              {needsHelp && (
                <p className="check-in-help">
                  You can skip the other questions. Submit to see where to reach a person right now.
                </p>
              )}

              <div className="continue-bar">
                <button type="button" className="btn-secondary" onClick={startOver}>Start over</button>
                <button type="submit" className="btn-primary" disabled={!canSubmit}>
                  {submitting ? 'Working…' : needsHelp ? 'Show me where to get help' : 'Get my triage summary'}
                </button>
              </div>
              {submitError && <p className="error-text" role="alert">{submitError}</p>}
            </form>
          )}
        </>
      )}
    </div>
  );
}
