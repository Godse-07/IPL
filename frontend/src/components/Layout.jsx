import React from 'react';
import { useAuth } from '../context/AuthContext';
import { useNavigate } from 'react-router-dom';
import { LogOut, Trophy, Users } from 'lucide-react';

const Navbar = () => {
    const { user, logout } = useAuth();
    const navigate = useNavigate();

    const handleLogout = () => {
        logout();
        navigate('/login');
    };

    if (!user) return null;

    return (
        <header className="sticky top-0 z-50 w-full backdrop-blur-md bg-background/80 border-b border-slate-800/50">
            <div className="max-w-7xl mx-auto px-4 h-16 flex items-center justify-between">
                <div className="flex items-center gap-2 cursor-pointer" onClick={() => navigate('/lobby')}>
                    <div className="p-1.5 bg-primary/10 rounded-lg">
                        <Trophy className="text-primary-light" size={20} />
                    </div>
                    <span className="text-xl font-black font-sans tracking-tight text-white">
                        IPL Auction<span className="text-primary-light">.</span>
                    </span>
                </div>
                <div className="flex items-center gap-6">
                    <button 
                        onClick={() => navigate('/players')}
                        className="flex items-center gap-2 text-sm font-bold text-slate-300 hover:text-white transition-colors"
                    >
                        <Users size={16} /> Players Catalog
                    </button>
                    <div className="flex items-center gap-4 border-l border-slate-700 pl-6">
                        <div className="text-sm text-slate-400">
                            Welcome, <span className="text-white font-semibold">{user.username}</span>
                        </div>
                    <button 
                        onClick={handleLogout}
                        className="flex items-center gap-2 px-3 py-1.5 rounded-lg text-sm font-medium text-slate-400 hover:text-white hover:bg-slate-800 transition-colors"
                    >
                        <LogOut size={16} />
                        Logout
                    </button>
                    </div>
                </div>
            </div>
        </header>
    );
};

const Footer = () => (
    <footer className="w-full border-t border-slate-800/50 bg-background py-6 mt-auto">
        <div className="max-w-7xl mx-auto px-4 text-center text-sm text-slate-500 font-medium">
            © {new Date().getFullYear()} IPL Auction Game • Built for demonstration.
        </div>
    </footer>
);

export const Layout = ({ children }) => {
    return (
        <div className="min-h-screen bg-background flex flex-col font-sans">
            <Navbar />
            <main className="flex-1 w-full max-w-7xl mx-auto px-4 py-8 relative">
                {/* Global Background Glow map */}
                <div className="absolute top-0 left-1/2 -translate-x-1/2 w-full max-w-3xl h-full pointer-events-none overflow-hidden -z-10">
                    <div className="absolute top-[-10%] left-[-10%] w-[40%] h-[40%] bg-primary-dark/20 rounded-full blur-[100px]"></div>
                    <div className="absolute bottom-[-10%] right-[-10%] w-[40%] h-[40%] bg-secondary-dark/20 rounded-full blur-[100px]"></div>
                </div>
                {children}
            </main>
            <Footer />
        </div>
    );
};
