import api from './api.js';

// Resolves with the backend health payload. A 503 from the backend still carries a body
// describing the database state, so it is returned instead of thrown.
export async function getHealth() {
  try {
    const response = await api.get('/health');
    return response.data;
  } catch (error) {
    if (error.response?.data) return error.response.data;
    throw error;
  }
}
