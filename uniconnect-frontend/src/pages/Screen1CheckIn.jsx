import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Check, Wallet, BookOpen, Brain, CalendarClock, Home, UtensilsCrossed, Accessibility, Compass } from 'lucide-react';
import ProgressIndicator from '../components/ProgressIndicator.jsx';
import { useCase } from '../context/CaseContext.jsx';
import { ISSUE_NEEDS } from '../data/issueNeeds.js';
import { getHealth } from '../services/healthService.js';
import { createCase } from '../services/caseService.js';
import { getErrorMessage } from '../services/api.js';

const ICONS = {
  'money-fee-stress': Wallet,
  'falling-behind': BookOpen,
  overwhelmed: Brain,
  'exam-deadline': CalendarClock,
  housing: Home,
  'mess-food': UtensilsCrossed,
  'class-access': Accessibility,
  unsure: Compass,
};

function HealthPill() {
  const [state, setState] = useState({ loading: true, ok: false, text: 'Checking support system…', title: undefined });

  useEffect(() => {
    let active = true;
    getHealth()
      .then((data) => {
        if (!active) return;
        const up = data.status === 'UP';
        // Students see plain wording. The database details stay in the title for whoever is running the demo.
        setState({
          loading: false,
          ok: up,
          text: up
            ? 'Support system online'
            : 'Support is temporarily unavailable. You can still use SOS · Get help now.',
          title: up ? `${data.database?.product ?? 'Database'} ${data.database?.version ?? ''} connected` : data.database?.error,
        });
      })
      .catch((err) => {
        if (active) {
          setState({
            loading: false,
            ok: false,
            text: 'Support is temporarily unavailable. You can still use SOS · Get help now.',
            title: getErrorMessage(err),
          });
        }
      });
    return () => {
      active = false;
    };
  }, []);

  return (
    <div className={`health-pill ${state.loading ? 'pending' : state.ok ? 'up' : 'down'}`} role="status" title={state.title}>
      <span className="health-dot" aria-hidden="true" />
      {state.text}
    </div>
  );
}

export default function Screen1CheckIn() {
  const navigate = useNavigate();
  const { selectedNeeds, toggleNeed, startCase } = useCase();
  const [submitting, setSubmitting] = useState(false);
  const [submitError, setSubmitError] = useState('');

  async function handleContinue() {
    setSubmitting(true);
    setSubmitError('');
    try {
      const created = await createCase(selectedNeeds);
      startCase({ caseId: created.caseId, accessToken: created.accessToken });
      navigate('/triage');
    } catch (err) {
      setSubmitError(getErrorMessage(err));
      setSubmitting(false);
    }
  }

  return (
    <div className="screen">
      <ProgressIndicator currentStep={0} />

      <section className="hero">
        <div className="hero-copy">
          <h1 className="hero-title">You don't have to figure it out alone.</h1>
          <p className="hero-sub">No name or Student ID needed to start.</p>
          <a className="cta-pill" href="#check-in">Find support ↓</a>
          <HealthPill />
        </div>
        <div className="hero-cards" aria-hidden="true">
          <div className="micro-card tilt-left">At your pace</div>
          <div className="micro-card tilt-right">Start with what you need</div>
          <div className="micro-card tilt-none">A next step</div>
        </div>
      </section>

      <section className="check-in" id="check-in">
        <p className="eyebrow">Your check-in</p>
        <h2 className="check-in-title">What's on your mind?</h2>
        <p className="check-in-help">Choose one or more cards. You can change your selections before continuing.</p>

        <div className="card-grid">
          {ISSUE_NEEDS.map(({ id, title, description, tone }) => {
            const Icon = ICONS[id];
            const selected = selectedNeeds.includes(id);
            return (
              <button
                key={id}
                type="button"
                className={`need-card tone-${tone} ${selected ? 'selected' : ''}`}
                aria-pressed={selected}
                onClick={() => toggleNeed(id)}
              >
                <Icon className="need-icon" size={28} strokeWidth={1.5} aria-hidden="true" />
                <span className="need-title">{title}</span>
                <span className="need-desc">{description}</span>
                <span className="need-toggle">
                  {selected ? (<><Check size={14} aria-hidden="true" /> Selected</>) : 'Select'}
                </span>
              </button>
            );
          })}
        </div>

        <div className="continue-bar">
          <span className="selected-count">
            {selectedNeeds.length === 0 ? 'Nothing selected yet' : `${selectedNeeds.length} selected`}
          </span>
          <button
            type="button"
            className="btn-primary"
            disabled={selectedNeeds.length === 0 || submitting}
            onClick={handleContinue}
          >
            {submitting ? 'Starting…' : 'Continue'}
          </button>
        </div>
        {submitError && (
          <p className="error-text" role="alert">{submitError}</p>
        )}
      </section>
    </div>
  );
}
