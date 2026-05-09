import React from 'react';
import { cn } from '../utils';

export const Card = ({ children, className, interactive = false }) => {
    return (
        <div className={cn(
            "bg-surface border border-slate-700/50 rounded-2xl shadow-xl overflow-hidden backdrop-blur-md",
            interactive && "transition-all duration-300 hover:shadow-2xl hover:border-primary-light/50 hover:-translate-y-1",
            className
        )}>
            {children}
        </div>
    );
};

export const CardHeader = ({ title, subtitle, className }) => (
    <div className={cn("px-6 py-5 border-b border-slate-700/50", className)}>
        <h3 className="text-xl font-bold text-white">{title}</h3>
        {subtitle && <p className="text-sm text-slate-400 mt-1">{subtitle}</p>}
    </div>
);

export const CardBody = ({ children, className }) => (
    <div className={cn("p-6", className)}>
        {children}
    </div>
);
