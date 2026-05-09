import React, { useState, useEffect } from 'react';
import api from '../services/api';
import { Card, CardBody } from './Card';
import { Search, X } from 'lucide-react';
import { motion, AnimatePresence } from 'framer-motion';

export const PlayerCatalogDrawer = ({ isOpen, onClose, currentPlayerId, roomCode }) => {
    const [players, setPlayers] = useState([]);
    const [searchTerm, setSearchTerm] = useState('');
    const [roleFilter, setRoleFilter] = useState('ALL');
    const [categoryFilter, setCategoryFilter] = useState('ALL');
    const [statusFilter, setStatusFilter] = useState('ALL');
    const [loading, setLoading] = useState(true);

    useEffect(() => {
        if (isOpen && roomCode) {
            const fetchPlayers = async () => {
                setLoading(true);
                try {
                    const res = await api.get(`/rooms/${roomCode}/catalog`);
                    setPlayers(res.data);
                } catch (err) {
                    console.error("Failed to fetch players", err);
                } finally {
                    setLoading(false);
                }
            };
            fetchPlayers();
        }
    }, [isOpen, roomCode]);

    const filteredPlayers = players
        .filter(p => {
            if (statusFilter === 'ALL') return true;
            if (statusFilter === 'SOLD') return p.isSold;
            if (statusFilter === 'REMAINING') return !p.isSold && p.id !== currentPlayerId;
            if (statusFilter === 'ACTIVE') return p.id === currentPlayerId;
            return true;
        })
        .filter(p => p.name.toLowerCase().includes(searchTerm.toLowerCase()))
        .filter(p => roleFilter === 'ALL' || p.role === roleFilter)
        .filter(p => categoryFilter === 'ALL' || p.category === categoryFilter)
        .sort((a, b) => {
            // Push currently active player to the very top
            if (a.id === currentPlayerId) return -1;
            if (b.id === currentPlayerId) return 1;
            // Push sold to bottom
            if (a.isSold && !b.isSold) return 1;
            if (!a.isSold && b.isSold) return -1;
            return b.basePrice - a.basePrice;
        });

    return (
        <AnimatePresence>
            {isOpen && (
                <>
                    <motion.div 
                        initial={{ opacity: 0 }} 
                        animate={{ opacity: 1 }} 
                        exit={{ opacity: 0 }} 
                        className="fixed inset-0 bg-black/60 backdrop-blur-sm z-40"
                        onClick={onClose}
                    />
                    <motion.div 
                        initial={{ x: '100%' }} 
                        animate={{ x: 0 }} 
                        exit={{ x: '100%' }} 
                        transition={{ type: 'spring', damping: 25, stiffness: 200 }}
                        className="fixed top-0 right-0 w-full md:w-[600px] h-full bg-[#0f172a] shadow-2xl z-50 border-l border-slate-700/50 flex flex-col"
                    >
                        <div className="p-6 border-b border-slate-800 flex justify-between items-center bg-slate-900/50">
                            <div>
                                <h2 className="text-2xl font-black text-white">Live Catalog</h2>
                                <p className="text-xs text-slate-400">Scout players while bidding</p>
                            </div>
                            <button onClick={onClose} className="p-2 hover:bg-slate-800 rounded-full text-slate-400 hover:text-white transition-colors">
                                <X size={24} />
                            </button>
                        </div>

                        <div className="p-4 bg-slate-900 border-b border-slate-800 flex flex-col gap-3">
                            <div className="relative">
                                <Search className="absolute left-4 top-1/2 -translate-y-1/2 text-slate-500" size={18} />
                                <input 
                                    type="text" 
                                    placeholder="Search by name..." 
                                    className="w-full bg-slate-800 border border-slate-700 rounded-lg py-2.5 pl-12 pr-4 text-sm text-white focus:outline-none focus:border-primary/50"
                                    value={searchTerm}
                                    onChange={(e) => setSearchTerm(e.target.value)}
                                />
                            </div>
                            <div className="flex gap-2">
                                <select 
                                    value={roleFilter} 
                                    onChange={(e) => setRoleFilter(e.target.value)}
                                    className="flex-1 bg-slate-800 border border-slate-700 rounded-lg py-2 px-3 text-xs text-white focus:outline-none focus:border-primary/50 appearance-none"
                                >
                                    <option value="ALL">All Roles</option>
                                    <option value="Batsman">Batsman</option>
                                    <option value="Bowler">Bowler</option>
                                    <option value="All-rounder">All-rounder</option>
                                    <option value="Wicketkeeper">Wicketkeeper</option>
                                </select>
                                
                                <select 
                                    value={categoryFilter} 
                                    onChange={(e) => setCategoryFilter(e.target.value)}
                                    className="flex-1 bg-slate-800 border border-slate-700 rounded-lg py-2 px-3 text-xs text-white focus:outline-none focus:border-primary/50 appearance-none"
                                >
                                    <option value="ALL">All Categories</option>
                                    <option value="Marquee">Marquee</option>
                                    <option value="Regular">Regular</option>
                                    <option value="Uncapped">Uncapped</option>
                                </select>

                                <select 
                                    value={statusFilter} 
                                    onChange={(e) => setStatusFilter(e.target.value)}
                                    className="flex-1 bg-slate-800 border border-slate-700 rounded-lg py-2 px-3 text-xs text-white focus:outline-none focus:border-primary/50 appearance-none"
                                >
                                    <option value="ALL">All Status</option>
                                    <option value="ACTIVE">Active</option>
                                    <option value="REMAINING">Remaining</option>
                                    <option value="SOLD">Sold</option>
                                </select>
                            </div>
                        </div>

                        <div className="flex-1 overflow-y-auto p-4 custom-scrollbar">
                            {loading ? (
                                <div className="flex justify-center py-20"><div className="animate-spin w-8 h-8 rounded-full border-4 border-primary border-t-transparent"></div></div>
                            ) : (
                                <div className="flex flex-col gap-3">
                                    {filteredPlayers.map(player => (
                                        <div key={player.id} className={`flex bg-slate-800/50 rounded-lg p-3 border ${player.id === currentPlayerId ? 'border-primary shadow-[0_0_15px_rgba(59,130,246,0.3)]' : 'border-slate-700/50'} ${player.isSold ? 'opacity-50 grayscale' : ''} transition-all`}>
                                            <div className="flex-1">
                                                <div className="flex items-center gap-2 mb-1">
                                                    <h3 className="font-bold text-white text-base">{player.name}</h3>
                                                    {player.id === currentPlayerId && <span className="bg-primary px-2 py-0.5 rounded text-[10px] font-bold text-white flex items-center gap-1"><span className="w-1.5 h-1.5 rounded-full bg-white animate-pulse"></span>ACTIVE</span>}
                                                    {player.isSold && <span className="bg-red-500/20 text-red-400 px-2 py-0.5 rounded text-[10px] font-bold">SOLD</span>}
                                                    {!player.isSold && player.id !== currentPlayerId && <span className="bg-green-500/20 text-green-400 px-2 py-0.5 rounded text-[10px] font-bold">REMAINING</span>}
                                                </div>
                                                <div className="text-[11px] text-slate-400 flex gap-2">
                                                    <span>{player.role}</span>•<span>{player.country}</span>•<span>{player.category || 'Regular'}</span>
                                                </div>
                                            </div>
                                            <div className="text-right flex flex-col justify-between">
                                                <div>
                                                    <div className="text-[10px] text-slate-500 uppercase font-bold tracking-wider">Base Price</div>
                                                    <div className="font-mono font-bold text-primary-light">₹{Number(player.basePrice).toFixed(2)} Cr</div>
                                                </div>
                                                {player.isSold && player.buyerName ? (
                                                    <div className="mt-2 text-[10px] text-slate-300 bg-slate-900 border border-slate-700/50 px-2 py-1.5 rounded-lg text-right">
                                                        <span className="font-bold text-slate-500 tracking-wider">SOLD FOR</span><br/>
                                                        <span className="font-mono text-accent font-bold text-sm">₹{Number(player.boughtFor).toFixed(2)} Cr</span><br/>
                                                        <span className="text-slate-500">to </span> <span className="text-white font-bold">{player.buyerName}</span>
                                                    </div>
                                                ) : (
                                                    <div className="text-[10px] text-slate-500 mt-2 uppercase font-bold bg-slate-900/50 px-2 py-1 rounded inline-block">Score: {player.performanceScore || 0}</div>
                                                )}
                                            </div>
                                        </div>
                                    ))}
                                    {filteredPlayers.length === 0 && <div className="text-center text-slate-500 py-10 text-sm">No players match your filters.</div>}
                                </div>
                            )}
                        </div>
                    </motion.div>
                </>
            )}
        </AnimatePresence>
    );
};
