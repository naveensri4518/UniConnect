// Keeps the sign-in token in localStorage so a student stays signed in across tabs and restarts.
// Anything in localStorage can be read by script running on the page, so never store anything
// here except the token and the display profile.
const KEY = 'uniconnect.auth';

// Fired when the server rejects the stored token, so the app can drop the signed-in state.
export const SIGNED_OUT_EVENT = 'uniconnect:signed-out';

/** Returns { token, student, expiresAt } or null. A token past its expiry time is discarded. */
export function loadAuth() {
  try {
    const raw = localStorage.getItem(KEY);
    if (!raw) return null;
    const auth = JSON.parse(raw);
    if (!auth?.token || (auth.expiresAt && auth.expiresAt <= Date.now())) {
      localStorage.removeItem(KEY);
      return null;
    }
    return auth;
  } catch {
    return null;
  }
}

export function saveAuth(authResponse) {
  const auth = {
    token: authResponse.token,
    student: authResponse.student,
    expiresAt: Date.now() + authResponse.expiresInSeconds * 1000,
  };
  localStorage.setItem(KEY, JSON.stringify(auth));
  return auth;
}

export function clearAuth() {
  localStorage.removeItem(KEY);
}

export function getToken() {
  return loadAuth()?.token ?? null;
}
