import React, { useState, useEffect } from 'react';
import api from '../services/api';
import { Layout } from '../components/Layout';
import { Card, CardBody } from '../components/Card';
import { Search, Info, Filter } from 'lucide-react';
import { motion } from 'framer-motion';

const PlayersList = () => {
    const [players, setPlayers] = useState([]);
    const [searchTerm, setSearchTerm] = useState('');
    const [roleFilter, setRoleFilter] = useState('ALL');
    const [categoryFilter, setCategoryFilter] = useState('ALL');
    const [sortBy, setSortBy] = useState('basePrice_desc');
    const [loading, setLoading] = useState(true);

    useEffect(() => {
        const fetchPlayers = async () => {
            try {
                const res = await api.get('/players');
                setPlayers(res.data);
            } catch (err) {
                console.error("Failed to fetch players", err);
            } finally {
                setLoading(false);
            }
        };
        fetchPlayers();
    }, []);

    const filteredAndSortedPlayers = players
        .filter(p => p.name.toLowerCase().includes(searchTerm.toLowerCase()))
        .filter(p => roleFilter === 'ALL' || p.role === roleFilter)
        .filter(p => categoryFilter === 'ALL' || p.category === categoryFilter)
        .sort((a, b) => {
            if (sortBy === 'basePrice_desc') return b.basePrice - a.basePrice;
            if (sortBy === 'basePrice_asc') return a.basePrice - b.basePrice;
            if (sortBy === 'performance_desc') return (b.performanceScore || 0) - (a.performanceScore || 0);
            if (sortBy === 'strikeRate_desc') return (b.strikeRate || 0) - (a.strikeRate || 0);
            return 0;
        });

    return (
        <Layout>
            <div className="max-w-6xl mx-auto">
                <div className="mb-10">
                    <h1 className="text-4xl font-black text-white mb-2">Players Catalog</h1>
                    <p className="text-slate-400">Browse the entire auction manifest and scout for your franchise.</p>
                </div>

                <div className="grid lg:grid-cols-4 gap-8 mb-8">
                    <Card className="lg:col-span-4 p-4 sticky top-4 z-10 bg-background/95 backdrop-blur-xl border-slate-700/50">
                        <div className="flex flex-col md:flex-row gap-4">
                            <div className="flex-1 relative">
                                <Search className="absolute left-4 top-1/2 -translate-y-1/2 text-slate-500" size={20} />
                                <input 
                                    type="text" 
                                    placeholder="Search by name..." 
                                    className="w-full bg-slate-800/50 border border-slate-700 rounded-xl py-3 pl-12 pr-4 text-white focus:outline-none focus:border-primary/50 transition-colors"
                                    value={searchTerm}
                                    onChange={(e) => setSearchTerm(e.target.value)}
                                />
                            </div>
                            
                            <div className="flex gap-4">
                                <select 
                                    value={roleFilter} 
                                    onChange={(e) => setRoleFilter(e.target.value)}
                                    className="bg-slate-800/50 border border-slate-700 rounded-xl py-3 px-4 text-white focus:outline-none focus:border-primary/50 appearance-none min-w-[150px]"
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
                                    className="bg-slate-800/50 border border-slate-700 rounded-xl py-3 px-4 text-white focus:outline-none focus:border-primary/50 appearance-none min-w-[150px]"
                                >
                                    <option value="ALL">All Categories</option>
                                    <option value="Marquee">Marquee</option>
                                    <option value="Regular">Regular</option>
                                    <option value="Uncapped">Uncapped</option>
                                </select>
                                
                                <select 
                                    value={sortBy} 
                                    onChange={(e) => setSortBy(e.target.value)}
                                    className="bg-slate-800/50 border border-slate-700 rounded-xl py-3 px-4 text-white focus:outline-none focus:border-primary/50 appearance-none min-w-[200px]"
                                >
                                    <option value="basePrice_desc">Price (High to Low)</option>
                                    <option value="basePrice_asc">Price (Low to High)</option>
                                    <option value="performance_desc">Performance Score</option>
                                    <option value="strikeRate_desc">Strike Rate</option>
                                </select>
                            </div>
                        </div>
                    </Card>
                </div>

                {loading ? (
                    <div className="flex justify-center py-20"><div className="animate-spin w-8 h-8 rounded-full border-4 border-primary border-t-transparent"></div></div>
                ) : (
                    <div className="grid md:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-6">
                        {filteredAndSortedPlayers.map(player => (
                            <motion.div initial={{opacity:0, scale:0.9}} animate={{opacity:1, scale:1}} key={player.id}>
                                <Card interactive className="h-full hover:border-primary/30 transition-all group">
                                    <CardBody className="p-5 flex flex-col h-full relative overflow-hidden">
                                        <div className="absolute top-0 right-0 w-32 h-32 bg-primary/5 rounded-full blur-2xl -mr-10 -mt-10 group-hover:bg-primary/20 transition-all"></div>
                                        
                                        <div className="flex justify-between items-start mb-4 relative z-10">
                                            <div className="flex gap-2">
                                                <span className="px-3 py-1 bg-slate-800 border border-slate-700 text-slate-300 rounded-md text-xs font-bold uppercase tracking-widest">{player.role}</span>
                                                {player.category && <span className="px-3 py-1 bg-secondary/20 border border-secondary/30 text-secondary-light rounded-md text-xs font-bold uppercase tracking-widest">{player.category}</span>}
                                            </div>
                                        </div>
                                        
                                        <h3 className="text-xl font-black text-white mb-1 relative z-10">{player.name}</h3>
                                        <p className="text-sm font-bold text-slate-400 mb-6 uppercase tracking-wider relative z-10">{player.country}</p>
                                        
                                        <div className="grid grid-cols-2 gap-4 mt-auto relative z-10">
                                            <div className="bg-slate-900/50 p-3 rounded-lg border border-slate-800">
                                                <div className="text-[10px] text-slate-500 font-bold uppercase">Base Price</div>
                                                <div className="font-mono text-accent font-bold">₹{Number(player.basePrice).toFixed(2)} Cr</div>
                                            </div>
                                            <div className="bg-slate-900/50 p-3 rounded-lg border border-slate-800">
                                                <div className="text-[10px] text-slate-500 font-bold uppercase">Score</div>
                                                <div className="font-mono text-white font-bold">{player.performanceScore || 0}</div>
                                            </div>
                                            <div className="bg-slate-900/50 p-3 rounded-lg border border-slate-800">
                                                <div className="text-[10px] text-slate-500 font-bold uppercase">Matches</div>
                                                <div className="font-mono text-white font-bold">{player.matchesPlayed || 0}</div>
                                            </div>
                                            <div className="bg-slate-900/50 p-3 rounded-lg border border-slate-800">
                                                <div className="text-[10px] text-slate-500 font-bold uppercase">Strike Rate</div>
                                                <div className="font-mono text-white font-bold">{player.strikeRate || 0}</div>
                                            </div>
                                        </div>
                                    </CardBody>
                                </Card>
                            </motion.div>
                        ))}
                    </div>
                )}
            </div>
        </Layout>
    );
};

export default PlayersList;
