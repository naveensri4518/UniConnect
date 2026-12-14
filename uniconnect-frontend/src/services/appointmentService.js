import api from './api.js';

/**
 * Reserves up to two slots. selectedSlots is [{ slotId: 'SLOT0042', needRole: 'primary' }, ...].
 * Resolves with { caseId, message, appointments }. A 409 means someone else took the time first.
 */
export async function reserveAppointments({ caseId, accessToken, selectedSlots }) {
  const { data } = await api.post(
    '/appointments/reserve',
    { caseId, selectedSlots },
    { headers: { 'X-Case-Token': accessToken } }
  );
  return data;
}

/** Open slots for one department code, for example 'financial-aid'. */
export async function getAvailableSlots(departmentCode) {
  const { data } = await api.get('/appointments/available', { params: { departmentId: departmentCode } });
  return data;
}

/** Confirms a RESERVED appointment. Needs sign-in as the student who owns the case. Resolves with the updated appointment. */
export async function confirmAppointment(appointmentId) {
  const { data } = await api.post(`/appointments/${encodeURIComponent(appointmentId)}/confirm`);
  return data;
}

/** Demo control: marks a CONFIRMED appointment COMPLETED. Resolves with the updated appointment. */
export async function completeAppointment(appointmentId) {
  const { data } = await api.post(`/appointments/${encodeURIComponent(appointmentId)}/complete`);
  return data;
}
