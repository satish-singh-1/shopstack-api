import apiClient from './client';

export const authApi = {
  login: (payload) => apiClient.post('/api/auth/login', payload).then((r) => r.data),
  register: (payload) => apiClient.post('/api/auth/register', payload).then((r) => r.data.data),
  logout: (refreshToken) => apiClient.post('/api/auth/logout', { refreshToken }).then((r) => r.data),
  logoutAll: () => apiClient.post('/api/auth/logout-all').then((r) => r.data),
  getSessions: () => apiClient.get('/api/auth/sessions').then((r) => r.data.data),
  revokeSession: (id) => apiClient.delete(`/api/auth/sessions/${id}`).then((r) => r.data),
  verifyEmail: (otp) => apiClient.post('/api/auth/verify-email', { otp }).then((r) => r.data),
  resendVerification: () => apiClient.post('/api/auth/resend-verification').then((r) => r.data.data),
  forgotPassword: (email) => apiClient.post('/api/auth/forgot-password', { email }).then((r) => r.data.data),
  resetPassword: (payload) => apiClient.post('/api/auth/reset-password', payload).then((r) => r.data),
  changePassword: (payload) => apiClient.post('/api/auth/change-password', payload).then((r) => r.data),
  getOAuthProviders: () => apiClient.get('/api/auth/oauth2/providers').then((r) => r.data.data),
  exchangeOAuthCode: (code) => apiClient.post('/api/auth/oauth2/exchange', { code }).then((r) => r.data),
};

export const userApi = {
  getProfile: () => apiClient.get('/api/users/profile').then((r) => r.data.data),
  updateProfile: (payload) => apiClient.put('/api/users/profile', payload).then((r) => r.data.data),
  getAll: () => apiClient.get('/api/users').then((r) => r.data.data),
  updateRole: (id, role) =>
    apiClient.patch(`/api/users/${id}/role`, null, { params: { role } }).then((r) => r.data.data),
  updateStatus: (id, active) =>
    apiClient.patch(`/api/users/${id}/status`, null, { params: { active } }).then((r) => r.data.data),
};

export const categoryApi = {
  getAll: () => apiClient.get('/api/categories').then((r) => r.data.data),
  create: (payload) => apiClient.post('/api/categories', payload).then((r) => r.data.data),
  update: (id, payload) => apiClient.put(`/api/categories/${id}`, payload).then((r) => r.data.data),
  remove: (id) => apiClient.delete(`/api/categories/${id}`).then((r) => r.data),
};

export const productApi = {
  getAll: (params = {}) => apiClient.get('/api/products', { params }).then((r) => r.data.data),
  getById: (id) => apiClient.get(`/api/products/${id}`).then((r) => r.data.data),
  search: (filters) => apiClient.post('/api/products/search', filters).then((r) => r.data.data),
  create: (payload) => apiClient.post('/api/products', payload).then((r) => r.data.data),
  update: (id, payload) => apiClient.put(`/api/products/${id}`, payload).then((r) => r.data.data),
  remove: (id) => apiClient.delete(`/api/products/${id}`).then((r) => r.data),
};

export const cartApi = {
  get: () => apiClient.get('/api/cart').then((r) => r.data.data),
  add: (payload) => apiClient.post('/api/cart', payload).then((r) => r.data.data),
  updateQuantity: (productId, quantity) =>
    apiClient.put(`/api/cart/${productId}`, null, { params: { quantity } }).then((r) => r.data.data),
  removeItem: (productId) => apiClient.delete(`/api/cart/${productId}`).then((r) => r.data),
  clear: () => apiClient.delete('/api/cart').then((r) => r.data),
};

export const couponApi = {
  validate: (code, orderAmount) =>
    apiClient.get('/api/coupons/validate', { params: { code, orderAmount } }).then((r) => r.data.data),
  getAll: () => apiClient.get('/api/coupons').then((r) => r.data.data),
  create: (payload) => apiClient.post('/api/coupons', payload).then((r) => r.data.data),
  remove: (id) => apiClient.delete(`/api/coupons/${id}`).then((r) => r.data),
};

export const orderApi = {
  create: (payload, idempotencyKey) =>
    apiClient
      .post('/api/orders/create', payload, {
        headers: idempotencyKey ? { 'Idempotency-Key': idempotencyKey } : undefined,
      })
      .then((r) => r.data.data),
  getById: (id) => apiClient.get(`/api/orders/${id}`).then((r) => r.data.data),
  getMy: (params = {}) => apiClient.get('/api/orders/my', { params }).then((r) => r.data.data),
  cancel: (id) => apiClient.put(`/api/orders/${id}/cancel`).then((r) => r.data.data),
  getAll: (params = {}) => apiClient.get('/api/orders/all', { params }).then((r) => r.data.data),
  updateStatus: (id, status) =>
    apiClient.put(`/api/orders/${id}/status`, null, { params: { status } }).then((r) => r.data.data),
};

export const paymentApi = {
  process: (payload) => apiClient.post('/api/payments', payload).then((r) => r.data.data),
  getByOrder: (orderId) => apiClient.get(`/api/payments/order/${orderId}`).then((r) => r.data.data),
  getAll: () => apiClient.get('/api/payments').then((r) => r.data.data),
};

export const wishlistApi = {
  getAll: () => apiClient.get('/api/wishlist').then((r) => r.data.data),
  add: (productId) => apiClient.post('/api/wishlist', { productId }).then((r) => r.data.data),
  remove: (productId) => apiClient.delete(`/api/wishlist/${productId}`).then((r) => r.data),
};

export const reviewApi = {
  getByProduct: (productId) => apiClient.get(`/api/reviews/product/${productId}`).then((r) => r.data.data),
  getMy: () => apiClient.get('/api/reviews/my-reviews').then((r) => r.data.data),
  add: (payload) => apiClient.post('/api/reviews', payload).then((r) => r.data.data),
  update: (id, payload) => apiClient.put(`/api/reviews/${id}`, payload).then((r) => r.data.data),
  remove: (id) => apiClient.delete(`/api/reviews/${id}`).then((r) => r.data),
};

export const notificationApi = {
  getAll: (params = {}) => apiClient.get('/api/notifications', { params }).then((r) => r.data.data),
  getUnread: () => apiClient.get('/api/notifications/unread').then((r) => r.data.data),
  markRead: (id) => apiClient.patch(`/api/notifications/${id}/read`).then((r) => r.data),
  markAllRead: () => apiClient.patch('/api/notifications/read-all').then((r) => r.data),
};

export const adminApi = {
  getDashboard: () => apiClient.get('/api/admin/dashboard').then((r) => r.data.data),
};
