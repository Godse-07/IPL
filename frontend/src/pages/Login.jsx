import React, { useState, useEffect } from 'react';
import { useAuth } from '../context/AuthContext';
import { useNavigate, Link } from 'react-router-dom';
import PageWrapper from '../components/PageWrapper';
import AnimatedInput from '../components/AnimatedInput';
import AnimatedButton from '../components/AnimatedButton';
import { User, Lock, CheckSquare, Square } from 'lucide-react';

const Login = () => {
    const [username, setUsername] = useState('');
    const [password, setPassword] = useState('');
    const [remember, setRemember] = useState(false);
    const [isLoading, setIsLoading] = useState(false);
    const [error, setError] = useState(null);
    const { login, user } = useAuth();
    const navigate = useNavigate();

    // Already logged in? Go straight to lobby.
    useEffect(() => {
        if (user) navigate('/lobby', { replace: true });
    }, [user, navigate]);

    const handleSubmit = async (e) => {
        e.preventDefault();
        setError(null);
        setIsLoading(true);
        try {
            await login(username, password, remember);
            navigate('/lobby', { replace: true });
        } catch (err) {
            setIsLoading(false);
            setError(err?.response?.data?.message || 'Login failed. Check your credentials.');
        }
    };

    return (
        <PageWrapper title="Sign In">
            <form onSubmit={handleSubmit} className="space-y-8">
                <AnimatedInput
                    icon={User}
                    label="Username"
                    value={username}
                    onChange={e => setUsername(e.target.value)}
                    required
                />

                <AnimatedInput
                    icon={Lock}
                    type="password"
                    label="Password"
                    value={password}
                    onChange={e => setPassword(e.target.value)}
                    required
                />

                {/* Remember Me */}
                <button
                    type="button"
                    onClick={() => setRemember(r => !r)}
                    className="flex items-center gap-2.5 text-sm text-slate-400 hover:text-white transition-colors w-full mt-[-18px]"
                >
                    {remember
                        ? <CheckSquare size={18} className="text-blue-400 flex-shrink-0" />
                        : <Square size={18} className="flex-shrink-0" />
                    }
                    <span>Remember me <span className="text-slate-500 text-xs">(stay logged in after closing tab)</span></span>
                </button>

                {error && (
                    <div className="text-red-400 text-sm text-center bg-red-500/10 py-2 rounded-lg border border-red-500/20 mt-[-10px] mb-2">
                        {error}
                    </div>
                )}

                <AnimatedButton type="submit" isLoading={isLoading}>
                    Continue
                </AnimatedButton>
            </form>

            <div className="mt-6 text-center text-sm text-slate-400">
                Don't have an account?{' '}
                <Link to="/register" className="text-blue-400 hover:text-blue-300 hover:underline font-bold transition-colors">
                    Register
                </Link>
            </div>
        </PageWrapper>
    );
};

export default Login;
