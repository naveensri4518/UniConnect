import api from './api.js';

// Both calls can link an anonymous case in the same request. Pass caseId and caseToken to do that.
// The response is { token, tokenType, expiresInSeconds, student, caseLink }.
// caseLink is null when no case was offered, otherwise { caseId, linked, message }.

function caseHeaders(caseToken) {
  return caseToken ? { 'X-Case-Token': caseToken } : {};
}

export async function login({ studentId, password, caseId, caseToken }) {
  const { data } = await api.post(
    '/auth/login',
    { studentId, password, caseId: caseId ?? null },
    { headers: caseHeaders(caseToken) }
  );
  return data;
}

export async function register({ studentId, name, email, password, program, year, caseId, caseToken }) {
  const { data } = await api.post(
    '/auth/register',
    { studentId, name, email, password, program: program || null, year: year ? Number(year) : null, caseId: caseId ?? null },
    { headers: caseHeaders(caseToken) }
  );
  return data;
}

export async function getMyProfile() {
  const { data } = await api.get('/students/me');
  return data;
}
