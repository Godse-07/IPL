import React, { createContext, useContext, useState, useEffect, useCallback } from 'react';
import api from '../services/api';
import {
    saveSession,
    clearSession,
    getToken,
    getUsername,
    isTokenExpired,
    isRemembered,
    saveLastRoom,
    getLastRoom,
    clearLastRoom,
} from '../services/session';

const AuthContext = createContext();

export const AuthProvider = ({ children }) => {
    const [user, setUser] = useState(null);
    // `isAuthLoading` prevents a flash-redirect to /login on first render
    // while we check localStorage / sessionStorage for an existing session.
    const [isAuthLoading, setIsAuthLoading] = useState(true);

    // ── Restore session on mount ───────────────────────────────────────────────
    useEffect(() => {
        const token = getToken();
        const username = getUsername();

        if (token && username && !isTokenExpired(token)) {
            setUser({ username, token });
        } else if (token && isTokenExpired(token)) {
            // Silently clear stale token so user isn't stuck in a redirect loop
            clearSession();
        }
        setIsAuthLoading(false);
    }, []);

    // ── Auto-logout when token expires (check every 60 s) ─────────────────────
    useEffect(() => {
        if (!user) return;
        const interval = setInterval(() => {
            const token = getToken();
            if (!token || isTokenExpired(token)) {
                clearSession();
                setUser(null);
            }
        }, 60_000);
        return () => clearInterval(interval);
    }, [user]);

    // Sync auth changes across tabs/windows to avoid split session state.
    useEffect(() => {
        const onStorageChange = (event) => {
            if (!event.key) return;
            const watched = ['ipl_token', 'ipl_username', 'ipl_remember'];
            if (!watched.includes(event.key)) return;

            const token = getToken();
            const username = getUsername();
            if (token && username && !isTokenExpired(token)) {
                setUser({ username, token });
            } else {
                setUser(null);
            }
        };

        window.addEventListener('storage', onStorageChange);
        return () => window.removeEventListener('storage', onStorageChange);
    }, []);

    // ── Login ──────────────────────────────────────────────────────────────────
    const login = async (username, password, remember = false) => {
        const res = await api.post('/auth/login', { username, password });
        const { token, username: returnedUsername } = res.data;
        saveSession({ token, username: returnedUsername ?? username, remember });
        setUser({ username: returnedUsername ?? username, token });
    };

    // ── Register ───────────────────────────────────────────────────────────────
    const register = async (username, email, password) => {
        await api.post('/auth/register', { username, email, password });
    };

    // ── Logout ─────────────────────────────────────────────────────────────────
    const logout = useCallback(() => {
        clearSession();
        setUser(null);
    }, []);

    // ── Room session helpers ───────────────────────────────────────────────────
    const rememberRoom = useCallback((roomCode) => saveLastRoom(roomCode), []);
    const forgetRoom = useCallback(() => clearLastRoom(), []);
    const lastRoom = getLastRoom();

    return (
        <AuthContext.Provider value={{
            user,
            isAuthLoading,
            isRemembered: isRemembered(),
            login,
            register,
            logout,
            rememberRoom,
            forgetRoom,
            lastRoom,
        }}>
            {children}
        </AuthContext.Provider>
    );
};

export const useAuth = () => useContext(AuthContext);
