import api from './api.js';

/** The case's three context bullets plus the departments they can be shared with. Needs sign-in as the owner. */
export async function getContext(caseId) {
  const { data } = await api.get(`/cases/${encodeURIComponent(caseId)}/context`);
  return data;
}

/**
 * Saves the bullets. Each item is { bulletId, content, isHidden, departmentId } where departmentId is a department
 * code or null for "all assigned departments". Resolves with the saved context.
 */
export async function saveContext(caseId, bullets) {
  const { data } = await api.put(`/cases/${encodeURIComponent(caseId)}/context`, { bullets });
  return data;
}

/** Exactly what one department would be shown: { visibleBullets, withheld: [{ bulletId, reason }] }. */
export async function previewContext(caseId, departmentCode) {
  const { data } = await api.get(`/cases/${encodeURIComponent(caseId)}/context/preview`, {
    params: { departmentId: departmentCode },
  });
  return data;
}
