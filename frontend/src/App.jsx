import React from 'react';
import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import Login from './pages/Login';
import Register from './pages/Register';
import Lobby from './pages/Lobby';
import AuctionRoom from './pages/AuctionRoom';
import PlayersList from './pages/PlayersList';
import AuctionSummary from './pages/AuctionSummary';
import TeamDetails from './pages/TeamDetails';
import { Trophy } from 'lucide-react';

// ── Auth-gated route: shows a premium loading splash while session restores ──
const ProtectedRoute = ({ children }) => {
    const { user, isAuthLoading } = useAuth();

    if (isAuthLoading) {
        return (
            <div className="min-h-screen bg-slate-950 flex flex-col items-center justify-center gap-6">
                {/* Animated background glows */}
                <div className="absolute top-1/3 left-1/4 w-96 h-96 bg-blue-600/15 rounded-full blur-[120px] pointer-events-none" />
                <div className="absolute bottom-1/3 right-1/4 w-96 h-96 bg-purple-600/15 rounded-full blur-[120px] pointer-events-none" />

                <div className="relative flex flex-col items-center gap-4 z-10">
                    {/* Logo */}
                    <div className="flex items-center gap-3 mb-4">
                        <div className="p-3 bg-blue-500/10 border border-blue-500/20 rounded-2xl">
                            <Trophy className="text-blue-400" size={32} />
                        </div>
                        <span className="text-3xl font-black text-white tracking-tight">
                            IPL Auction<span className="text-blue-400">.</span>
                        </span>
                    </div>

                    {/* Spinner */}
                    <div className="w-10 h-10 rounded-full border-4 border-blue-500/30 border-t-blue-400 animate-spin" />
                    <p className="text-slate-400 text-sm font-medium tracking-wider uppercase animate-pulse">
                        Restoring session…
                    </p>
                </div>
            </div>
        );
    }

    if (!user) return <Navigate to="/login" replace />;
    return children;
};

const AppRoutes = () => {
    return (
        <Routes>
            <Route path="/login"    element={<Login />} />
            <Route path="/register" element={<Register />} />
            <Route path="/lobby"    element={<ProtectedRoute><Lobby /></ProtectedRoute>} />
            <Route path="/room/:code" element={<ProtectedRoute><AuctionRoom /></ProtectedRoute>} />
            <Route path="/room/:code/rankings" element={<ProtectedRoute><AuctionSummary /></ProtectedRoute>} />
            <Route path="/room/:code/team/:teamId" element={<ProtectedRoute><TeamDetails /></ProtectedRoute>} />
            <Route path="/players"  element={<ProtectedRoute><PlayersList /></ProtectedRoute>} />
            <Route path="*" element={<Navigate to="/lobby" replace />} />
        </Routes>
    );
};

function App() {
    return (
        <AuthProvider>
            <Router>
                <div className="min-h-screen bg-slate-900 text-white font-sans">
                    <AppRoutes />
                </div>
            </Router>
        </AuthProvider>
    );
}

export default App;
