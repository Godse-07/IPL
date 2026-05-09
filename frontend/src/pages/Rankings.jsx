import React, { useEffect, useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import api from '../services/api';
import { Layout } from '../components/Layout';
import { Card, CardBody } from '../components/Card';
import { Trophy, Medal, ArrowLeft } from 'lucide-react';
import { motion } from 'framer-motion';

const Rankings = () => {
    const { code } = useParams();
    const navigate = useNavigate();
    const [rankings, setRankings] = useState([]);
    const [loading, setLoading] = useState(true);

    useEffect(() => {
        const fetchRankings = async () => {
            try {
                const res = await api.get(`/rooms/${code}/rankings`);
                setRankings(res.data.data || []);
            } catch (err) {
                console.error("Failed to fetch rankings");
            } finally {
                setLoading(false);
            }
        };
        fetchRankings();
    }, [code]);

    const getRankStyle = (rank) => {
        if (rank === 1) return "bg-yellow-500/20 text-yellow-500 border border-yellow-500/50 shadow-[0_0_20px_rgba(234,179,8,0.3)]";
        if (rank === 2) return "bg-slate-300/20 text-slate-300 border border-slate-300/50";
        if (rank === 3) return "bg-amber-700/20 text-amber-600 border border-amber-700/50";
        return "bg-slate-800 border border-slate-700 text-slate-400";
    };

    const getRankIcon = (rank) => {
        if (rank === 1) return <Trophy size={32} className="text-yellow-500 mb-2" />;
        if (rank === 2) return <Medal size={28} className="text-slate-300 mb-2" />;
        if (rank === 3) return <Medal size={28} className="text-amber-600 mb-2" />;
        return <span className="text-2xl font-black mb-2">#{rank}</span>;
    };

    return (
        <Layout>
            <div className="max-w-5xl mx-auto pb-12">
                <button onClick={() => navigate('/lobby')} className="flex items-center gap-2 text-slate-400 hover:text-white mb-8 transition-colors">
                    <ArrowLeft size={16} /> Back to Lobby
                </button>

                <div className="text-center mb-12">
                    <h1 className="text-5xl font-black text-white mb-4 uppercase tracking-widest">Final Standings</h1>
                    <p className="text-xl text-primary-light font-mono bg-primary/10 inline-block px-6 py-2 rounded-full border border-primary/20">Room: {code}</p>
                </div>

                {loading ? (
                    <div className="flex justify-center py-20"><div className="animate-spin w-8 h-8 rounded-full border-4 border-primary border-t-transparent"></div></div>
                ) : (
                    <div className="space-y-4">
                        {rankings.map((team, index) => (
                            <motion.div 
                                initial={{opacity:0, y:20}} 
                                animate={{opacity:1, y:0}} 
                                transition={{delay: index * 0.1}} 
                                key={team.teamName}
                            >
                                <Card className={`relative overflow-hidden transition-all ${team.rank === 1 ? 'scale-[1.02] z-10' : ''}`}>
                                    <CardBody className={`p-6 flex flex-col md:flex-row items-center gap-6 ${getRankStyle(team.rank)}`}>
                                        <div className="flex flex-col items-center justify-center min-w-[80px]">
                                            {getRankIcon(team.rank)}
                                        </div>
                                        
                                        <div className="flex-1 text-center md:text-left">
                                            <h2 className="text-3xl font-black text-white tracking-tight">{team.teamName}</h2>
                                            <div className="flex flex-wrap justify-center md:justify-start gap-4 mt-2 text-sm font-bold">
                                                <span className="bg-background/50 px-3 py-1 rounded-md text-slate-300">Players: {team.totalPlayers}/25</span>
                                                <span className="bg-background/50 px-3 py-1 rounded-md text-slate-300">Overseas: {team.totalOverseas}/8</span>
                                                <span className="bg-background/50 px-3 py-1 rounded-md text-slate-300">Spent: ₹{(team.totalSpent / 10000000).toFixed(2)} Cr</span>
                                            </div>
                                        </div>

                                        <div className="bg-background/60 backdrop-blur-md px-8 py-4 rounded-2xl flex flex-col items-center border border-white/10 shadow-xl">
                                            <span className="text-[10px] text-slate-400 font-bold uppercase tracking-widest mb-1">Strength Score</span>
                                            <span className="text-4xl font-mono font-black text-white">{team.strengthScore.toFixed(1)}</span>
                                        </div>
                                    </CardBody>
                                </Card>
                            </motion.div>
                        ))}

                        {rankings.length === 0 && (
                            <div className="text-center text-slate-500 py-12 text-lg">No teams found or rankings not yet processed.</div>
                        )}
                    </div>
                )}
            </div>
        </Layout>
    );
};

export default Rankings;
