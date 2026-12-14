import { useCallback, useEffect, useState } from 'react';
import { Eye, EyeOff, ShieldCheck } from 'lucide-react';
import { getContext, previewContext, saveContext } from '../services/contextService.js';
import { getErrorMessage } from '../services/api.js';

const WITHHELD_LABELS = {
  HIDDEN: 'Hidden by you',
  CLINICAL_PROTECTED: 'Clinical, protected from this department',
  OTHER_DEPARTMENT: 'Shared with a different department only',
  DEPARTMENT_NOT_ASSIGNED: 'This department is not assigned to your case',
};

/** Lets the student pick a department and see exactly what it would be shown. Reads the saved settings only. */
function PreviewDrawer({ caseId, departments, version }) {
  const [selected, setSelected] = useState(departments[0]?.code ?? null);
  const [state, setState] = useState({ loading: false, error: '', data: null });

  useEffect(() => {
    if (!selected) return undefined;
    let active = true;
    setState({ loading: true, error: '', data: null });
    previewContext(caseId, selected)
      .then((data) => active && setState({ loading: false, error: '', data }))
      .catch((err) => active && setState({ loading: false, error: getErrorMessage(err), data: null }));
    return () => {
      active = false;
    };
  }, [caseId, selected, version]);

  return (
    <details className="preview-drawer">
      <summary>Preview What Each Department Sees</summary>
      <p className="field-hint">This uses your saved settings. Save first to preview a change.</p>
      <div className="auth-tabs" role="tablist" aria-label="Department to preview">
        {departments.map((d) => (
          <button key={d.code} type="button" role="tab" aria-selected={selected === d.code}
                  className={`auth-tab ${selected === d.code ? 'active' : ''}`} onClick={() => setSelected(d.code)}>
            {d.name}{d.isClinical ? ' · clinical' : ''}
          </button>
        ))}
      </div>
      {state.loading && <p className="field-hint">Loading…</p>}
      {state.error && <p className="error-text" role="alert">{state.error}</p>}
      {state.data && (
        <div className="preview-body">
          <p className="field-label">{state.data.department.name} would see:</p>
          {state.data.visibleBullets.length === 0 ? (
            <p className="field-hint">Nothing. No context is shared with this department.</p>
          ) : (
            <ul className="panel-list">{state.data.visibleBullets.map((text) => <li key={text}>{text}</li>)}</ul>
          )}
          {state.data.withheld.length > 0 && (
            <p className="field-hint">
              Held back: {state.data.withheld.length} bullet{state.data.withheld.length > 1 ? 's' : ''} (
              {state.data.withheld.map((w) => WITHHELD_LABELS[w.reason] ?? w.reason).join('; ')}).
            </p>
          )}
        </div>
      )}
    </details>
  );
}

/** The three editable context capsules for one case. */
export default function ContextCapsule({ caseId }) {
  const [context, setContext] = useState(null);
  const [drafts, setDrafts] = useState([]);
  const [state, setState] = useState({ loading: true, saving: false, error: '', saved: false });
  const [version, setVersion] = useState(0); // Bumped on save so the preview reloads.

  const applyContext = useCallback((data) => {
    setContext(data);
    setDrafts(data.bullets.map((b) => ({ ...b, departmentId: b.departmentId ?? '' })));
  }, []);

  useEffect(() => {
    let active = true;
    getContext(caseId)
      .then((data) => {
        if (!active) return;
        applyContext(data);
        setState((s) => ({ ...s, loading: false }));
      })
      .catch((err) => active && setState({ loading: false, saving: false, error: getErrorMessage(err), saved: false }));
    return () => {
      active = false;
    };
  }, [caseId, applyContext]);

  function edit(bulletId, changes) {
    setDrafts((prev) => prev.map((b) => (b.bulletId === bulletId ? { ...b, ...changes } : b)));
    setState((s) => ({ ...s, saved: false, error: '' }));
  }

  async function handleSave() {
    setState((s) => ({ ...s, saving: true, error: '', saved: false }));
    try {
      const saved = await saveContext(caseId, drafts.map((b) => ({
        bulletId: b.bulletId,
        content: b.content,
        isHidden: b.isHidden,
        departmentId: b.departmentId || null,
      })));
      applyContext(saved);
      setVersion((v) => v + 1);
      setState({ loading: false, saving: false, error: '', saved: true });
    } catch (err) {
      setState({ loading: false, saving: false, error: getErrorMessage(err), saved: false });
    }
  }

  if (state.loading) return <p className="field-hint">Loading your context…</p>;
  if (!context) return <p className="error-text" role="alert">{state.error}</p>;
  if (drafts.length === 0) {
    return <p className="field-hint">Your context capsules appear once the triage questions are answered.</p>;
  }

  const departments = context.assignedDepartments;

  return (
    <section className="capsule-section" aria-label="Context capsules">
      <h3 className="timeline-title">Context Capsules</h3>
      <p className="field-hint">
        Short notes a department can read, so you don't have to repeat your story. You choose what each one sees.
      </p>

      <div className="capsule-list">
        {drafts.map((b, index) => (
          <div key={b.bulletId} className={`capsule ${b.isHidden ? 'capsule-hidden' : ''}`}>
            <div className="dept-head">
              <span className="field-label">Capsule {index + 1}</span>
              {b.isClinical && (
                <span className="pill pill-review">
                  <ShieldCheck size={12} aria-hidden="true" /> Clinical · Protected from non-clinical departments
                </span>
              )}
            </div>
            <textarea className="textarea" rows={2} maxLength={300} value={b.content}
                      aria-label={`Capsule ${index + 1} text`}
                      onChange={(e) => edit(b.bulletId, { content: e.target.value })} />
            <div className="capsule-controls">
              <button type="button" className="btn-secondary capsule-toggle" aria-pressed={!b.isHidden}
                      onClick={() => edit(b.bulletId, { isHidden: !b.isHidden })}>
                {b.isHidden ? <><EyeOff size={14} aria-hidden="true" /> Hidden</> : <><Eye size={14} aria-hidden="true" /> Shared</>}
              </button>
              <label className="field-hint capsule-share">
                Share with
                <select className="input" value={b.departmentId} disabled={b.isHidden}
                        onChange={(e) => edit(b.bulletId, { departmentId: e.target.value })}>
                  <option value="">All my assigned departments</option>
                  {departments.map((d) => <option key={d.code} value={d.code}>{d.name} only</option>)}
                </select>
              </label>
            </div>
          </div>
        ))}
      </div>

      <p className="field-hint">
        Clinical capsules are only ever shown to counseling or health staff, whatever you choose above. Once a capsule
        is protected it stays protected, including if you mention health or wellbeing in your own words.
      </p>

      <div className="note-actions">
        <button type="button" className="btn-primary" disabled={state.saving} onClick={handleSave}>
          {state.saving ? 'Saving…' : 'Save Context Controls'}
        </button>
        {state.saved && <span className="field-hint" role="status">Saved.</span>}
      </div>
      {state.error && <p className="error-text" role="alert">{state.error}</p>}

      {departments.length > 0 ? (
        <PreviewDrawer caseId={caseId} departments={departments} version={version} />
      ) : (
        <p className="field-hint">No department is assigned yet, so nothing is shared with anyone.</p>
      )}
    </section>
  );
}
