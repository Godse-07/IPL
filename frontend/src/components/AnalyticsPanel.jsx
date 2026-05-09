import React from 'react';
import { ResponsiveContainer, Radar, RadarChart, PolarGrid, PolarAngleAxis, PolarRadiusAxis, Tooltip, BarChart, Bar, XAxis, YAxis, CartesianGrid, Legend } from 'recharts';

export const AnalyticsPanel = ({ teams, maxBudget = 125, maxPlayersPerTeam = 25, bidHistory = [] }) => {

    const calculateStrength = (squad) => {
        let bat = 0, bowl = 0, ar = 0, wk = 0;
        squad.forEach(player => {
            if (player.role === 'Batsman') bat += player.performanceScore || 85;
            if (player.role === 'Bowler') bowl += player.performanceScore || 85;
            if (player.role === 'All-rounder') ar += player.performanceScore || 85;
            if (player.role === 'Wicketkeeper') wk += player.performanceScore || 85;
        });
        
        // Normalize out of 100 max per dimension for Radar scaling
        const normalize = (val) => Math.min(Math.round(val / 3), 100); 
        
        return [
            { subject: 'Batting', A: normalize(bat), fullMark: 100 },
            { subject: 'Bowling', A: normalize(bowl), fullMark: 100 },
            { subject: 'All-round', A: normalize(ar), fullMark: 100 },
            { subject: 'WK Dept', A: normalize(wk), fullMark: 100 },
            { subject: 'Balance', A: normalize((bat + bowl + ar + wk) / 4), fullMark: 100 },
        ];
    };

    const countRoles = (squad) => {
        let roles = { BAT: 0, BOWL: 0, AR: 0, WK: 0 };
        squad.forEach(player => {
            if (player.role === 'Batsman') roles.BAT++;
            if (player.role === 'Bowler') roles.BOWL++;
            if (player.role === 'All-rounder') roles.AR++;
            if (player.role === 'Wicketkeeper') roles.WK++;
        });
        return roles;
    };

    return (
        <div className="bg-slate-800/50 rounded-xl p-4 mt-4 border border-slate-700/50 w-full overflow-hidden">
            <h3 className="text-sm font-semibold text-slate-300 mb-4 flex items-center gap-2">
                <svg className="w-4 h-4 text-primary" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 19v-6a2 2 0 00-2-2H5a2 2 0 00-2 2v6a2 2 0 002 2h2a2 2 0 002-2zm0 0V9a2 2 0 012-2h2a2 2 0 012 2v10m-6 0a2 2 0 002 2h2a2 2 0 002-2m0 0V5a2 2 0 012-2h2a2 2 0 012 2v14a2 2 0 01-2 2h-2a2 2 0 01-2-2z" />
                </svg>
                Live Strength Analysis
            </h3>

            {bidHistory && bidHistory.length > 0 && (
                <div className="mb-6 bg-slate-900/40 p-3 rounded-xl border border-slate-700/30">
                    <h4 className="text-xs text-slate-400 font-bold mb-3 uppercase tracking-wider">Live Bid Trend</h4>
                    <div className="h-32 w-full">
                        <ResponsiveContainer width="100%" height="100%">
                            <BarChart data={[...bidHistory].reverse()} margin={{ top: 5, right: 5, left: -20, bottom: 0 }}>
                                <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" vertical={false} />
                                <XAxis dataKey="username" tick={{fill: '#64748b', fontSize: 10}} axisLine={false} tickLine={false} />
                                <YAxis tick={{fill: '#64748b', fontSize: 10}} axisLine={false} tickLine={false} />
                                <Tooltip contentStyle={{backgroundColor: '#0f172a', borderColor: '#1e293b', fontSize: 12}} itemStyle={{color: '#3b82f6'}} />
                                <Bar dataKey="amount" fill="#3b82f6" radius={[4, 4, 0, 0]} />
                            </BarChart>
                        </ResponsiveContainer>
                    </div>
                </div>
            )}

            <div className="space-y-4 max-h-[400px] overflow-y-auto custom-scrollbar pr-2">
                {teams.map(team => {
                    if(!team.squad || team.squad.length === 0) return null;
                    const strengthData = calculateStrength(team.squad);

                    return (
                        <div key={team.userId} className="bg-slate-900/40 p-4 rounded-xl border border-slate-700/30">
                            <div className="flex justify-between items-center mb-2">
                                <span className="text-sm font-bold text-white">{team.username}</span>
                                <span className="text-xs bg-slate-800 px-2 py-1 rounded text-slate-300 font-mono">Squad: {team.squad.length}/{maxPlayersPerTeam}</span>
                            </div>
                            
                            {/* Role Breakdown */}
                            <div className="flex gap-2 mb-4">
                                {Object.entries(countRoles(team.squad)).map(([role, count]) => (
                                    <div key={role} className="flex-1 bg-slate-800/50 rounded-lg p-2 text-center border border-slate-700/50">
                                        <div className="text-[9px] text-slate-500 uppercase font-bold tracking-wider">{role}</div>
                                        <div className="text-sm font-bold text-white">{count}</div>
                                    </div>
                                ))}
                            </div>

                            <div className="h-40 w-full mb-2">
                                <ResponsiveContainer width="100%" height="100%">
                                    <RadarChart cx="50%" cy="50%" outerRadius="80%" data={strengthData}>
                                        <PolarGrid stroke="#334155" />
                                        <PolarAngleAxis dataKey="subject" tick={{ fill: '#94a3b8', fontSize: 10 }} />
                                        <Radar name={team.username} dataKey="A" stroke="#3b82f6" fill="#3b82f6" fillOpacity={0.6} />
                                        <Tooltip contentStyle={{ backgroundColor: '#0f172a', borderColor: '#1e293b' }} />
                                    </RadarChart>
                                </ResponsiveContainer>
                            </div>
                            
                            {/* Budget BarChart Replacement */}
                            <div className="mt-4 h-16 w-full">
                                <ResponsiveContainer width="100%" height="100%">
                                    <BarChart layout="vertical" data={[{
                                        name: 'Budget',
                                        Spent: parseFloat(Math.max(0, maxBudget - team.budgetRemaining).toFixed(2)),
                                        Remaining: parseFloat(Number(team.budgetRemaining).toFixed(2))
                                    }]} margin={{ top: 0, right: 0, left: 0, bottom: 0 }}>
                                        <XAxis type="number" hide domain={[0, maxBudget]} />
                                        <YAxis type="category" dataKey="name" hide />
                                        <Tooltip cursor={{fill: 'transparent'}} contentStyle={{backgroundColor: '#0f172a', borderColor: '#1e293b', fontSize: 12}} />
                                        <Bar dataKey="Spent" stackId="a" fill="#ef4444" radius={[4, 0, 0, 4]} />
                                        <Bar dataKey="Remaining" stackId="a" fill="#22c55e" radius={[0, 4, 4, 0]} />
                                    </BarChart>
                                </ResponsiveContainer>
                            </div>
                        </div>
                    );
                })}
                {teams.every(t => !t.squad || t.squad.length === 0) && (
                    <div className="text-center text-slate-500 text-xs py-10">
                        Analytics will generate after first purchase.
                    </div>
                )}
            </div>
        </div>
    );
};
