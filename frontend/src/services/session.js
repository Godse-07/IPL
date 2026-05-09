/**
 * session.js — Centralized auth session manager.
 *
 * If the user checks "Remember Me", token & username are stored in
 * localStorage (survives browser close). Otherwise sessionStorage is
 * used and the session is cleared when the tab/window closes.
 */

const TOKEN_KEY = 'ipl_token';
const USERNAME_KEY = 'ipl_username';
const REMEMBER_KEY = 'ipl_remember';
const LAST_ROOM_KEY = 'ipl_last_room';

// ─── Storage helpers ─────────────────────────────────────────────────────────

function getStore() {
    return localStorage.getItem(REMEMBER_KEY) === 'true'
        ? localStorage
        : sessionStorage;
}

// ─── Token ───────────────────────────────────────────────────────────────────

export function saveSession({ token, username, remember = false }) {
    // Persist the remember preference always in localStorage so we
    // know which store to read from on next load.
    localStorage.setItem(REMEMBER_KEY, String(remember));

    const store = remember ? localStorage : sessionStorage;
    store.setItem(TOKEN_KEY, token);
    store.setItem(USERNAME_KEY, username);
}

export function clearSession() {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USERNAME_KEY);
    sessionStorage.removeItem(TOKEN_KEY);
    sessionStorage.removeItem(USERNAME_KEY);
    localStorage.removeItem(REMEMBER_KEY);
    localStorage.removeItem(LAST_ROOM_KEY);
}

export function getToken() {
    return localStorage.getItem(TOKEN_KEY) || sessionStorage.getItem(TOKEN_KEY) || null;
}

export function getUsername() {
    return localStorage.getItem(USERNAME_KEY) || sessionStorage.getItem(USERNAME_KEY) || null;
}

export function isRemembered() {
    return localStorage.getItem(REMEMBER_KEY) === 'true';
}

// ─── JWT expiry ───────────────────────────────────────────────────────────────

/**
 * Decode a JWT payload (no signature verification — trust the server).
 * Returns null if the token is malformed or expired.
 */
export function decodeToken(token) {
    try {
        const base64Payload = token.split('.')[1];
        if (!base64Payload) return null;
        const decoded = JSON.parse(atob(base64Payload.replace(/-/g, '+').replace(/_/g, '/')));
        return decoded;
    } catch {
        return null;
    }
}

export function isTokenExpired(token) {
    if (!token) return true;
    const payload = decodeToken(token);
    if (!payload || !payload.exp) return true;
    // exp is in seconds; Date.now() is in ms
    return Date.now() >= payload.exp * 1000;
}

// ─── Last visited room ────────────────────────────────────────────────────────

export function saveLastRoom(roomCode) {
    if (roomCode) localStorage.setItem(LAST_ROOM_KEY, roomCode);
}

export function getLastRoom() {
    return localStorage.getItem(LAST_ROOM_KEY) || null;
}

export function clearLastRoom() {
    localStorage.removeItem(LAST_ROOM_KEY);
}
