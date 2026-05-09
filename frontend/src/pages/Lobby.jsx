import React, { useState, useEffect } from 'react';
import api from '../services/api';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { Layout } from '../components/Layout';
import { Card, CardBody } from '../components/Card';
import AnimatedInput from '../components/AnimatedInput';
import AnimatedButton from '../components/AnimatedButton';
import { Plus, LogIn, Play, AlertCircle } from 'lucide-react';
import { motion } from 'framer-motion';

const Lobby = () => {
    const ALLOWED_BUDGETS = [100, 125, 150];
    const ALLOWED_TIMERS = [30, 45, 60];
    const ALLOWED_SQUAD_SIZES = [15, 20, 25];

    const [roomCode, setRoomCode] = useState('');
    const [joinCode, setJoinCode] = useState('');
    const [myRooms, setMyRooms] = useState([]);
    const [publicRooms, setPublicRooms] = useState([]);
    const [loadingCreate, setLoadingCreate] = useState(false);
    const [loadingJoin, setLoadingJoin] = useState(false);
    const [loadingPublic, setLoadingPublic] = useState(false);
    const [gameMode, setGameMode] = useState('FULL');
    const [isPrivate, setIsPrivate] = useState(false);
    const [baseBudget, setBaseBudget] = useState(125.0);
    const [timerDurationSeconds, setTimerDurationSeconds] = useState(60);
    const [maxPlayersPerTeam, setMaxPlayersPerTeam] = useState(25);
    const { lastRoom } = useAuth();
    const navigate = useNavigate();

    useEffect(() => {
        fetchMyRooms();
        fetchPublicRooms();

        const intervalId = setInterval(() => {
            fetchPublicRooms();
        }, 8000);

        return () => clearInterval(intervalId);
    }, []);

    const fetchPublicRooms = async () => {
        setLoadingPublic(true);
        try {
            const res = await api.get('/rooms/public');
            setPublicRooms(res.data || []);
        } catch (error) {
            console.error("Failed to fetch public rooms");
        } finally {
            setLoadingPublic(false);
        }
    };

    const fetchMyRooms = async () => {
        try {
            const res = await api.get('/rooms/me');
            setMyRooms(res.data || []);
        } catch (error) {
            console.error("Failed to fetch my rooms");
        }
    };

    const handleCreateRoom = async () => {
        const normalizedRoomCode = roomCode.trim().toUpperCase();
        if (!normalizedRoomCode) return;

        const selectedBudget = ALLOWED_BUDGETS.includes(baseBudget) ? baseBudget : 125;
        const selectedTimer = ALLOWED_TIMERS.includes(timerDurationSeconds) ? timerDurationSeconds : 60;
        const selectedSquadSize = ALLOWED_SQUAD_SIZES.includes(maxPlayersPerTeam) ? maxPlayersPerTeam : 25;

        setLoadingCreate(true);
        try {
            const res = await api.post('/rooms', { 
                roomCode: normalizedRoomCode,
                baseBudget: selectedBudget,
                gameMode,
                isPrivate,
                timerDurationSeconds: selectedTimer,
                maxPlayersPerTeam: selectedSquadSize
            });
            navigate(`/room/${res.data.roomCode}`);
        } catch (error) {
            const msg = error.response?.data?.message || error.response?.data || 'Unknown error';
            alert('Failed to create room: ' + msg);
        } finally {
            setLoadingCreate(false);
        }
    };

    const handleJoinRoom = async () => {
        const normalizedJoinCode = joinCode.trim().toUpperCase();
        if (!normalizedJoinCode) return;
        setLoadingJoin(true);
        try {
            const res = await api.post(`/rooms/${normalizedJoinCode}/join`);
            navigate(`/room/${res.data.roomCode}`);
        } catch (error) {
            const msg = error.response?.data?.message || error.response?.data || 'Unknown error';
            alert('Failed to join room: ' + msg);
        } finally {
            setLoadingJoin(false);
        }
    };

    const handleJoinPublicRoom = async (roomCodeToJoin) => {
        try {
            const res = await api.post(`/rooms/${roomCodeToJoin}/join`);
            navigate(`/room/${res.data.roomCode}`);
        } catch (error) {
            const msg = error.response?.data?.message || error.response?.data || 'Unknown error';
            alert('Failed to join room: ' + msg);
        }
    };

    return (
        <Layout>
            <div className="max-w-4xl mx-auto">
                <div className="mb-12 text-center">
                    <h1 className="text-4xl font-black text-white mb-3">Game Lobby</h1>
                    <p className="text-slate-400">Create a new auction room or join an existing session.</p>
                </div>

                {lastRoom && (
                    <motion.div 
                        initial={{ opacity: 0, y: -20 }}
                        animate={{ opacity: 1, y: 0 }}
                        className="mb-10 p-1 bg-gradient-to-r from-primary/50 via-primary-light/30 to-primary/50 rounded-2xl"
                    >
                        <div className="bg-slate-900/90 backdrop-blur-xl p-6 rounded-[14px] flex flex-col md:flex-row items-center justify-between gap-6 border border-white/5">
                            <div className="flex items-center gap-4">
                                <div className="p-3 bg-primary/20 rounded-xl">
                                    <Play className="text-primary-light fill-primary-light" size={24} />
                                </div>
                                <div>
                                    <h3 className="text-white font-black text-xl">Continue Auction?</h3>
                                    <p className="text-slate-400 text-sm">You were recently in room <span className="text-primary-light font-bold">#{lastRoom}</span>. Jump back in!</p>
                                </div>
                            </div>
                            <div className="flex gap-3 w-full md:w-auto">
                                <button 
                                    onClick={() => navigate(`/room/${lastRoom}`)}
                                    className="flex-1 md:flex-none px-8 py-3 bg-primary hover:bg-primary-light text-white font-black rounded-xl transition-all shadow-lg shadow-primary/20 hover:scale-[1.02] active:scale-[0.98]"
                                >
                                    Jump In
                                </button>
                            </div>
                        </div>
                    </motion.div>
                )}

                <div className="grid md:grid-cols-2 gap-8">
                    <Card interactive>
                        <CardBody className="p-8 flex flex-col h-full">
                            <div className="w-14 h-14 bg-primary/10 rounded-xl flex items-center justify-center mb-6 text-primary border border-primary/20">
                                <Plus size={28} />
                            </div>
                            <h2 className="text-2xl font-bold text-white mb-2">Create Room</h2>
                            <p className="text-slate-400 mb-8 text-sm flex-1 leading-relaxed">Host a private auction room. Set the base rules, invite your friends, and start building your ultimate franchise.</p>
                            
                            <div className="space-y-4 mt-auto">
                                <div className="space-y-4">
                                    <AnimatedInput 
                                        label="Room Code Tag" 
                                        value={roomCode} 
                                        onChange={e => setRoomCode(e.target.value)} 
                                    />
                                    
                                    <div className="flex gap-2 text-sm">
                                        <label className={`flex-1 border rounded-lg p-3 cursor-pointer transition flex flex-col gap-1 ${gameMode === 'QUICK' ? 'border-primary/50 bg-primary/10 hover:bg-primary/20' : 'border-slate-700 bg-slate-800/50 hover:bg-slate-700'}`}>
                                            <div className="flex items-center justify-between">
                                                <span className="text-white font-bold">Quick Mode</span>
                                                <input type="radio" checked={gameMode === 'QUICK'} onChange={() => setGameMode('QUICK')} className="accent-primary" />
                                            </div>
                                            <span className="text-slate-400 text-xs text-left">24-30 Players</span>
                                        </label>
                                        <label className={`flex-1 border rounded-lg p-3 cursor-pointer transition flex flex-col gap-1 ${gameMode === 'FULL' ? 'border-primary/50 bg-primary/10 hover:bg-primary/20' : 'border-slate-700 bg-slate-800/50 hover:bg-slate-700'}`}>
                                            <div className="flex items-center justify-between">
                                                <span className="text-white font-bold">Full Auction</span>
                                                <input type="radio" checked={gameMode === 'FULL'} onChange={() => setGameMode('FULL')} className="accent-primary" />
                                            </div>
                                            <span className="text-slate-400 text-xs text-left">All Players</span>
                                        </label>
                                    </div>

                                    <div className="grid grid-cols-3 gap-2">
                                        <div className="flex flex-col gap-1">
                                            <label className="text-xs text-slate-400 font-bold ml-1">Budget</label>
                                            <select value={baseBudget} onChange={e => setBaseBudget(parseFloat(e.target.value))} className="bg-slate-800 border border-slate-700 text-white rounded-lg p-2 text-sm outline-none focus:border-primary">
                                                <option value="100.0">100 Cr</option>
                                                <option value="125.0">125 Cr</option>
                                                <option value="150.0">150 Cr</option>
                                            </select>
                                        </div>
                                        <div className="flex flex-col gap-1">
                                            <label className="text-xs text-slate-400 font-bold ml-1">Timer</label>
                                            <select value={timerDurationSeconds} onChange={e => setTimerDurationSeconds(parseInt(e.target.value))} className="bg-slate-800 border border-slate-700 text-white rounded-lg p-2 text-sm outline-none focus:border-primary">
                                                <option value="30">30 Sec</option>
                                                <option value="45">45 Sec</option>
                                                <option value="60">60 Sec</option>
                                            </select>
                                        </div>
                                        <div className="flex flex-col gap-1">
                                            <label className="text-xs text-slate-400 font-bold ml-1">Squad Max</label>
                                            <select value={maxPlayersPerTeam} onChange={e => setMaxPlayersPerTeam(parseInt(e.target.value))} className="bg-slate-800 border border-slate-700 text-white rounded-lg p-2 text-sm outline-none focus:border-primary">
                                                <option value="15">15 Players</option>
                                                <option value="20">20 Players</option>
                                                <option value="25">25 Players</option>
                                            </select>
                                        </div>
                                    </div>
                                    
                                    <label className="flex items-center gap-3 text-sm cursor-pointer p-1 mt-2">
                                        <input type="checkbox" checked={isPrivate} onChange={(e) => setIsPrivate(e.target.checked)} className="w-4 h-4 accent-primary rounded bg-slate-800 border-slate-700" />
                                        <span className="text-slate-300 font-medium">Private Match (Invite Only)</span>
                                    </label>
                                </div>
                                <AnimatedButton onClick={handleCreateRoom} isLoading={loadingCreate}>
                                    Create Match
                                </AnimatedButton>
                            </div>
                        </CardBody>
                    </Card>

                    <Card interactive>
                        <CardBody className="p-8 flex flex-col h-full">
                            <div className="w-14 h-14 bg-secondary/10 rounded-xl flex items-center justify-center mb-6 text-secondary-light border border-secondary/20">
                                <LogIn size={28} />
                            </div>
                            <h2 className="text-2xl font-bold text-white mb-2">Join Room</h2>
                            <p className="text-slate-400 mb-8 text-sm flex-1 leading-relaxed">Already have an invite? Enter the room code provided by your host to join the live player drafting session.</p>
                            
                            <div className="space-y-4 mt-auto">
                                <AnimatedInput 
                                    label="Enter Code" 
                                    value={joinCode} 
                                    onChange={e => setJoinCode(e.target.value)} 
                                />
                                <AnimatedButton onClick={handleJoinRoom} isLoading={loadingJoin} className="bg-gradient-to-r from-secondary to-secondary-dark hover:from-secondary-light hover:to-secondary">
                                    Join Match
                                </AnimatedButton>
                            </div>
                        </CardBody>
                    </Card>
                </div>

                {myRooms.length > 0 && (
                    <div className="mt-12">
                        <h2 className="text-2xl font-bold text-white mb-6">My Rooms</h2>
                        <div className="grid md:grid-cols-3 gap-4">
                            {myRooms.map(room => (
                                <Card key={room.id} interactive className="hover:border-primary/50 transition-colors">
                                    <CardBody className="p-6">
                                        <div className="flex justify-between items-center mb-4">
                                            <span className="text-lg font-black text-white">{room.roomCode}</span>
                                            <span className={`px-3 py-1 rounded-full text-xs font-bold ${
                                                room.status === 'ACTIVE' ? 'bg-primary/20 text-primary-light border border-primary/30' : 
                                                room.status === 'WAITING' ? 'bg-slate-700 text-slate-300' : 'bg-red-500/20 text-red-400'
                                            }`}>
                                                {room.status}
                                            </span>
                                        </div>
                                        <button 
                                            onClick={() => room.status === 'ENDED' ? navigate(`/room/${room.roomCode}/rankings`) : navigate(`/room/${room.roomCode}`)}
                                            className="w-full py-2 bg-slate-800 hover:bg-slate-700 text-white rounded-lg flex items-center justify-center gap-2 font-semibold transition-colors border border-slate-600"
                                        >
                                            <Play size={16} /> {room.status === 'ENDED' ? 'View Summary' : 'Resume'}
                                        </button>
                                    </CardBody>
                                </Card>
                            ))}
                        </div>
                    </div>
                )}

                <div className="mt-12 mb-20">
                    <div className="flex justify-between items-center mb-6">
                        <h2 className="text-2xl font-bold text-white">Discover Public Rooms</h2>
                        <button 
                            onClick={fetchPublicRooms}
                            className="text-xs font-bold text-primary-light hover:underline uppercase tracking-widest"
                        >
                            {loadingPublic ? 'Refreshing...' : 'Refresh List'}
                        </button>
                    </div>

                    {publicRooms.length > 0 ? (
                        <div className="grid md:grid-cols-3 gap-6">
                            {publicRooms.map(room => (
                                <Card key={room.id} interactive className="border-slate-800 hover:border-secondary/50 transition-all group">
                                    <CardBody className="p-6">
                                        <div className="flex justify-between items-start mb-4">
                                            <div>
                                                <h3 className="text-lg font-black text-white group-hover:text-secondary-light transition-colors">#{room.roomCode}</h3>
                                                <div className="flex gap-2 mt-1">
                                                    <span className="text-[10px] bg-slate-800 text-slate-400 px-2 py-0.5 rounded font-bold uppercase">{room.gameMode}</span>
                                                    <span className="text-[10px] bg-slate-800 text-slate-400 px-2 py-0.5 rounded font-bold uppercase">{room.timerDurationSeconds}s</span>
                                                </div>
                                            </div>
                                            <div className="flex flex-col items-end">
                                                <span className="text-[10px] text-slate-500 font-bold uppercase">Budget</span>
                                                <span className="text-sm font-mono text-accent font-bold">{room.baseBudget} Cr</span>
                                            </div>
                                        </div>
                                        <button 
                                            onClick={() => room.status === 'ENDED' ? navigate(`/room/${room.roomCode}/rankings`) : handleJoinPublicRoom(room.roomCode)}
                                            className="w-full py-2.5 bg-secondary/10 hover:bg-secondary text-secondary-light hover:text-white rounded-xl flex items-center justify-center gap-2 font-bold transition-all border border-secondary/30"
                                        >
                                            <LogIn size={16} /> {room.status === 'ENDED' ? 'View Summary' : 'Join Room'}
                                        </button>
                                    </CardBody>
                                </Card>
                            ))}
                        </div>
                    ) : (
                        <div className="bg-slate-900/50 border border-slate-800 rounded-3xl p-12 text-center">
                            <div className="inline-flex p-4 bg-slate-800/50 rounded-2xl mb-4">
                                <AlertCircle className="text-slate-500" size={32} />
                            </div>
                            <h3 className="text-white font-bold text-lg mb-1">No Public Rooms Found</h3>
                            <p className="text-slate-400 text-sm">Create your own public room to start an auction!</p>
                        </div>
                    )}
                </div>
            </div>
        </Layout>
    );
};

export default Lobby;
