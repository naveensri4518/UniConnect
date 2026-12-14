import api from './api.js';

/** Creates an anonymous case. Resolves with { caseId, accessToken, details }. */
export async function createCase(needs) {
  const { data } = await api.post('/cases', { needs });
  return data;
}

/** Reads a case. The access token from creation is required. */
export async function getCase(caseId, accessToken) {
  const { data } = await api.get(`/cases/${encodeURIComponent(caseId)}`, {
    headers: { 'X-Case-Token': accessToken },
  });
  return data;
}

/** The signed-in student's cases, each with its triage summary and appointments. */
export async function getMyCases() {
  const { data } = await api.get('/cases/student/me');
  return data;
}

/** Links an anonymous case to the signed-in student. Needs the case's access token. */
export async function claimCase({ caseId, accessToken }) {
  const { data } = await api.post(`/cases/${encodeURIComponent(caseId)}/claim`, null, {
    headers: { 'X-Case-Token': accessToken },
  });
  return data;
}

/** Saves the note on a case the signed-in student owns. An empty string clears it. */
export async function updateCaseNote(caseId, studentNote) {
  const { data } = await api.patch(`/cases/${encodeURIComponent(caseId)}`, { studentNote });
  return data;
}
