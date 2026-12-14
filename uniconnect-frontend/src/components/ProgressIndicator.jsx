const STEPS = ['Check-in', 'Triage', 'Routing', 'Tracker'];

// currentStep is zero-based: 0 = Check-in, 1 = Triage, 2 = Routing, 3 = Tracker.
export default function ProgressIndicator({ currentStep = 0 }) {
  return (
    <ol className="progress" aria-label="Progress">
      {STEPS.map((label, index) => {
        const state = index < currentStep ? 'done' : index === currentStep ? 'current' : 'todo';
        return (
          <li key={label} className={`progress-step ${state}`} aria-current={state === 'current' ? 'step' : undefined}>
            <span className="progress-dot">{index + 1}</span>
            <span className="progress-label">{label}</span>
          </li>
        );
      })}
    </ol>
  );
}
