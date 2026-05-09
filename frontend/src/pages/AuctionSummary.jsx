import React, { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import api from '../services/api';
import { Layout } from '../components/Layout';
import { Card, CardBody } from '../components/Card';
import { Trophy, ArrowLeft, Star, DollarSign, Activity, BrainCircuit, Sparkles, AlertCircle, CheckCircle2 } from 'lucide-react';
import { motion } from 'framer-motion';

const AuctionSummary = () => {
    const { code } = useParams();
    const navigate = useNavigate();
    const [summary, setSummary] = useState(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState('');

    const insightStatus = summary?.insightStatus || (summary?.insightsReady ? 'COMPLETED' : 'NOT_STARTED');

    useEffect(() => {
        fetchSummary();
    }, [code]);

    useEffect(() => {
        if (!summary || summary.insightStatus !== 'GENERATING') return;
        const id = setInterval(fetchSummary, 5000);
        return () => clearInterval(id);
    }, [summary]);

    const fetchSummary = async () => {
        try {
            const res = await api.get(`/rooms/${code}/summary`);
            const payload = res.data;
            if (!payload || !Array.isArray(payload.rankings)) {
                setError('Summary data is not available for this room.');
                return;
            }
            setSummary(payload);
            setError('');
        } catch (error) {
            const apiMessage = error?.response?.data?.message || error?.response?.data;
            setError(typeof apiMessage === 'string' ? apiMessage : 'Failed to load auction summary.');
        } finally {
            setLoading(false);
        }
    };

    if (loading && !summary) return <div className="min-h-screen bg-slate-900 flex items-center justify-center"><div className="animate-spin w-8 h-8 border-4 border-primary border-t-transparent rounded-full"></div></div>;

    if (!summary) {
        return (
            <Layout>
                <div className="max-w-3xl mx-auto py-16 text-center">
                    <h2 className="text-3xl font-black text-white">Summary Not Available</h2>
                    <p className="text-red-400 mt-3">{error || 'This auction summary could not be loaded.'}</p>
                    <div className="mt-6 flex items-center justify-center gap-3">
                        <button onClick={fetchSummary} className="px-4 py-2 rounded-lg bg-primary text-white hover:opacity-90 transition">Retry</button>
                        <button onClick={() => navigate('/lobby')} className="px-4 py-2 rounded-lg bg-slate-800 text-slate-200 border border-slate-700 hover:text-white transition">Back to Lobby</button>
                    </div>
                </div>
            </Layout>
        );
    }

    const InsightCard = ({ title, icon, value, subtext, gradient, isComputed }) => (
        <Card interactive className={`relative overflow-hidden bg-gradient-to-br ${gradient}`}>
            <CardBody className="p-6">
                <div className="absolute -right-4 -top-4 opacity-20 text-white transform rotate-12 scale-150">
                    {icon}
                </div>
                <div className="flex items-center gap-2 text-white/80 font-bold mb-4 uppercase tracking-wider text-sm relative z-10">
                    {icon} {title}
                    {isComputed && (
                        <span className="ml-auto text-xs bg-white/20 px-2 py-1 rounded-full text-white/70 font-normal">Calculated</span>
                    )}
                </div>
                {value ? (
                    <>
                        <h3 className="text-2xl font-black text-white mb-1">{value}</h3>
                        <p className="text-white/80 font-medium text-sm">{subtext}</p>
                    </>
                ) : (
                    <h3 className="text-xl font-bold text-white/50 italic">No Data</h3>
                )}
            </CardBody>
        </Card>
    );

    return (
        <Layout>
            <div className="max-w-6xl mx-auto">
                <div className="flex items-center justify-between mb-8">
                    <div>
                        <h1 className="text-4xl font-black text-white flex items-center gap-3">
                            <Trophy className="text-yellow-500" size={40} />
                            Auction Summary
                        </h1>
                        <p className="text-slate-400 mt-2 font-medium">Room {code.toUpperCase()} has concluded.</p>
                    </div>
                    <button onClick={() => navigate('/lobby')} className="flex items-center gap-2 px-4 py-2 bg-slate-800 text-white rounded-lg hover:bg-slate-700 transition">
                        <ArrowLeft size={18} /> Return to Lobby
                    </button>
                </div>

                {summary.isComputedFallback && (
                    <div className="mb-6 rounded-2xl border border-amber-500/30 bg-amber-500/10 px-5 py-4 flex items-center gap-3 text-amber-300">
                        <AlertCircle size={18} className="flex-shrink-0" />
                        <span className="font-semibold text-sm">AI insights are unavailable. Showing calculated analysis from auction data instead.</span>
                    </div>
                )}

                {insightStatus === 'COMPLETED' && !summary.isComputedFallback && (
                    <div className="mb-6 rounded-2xl border border-emerald-500/30 bg-emerald-500/10 px-5 py-4 flex items-center gap-3 text-emerald-300">
                        <CheckCircle2 size={18} className="flex-shrink-0" />
                        <span className="font-semibold text-sm">{summary.insightMessage || 'Post-auction intelligence generated successfully.'}</span>
                    </div>
                )}

                {insightStatus === 'GENERATING' && !summary.isComputedFallback && (
                    <div className="mb-6 rounded-2xl border border-primary/30 bg-primary/10 px-5 py-4 flex items-center gap-3 text-primary-light">
                        <div className="w-4 h-4 rounded-full border-2 border-primary border-t-transparent animate-spin" />
                        <span className="font-semibold text-sm">{summary.insightMessage || 'AI post-auction intelligence is being generated. Refreshing every 5 seconds.'}</span>
                    </div>
                )}

                {insightStatus === 'FAILED' && !summary.isComputedFallback && (
                    <div className="mb-6 rounded-2xl border border-rose-500/30 bg-rose-500/10 px-5 py-4 flex items-center gap-3 text-rose-300">
                        <Sparkles size={18} className="flex-shrink-0" />
                        <span className="font-semibold text-sm">{summary.insightMessage || 'AI generation failed. Statistical fallback is shown.'}</span>
                    </div>
                )}

                <div className="grid md:grid-cols-2 lg:grid-cols-4 gap-6 mb-12">
                    <InsightCard 
                        title="Best Buy (Value)" 
                        icon={<Star size={40}/>} 
                        value={summary.bestBuy?.playerName} 
                        subtext={`${summary.bestBuy?.teamName} - ${summary.bestBuy?.amount} Cr (Perf: ${summary.bestBuy?.performanceScore})`}
                        gradient="from-emerald-600 to-emerald-900"
                        isComputed={summary.bestBuy?.isComputedFallback}
                    />
                    <InsightCard 
                        title="Most Expensive" 
                        icon={<DollarSign size={40}/>} 
                        value={summary.mostExpensive?.playerName} 
                        subtext={`${summary.mostExpensive?.teamName} - ${summary.mostExpensive?.amount} Cr`}
                        gradient="from-rose-600 to-rose-900"
                        isComputed={summary.mostExpensive?.isComputedFallback}
                    />
                    <InsightCard 
                        title="Smart Buyer" 
                        icon={<BrainCircuit size={40}/>} 
                        value={summary.smartBuyer?.teamName} 
                        subtext={summary.smartBuyer?.metricInfo}
                        gradient="from-primary to-primary-dark"
                        isComputed={summary.smartBuyer?.isComputedFallback}
                    />
                    <InsightCard 
                        title="Aggressive Bidder" 
                        icon={<Activity size={40}/>} 
                        value={summary.mostAggressiveBidder?.teamName} 
                        subtext={summary.mostAggressiveBidder?.metricInfo}
                        gradient="from-amber-600 to-amber-900"
                        isComputed={summary.mostAggressiveBidder?.isComputedFallback}
                    />
                </div>

                <h2 className="text-2xl font-bold text-white mb-6 flex items-center gap-2">Final Leaderboard</h2>
                <div className="space-y-4">
                    {summary.rankings && summary.rankings.length > 0 ? (
                        summary.rankings.map((team, index) => (
                            <motion.div 
                                initial={{opacity:0, x:-20}} 
                                animate={{opacity:1, x:0}} 
                                transition={{delay: index*0.1}} 
                                key={team.teamName}
                                onClick={() => team.teamId && navigate(`/room/${code}/team/${team.teamId}`)}
                                className={`p-6 rounded-2xl border flex items-center justify-between cursor-pointer transition ${
                                    index === 0 ? 'bg-gradient-to-r from-yellow-500/20 to-slate-800 border-yellow-500/50 shadow-[0_0_20px_rgba(234,179,8,0.2)]' : 'bg-slate-800/50 border-slate-700 hover:border-slate-500'
                                }`}
                            >
                                <div className="flex items-center gap-6">
                                    <span className={`text-3xl font-black ${index === 0 ? 'text-yellow-500' : 'text-slate-500'}`}>#{index+1}</span>
                                    <div>
                                        <h3 className="text-xl font-bold text-white">{team.teamName}</h3>
                                        <div className="flex gap-4 mt-1 text-sm text-slate-400">
                                            <span>Squad: <strong className="text-white">{team.squadSize}</strong></span>
                                            <span>Spent: <strong className="text-white">{team.totalSpent} Cr</strong></span>
                                        </div>
                                    </div>
                                </div>
                                <div className="text-right">
                                    <div className="text-xs text-slate-400 uppercase font-bold tracking-wider mb-1">Strength Score</div>
                                    <div className={`text-3xl font-black ${index === 0 ? 'text-yellow-500' : 'text-primary-light'}`}>
                                        {team.strengthScore}
                                    </div>
                                    <div className="text-xs text-cyan-300 font-bold mt-1">Win %: {Number(team.winProbability || 0).toFixed(2)}</div>
                                    <div className="mt-2 h-2 w-44 bg-slate-800 rounded-full border border-slate-700 overflow-hidden ml-auto">
                                        <div className="h-full bg-gradient-to-r from-cyan-500 to-blue-500" style={{ width: `${Math.max(0, Math.min(100, Number(team.winProbability || 0)))}%` }} />
                                    </div>
                                </div>
                            </motion.div>
                        ))
                    ) : (
                        <div className="p-8 rounded-2xl border border-slate-700 bg-slate-800/50 text-center">
                            <p className="text-slate-400 text-lg">No team rankings available yet.</p>
                        </div>
                    )}
                </div>
            </div>
        </Layout>
    );
};

export default AuctionSummary;
