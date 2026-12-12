import axios from 'axios';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api';

const api = axios.create({
  baseURL: API_BASE_URL,
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
});

let unauthorizedHandler = null;
let forbiddenHandler = null;

export function registerAuthHandlers({ onUnauthorized, onForbidden }) {
  unauthorizedHandler = onUnauthorized;
  forbiddenHandler = onForbidden;
}

api.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error?.response?.status;
    const requestUrl = error?.config?.url || '';
    const isAuthCheck = requestUrl.includes('/auth/login') || requestUrl.includes('/auth/register') || requestUrl.includes('/auth/me');

    if (status === 401 && !isAuthCheck && unauthorizedHandler) {
      unauthorizedHandler();
    } else if (status === 403 && forbiddenHandler) {
      forbiddenHandler(error?.response?.data?.message || 'Access denied: insufficient permissions.');
    }
    return Promise.reject(error);
  }
);

export const authApi = {
  login: (payload) => api.post('/auth/login', payload).then((r) => r.data),
  register: (payload) => api.post('/auth/register', payload).then((r) => r.data),
  logout: () => api.post('/auth/logout').then((r) => r.data),
  me: () => api.get('/auth/me').then((r) => r.data),
};

export const dashboardApi = {
  getOverview: () => api.get('/dashboard/overview').then((r) => r.data),
  getServices: () => api.get('/dashboard/services').then((r) => r.data),
  getRecentIncidents: () => api.get('/dashboard/recent-incidents').then((r) => r.data),
};

export const servicesApi = {
  list: (params = {}) => api.get('/services', { params }).then((r) => r.data),
  getById: (id) => api.get(`/services/${id}`).then((r) => r.data),
  create: (payload) => api.post('/services', payload).then((r) => r.data),
  update: (id, payload) => api.put(`/services/${id}`, payload).then((r) => r.data),
  remove: (id) => api.delete(`/services/${id}`),
};

export const metricsApi = {
  ingest: (serviceId, payload) => api.post(`/metrics/${serviceId}`, payload).then((r) => r.data),
  latest: (serviceId) => api.get(`/metrics/${serviceId}`).then((r) => r.data),
  history: (serviceId, range = '24h') =>
    api.get(`/metrics/${serviceId}/history`, { params: { range } }).then((r) => r.data),
};

export const riskApi = {
  getServiceRisk: (serviceId) => api.get(`/risk/${serviceId}`).then((r) => r.data),
  getOverview: () => api.get('/risk/overview').then((r) => r.data),
};

export const incidentsApi = {
  list: (params = {}) => api.get('/incidents', { params }).then((r) => r.data),
  getById: (id) => api.get(`/incidents/${id}`).then((r) => r.data),
  getByService: (serviceId) => api.get(`/incidents/service/${serviceId}`).then((r) => r.data),
  updateStatus: (id, status) => api.put(`/incidents/${id}/status`, { status }).then((r) => r.data),
};

export const thresholdsApi = {
  list: () => api.get('/thresholds').then((r) => r.data),
  create: (payload) => api.post('/thresholds', payload).then((r) => r.data),
  update: (id, payload) => api.put(`/thresholds/${id}`, payload).then((r) => r.data),
};

export const usersApi = {
  list: () => api.get('/users').then((r) => r.data),
  updateRole: (id, role) => api.put(`/users/${id}/role`, { role }).then((r) => r.data),
  updateStatus: (id, active) => api.put(`/users/${id}/status`, { active }).then((r) => r.data),
};

export default api;
