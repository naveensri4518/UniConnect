import { useEffect, useRef, useState } from 'react';
import { BookOpen, Building2, Check, Copy, Timer, Wallet } from 'lucide-react';

const GROUNDING_SECONDS = 60;
const GROUNDING_KEY = 'uniconnect.grounding.completedAt';

const GROUNDING_STEPS = [
  'Name 5 things you can see.',
  'Name 4 things you can touch.',
  'Name 3 things you can hear.',
  'Name 2 things you can smell.',
  'Name 1 thing you can taste, then take a slow breath.',
];

/** Five-senses grounding with a 60-second countdown. Completion is remembered in this browser. */
function GroundingExercise() {
  const [secondsLeft, setSecondsLeft] = useState(null); // null = not started
  const [completedAt, setCompletedAt] = useState(() => localStorage.getItem(GROUNDING_KEY));
  const timer = useRef(null);

  useEffect(() => () => clearInterval(timer.current), []);

  useEffect(() => {
    if (secondsLeft === 0) {
      clearInterval(timer.current);
      const now = new Date().toISOString();
      localStorage.setItem(GROUNDING_KEY, now);
      setCompletedAt(now);
    }
  }, [secondsLeft]);

  function start() {
    clearInterval(timer.current);
    setSecondsLeft(GROUNDING_SECONDS);
    timer.current = setInterval(() => setSecondsLeft((s) => (s > 0 ? s - 1 : 0)), 1000);
  }

  const running = secondsLeft !== null && secondsLeft > 0;
  const stepIndex = running
    ? Math.min(GROUNDING_STEPS.length - 1, Math.floor(((GROUNDING_SECONDS - secondsLeft) / GROUNDING_SECONDS) * GROUNDING_STEPS.length))
    : -1;

  return (
    <div className="kit-card tone-lavender">
      <div className="dept-head">
        <strong><Timer size={16} aria-hidden="true" /> 60-Second Grounding</strong>
        {completedAt && <span className="pill pill-calm"><Check size={12} aria-hidden="true" /> Completed</span>}
      </div>
      <p className="field-hint">A short exercise to steady yourself while you wait.</p>
      <div className="grounding-timer" role="timer" aria-live="polite">
        {running ? `${secondsLeft}s` : secondsLeft === 0 ? 'Done. Well done.' : `${GROUNDING_SECONDS}s`}
      </div>
      {running && <p className="grounding-step">{GROUNDING_STEPS[stepIndex]}</p>}
      <button type="button" className="btn-secondary" onClick={start}>
        {running ? 'Restart' : completedAt ? 'Do it again' : 'Start'}
      </button>
    </div>
  );
}

/** A professor extension request built from the case. It never mentions health, counseling, or the reason in detail. */
function buildEmail(student, studentCase) {
  const name = student?.name ?? '[Your name]';
  const id = student?.studentId ?? '[Student ID]';
  return [
    'Subject: Request for a short extension',
    '',
    'Dear Professor [Name],',
    '',
    `I'm writing to ask whether I could have a short extension on [assignment or exam] for [course]. I'm currently `
      + `working with university student support (reference ${studentCase.caseId}) on a matter that is affecting my `
      + `coursework, and I'd be grateful for a few extra days.`,
    '',
    'I can submit by [proposed date]. Please let me know if you need anything from me.',
    '',
    'Thank you for your understanding.',
    '',
    `${name}`,
    `${id}`,
  ].join('\n');
}

function ExtensionEmail({ student, studentCase }) {
  const [text, setText] = useState(() => buildEmail(student, studentCase));
  const [copied, setCopied] = useState(false);

  async function copy() {
    try {
      await navigator.clipboard.writeText(text);
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    } catch {
      setCopied(false);
    }
  }

  return (
    <div className="kit-card tone-sand kit-wide">
      <div className="dept-head">
        <strong>Professor Extension Email</strong>
        <button type="button" className="btn-secondary" onClick={copy}>
          {copied ? <><Check size={14} aria-hidden="true" /> Copied</> : <><Copy size={14} aria-hidden="true" /> Copy</>}
        </button>
      </div>
      <p className="field-hint">
        Edit the parts in [brackets]. It mentions student support but no health or personal details. Share only what
        you are comfortable with.
      </p>
      <textarea className="textarea" rows={12} value={text} onChange={(e) => setText(e.target.value)}
                aria-label="Extension email text" />
    </div>
  );
}

const RESOURCE_CARDS = [
  {
    key: 'academic', title: 'Academic Support', tone: 'sage', Icon: BookOpen,
    show: (needs) => needs.some((n) => ['falling-behind', 'exam-deadline', 'class-access'].includes(n)),
    items: ['Ask Academic Advising about deadline adjustments.', 'Book a study-skills session at the Library.', 'Check your course portal for recorded lectures.'],
  },
  {
    key: 'financial', title: 'Financial Assistance', tone: 'rose', Icon: Wallet,
    show: (needs) => needs.includes('money-fee-stress'),
    items: ['Ask Financial Aid about a fee payment plan.', 'Check the scholarships and emergency fund list.', 'Keep receipts and fee notices together for your meeting.'],
  },
  {
    key: 'campus', title: 'Campus Resources', tone: 'lavender', Icon: Building2,
    show: () => true,
    items: ['Housing office for room and hostel concerns.', 'Food Services for mess quality or hygiene.', 'IT Help Desk for portal or Wi-Fi problems.'],
  },
];

/** Things a student can do while waiting for an appointment. */
export default function ActionKit({ student, studentCase }) {
  const needs = studentCase.selectedNeeds.map((n) => n.id);
  const cards = RESOURCE_CARDS.filter((c) => c.show(needs));

  return (
    <section className="capsule-section" aria-label="While you wait">
      <h3 className="timeline-title">While You Wait</h3>
      <div className="kit-grid">
        <GroundingExercise />
        {cards.map(({ key, title, tone, Icon, items }) => (
          <div key={key} className={`kit-card tone-${tone}`}>
            <strong><Icon size={16} aria-hidden="true" /> {title}</strong>
            <ul className="panel-list">{items.map((item) => <li key={item}>{item}</li>)}</ul>
          </div>
        ))}
        <ExtensionEmail student={student} studentCase={studentCase} />
      </div>
    </section>
  );
}
