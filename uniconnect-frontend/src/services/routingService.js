import api from './api.js';

/**
 * Asks the backend where this case goes next.
 * Resolves with { path: 'URGENT' | 'NEEDS_REVIEW' | 'STANDARD', departments, onCallGuidance, message, ... }.
 */
export async function getRoutingPlan({ caseId, accessToken }) {
  const { data } = await api.post(
    '/routing/plan',
    { caseId },
    { headers: { 'X-Case-Token': accessToken } }
  );
  return data;
}
