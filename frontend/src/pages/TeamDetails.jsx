import React, { useEffect, useState } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import api from '../services/api';
import { Layout } from '../components/Layout';
import { Card, CardBody } from '../components/Card';
import { ArrowLeft, Shield, Trophy, Users, BadgeIndianRupee, Activity, Sparkles, Target } from 'lucide-react';
import { motion } from 'framer-motion';
import { BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer } from 'recharts';

const TeamDetails = () => {
    const { code, teamId } = useParams();
    const navigate = useNavigate();
    const [team, setTeam] = useState(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState(null);

    useEffect(() => {
        const fetchTeam = async () => {
            try {
                const res = await api.get(`/rooms/${code}/team/${teamId}`);
                setTeam(res.data);
            } catch (err) {
                setError(err.response?.data?.message || "Failed to load team details");
            } finally {
                setLoading(false);
            }
        };
        fetchTeam();
        
        // Polling for live updates
        const interval = setInterval(fetchTeam, 6000);
        return () => clearInterval(interval);
    }, [code, teamId]);

    if (loading && !team) {
        return (
            <Layout>
                <div className="flex justify-center py-20"><div className="animate-spin w-8 h-8 rounded-full border-4 border-primary border-t-transparent"></div></div>
            </Layout>
        );
    }

    if (error || !team) {
        return (
            <Layout>
                <div className="max-w-4xl mx-auto py-12 text-center text-white">
                    <h2 className="text-2xl font-bold text-slate-300">Team Not Found</h2>
                    <p className="text-red-400 mt-2">{error}</p>
                    <button onClick={() => navigate(`/room/${code}`)} className="mt-6 px-4 py-2 bg-slate-800 rounded text-slate-300 hover:text-white border border-slate-700">Back to Room</button>
                </div>
            </Layout>
        );
    }

    const metrics = [
        { key: 'Batting', value: Number(team.insights?.battingStrengthScore || 0) },
        { key: 'Bowling', value: Number(team.insights?.bowlingStrengthScore || 0) },
        { key: 'Balance', value: Number(team.insights?.balanceScore || 0) },
        { key: 'Budget', value: Number(team.insights?.budgetEfficiencyScore || 0) },
    ];

    const renderXiList = (players = [], impactPlayer = '') => {
        const impact = String(impactPlayer || '').trim().toLowerCase();
        const safePlayers = (Array.isArray(players) ? players : []).filter((entry) => {
            const name = typeof entry === 'string' ? entry : entry?.name;
            return Boolean(String(name || '').trim());
        });
        return (
            <div className="grid sm:grid-cols-2 xl:grid-cols-3 gap-3">
                {safePlayers.map((entry, idx) => {
                    const name = typeof entry === 'string' ? entry : entry?.name;
                    const role = typeof entry === 'string' ? '' : entry?.role;
                    const isImpact = impact && String(name || '').trim().toLowerCase() === impact;
                    return (
                        <div
                            key={`${name}-${idx}`}
                            className={`rounded-xl border px-4 py-3 flex items-center justify-between ${isImpact ? 'bg-amber-500/10 border-amber-400/50' : 'bg-slate-900/50 border-slate-700/60'}`}
                        >
                            <div className="flex flex-col">
                                <span className="text-sm font-semibold text-white">{idx + 1}. {name}</span>
                                {role && <span className="text-xs text-slate-400">{role}</span>}
                            </div>
                            {isImpact && (
                                <span className="text-[10px] font-black uppercase tracking-wider px-2 py-1 rounded bg-amber-400/20 text-amber-300 border border-amber-400/40">
                                    Impact
                                </span>
                            )}
                        </div>
                    );
                })}
            </div>
        );
    };

    return (
        <Layout>
            <div className="max-w-6xl mx-auto space-y-6 pb-12">
                <Link to={`/room/${code}`} className="flex items-center gap-2 text-slate-400 hover:text-white transition-colors w-fit font-semibold">
                    <ArrowLeft size={18} /> Back to Auction Floor
                </Link>

                <div className="flex flex-col lg:flex-row gap-6">
                    {/* Left Column: Stats & Compositions */}
                    <div className="w-full lg:w-1/3 flex flex-col gap-6">
                        <Card className="relative overflow-hidden group">
                            <div className="absolute top-0 right-0 w-32 h-32 bg-primary/10 blur-[50px] rounded-full pointer-events-none group-hover:bg-primary/20 transition-all"></div>
                            <CardBody className="p-8">
                                <span className="inline-block px-3 py-1 bg-slate-800 border border-slate-700 text-slate-300 rounded-full text-xs font-bold uppercase tracking-widest mb-4 flex items-center gap-2 w-fit">
                                    <Shield size={14}/> Franchise
                                </span>
                                <h1 className="text-4xl font-black text-white mb-6 uppercase tracking-tight">{team.username}</h1>
                                
                                <div className="space-y-4">
                                    <div className="bg-slate-900/50 p-4 rounded-xl border border-slate-800/50">
                                        <div className="text-[10px] text-slate-500 uppercase font-black tracking-widest mb-1 flex items-center gap-1.5"><BadgeIndianRupee size={12}/> Budget Remaining</div>
                                        <div className="text-3xl font-mono font-black text-accent">₹{Number(team.budgetRemaining).toFixed(2)} Cr</div>
                                        <div className="text-xs text-slate-500 font-bold mt-2">Total Spent: ₹{Number(team.totalSpent).toFixed(2)} Cr</div>
                                    </div>

                                    <div className="grid grid-cols-2 gap-4">
                                        <div className="bg-slate-900/50 p-4 rounded-xl border border-slate-800/50 text-center">
                                            <Trophy size={16} className="text-yellow-500 mx-auto mb-2" />
                                            <div className="text-2xl font-black text-white">{team.strengthScore.toFixed(1)}</div>
                                            <div className="text-[10px] text-slate-400 font-bold uppercase mt-1">Strength</div>
                                        </div>
                                        <div className="bg-slate-900/50 p-4 rounded-xl border border-slate-800/50 text-center">
                                            <Users size={16} className="text-primary mx-auto mb-2" />
                                            <div className="text-2xl font-black text-white">{team.squadSize}<span className="text-sm text-slate-500">/25</span></div>
                                            <div className="text-[10px] text-slate-400 font-bold uppercase mt-1">Squad</div>
                                        </div>
                                    </div>

                                    <div className="bg-slate-900/50 p-4 rounded-xl border border-slate-800/50">
                                        <div className="text-[10px] text-slate-500 uppercase font-black tracking-widest mb-2">Win Probability</div>
                                        <div className="text-3xl font-black text-cyan-300 mb-3">{Number(team.insights?.winProbability || 0).toFixed(2)}%</div>
                                        <div className="h-3 w-full bg-slate-800 rounded-full overflow-hidden border border-slate-700">
                                            <div className="h-full bg-gradient-to-r from-cyan-500 to-blue-500" style={{ width: `${Math.max(0, Math.min(100, Number(team.insights?.winProbability || 0)))}%` }} />
                                        </div>
                                    </div>
                                </div>
                            </CardBody>
                        </Card>

                        <Card>
                            <CardBody className="p-6">
                                <h3 className="font-bold flex items-center gap-2 text-white mb-6"><Activity size={18}/> Composition Balance</h3>
                                
                                <div className="space-y-4 font-medium text-sm">
                                    <div className="flex justify-between items-center group">
                                        <span className="text-slate-400 group-hover:text-amber-400 transition-colors">Batsmen</span>
                                        <span className="font-bold text-white bg-slate-800 px-3 py-1 rounded border border-slate-700">{team.totalBatsmen}</span>
                                    </div>
                                    <div className="flex justify-between items-center group">
                                        <span className="text-slate-400 group-hover:text-green-400 transition-colors">Bowlers</span>
                                        <span className="font-bold text-white bg-slate-800 px-3 py-1 rounded border border-slate-700">{team.totalBowlers}</span>
                                    </div>
                                    <div className="flex justify-between items-center group">
                                        <span className="text-slate-400 group-hover:text-blue-400 transition-colors">All-rounders</span>
                                        <span className="font-bold text-white bg-slate-800 px-3 py-1 rounded border border-slate-700">{team.totalAllRounders}</span>
                                    </div>
                                    <div className="flex justify-between items-center group">
                                        <span className="text-slate-400 group-hover:text-purple-400 transition-colors">Wicketkeepers</span>
                                        <span className="font-bold text-white bg-slate-800 px-3 py-1 rounded border border-slate-700">{team.totalWicketkeepers}</span>
                                    </div>
                                    <div className="h-px bg-slate-800 my-2"></div>
                                    <div className="flex justify-between items-center">
                                        <span className="text-slate-400">Overseas Players</span>
                                        <span className={`font-bold px-3 py-1 rounded border ${team.totalOverseas >= 8 ? 'bg-red-500/20 text-red-400 border-red-500/30' : 'bg-slate-800 text-white border-slate-700'}`}>{team.totalOverseas} / 8</span>
                                    </div>
                                </div>
                            </CardBody>
                        </Card>
                    </div>

                    {/* Right Column: Intelligence + Roster */}
                    <div className="w-full lg:w-2/3 flex flex-col gap-4">
                        <h2 className="text-2xl font-black text-white px-2">Post-Auction Intelligence</h2>

                        {!team.insightsReady ? (
                            <Card>
                                <CardBody className="p-8 text-center">
                                    <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full border border-primary/30 bg-primary/10 text-primary-light text-xs font-bold uppercase tracking-wider">
                                        <Sparkles size={14} /> AI processing
                                    </div>
                                    <h3 className="text-xl font-bold text-white mt-4">Generating strategic team insights...</h3>
                                    <p className="text-slate-400 mt-2">This page auto-refreshes and will populate Playing XI, strengths, weaknesses, and win probability shortly.</p>
                                </CardBody>
                            </Card>
                        ) : (
                            <>
                                <Card>
                                    <CardBody className="p-6 space-y-4">
                                        <h3 className="font-bold flex items-center gap-2 text-white text-lg"><Target size={18} /> Playing XI (Batting First)</h3>
                                        {renderXiList(team.insights?.playingXiBattingFirst || [], team.insights?.impactPlayerBattingFirst)}
                                        <div className="text-sm text-amber-300 font-semibold">Impact Player: {team.insights?.impactPlayerBattingFirst || '-'}</div>
                                    </CardBody>
                                </Card>

                                <Card>
                                    <CardBody className="p-6 space-y-4">
                                        <h3 className="font-bold flex items-center gap-2 text-white text-lg"><Target size={18} /> Playing XI (Bowling First)</h3>
                                        {renderXiList(team.insights?.playingXiBowlingFirst || [], team.insights?.impactPlayerBowlingFirst)}
                                        <div className="text-sm text-amber-300 font-semibold">Impact Player: {team.insights?.impactPlayerBowlingFirst || '-'}</div>
                                    </CardBody>
                                </Card>

                                <Card>
                                    <CardBody className="p-6">
                                        <h3 className="font-bold flex items-center gap-2 text-white text-lg mb-4"><Activity size={18} /> Strength Analysis</h3>
                                        <div className="h-72 w-full">
                                            <ResponsiveContainer width="100%" height="100%">
                                                <BarChart data={metrics} margin={{ top: 5, right: 20, left: 0, bottom: 10 }}>
                                                    <CartesianGrid strokeDasharray="3 3" stroke="#334155" opacity={0.4} />
                                                    <XAxis dataKey="key" stroke="#94a3b8" tick={{ fontSize: 12 }} />
                                                    <YAxis domain={[0, 100]} stroke="#94a3b8" tick={{ fontSize: 12 }} />
                                                    <Tooltip cursor={{ fill: 'rgba(15,23,42,0.6)' }} contentStyle={{ background: '#020617', border: '1px solid #334155', borderRadius: 12, color: '#e2e8f0' }} />
                                                    <Bar dataKey="value" fill="#22d3ee" radius={[6, 6, 0, 0]} />
                                                </BarChart>
                                            </ResponsiveContainer>
                                        </div>
                                    </CardBody>
                                </Card>

                                <Card>
                                    <CardBody className="p-6">
                                        <h3 className="font-bold text-white text-lg mb-4">Weakness Analysis</h3>
                                        <div className="space-y-3">
                                            {(team.insights?.weaknesses || []).map((point, idx) => (
                                                <div key={idx} className="bg-rose-500/10 border border-rose-400/30 text-rose-100 rounded-xl px-4 py-3 text-sm font-medium">
                                                    {point}
                                                </div>
                                            ))}
                                            {(team.insights?.weaknesses || []).length === 0 && (
                                                <div className="text-slate-400 text-sm">No weaknesses generated yet.</div>
                                            )}
                                        </div>
                                    </CardBody>
                                </Card>

                                <Card>
                                    <CardBody className="p-6">
                                        <h3 className="font-bold text-white text-lg mb-4">Strength Insights</h3>
                                        <div className="space-y-3">
                                            {(team.insights?.strengths || []).map((point, idx) => (
                                                <div key={idx} className="bg-emerald-500/10 border border-emerald-400/30 text-emerald-100 rounded-xl px-4 py-3 text-sm font-medium">
                                                    {point}
                                                </div>
                                            ))}
                                            {(team.insights?.strengths || []).length === 0 && (
                                                <div className="text-slate-400 text-sm">No strengths generated yet.</div>
                                            )}
                                        </div>
                                        {team.insights?.summary && (
                                            <div className="mt-5 text-sm text-slate-300 bg-slate-900/60 border border-slate-700 rounded-xl p-4">
                                                {team.insights.summary}
                                            </div>
                                        )}
                                    </CardBody>
                                </Card>
                            </>
                        )}

                        <h2 className="text-2xl font-black text-white px-2 mt-4">Player Roster</h2>
                        
                        {team.squad.length === 0 ? (
                            <div className="bg-slate-800/30 border border-slate-700/50 rounded-2xl p-12 text-center text-slate-500 font-medium italic">
                                This franchise has not purchased any players yet.
                            </div>
                        ) : (
                            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                                {team.squad.map((player, idx) => (
                                    <motion.div initial={{opacity:0, y:10}} animate={{opacity:1, y:0}} transition={{delay: idx * 0.05}} key={player.id} className="bg-slate-800/40 border border-slate-700/50 rounded-2xl p-4 hover:border-primary/50 hover:bg-slate-800 transition-all group flex flex-col justify-between">
                                        <div className="flex justify-between items-start mb-3">
                                            <div>
                                                <h3 className="text-lg font-bold text-white mb-1 group-hover:text-primary-light transition-colors">{player.name}</h3>
                                                <div className="text-xs text-slate-400 flex items-center gap-2 font-medium">
                                                    <span>{player.role}</span>
                                                    <span className="w-1 h-1 rounded-full bg-slate-600"></span>
                                                    <span>{player.country}</span>
                                                </div>
                                            </div>
                                            <div className="text-right">
                                                <span className="text-[10px] text-slate-500 uppercase font-black tracking-widest block mb-0.5">Rating</span>
                                                <span className="bg-slate-900 border border-slate-700 px-2 py-0.5 rounded text-sm font-bold text-slate-300">{player.performanceScore}</span>
                                            </div>
                                        </div>
                                        <div className="bg-slate-900/60 p-3 rounded-lg flex justify-between items-center border border-slate-800">
                                            <div>
                                                <span className="text-[10px] text-slate-500 uppercase font-bold tracking-widest block mb-0.5">Base</span>
                                                <span className="font-mono text-slate-400 text-xs">₹{player.basePrice} Cr</span>
                                            </div>
                                            <div className="text-right">
                                                <span className="text-[10px] text-accent uppercase font-black tracking-widest block mb-0.5">Bought For</span>
                                                <span className="font-mono font-black text-white">₹{Number(player.boughtFor).toFixed(2)} Cr</span>
                                            </div>
                                        </div>
                                    </motion.div>
                                ))}
                            </div>
                        )}
                    </div>
                </div>
            </div>
        </Layout>
    );
};

export default TeamDetails;
