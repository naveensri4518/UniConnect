import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { SIGNED_OUT_EVENT, clearAuth, loadAuth, saveAuth } from '../utils/authStorage.js';

// Holds the anonymous case state shared across screens.
// The case id, access token, triage result, and reserved appointments live in sessionStorage so a
// page refresh keeps them. They are cleared when the browser tab closes. Server calls live in services/.
const STORAGE_KEY = 'uniconnect.case';

function loadStoredCase() {
  try {
    const raw = sessionStorage.getItem(STORAGE_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

const CaseContext = createContext(null);

export function CaseProvider({ children }) {
  const [selectedNeeds, setSelectedNeeds] = useState([]);
  // { caseId, accessToken, triageResult, appointments } or null
  const [activeCase, setActiveCase] = useState(loadStoredCase);
  // { token, student, expiresAt } or null. Lives in localStorage, so it survives closing the tab.
  const [auth, setAuth] = useState(loadAuth);

  useEffect(() => {
    if (activeCase) sessionStorage.setItem(STORAGE_KEY, JSON.stringify(activeCase));
    else sessionStorage.removeItem(STORAGE_KEY);
  }, [activeCase]);

  // api.js fires this when the server rejects the stored token (for example, it expired).
  useEffect(() => {
    const onSignedOut = () => setAuth(null);
    window.addEventListener(SIGNED_OUT_EVENT, onSignedOut);
    return () => window.removeEventListener(SIGNED_OUT_EVENT, onSignedOut);
  }, []);

  const signIn = useCallback((authResponse) => {
    setAuth(saveAuth(authResponse));
  }, []);

  // Signing out also forgets the anonymous case, so the next person on a shared computer cannot reach it.
  const signOut = useCallback(() => {
    clearAuth();
    setAuth(null);
    setActiveCase(null);
    setSelectedNeeds([]);
  }, []);

  const toggleNeed = useCallback(
    (id) =>
      setSelectedNeeds((prev) =>
        prev.includes(id) ? prev.filter((n) => n !== id) : [...prev, id]
      ),
    []
  );

  const startCase = useCallback(({ caseId, accessToken }) => {
    setActiveCase({ caseId, accessToken, triageResult: null, appointments: [] });
  }, []);

  const setTriageResult = useCallback((triageResult) => {
    setActiveCase((prev) => (prev ? { ...prev, triageResult } : prev));
  }, []);

  const setAppointments = useCallback((appointments) => {
    setActiveCase((prev) => (prev ? { ...prev, appointments } : prev));
  }, []);

  const clearCase = useCallback(() => {
    setActiveCase(null);
    setSelectedNeeds([]);
  }, []);

  const value = useMemo(
    () => ({
      selectedNeeds,
      toggleNeed,
      caseId: activeCase?.caseId ?? null,
      accessToken: activeCase?.accessToken ?? null,
      triageResult: activeCase?.triageResult ?? null,
      appointments: activeCase?.appointments ?? [],
      student: auth?.student ?? null,
      isAuthenticated: Boolean(auth?.token),
      signIn,
      signOut,
      startCase,
      setTriageResult,
      setAppointments,
      clearCase,
    }),
    [selectedNeeds, toggleNeed, activeCase, auth, signIn, signOut, startCase, setTriageResult, setAppointments, clearCase]
  );

  return <CaseContext.Provider value={value}>{children}</CaseContext.Provider>;
}

export function useCase() {
  const ctx = useContext(CaseContext);
  if (!ctx) throw new Error('useCase must be used inside CaseProvider');
  return ctx;
}
