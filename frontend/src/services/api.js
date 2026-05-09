import axios from 'axios';
import { getToken, clearSession, isTokenExpired } from './session';

const api = axios.create({
    baseURL: 'http://localhost:8080/api',
});

// ── Request interceptor: attach JWT if valid ──────────────────────────────────
api.interceptors.request.use((config) => {
    const token = getToken();
    if (token) {
        if (isTokenExpired(token)) {
            // Token expired — clear session and let route guards handle navigation.
            clearSession();
            return Promise.reject(new Error('Token expired'));
        }
        config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
});

// ── Response interceptor: handle server 401s ─────────────────────────────────
api.interceptors.response.use(
    (response) => response,
    (error) => {
        const isLoginCall = error?.config?.url?.includes('/auth/login');
        if (error.response && error.response.status === 401 && !isLoginCall) {
            clearSession();
        }
        return Promise.reject(error);
    }
);

export default api;
