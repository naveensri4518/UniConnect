import axios from 'axios';
import { SIGNED_OUT_EVENT, clearAuth, getToken } from '../utils/authStorage.js';

// All HTTP calls go through this client. Components never call axios directly.
const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 8000,
  headers: { Accept: 'application/json' },
});

// Attach the sign-in token to every request, except sign-in and registration themselves.
// The backend ignores it on public endpoints, so it is safe to send everywhere else.
api.interceptors.request.use((config) => {
  const token = getToken();
  const isAuthCall = config.url?.startsWith('/auth/');
  if (token && !isAuthCall && !config.headers.Authorization) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

// If the server rejects a token we sent, it has expired or is no longer valid. Sign the student out.
api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401 && error.config?.headers?.Authorization) {
      clearAuth();
      window.dispatchEvent(new Event(SIGNED_OUT_EVENT));
    }
    return Promise.reject(error);
  }
);

// Turn axios errors into one readable message for the UI.
export function getErrorMessage(error) {
  const details = error.response?.data?.details;
  if (details && typeof details === 'object') {
    const first = Object.values(details)[0];
    if (first) return String(first);
  }
  if (error.response?.data?.message) return error.response.data.message;
  if (error.code === 'ECONNABORTED') return 'The server took too long to respond.';
  if (!error.response) return 'Cannot reach the UniConnect server.';
  return 'Something went wrong. Please try again.';
}

export default api;
