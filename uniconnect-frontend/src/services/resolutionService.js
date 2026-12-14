import api from './api.js';

/** Submits the post-appointment check-in. outcome is 'RESOLVED' or 'STILL_STUCK'. One per case. */
export async function submitResolution(caseId, { outcome, feedback }) {
  const { data } = await api.post(`/cases/${encodeURIComponent(caseId)}/resolution`, { outcome, feedback });
  return data;
}

/** Demo control: skips the 24-hour wait once every appointment is completed. Resolves with the updated case. */
export async function simulate24h(caseId) {
  const { data } = await api.post(`/cases/${encodeURIComponent(caseId)}/simulate-24h`);
  return data;
}
