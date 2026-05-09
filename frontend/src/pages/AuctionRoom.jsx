import React, { useEffect, useState } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { wsService } from '../services/websocket';
import { useAuth } from '../context/AuthContext';
import { Timer, Trophy, AlertCircle, ArrowLeft, Play, FastForward, CheckCircle2, Pause, StopCircle, Users, MessageSquare, Send, FileText } from 'lucide-react';
import api from '../services/api';
import { Layout } from '../components/Layout';
import { Card, CardBody } from '../components/Card';
import AnimatedInput from '../components/AnimatedInput';
import AnimatedButton from '../components/AnimatedButton';
import { PlayerCatalogDrawer } from '../components/PlayerCatalogDrawer';
import { AnalyticsPanel } from '../components/AnalyticsPanel';
import { motion, AnimatePresence } from 'framer-motion';

const AuctionRoom = () => {
    const { code } = useParams();
    const { user, rememberRoom, forgetRoom } = useAuth();
    const navigate = useNavigate();

    // Save this room to session so the user can return after a page refresh
    // or accidental tab closure.
    useEffect(() => {
        rememberRoom(code);
    }, [code, rememberRoom]);
    
    const [roomDetails, setRoomDetails] = useState(null);
    const [messages, setMessages] = useState([]);
    const [timeRemaining, setTimeRemaining] = useState(0);
    const [bidAmount, setBidAmount] = useState('');
    const [isConnected, setIsConnected] = useState(false);
    const [errorMsg, setErrorMsg] = useState('');
    const [soldBanner, setSoldBanner] = useState(null); // { message, price, playerName }
    const [isHostActionLoading, setIsHostActionLoading] = useState(false);
    const [isCatalogOpen, setIsCatalogOpen] = useState(false);
    const [chatMessage, setChatMessage] = useState('');

    const fetchRoom = async () => {
        try {
            const res = await api.get(`/rooms/${code}`);
            setRoomDetails(res.data);
            return res.data;
        } catch (err) {
            alert("Room not found");
            navigate('/lobby');
            return null;
        }
    };

    useEffect(() => {
        let mounted = true;

        const initialize = async () => {
            const initialRoom = await fetchRoom();
            if(!initialRoom) return;
            
            try {
                await wsService.connect(
                    initialRoom.room.roomCode, 
                    (msg) => {
                        if(!mounted) return;

                        if (msg.type === 'BID_PLACED') {
                            setRoomDetails(prev => {
                                if(!prev) return prev;
                                return {
                                    ...prev,
                                    room: {
                                        ...prev.room,
                                        currentHighestBid: msg.currentHighestBid
                                    },
                                    bidHistory: msg.bidHistory
                                };
                            });
                            setMessages(prev => [{text: msg.message, type: 'info'}, ...prev]);
                        } else if (msg.type === 'PLAYER_UNSOLD') {
                            setRoomDetails(prev => {
                                setSoldBanner({ message: msg.message, price: 0, playerName: prev?.currentPlayer?.name, isUnsold: true });
                                return prev;
                            });
                            setMessages(prev => [{text: msg.message, type: 'info'}, ...prev]);
                            setTimeout(() => {
                                if(mounted) setSoldBanner(null);
                            }, 4000);
                            fetchRoom();
                        } else if (msg.type === 'PLAYER_DRAWN' || msg.type === 'PLAYER_UPDATE' || msg.type === 'AUCTION_PAUSED' || msg.type === 'AUCTION_RESUMED') {
                            fetchRoom(); // Full re-sync whenever player updates or auction pauses/resumes/fails
                            setMessages(prev => [{text: msg.message, type: 'info'}, ...prev]);
                        } else if (msg.type === 'AUCTION_ENDED') {
                            setMessages(prev => [{text: 'Auction ended. Summary is now available.', type: 'info'}, ...prev]);
                            fetchRoom();
                        } else if (msg.type === 'INSIGHTS_READY') {
                            setMessages(prev => [{text: msg.message || 'Post-auction intelligence updated.', type: 'info'}, ...prev]);
                        } else if (msg.type === 'PLAYER_SOLD') {
                            setRoomDetails(prev => {
                                setSoldBanner({ message: msg.message, price: msg.currentHighestBid, playerName: prev?.currentPlayer?.name });
                                return prev;
                            });
                            setMessages(prev => [{text: msg.message, type: 'success'}, ...prev]);
                            fetchRoom(); // Instantly re-sync teams, budgets, and squads visually
                            setTimeout(() => {
                                if(mounted) {
                                    setSoldBanner(null);
                                }
                            }, 6000);
                        } else if (msg.type === 'ERROR') {
                            setErrorMsg(msg.message);
                            setTimeout(() => setErrorMsg(''), 4000);
                        } else if (msg.type === 'ROOM_DELETED') {
                            alert("The host has deleted this room.");
                            navigate('/lobby');
                        } else if (msg.type === 'CHAT_MESSAGE') {
                            setMessages(prev => [{text: `${msg.highestBidderName}: ${msg.message}`, type: 'chat'}, ...prev]);
                        }
                    },
                    (err) => {
                        if(!mounted) return;
                        setErrorMsg("Disconnected from server.");
                        setIsConnected(false);
                    },
                    () => {
                        if(mounted) setIsConnected(false);
                    }
                ).then(() => {
                    if (mounted) {
                        setIsConnected(true);
                        fetchRoom(); // Resync immediately after WS re-establishes a connection (Crash Recovery)
                    }
                });
            } catch (e) {
                console.error("WS connection failed", e);
            }
        };

        initialize();

        return () => {
            mounted = false;
            wsService.disconnect();
        };
    }, [code, navigate]);

    // Timer Sync Loop
    useEffect(() => {
        const interval = setInterval(() => {
            if (roomDetails?.room?.status === 'PAUSED') {
                setTimeRemaining(Math.ceil((roomDetails.room.timerEndsAt || 0) / 1000));
            } else if (roomDetails && roomDetails.room.timerEndsAt) {
                const diff = Math.ceil((roomDetails.room.timerEndsAt - Date.now()) / 1000);
                setTimeRemaining(diff > 0 ? diff : 0);
            } else {
                setTimeRemaining(0);
            }
        }, 200);
        return () => clearInterval(interval);
    }, [roomDetails]);

    const handleBid = () => {
        if (bidDisabledReason) {
            setErrorMsg(bidDisabledReason);
            setTimeout(() => setErrorMsg(''), 4000);
            return;
        }

        if (!bidAmount || isNaN(bidAmount)) {
            setErrorMsg('Enter a valid bid amount.');
            setTimeout(() => setErrorMsg(''), 3000);
            return;
        }

        const amount = parseFloat(bidAmount);
        if (amount <= 0) {
            setErrorMsg('Bid amount must be greater than zero.');
            setTimeout(() => setErrorMsg(''), 3000);
            return;
        }
        if (amount < minAllowedBid) {
            setErrorMsg(`Bid must be at least ₹${minAllowedBid.toFixed(2)} Cr.`);
            setTimeout(() => setErrorMsg(''), 3500);
            return;
        }
        if (amount > budgetRemaining) {
            setErrorMsg(`Not enough budget. Your remaining purse is ₹${budgetRemaining.toFixed(2)} Cr.`);
            setTimeout(() => setErrorMsg(''), 3500);
            return;
        }
        
        wsService.sendBid(roomDetails.room.id, roomDetails.currentPlayer.id, amount, user.username);
        setBidAmount('');
    };

    const handleSendChat = async (e) => {
        e.preventDefault();
        if(!chatMessage.trim()) return;
        try {
            await api.post(`/rooms/${roomDetails.room.roomCode}/chat`, { message: chatMessage });
            setChatMessage('');
        } catch(e) {}
    };

    const handleHostAction = async (action) => {
        setIsHostActionLoading(true);
        try {
            await api.post(`/host/${roomDetails.room.roomCode}/${action}`);
            await fetchRoom(); // Ensure explicit re-sync after host db transaction
        } catch (error) {
            setErrorMsg(error.response?.data || "Failed to execute host command");
            setTimeout(() => setErrorMsg(''), 4000);
        } finally {
            setIsHostActionLoading(false);
        }
    };

    if (!roomDetails) return <div className="min-h-screen bg-background flex items-center justify-center text-white"><div className="animate-spin w-8 h-8 rounded-full border-4 border-primary border-t-transparent"></div></div>;

    const room = roomDetails.room;
    const player = roomDetails.currentPlayer;
    const teams = roomDetails.teams || [];
    const currentUserTeam = teams.find(t => t.username?.toLowerCase() === user?.username?.toLowerCase());

    const hostTeam = teams.find(t => t.userId === room.createdBy);
    const isHost = hostTeam && hostTeam.username === user.username;

    const minIncrement = room.currentHighestBid >= 2.0 ? 0.5 : room.currentHighestBid >= 1.0 ? 0.25 : 0.1;
    const minAllowedBid = Number((Number(room.currentHighestBid || 0) + minIncrement).toFixed(2));
    const squadLimit = room.maxPlayersPerTeam || 25;
    const squadSize = currentUserTeam?.squad?.length || 0;
    const budgetRemaining = Number(currentUserTeam?.budgetRemaining || 0);
    const isCurrentPlayerOverseas = !!player && String(player.country || '').toLowerCase() !== 'india';
    const overseasCount = (currentUserTeam?.squad || []).filter(p => String(p.country || '').toLowerCase() !== 'india').length;

    let bidDisabledReason = '';
    if (!currentUserTeam) {
        bidDisabledReason = 'You are not part of this room.';
    } else if (!player || room.status !== 'ACTIVE') {
        bidDisabledReason = 'Bidding is available only when auction is active for a player.';
    } else if (squadSize >= squadLimit) {
        bidDisabledReason = `Squad limit reached (${squadLimit}). You cannot buy more players.`;
    } else if (isCurrentPlayerOverseas && overseasCount >= 8) {
        bidDisabledReason = 'Overseas quota full (8/8). Bidding for overseas players is disabled.';
    } else if (budgetRemaining < minAllowedBid) {
        bidDisabledReason = `Insufficient budget. Minimum valid bid is ₹${minAllowedBid.toFixed(2)} Cr.`;
    }
    const canBid = bidDisabledReason.length === 0;

    // Find the highest bidder name from teams
    const topBidder = teams.find(t => t.userId === room.highestBidderId);

    return (
        <Layout>
            {/* Header */}
            <Card className="mb-8 overflow-visible z-20">
                <CardBody className="flex flex-col md:flex-row justify-between items-center p-4 gap-4">
                    <div className="flex items-center gap-4 w-full md:w-auto">
                        <button onClick={() => navigate('/lobby')} className="p-2 bg-surface hover:bg-slate-700 border border-slate-700 rounded-lg transition-colors text-slate-300">
                            <ArrowLeft size={18} />
                        </button>
                        <div>
                            <h1 className="text-xl font-bold text-white">Room: <span className="text-primary-light uppercase tracking-widest">{room.roomCode}</span></h1>
                            <div className="flex items-center gap-2 text-sm text-slate-400 mt-1 font-medium">
                                <span className={`w-2 h-2 rounded-full shadow-[0_0_8px] ${isConnected ? 'bg-accent shadow-accent' : 'bg-red-500 shadow-red-500'}`}></span>
                                {isConnected ? 'Connected Live' : 'Connecting...'}
                            </div>
                        </div>
                        <button onClick={() => setIsCatalogOpen(true)} className="ml-4 flex items-center gap-2 px-4 py-2 bg-slate-800 text-white rounded-lg font-bold text-sm hover:bg-slate-700 border border-slate-600 transition-colors">
                            <Users size={16}/> View Catalog
                        </button>
                        {room.status === 'ENDED' && (
                            <button onClick={() => navigate(`/room/${room.roomCode}/rankings`)} className="flex items-center gap-2 px-4 py-2 bg-cyan-700 text-white rounded-lg font-bold text-sm hover:bg-cyan-600 border border-cyan-500/40 transition-colors">
                                <FileText size={16}/> View Summary
                            </button>
                        )}
                    </div>

                    <div className="flex items-center gap-6 bg-slate-900/50 px-6 py-2.5 rounded-2xl border border-slate-800 shadow-inner">
                        <div className="flex flex-col items-center">
                            <span className="text-[10px] text-slate-500 font-bold uppercase tracking-wider mb-0.5">Budget</span>
                            <span className="text-sm font-mono text-accent font-black">{room.baseBudget} Cr</span>
                        </div>
                        <div className="w-px h-8 bg-slate-800"></div>
                        <div className="flex flex-col items-center">
                            <span className="text-[10px] text-slate-500 font-bold uppercase tracking-wider mb-0.5">Timer</span>
                            <span className="text-sm font-mono text-white font-black">{room.timerDurationSeconds}s</span>
                        </div>
                        <div className="w-px h-8 bg-slate-800"></div>
                        <div className="flex flex-col items-center">
                            <span className="text-[10px] text-slate-500 font-bold uppercase tracking-wider mb-0.5">Squad Max</span>
                            <span className="text-sm font-mono text-white font-black">{room.maxPlayersPerTeam}</span>
                        </div>
                    </div>
                    
                    {/* Host Controls */}
                    {isHost && (
                        <div className="flex gap-2 bg-secondary-dark/30 p-2 rounded-xl border border-secondary/30 flex-wrap">
                            <button 
                                disabled={isHostActionLoading || room.status === 'ACTIVE' || room.status === 'ENDED'} 
                                onClick={() => handleHostAction('start')}
                                className="flex items-center gap-2 px-3 py-1.5 bg-secondary text-white rounded-lg font-bold text-sm hover:bg-secondary-light disabled:opacity-50 transition-colors"
                            >
                                <Play size={16}/> Start Match
                            </button>
                            <button 
                                disabled={isHostActionLoading || room.status !== 'ACTIVE'} 
                                onClick={() => handleHostAction('skip')}
                                className="flex items-center gap-2 px-3 py-1.5 bg-slate-800 text-white rounded-lg font-bold text-sm hover:bg-slate-700 border border-slate-600 disabled:opacity-50 transition-colors"
                            >
                                <FastForward size={16}/> Skip Player
                            </button>
                            <button 
                                disabled={isHostActionLoading || room.status !== 'ACTIVE'} 
                                onClick={() => handleHostAction('pause')}
                                className="flex items-center gap-2 px-3 py-1.5 bg-yellow-600 text-white rounded-lg font-bold text-sm hover:bg-yellow-500 disabled:opacity-50 transition-colors"
                            >
                                <Pause size={16}/> Pause
                            </button>
                            {room.status === 'PAUSED' && (
                                <button 
                                    disabled={isHostActionLoading} 
                                    onClick={() => handleHostAction('resume')}
                                    className="flex items-center gap-2 px-3 py-1.5 bg-green-600 text-white rounded-lg font-bold text-sm hover:bg-green-500 disabled:opacity-50 transition-colors"
                                >
                                    <Play size={16}/> Resume
                                </button>
                            )}
                            <button 
                                disabled={isHostActionLoading || room.status === 'ENDED'} 
                                onClick={() => handleHostAction('end')}
                                className="flex items-center gap-2 px-3 py-1.5 bg-red-600 text-white rounded-lg font-bold text-sm hover:bg-red-500 disabled:opacity-50 transition-colors"
                            >
                                <StopCircle size={16}/> End
                            </button>
                            <button 
                                disabled={isHostActionLoading} 
                                onClick={() => {
                                    if(window.confirm('Are you sure you want to permanently delete this room? Doing so will kick all players back to the lobby.')) {
                                        api.delete(`/host/${room.roomCode}/delete`)
                                            .catch(e => setErrorMsg("Failed to delete room"));
                                    }
                                }}
                                className="flex items-center gap-2 px-3 py-1.5 bg-red-900/50 text-red-300 rounded-lg font-bold text-sm hover:bg-red-800/80 disabled:opacity-50 transition-colors ml-4 border border-red-500/30"
                            >
                                Delete Room
                            </button>
                        </div>
                    )}
                </CardBody>
            </Card>

            <AnimatePresence>
                {errorMsg && (
                    <motion.div initial={{opacity:0, y:-10}} animate={{opacity:1, y:0}} exit={{opacity:0}} className="mb-4 bg-red-500/20 text-red-400 border border-red-500/50 p-4 rounded-xl flex items-center gap-3 backdrop-blur-md">
                        <AlertCircle /> {errorMsg}
                    </motion.div>
                )}
            </AnimatePresence>

            <div className="grid lg:grid-cols-12 gap-8 relative">
                
                {/* Sold Banner Overlay */}
                <AnimatePresence>
                    {soldBanner && (
                        <motion.div 
                            initial={{ opacity: 0, scale: 0.2, y: 100 }}
                            animate={{ opacity: 1, scale: 1, y: 0 }}
                            exit={{ opacity: 0, scale: 1.5, filter: "blur(20px)" }}
                            transition={{ type: "spring", damping: 12, stiffness: 100 }}
                            className="absolute inset-0 z-50 flex items-center justify-center p-8 pointer-events-none"
                        >
                            <div className="absolute inset-0 bg-black/60 backdrop-blur-md"></div>
                            <div className={`relative bg-gradient-to-br ${soldBanner.isUnsold ? 'from-slate-700 to-slate-900 border-slate-500 shadow-[0_0_150px_rgba(100,116,139,0.8)]' : 'from-red-600 to-red-900 border-yellow-400 shadow-[0_0_150px_rgba(220,38,38,0.8)]'} border-8 p-12 rounded-3xl text-center flex flex-col items-center transform -rotate-2 overflow-hidden w-full max-w-4xl`}>
                                <div className={`absolute top-0 right-0 w-96 h-96 blur-3xl rounded-full ${soldBanner.isUnsold ? 'bg-slate-400/20' : 'bg-yellow-400/20'}`}></div>
                                <div className="flex items-center gap-4 mb-4">
                                    <Trophy size={60} className={`${soldBanner.isUnsold ? 'text-slate-400 drop-shadow-[0_0_15px_rgba(148,163,184,0.5)]' : 'text-yellow-400 drop-shadow-[0_0_15px_rgba(250,204,21,0.5)]'}`} />
                                    <h2 className={`text-4xl font-black tracking-widest uppercase opacity-90 ${soldBanner.isUnsold ? 'text-slate-400' : 'text-yellow-400'}`}>
                                        {soldBanner.isUnsold ? 'Unsold' : 'Sold!'}
                                    </h2>
                                    <Trophy size={60} className={`${soldBanner.isUnsold ? 'text-slate-400 drop-shadow-[0_0_15px_rgba(148,163,184,0.5)]' : 'text-yellow-400 drop-shadow-[0_0_15px_rgba(250,204,21,0.5)]'}`} />
                                </div>
                                <div className={`bg-black/40 px-12 py-6 rounded-2xl border mb-8 w-full backdrop-blur-sm ${soldBanner.isUnsold ? 'border-slate-500/30' : 'border-red-500/30'}`}>
                                    <h1 className="text-7xl font-black text-white mb-2 tracking-tighter drop-shadow-2xl">
                                        {soldBanner.playerName}
                                    </h1>
                                    <h3 className={`text-3xl font-bold ${soldBanner.isUnsold ? 'text-slate-300' : 'text-red-200'}`}>
                                        {soldBanner.message}
                                    </h3>
                                </div>
                                {soldBanner.price > 0 && (
                                    <motion.div 
                                        initial={{ scale: 0 }} animate={{ scale: 1 }} transition={{ delay: 0.4, type: "spring" }}
                                        className="bg-gradient-to-b from-yellow-300 to-yellow-500 text-red-900 text-[4rem] leading-none font-mono font-black py-6 px-16 rounded-full border-4 border-yellow-100 shadow-2xl flex items-center gap-4"
                                    >
                                        <span className="opacity-80">₹</span> {Number(soldBanner.price).toFixed(2)} Cr
                                    </motion.div>
                                )}
                            </div>
                        </motion.div>
                    )}
                </AnimatePresence>

                {/* Left Col: Player Card */}
                <div className="lg:col-span-8 space-y-6">
                    <Card className="relative p-8 h-full min-h-[480px] flex flex-col">
                        <div className="absolute top-0 right-0 w-96 h-96 bg-primary/10 blur-[100px] rounded-full pointer-events-none"></div>
                        
                        {!player ? (
                            <div className="flex-1 flex flex-col items-center justify-center text-slate-500 h-full w-full relative z-10">
                                <Trophy size={64} className="mb-4 opacity-20" />
                                {(!isHost && room.status === 'WAITING') ? (
                                    <p className="text-xl font-medium">Waiting for host to start auction...</p>
                                ) : (
                                    <p className="text-xl font-medium">Waiting for the Auctioneer to draw a player...</p>
                                )}
                            </div>
                        ) : (
                            <div className="flex flex-col h-full relative z-10">
                                <div className="flex justify-between items-start mb-12">
                                    <div className="animate-fade-in-up">
                                        <div className="flex gap-3 mb-4">
                                            <span className="px-4 py-1.5 bg-primary/20 border border-primary/30 text-primary-light rounded-full text-xs font-black uppercase tracking-widest">{player.role}</span>
                                            <span className="px-4 py-1.5 bg-slate-800 border border-slate-700 text-slate-300 rounded-full text-xs font-bold uppercase tracking-widest">{player.country}</span>
                                        </div>
                                        <h2 className="text-6xl font-black mb-3 text-white tracking-tight">{player.name}</h2>
                                        <p className="text-2xl text-slate-400 font-mono mb-4">Base ₹ {Number(player.basePrice).toFixed(2)} Cr</p>
                                        
                                        {/* Player Stats */}
                                        <div className="flex gap-6 bg-slate-900/50 p-4 rounded-2xl border border-slate-700/50">
                                            <div className="text-center">
                                                <div className="text-[10px] text-slate-500 uppercase font-bold tracking-widest mb-1">Score</div>
                                                <div className="text-2xl font-black text-primary-light">{player.performanceScore}</div>
                                            </div>
                                            <div className="w-px bg-slate-700/50"></div>
                                            <div className="text-center">
                                                <div className="text-[10px] text-slate-500 uppercase font-bold tracking-widest mb-1">Matches</div>
                                                <div className="text-2xl font-black text-white">{player.matchesPlayed}</div>
                                            </div>
                                            <div className="w-px bg-slate-700/50"></div>
                                            <div className="text-center">
                                                <div className="text-[10px] text-slate-500 uppercase font-bold tracking-widest mb-1">Runs/Wkts</div>
                                                <div className="text-2xl font-black text-white">{player.runs} <span className="text-sm text-slate-500 font-medium">/</span> {player.wickets}</div>
                                            </div>
                                            <div className="w-px bg-slate-700/50"></div>
                                            <div className="text-center">
                                                <div className="text-[10px] text-slate-500 uppercase font-bold tracking-widest mb-1">Strike Rate</div>
                                                <div className="text-2xl font-black text-white">{player.strikeRate}</div>
                                            </div>
                                        </div>
                                    </div>
                                    <div className="relative flex justify-center items-center">
                                        {/* Glowing Background */}
                                        <div className={`absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-24 h-24 rounded-full blur-[30px] opacity-60 ${timeRemaining <= 10 && timeRemaining > 0 ? 'bg-red-500 animate-pulse' : 'bg-primary'}`}></div>
                                        
                                        {/* Circular SVG Timer */}
                                        <svg className="w-32 h-32 transform -rotate-90 relative z-10">
                                            <circle cx="64" cy="64" r="58" stroke="currentColor" strokeWidth="8" fill="transparent" className="text-slate-800/80" />
                                            <circle cx="64" cy="64" r="58" stroke="currentColor" strokeWidth="8" fill="transparent" 
                                                className={`transition-all duration-[200ms] ease-linear ${timeRemaining <= 10 && timeRemaining > 0 ? 'text-red-500 drop-shadow-[0_0_10px_rgba(239,68,68,0.8)]' : 'text-primary drop-shadow-[0_0_8px_rgba(59,130,246,0.5)]'}`} 
                                                strokeDasharray="364.4" 
                                                strokeDashoffset={364.4 - (364.4 * (Math.min(room.timerDurationSeconds || 60, timeRemaining) / (room.timerDurationSeconds || 60)))}
                                                strokeLinecap="round"
                                            />
                                        </svg>
                                        
                                        {/* Timer Text */}
                                        <div className="absolute inset-0 flex flex-col items-center justify-center z-20">
                                            <Timer className={`mb-1 ${timeRemaining <= 10 && timeRemaining > 0 ? 'text-red-400 animate-pulse' : 'text-slate-400'}`} size={20} />
                                            <div className={`text-4xl font-mono font-black drop-shadow-md ${timeRemaining <= 10 && timeRemaining > 0 ? 'text-red-500' : 'text-white'}`}>
                                                {room.status === 'PAUSED' ? '||' : timeRemaining}
                                            </div>
                                        </div>
                                    </div>
                                </div>

                                <div className="bg-background/40 backdrop-blur-sm rounded-2xl p-8 border border-slate-700/50 mb-auto relative overflow-hidden group">
                                    <div className="absolute inset-0 bg-gradient-to-r from-accent/5 to-transparent opacity-0 group-hover:opacity-100 transition-opacity duration-500"></div>
                                    <div className="text-sm text-slate-400 uppercase tracking-widest mb-3 font-bold">Current Highest Bid</div>
                                    <div className="flex items-end gap-6 flex-wrap">
                                        <span className="text-[4rem] font-mono text-transparent bg-clip-text bg-gradient-to-r from-accent to-green-300 font-black tracking-tight leading-none drop-shadow-lg">
                                            ₹ {Number(room.currentHighestBid).toFixed(2)} Cr
                                        </span>
                                        {topBidder && (
                                            <span className="text-xl text-slate-300 mb-1 flex items-center gap-3">
                                                by <span className="font-bold text-white bg-slate-800 border border-slate-600 px-4 py-2 rounded-xl block shadow-lg drop-shadow-md">{topBidder.username}</span>
                                            </span>
                                        )}
                                    </div>
                                    
                                    {/* Bid History Section */}
                                    <AnimatePresence>
                                        {roomDetails.bidHistory && roomDetails.bidHistory.length > 0 && (
                                            <motion.div 
                                                initial={{ opacity: 0, height: 0 }} 
                                                animate={{ opacity: 1, height: 'auto' }} 
                                                className="mt-6 pt-5 border-t border-slate-700/50"
                                            >
                                                <div className="text-xs text-slate-500 uppercase font-black tracking-widest mb-3">Recent Bids</div>
                                                <div className="space-y-2">
                                                    {roomDetails.bidHistory.map((bid, i) => (
                                                        <motion.div 
                                                            key={i} 
                                                            initial={{ opacity: 0, x: -10 }} animate={{ opacity: 1, x: 0 }} transition={{ delay: i * 0.1 }}
                                                            className={`flex justify-between items-center px-4 py-2 rounded-lg font-medium ${i === 0 ? 'bg-slate-800/80 border border-slate-700' : 'bg-slate-900/30'}`}
                                                        >
                                                            <span className={`flex items-center gap-2 ${i === 0 ? 'text-accent font-bold' : 'text-slate-400'}`}>
                                                                <span className="w-1.5 h-1.5 rounded-full bg-current opacity-70"></span>
                                                                {bid.username}
                                                            </span>
                                                            <span className={`font-mono ${i === 0 ? 'text-white' : 'text-slate-500'}`}>₹ {Number(bid.amount).toFixed(2)} Cr</span>
                                                        </motion.div>
                                                    ))}
                                                </div>
                                            </motion.div>
                                        )}
                                    </AnimatePresence>
                                </div>

                                {/* Bidding actions */}
                                <div className="mt-8">
                                    <div className="flex gap-4 mb-4 relative z-10 h-16">
                                        <div className="relative flex-1 flex items-center bg-slate-900 rounded-xl border border-slate-700 focus-within:border-primary focus-within:ring-2 ring-primary/20 transition-all overflow-hidden">
                                            <span className="pl-6 pr-2 text-slate-400 font-bold z-20 text-xl pointer-events-none">₹</span>
                                            <input 
                                                className="w-full bg-transparent h-full pt-1 pb-1 text-2xl font-mono text-white placeholder-slate-600 focus:outline-none"
                                                type="number" 
                                                step="0.01"
                                                value={bidAmount}
                                                onChange={e => setBidAmount(e.target.value)}
                                                disabled={!canBid}
                                                placeholder="Custom Amount" 
                                            />
                                            <span className="pr-6 pl-2 text-slate-400 font-bold z-20 text-xl pointer-events-none">Cr</span>
                                        </div>
                                        <div className="absolute -top-7 left-2 flex items-center gap-1.5 px-2 py-0.5 bg-slate-800 rounded-md border border-slate-700 pointer-events-none animate-fade-in">
                                            <span className="text-[9px] text-slate-500 font-bold uppercase tracking-wider">Min Increment:</span>
                                            <span className="text-[10px] font-mono text-accent font-black">₹{minIncrement.toFixed(2)} Cr</span>
                                        </div>
                                        <AnimatedButton onClick={handleBid} disabled={!canBid} className="w-auto px-12 text-lg shadow-[0_0_30px_rgba(37,99,235,0.3)] hover:shadow-[0_0_40px_rgba(37,99,235,0.5)]">
                                            Place Bid
                                        </AnimatedButton>
                                    </div>

                                    {bidDisabledReason && (
                                        <div className="mb-4 px-4 py-3 rounded-xl border border-amber-500/40 bg-amber-500/10 text-amber-200 text-sm font-medium">
                                            {bidDisabledReason}
                                        </div>
                                    )}
                                    
                                    <div className="flex gap-4">
                                        {room.currentHighestBid >= 2.0 ? (
                                            <>
                                                <button disabled={!canBid} onClick={() => setBidAmount(Number(room.currentHighestBid + 0.5).toFixed(2))} className="flex-1 bg-surface/50 hover:bg-slate-700 border border-slate-600/50 py-4 rounded-xl transition-all font-mono text-sm text-slate-300 hover:text-white font-bold hover:scale-[1.02] active:scale-95 disabled:opacity-50 disabled:cursor-not-allowed disabled:hover:scale-100">+ ₹50 L</button>
                                                <button disabled={!canBid} onClick={() => setBidAmount(Number(room.currentHighestBid + 1.0).toFixed(2))} className="flex-1 bg-surface/50 hover:bg-slate-700 border border-slate-600/50 py-4 rounded-xl transition-all font-mono text-sm text-slate-300 hover:text-white font-bold hover:scale-[1.02] active:scale-95 disabled:opacity-50 disabled:cursor-not-allowed disabled:hover:scale-100">+ ₹1.0 Cr</button>
                                                <button disabled={!canBid} onClick={() => setBidAmount(Number(room.currentHighestBid + 2.0).toFixed(2))} className="flex-1 bg-surface/50 hover:bg-slate-700 border border-slate-600/50 py-4 rounded-xl transition-all font-mono text-sm text-slate-300 hover:text-white font-bold hover:scale-[1.02] active:scale-95 disabled:opacity-50 disabled:cursor-not-allowed disabled:hover:scale-100">+ ₹2.0 Cr</button>
                                            </>
                                        ) : (
                                            <>
                                                <button disabled={!canBid} onClick={() => setBidAmount(Number((room.currentHighestBid || player.basePrice) + (room.currentHighestBid >= 1.0 ? 0.25 : 0.1)).toFixed(2))} className="flex-1 bg-surface/50 hover:bg-slate-700 border border-slate-600/50 py-4 rounded-xl transition-all font-mono text-sm text-slate-300 hover:text-white font-bold hover:scale-[1.02] active:scale-95 disabled:opacity-50 disabled:cursor-not-allowed disabled:hover:scale-100">+ ₹{room.currentHighestBid >= 1.0 ? '25 L' : '10 L'}</button>
                                                <button disabled={!canBid} onClick={() => setBidAmount(Number((room.currentHighestBid || player.basePrice) + (room.currentHighestBid >= 1.0 ? 0.5 : 0.2)).toFixed(2))} className="flex-1 bg-surface/50 hover:bg-slate-700 border border-slate-600/50 py-4 rounded-xl transition-all font-mono text-sm text-slate-300 hover:text-white font-bold hover:scale-[1.02] active:scale-95 disabled:opacity-50 disabled:cursor-not-allowed disabled:hover:scale-100">+ ₹{room.currentHighestBid >= 1.0 ? '50 L' : '20 L'}</button>
                                                <button disabled={!canBid} onClick={() => setBidAmount(Number((room.currentHighestBid || player.basePrice) + (room.currentHighestBid >= 1.0 ? 1.0 : 0.5)).toFixed(2))} className="flex-1 bg-surface/50 hover:bg-slate-700 border border-slate-600/50 py-4 rounded-xl transition-all font-mono text-sm text-slate-300 hover:text-white font-bold hover:scale-[1.02] active:scale-95 disabled:opacity-50 disabled:cursor-not-allowed disabled:hover:scale-100">+ ₹{room.currentHighestBid >= 1.0 ? '1.0 Cr' : '50 L'}</button>
                                            </>
                                        )}
                                    </div>
                                </div>
                            </div>
                        )}
                    </Card>
                </div>

                {/* Right Col: Logs & Teams */}
                <div className="lg:col-span-4 space-y-6">
                    {/* Teams Sidebar */}
                    <Card className="flex flex-col max-h-[350px]">
                        <div className="bg-background/80 backdrop-blur-md px-6 py-4 border-b border-slate-700/50 flex items-center justify-between sticky top-0">
                            <h3 className="font-bold flex items-center gap-2 text-white">Active Franchises</h3>
                            <span className="text-xs bg-primary/20 text-primary-light px-2 py-1 rounded-md font-bold">{teams.length}</span>
                        </div>
                        <CardBody className="flex-1 overflow-y-auto p-0">
                            {teams.map(t => t.teamId && (
                                <Link to={`/room/${code}/team/${t.teamId}`} key={t.teamId} className="flex justify-between items-center p-4 border-b border-slate-800/50 hover:bg-slate-800/30 transition-colors cursor-pointer group">
                                    <div className="flex items-center gap-3">
                                        <div className="w-8 h-8 rounded-full bg-gradient-to-br from-slate-700 to-slate-800 flex items-center justify-center font-bold text-sm border border-slate-600 text-white group-hover:border-primary/50 transition-colors">
                                            {t.username.charAt(0).toUpperCase()}
                                        </div>
                                        <span className="font-semibold text-slate-200 group-hover:text-primary-light transition-colors">
                                            {t.username} {t.userId === room.createdBy && '👑'}
                                        </span>
                                    </div>
                                    <div className="text-right">
                                        <span className="block text-xs text-slate-500 font-bold uppercase tracking-wider mb-0.5">Purse</span>
                                        <span className="font-mono text-sm font-bold text-accent">₹{Number(t.budgetRemaining).toFixed(2)} Cr</span>
                                    </div>
                                </Link>
                            ))}
                        </CardBody>
                    </Card>

                    {/* Chat/Logs Sidebar */}
                    <Card className="flex flex-col h-[350px]">
                        <div className="bg-background/80 backdrop-blur-md px-6 py-4 border-b border-slate-700/50 flex items-center justify-between sticky top-0">
                            <h3 className="font-bold flex items-center gap-2 text-white"><Trophy size={16} className="text-yellow-500"/> Auction Feed</h3>
                        </div>
                        <CardBody className="flex-1 overflow-y-auto space-y-3 p-4">
                            {messages.length === 0 ? (
                                <div className="text-slate-500 text-center py-8 text-sm italic">Auction feed is quiet...</div>
                            ) : (
                                messages.map((m, i) => (
                                    <motion.div initial={{opacity:0, x:10}} animate={{opacity:1, x:0}} key={i} className="flex gap-3 text-sm">
                                        {m.type === 'chat' ? (
                                            <div className="w-2 h-2 rounded-full mt-1.5 flex-shrink-0 bg-blue-500 shadow-[0_0_8px] shadow-blue-500"></div>
                                        ) : (
                                            <div className={`w-2 h-2 rounded-full mt-1.5 flex-shrink-0 shadow-[0_0_8px] ${m.type === 'success' ? 'bg-accent shadow-accent' : 'bg-primary shadow-primary'}`}></div>
                                        )}
                                        <p className="text-slate-300 leading-relaxed break-all">
                                            {m.type === 'chat' ? (
                                                <><span className="font-bold text-blue-400">{m.text.split(': ')[0]}:</span> {m.text.substring(m.text.indexOf(': ') + 2)}</>
                                            ) : (
                                                <><span className="font-semibold text-white">{m.text.split(' ')[0]}</span> {m.text.substring(m.text.indexOf(' ') + 1)}</>
                                            )}
                                        </p>
                                    </motion.div>
                                ))
                            )}
                        </CardBody>
                        <div className="p-3 border-t border-slate-800 bg-slate-900/50">
                            <form onSubmit={handleSendChat} className="flex gap-2">
                                <input 
                                    type="text" 
                                    value={chatMessage}
                                    onChange={(e) => setChatMessage(e.target.value)}
                                    placeholder="Type message..." 
                                    className="flex-1 bg-slate-800 border border-slate-700 rounded-lg px-3 py-2 text-sm text-white focus:outline-none focus:border-primary/50"
                                />
                                <button type="submit" className="p-2 bg-primary hover:bg-primary-light transition-colors rounded-lg text-white">
                                    <Send size={16} />
                                </button>
                            </form>
                        </div>
                    </Card>

                    {/* Analytics Box */}
                    <AnalyticsPanel
                        teams={teams}
                        maxBudget={room?.baseBudget || 100}
                        maxPlayersPerTeam={room?.maxPlayersPerTeam || 25}
                    />

                </div>
            </div>
            
            <PlayerCatalogDrawer 
                isOpen={isCatalogOpen} 
                onClose={() => setIsCatalogOpen(false)} 
                currentPlayerId={player?.id} 
                roomCode={room.roomCode}
            />
        </Layout>
    );
};

export default AuctionRoom;
