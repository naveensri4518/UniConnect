import { useState } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import { ShieldCheck } from 'lucide-react';
import ProgressIndicator from '../components/ProgressIndicator.jsx';
import { useCase } from '../context/CaseContext.jsx';
import { login, register } from '../services/authService.js';
import { getErrorMessage } from '../services/api.js';

// The one-click demo account is seeded by the backend. Its password is public by design, so the button
// can be hidden by setting VITE_ENABLE_DEMO_LOGIN=false (and the accounts removed with SEED_DEMO_STUDENTS=false).
const DEMO_ACCOUNT = { studentId: 'STU2026001', password: 'Demo@1234' };
const DEMO_ENABLED = import.meta.env.VITE_ENABLE_DEMO_LOGIN !== 'false';

const EMPTY_FORM = { studentId: '', password: '', name: '', email: '', program: '', year: '' };

export default function Login() {
  const navigate = useNavigate();
  const { caseId, accessToken, isAuthenticated, signIn } = useCase();

  const [mode, setMode] = useState('signin'); // 'signin' | 'register'
  const [form, setForm] = useState(EMPTY_FORM);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  if (isAuthenticated) return <Navigate to="/tracker" replace />;

  function update(field) {
    return (event) => setForm((prev) => ({ ...prev, [field]: event.target.value }));
  }

  // Signs in and hands the active anonymous case (if any) to the backend so it can be linked.
  async function finish(request) {
    setBusy(true);
    setError('');
    try {
      const data = await request();
      signIn(data);
      navigate('/tracker', { replace: true, state: { caseLink: data.caseLink } });
    } catch (err) {
      setError(getErrorMessage(err));
      setBusy(false);
    }
  }

  function handleSubmit(event) {
    event.preventDefault();
    if (mode === 'signin') {
      finish(() => login({ studentId: form.studentId.trim(), password: form.password, caseId, caseToken: accessToken }));
    } else {
      finish(() =>
        register({
          studentId: form.studentId.trim(),
          name: form.name.trim(),
          email: form.email.trim(),
          password: form.password,
          program: form.program.trim(),
          year: form.year,
          caseId,
          caseToken: accessToken,
        })
      );
    }
  }

  function handleDemo() {
    finish(() => login({ ...DEMO_ACCOUNT, caseId, caseToken: accessToken }));
  }

  const canSubmit =
    form.studentId.trim() && form.password &&
    (mode === 'signin' || (form.name.trim() && form.email.trim() && form.password.length >= 8));

  return (
    <div className="screen">
      <ProgressIndicator currentStep={3} />

      {caseId && (
        <section className="banner-info" role="status">
          <ShieldCheck size={20} aria-hidden="true" />
          <p>
            Your anonymous progress (<strong className="case-id">{caseId}</strong>) is saved. Sign in to claim your
            case and manage appointments.
          </p>
        </section>
      )}

      <section className="panel auth-panel">
        <p className="eyebrow">Student sign-in</p>
        <h1 className="check-in-title">{mode === 'signin' ? 'Welcome back' : 'Create your account'}</h1>

        <div className="auth-tabs" role="tablist" aria-label="Sign in or register">
          <button type="button" role="tab" aria-selected={mode === 'signin'}
                  className={`auth-tab ${mode === 'signin' ? 'active' : ''}`}
                  onClick={() => { setMode('signin'); setError(''); }}>
            Sign in
          </button>
          <button type="button" role="tab" aria-selected={mode === 'register'}
                  className={`auth-tab ${mode === 'register' ? 'active' : ''}`}
                  onClick={() => { setMode('register'); setError(''); }}>
            Register
          </button>
        </div>

        {DEMO_ENABLED && (
          <div className="demo-box">
            <button type="button" className="btn-primary" disabled={busy} onClick={handleDemo}>
              {busy ? 'Signing in…' : `1-Click Demo Student Login (${DEMO_ACCOUNT.studentId})`}
            </button>
            <p className="field-hint">Signs you in as Aarav Sharma, a demo account for trying the app.</p>
          </div>
        )}

        <form className="auth-form" onSubmit={handleSubmit} noValidate>
          <div className="field">
            <label className="field-label" htmlFor="studentId">Student ID</label>
            <input id="studentId" className="input" autoComplete="username" value={form.studentId}
                   onChange={update('studentId')} placeholder="STU2026001" />
          </div>

          {mode === 'register' && (
            <>
              <div className="field">
                <label className="field-label" htmlFor="name">Full name</label>
                <input id="name" className="input" autoComplete="name" value={form.name} onChange={update('name')} />
              </div>
              <div className="field">
                <label className="field-label" htmlFor="email">University email</label>
                <input id="email" type="email" className="input" autoComplete="email" value={form.email}
                       onChange={update('email')} />
              </div>
              <div className="field-row">
                <div className="field">
                  <label className="field-label" htmlFor="program">Program (optional)</label>
                  <input id="program" className="input" value={form.program} onChange={update('program')} />
                </div>
                <div className="field">
                  <label className="field-label" htmlFor="year">Year (optional)</label>
                  <select id="year" className="input" value={form.year} onChange={update('year')}>
                    <option value="">Select</option>
                    {[1, 2, 3, 4, 5, 6].map((y) => <option key={y} value={y}>{y}</option>)}
                  </select>
                </div>
              </div>
            </>
          )}

          <div className="field">
            <label className="field-label" htmlFor="password">Password</label>
            <input id="password" type="password" className="input"
                   autoComplete={mode === 'signin' ? 'current-password' : 'new-password'}
                   value={form.password} onChange={update('password')} />
            {mode === 'register' && <p className="field-hint">At least 8 characters.</p>}
          </div>

          {error && <p className="error-text" role="alert">{error}</p>}

          <button type="submit" className="btn-secondary" disabled={!canSubmit || busy}>
            {busy ? 'Please wait…' : mode === 'signin' ? 'Sign in' : 'Create account'}
          </button>
        </form>
      </section>
    </div>
  );
}
