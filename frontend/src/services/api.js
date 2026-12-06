import axios from 'axios';
import { clearAuthSession, isJwtTokenValid } from '../utils/authSession';

// Use environment variable for production, fallback to live Render backend for development/production safety
const API = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'https://derma-aline.onrender.com/api',
});

// Intercept requests to attach a non-expired JWT token
API.interceptors.request.use((config) => {
  const token = localStorage.getItem('token');
  if (token) {
    if (isJwtTokenValid(token)) {
      config.headers.Authorization = "Bearer " + token;
    } else {
      clearAuthSession();
    }
  }
  return config;
}, (error) => {
  return Promise.reject(error);
});

// Intercept responses to handle 401 Unauthorized and 403 Forbidden (Disabled / Revoked Session)
API.interceptors.response.use((response) => {
  return response;
}, (error) => {
  const status = error.response?.status;
  const requestUrl = error.config?.url || '';
  const isAuthAttempt = requestUrl.includes('/auth/login')
    || requestUrl.includes('/auth/internal-login')
    || requestUrl.includes('/auth/sync-supabase-user')
    || requestUrl.includes('/auth/register')
    || requestUrl.includes('/auth/verify-otp')
    || requestUrl.includes('/auth/reset-password')
    || requestUrl.includes('/auth/internal-reset-password')
    || requestUrl.includes('/auth/internal-forgot-password')
    || requestUrl.includes('/auth/staff/activate')
    || requestUrl.includes('/auth/account-status')
    || requestUrl.includes('/login');

  const isPortalSessionEndpoint = requestUrl.startsWith('/staff')
    || requestUrl.startsWith('/client')
    || requestUrl.startsWith('/admin')
    || requestUrl.startsWith('/auth/change-password')
    || requestUrl.startsWith('/auth/password/')
    || requestUrl.startsWith('/auth/admin-password/');

  const currentPath = window.location.pathname;
  const isInsideProtectedPortal = currentPath.startsWith('/admin')
    || currentPath.startsWith('/owner')
    || currentPath.startsWith('/staff')
    || currentPath.startsWith('/client/dashboard');

  const isSessionRevoked = !isAuthAttempt && (
    status === 401 ||
    (status === 403 && (isPortalSessionEndpoint || isInsideProtectedPortal))
  );

  // Never redirect if the failing request is an authentication attempt itself,
  // so the UI can display the error message instead of refreshing the page
  if (isSessionRevoked) {
    if (status === 403) {
      const revokedToken = localStorage.getItem('token');
      if (revokedToken) {
        try {
          sessionStorage.setItem('disabledStatusToken', revokedToken);
        } catch {
          // Ignore storage errors
        }
      }
    }
    clearAuthSession();
    localStorage.clear();

    const suffix = status === 403 ? '?disabled=1' : '';
    if (currentPath.startsWith('/admin') || currentPath.startsWith('/owner')) {
      window.location.href = `/owner/login${suffix}`;
    } else if (currentPath.startsWith('/staff')) {
      window.location.href = `/staff/login${suffix}`;
    } else if (currentPath.startsWith('/client')) {
      window.location.href = `/client/login${suffix}`;
    }
  }
  return Promise.reject(error);
});

export const performServerLogout = async () => {
  try {
    const token = localStorage.getItem('token');
    if (token && isJwtTokenValid(token)) {
      await API.post('/auth/logout');
    }
  } catch {
    // Clear client state cleanly even if session is already expired or server unreachable
  } finally {
    clearAuthSession();
    localStorage.clear();
  }
};

export default API;