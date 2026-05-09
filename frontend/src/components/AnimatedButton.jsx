import React from 'react';
import { motion } from 'framer-motion';
import { cn } from '../utils';
import { Loader2 } from 'lucide-react';

const AnimatedButton = ({ children, isLoading, type = "button", onClick, className, disabled }) => {
    return (
        <motion.button
            type={type}
            onClick={onClick}
            disabled={disabled || isLoading}
            whileHover={{ scale: disabled || isLoading ? 1 : 1.02, boxShadow: "0 0 20px rgba(59, 130, 246, 0.5)" }}
            whileTap={{ scale: disabled || isLoading ? 1 : 0.98 }}
            className={cn(
                "relative w-full flex items-center justify-center py-3 px-6 rounded-xl font-bold text-white transition-colors overflow-hidden group",
                disabled || isLoading ? "bg-slate-700 cursor-not-allowed opacity-80" : "bg-gradient-to-r from-blue-600 to-indigo-600 hover:from-blue-500 hover:to-indigo-500",
                className
            )}
        >
            {/* Ripple/Glow effect element */}
            <div className="absolute inset-0 w-full h-full bg-white/20 translate-y-full group-hover:translate-y-0 transition-transform duration-300 ease-out skew-y-12"></div>
            
            <span className="relative z-10 flex items-center justify-center gap-2">
                {isLoading ? (
                    <motion.div animate={{ rotate: 360 }} transition={{ repeat: Infinity, duration: 1, ease: 'linear' }}>
                        <Loader2 size={20} />
                    </motion.div>
                ) : children}
            </span>
        </motion.button>
    );
};

export default AnimatedButton;
