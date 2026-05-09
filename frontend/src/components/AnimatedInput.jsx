import React, { useState } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { cn } from '../utils';

const AnimatedInput = ({ label, type = 'text', value, onChange, placeholder, required, error, icon: Icon, className }) => {
    const [isFocused, setIsFocused] = useState(false);

    return (
        <div className={cn("relative flex w-full flex-col", className)}>
            <motion.label 
                initial={false}
                animate={{ 
                    y: isFocused || value ? -24 : 12,
                    x: isFocused || value ? 0 : (Icon ? 40 : 12),
                    scale: isFocused || value ? 0.85 : 1,
                    color: isFocused ? '#60A5FA' : (value ? '#9CA3AF' : '#6B7280') 
                }}
                transition={{ duration: 0.2, ease: "easeOut" }}
                className="absolute left-0 top-0 z-10 origin-left cursor-text px-1 font-medium select-none pointer-events-none"
            >
                {label}
            </motion.label>
            
            <div className="relative">
                {Icon && (
                    <div className="absolute left-3 top-1/2 -translate-y-1/2 text-slate-400 z-10">
                        <Icon size={18} className={isFocused ? "text-blue-400 transition-colors" : ""} />
                    </div>
                )}
                <motion.input
                    type={type}
                    value={value}
                    onChange={onChange}
                    onFocus={() => setIsFocused(true)}
                    onBlur={() => setIsFocused(false)}
                    required={required}
                    className={cn(
                        "w-full bg-slate-800/50 border-2 rounded-xl py-3 text-white placeholder-transparent transition-colors custom-input",
                        Icon ? "pl-10 pr-4" : "px-4",
                        isFocused ? "border-blue-500 shadow-[0_0_15px_rgba(59,130,246,0.3)] bg-slate-800" 
                                  : "border-slate-700 hover:border-slate-600 focus:outline-none",
                        error ? "border-red-500 hover:border-red-500" : ""
                    )}
                    placeholder={placeholder || label}
                />
            </div>
            
            <AnimatePresence>
                {error && (
                    <motion.span
                        initial={{ opacity: 0, y: -10 }}
                        animate={{ opacity: 1, y: 0 }}
                        exit={{ opacity: 0, y: -10 }}
                        className="text-red-400 text-xs mt-1 absolute -bottom-5 left-1"
                    >
                        {error}
                    </motion.span>
                )}
            </AnimatePresence>
        </div>
    );
};

export default AnimatedInput;
