import React, { useState } from 'react';
import { useAuth } from '../context/AuthContext';
import { useNavigate, Link } from 'react-router-dom';
import PageWrapper from '../components/PageWrapper';
import AnimatedInput from '../components/AnimatedInput';
import AnimatedButton from '../components/AnimatedButton';
import { User, Mail, Lock } from 'lucide-react';

const Register = () => {
    const [username, setUsername] = useState('');
    const [email, setEmail] = useState('');
    const [password, setPassword] = useState('');
    const [isLoading, setIsLoading] = useState(false);
    const [error, setError] = useState(null);
    const { register, user } = useAuth();
    const navigate = useNavigate();

    // Already logged in? Go straight to lobby.
    React.useEffect(() => {
        if (user) navigate('/lobby', { replace: true });
    }, [user, navigate]);

    const handleSubmit = async (e) => {
        e.preventDefault();
        setError(null);
        setIsLoading(true);
        try {
            await register(username, email, password);
            setIsLoading(false);
            navigate('/login');
        } catch (err) {
            setIsLoading(false);
            setError(err.response?.data || 'Registration failed');
        }
    };

    return (
        <PageWrapper title="Create Account">
            <form onSubmit={handleSubmit} className="space-y-8">
                <AnimatedInput 
                    icon={User}
                    label="Username" 
                    value={username} 
                    onChange={e => setUsername(e.target.value)} 
                    required 
                />
                
                <AnimatedInput 
                    icon={Mail}
                    type="email"
                    label="Email Address" 
                    value={email} 
                    onChange={e => setEmail(e.target.value)} 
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

                {error && (
                    <div className="text-red-400 text-sm text-center bg-red-500/10 py-2 rounded-lg border border-red-500/20 mt-[-10px] mb-2">
                        {error}
                    </div>
                )}

                <AnimatedButton type="submit" isLoading={isLoading}>
                    Join the Auction
                </AnimatedButton>
            </form>

            <div className="mt-6 text-center text-sm text-slate-400">
                Already have an account?{' '}
                <Link to="/login" className="text-blue-400 hover:text-blue-300 hover:underline font-bold transition-colors">
                    Log in
                </Link>
            </div>
        </PageWrapper>
    );
};

export default Register;
