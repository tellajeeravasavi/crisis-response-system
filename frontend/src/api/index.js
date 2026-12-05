import api from './client';

export const authApi = {
  login: (credentials) => api.post('/auth/login', credentials),
  verifyLoginOtp: (data) => api.post('/auth/verify-login-otp', data),
  verifyOtp: (data) => api.post('/auth/verify-otp', data),
  resendLoginOtp: (data) => api.post('/auth/resend-login-otp', data),
  resendOtp: (data) => api.post('/auth/resend-otp', data),
  register: (data) => api.post('/auth/register', data),
  verifyEmail: (data) => api.post('/auth/verify-email', data),
  forgotPassword: (data) => api.post('/auth/forgot-password', data),
  verifyResetOtp: (data) => api.post('/auth/verify-reset-otp', data),
  resetPassword: (data) => api.post('/auth/reset-password', data),
  me: () => api.get('/auth/me'),
  logout: () => api.post('/auth/logout'),
};

export const incidentApi = {
  list: (params) => api.get('/incidents', { params }),
  get: (id) => api.get(`/incidents/${id}`),
  create: (data) => api.post('/incidents', data),
  updateStatus: (id, status) => api.patch(`/incidents/${id}/status`, { status }),
  timeline: (id) => api.get(`/incidents/${id}/timeline`),
};

export const zoneApi = {
  list: (incidentId) => api.get(`/incidents/${incidentId}/zones`),
  create: (incidentId, data) => api.post(`/incidents/${incidentId}/zones`, data),
  recalculate: (zoneId) => api.post(`/zones/${zoneId}/recalculate-priority`),
  delete: (zoneId) => api.delete(`/zones/${zoneId}`),
};

export const resourceApi = {
  summary: () => api.get('/resources/summary'),
  ambulances: (params) => api.get('/ambulances', { params }),
  createAmbulance: (data) => api.post('/ambulances', data),
  updateAmbulanceStatus: (id, status) => api.patch(`/ambulances/${id}/status`, { status }),
  rescueTeams: (params) => api.get('/rescue-teams', { params }),
  supplies: (params) => api.get('/supplies', { params }),
  lowStockSupplies: () => api.get('/supplies/low-stock'),
};

export const facilityApi = {
  hospitals: (params) => api.get('/hospitals', { params }),
  updateHospitalCapacity: (id, data) => api.patch(`/hospitals/${id}/capacity`, data),
  recommendHospitals: (data) => api.post('/hospitals/recommend', data),
  shelters: (params) => api.get('/shelters', { params }),
  recommendShelters: (data) => api.post('/shelters/recommend', data),
};

export const networkApi = {
  getNetwork: () => api.get('/network'),
  recommendRoute: (data) => api.post('/routes/recommend', data),
  updateRoadStatus: (id, status) => api.patch(`/network/roads/${id}/status`, { status }),
};

export const planApi = {
  generate: (incidentId) => api.post('/allocations/generate', { incidentId }),
  getPlan: (id) => api.get(`/plans/${id}`),
  explainPlan: (id) => api.get(`/plans/${id}/explanation`),
  approvePlan: (id) => api.post(`/plans/${id}/approve`),
  cancelPlan: (id) => api.post(`/plans/${id}/cancel`),
  listVersions: (incidentId) => api.get(`/incidents/${incidentId}/plans`),
  latest: (incidentId) => api.get(`/allocations/${incidentId}`),
};

export const simulationApi = {
  list: (incidentId) => api.get('/simulations', { params: { incidentId } }),
  get: (id) => api.get(`/simulations/${id}`),
  create: (data) => api.post('/simulations', data),
  run: (id) => api.post(`/simulations/${id}/run`),
  delete: (id) => api.delete(`/simulations/${id}`),
};

export const aiApi = {
  query: (data) => api.post('/ai/query', data),
  explainPlan: (planId) => api.post(`/ai/explain-plan/${planId}`),
  documents: () => api.get('/knowledge/documents'),
  searchKnowledge: (data) => api.post('/knowledge/search', data),
  mlStatus: () => api.get('/ml/status'),
  predictRisk: (data) => api.post('/ml/risk-prediction', data),
  predictDemand: (data) => api.post('/ml/demand-prediction', data),
  predictResponseTime: (data) => api.post('/ml/response-time', data),
};

export const dashboardApi = {
  summary: () => api.get('/dashboard/summary'),
  charts: () => api.get('/dashboard/charts'),
  mapData: () => api.get('/dashboard/map'),
};

export const notificationApi = {
  list: () => api.get('/notifications'),
  markRead: (id) => api.patch(`/notifications/${id}/read`),
  markAllRead: () => api.post('/notifications/read-all'),
};

export const adminApi = {
  users: (params) => api.get('/users', { params }),
  updateRoles: (id, roles) => api.put(`/users/${id}/roles`, { roles }),
  updateEnabled: (id, enabled) => api.patch(`/users/${id}/enabled`, { enabled }),
  auditLogs: (params) => api.get('/audit-logs', { params }),
};
