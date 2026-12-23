import axios from 'axios';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: { 'Content-Type': 'application/json' }
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('accessToken');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response && error.response.status === 401) {
      localStorage.removeItem('accessToken');
      localStorage.removeItem('refreshToken');
      localStorage.removeItem('user');
    }
    return Promise.reject(error);
  }
);

export const AuthAPI = {
  register: (data) => api.post('/auth/register', data),
  login: (data) => api.post('/auth/login', data),
  forgotPassword: (email) => api.post('/auth/forgot-password', { email }),
  resetPassword: (data) => api.post('/auth/reset-password', data)
};

export const ProductAPI = {
  list: (params) => api.get('/products', { params }),
  getById: (id) => api.get(`/products/${id}`),
  recommendations: (id) => api.get(`/products/${id}/recommendations`),
  categories: () => api.get('/categories')
};

export const CartAPI = {
  get: () => api.get('/cart'),
  add: (productId, quantity = 1) => api.post('/cart/items', { productId, quantity }),
  update: (itemId, quantity) => api.put(`/cart/items/${itemId}`, { quantity }),
  remove: (itemId) => api.delete(`/cart/items/${itemId}`)
};

export const WishlistAPI = {
  get: () => api.get('/wishlist'),
  add: (productId) => api.post(`/wishlist/${productId}`),
  remove: (productId) => api.delete(`/wishlist/${productId}`)
};

export const AddressAPI = {
  list: () => api.get('/addresses'),
  create: (data) => api.post('/addresses', data),
  remove: (id) => api.delete(`/addresses/${id}`)
};

export const OrderAPI = {
  create: (data) => api.post('/orders', data),
  myOrders: () => api.get('/orders/my'),
  cancel: (id) => api.post(`/orders/${id}/cancel`),
  requestReturn: (id, reason) => api.post(`/orders/${id}/return`, { reason }),
  validateCoupon: (code, subtotal) => api.post('/orders/validate-coupon', { code, subtotal })
};

export const PaymentAPI = {
  create: (orderId) => api.post('/payments/create', { orderId }),
  verify: (data) => api.post('/payments/verify', data)
};

export const ReviewAPI = {
  getByProduct: (productId) => api.get(`/reviews/product/${productId}`),
  submit: (productId, data) => api.post(`/reviews/product/${productId}`, data),
  remove: (reviewId) => api.delete(`/reviews/${reviewId}`)
};

export const AdminAPI = {
  dashboard: () => api.get('/admin/dashboard'),
  users: () => api.get('/admin/users'),
  toggleUser: (id) => api.patch(`/admin/users/${id}/toggle`),
  orders: () => api.get('/admin/orders'),
  updateOrderStatus: (id, status) => api.patch(`/admin/orders/${id}/status`, { status }),
  inventory: () => api.get('/admin/inventory'),
  updateStock: (productId, stockQuantity) => api.patch(`/admin/inventory/${productId}`, { stockQuantity }),
  createProduct: (data) => api.post('/admin/products', data),
  updateProduct: (id, data) => api.put(`/admin/products/${id}`, data),
  deleteProduct: (id) => api.delete(`/admin/products/${id}`),
  coupons: () => api.get('/admin/coupons'),
  createCoupon: (data) => api.post('/admin/coupons', data),
  auditLogs: () => api.get('/admin/audit-logs')
};

export default api;
