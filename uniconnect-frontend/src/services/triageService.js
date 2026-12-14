import api from './api.js';

/**
 * Sends the Screen 2 answers. The access token from case creation is required.
 * Resolves with the triage result (needs, priority, departments, explanation, optional human-support guidance).
 */
export async function assessTriage({ caseId, accessToken, safetyResponse, primaryCardId, additionalDetails, urgencyResponse }) {
  const { data } = await api.post(
    '/triage/assess',
    { caseId, safetyResponse, primaryCardId, additionalDetails, urgencyResponse },
    { headers: { 'X-Case-Token': accessToken }, timeout: 20000 }
  );
  return data;
}
