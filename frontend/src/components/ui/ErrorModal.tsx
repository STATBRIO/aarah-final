'use client';

import React, { useEffect, useState } from 'react';
import { X, AlertCircle, RefreshCcw, ShieldAlert, ArrowRight } from 'lucide-react';

interface ErrorModalProps {
  isOpen: boolean;
  onClose: () => void;
  title?: string;
  message: string;
  type?: 'error' | 'warning' | 'security';
  actionLabel?: string;
  onAction?: () => void;
}

export default function ErrorModal({
  isOpen,
  onClose,
  title = "Something went wrong",
  message,
  type = 'error',
  actionLabel,
  onAction
}: ErrorModalProps) {
  const [mounted, setMounted] = useState(false);

  useEffect(() => {
    setMounted(true);
    if (isOpen) {
      document.body.style.overflow = 'hidden';
    } else {
      document.body.style.overflow = 'unset';
    }
    return () => {
      document.body.style.overflow = 'unset';
    };
  }, [isOpen]);

  if (!mounted || !isOpen) return null;

  const config = {
    error: {
      icon: <AlertCircle className="w-8 h-8 text-[#E11D48]" />,
      bg: "bg-red-50",
      accent: "#E11D48",
      label: "System Error"
    },
    warning: {
      icon: <RefreshCcw className="w-8 h-8 text-amber-500" />,
      bg: "bg-amber-50",
      accent: "#F59E0B",
      label: "Action Required"
    },
    security: {
      icon: <ShieldAlert className="w-8 h-8 text-indigo-600" />,
      bg: "bg-indigo-50",
      accent: "#4F46E5",
      label: "Security Update"
    }
  }[type];

  return (
    <div className="fixed inset-0 z-[10000] flex items-center justify-center p-4">
      {/* Backdrop */}
      <div 
        className="absolute inset-0 bg-black/40 backdrop-blur-md animate-in fade-in duration-500" 
        onClick={onClose}
      />
      
      {/* Modal Container */}
      <div className="relative w-full max-w-[440px] bg-white rounded-[2.5rem] shadow-[0_32px_64px_-12px_rgba(0,0,0,0.14)] overflow-hidden animate-in zoom-in-95 slide-in-from-bottom-8 duration-500">
        
        {/* Visual Header */}
        <div className={`h-32 ${config.bg} flex items-center justify-center relative overflow-hidden`}>
            {/* Background decorative patterns */}
            <div className="absolute inset-0 opacity-10" 
                 style={{ backgroundImage: `radial-gradient(${config.accent} 0.5px, transparent 0.5px)`, backgroundSize: '12px 12px' }} />
            
            <div className="relative z-10 w-20 h-20 bg-white rounded-3xl shadow-xl flex items-center justify-center rotate-3 border border-white/50">
                {config.icon}
            </div>
            
            <button 
                onClick={onClose}
                className="absolute top-6 right-6 p-2 rounded-full bg-black/5 text-black/40 hover:bg-black/10 hover:text-black transition-all"
            >
                <X className="w-4 h-4" />
            </button>
        </div>

        {/* Content */}
        <div className="p-10 text-center">
            <span className="text-[10px] font-bold tracking-[0.2em] uppercase text-gray-400 mb-2 block">
                {config.label}
            </span>
            <h3 className="font-serif text-2xl font-bold text-[#1A1A1A] mb-4">
                {title}
            </h3>
            <p className="font-sans text-[13px] text-gray-500 leading-relaxed mb-10 px-4">
                {message}
            </p>

            <div className="flex flex-col gap-3">
                {actionLabel && onAction && (
                    <button 
                        onClick={() => { onAction(); onClose(); }}
                        className="w-full py-5 bg-black text-white rounded-2xl font-sans text-[11px] font-bold tracking-widest uppercase hover:bg-gray-900 transition-all active:scale-[0.98] flex items-center justify-center gap-3 shadow-xl shadow-black/10"
                    >
                        <span>{actionLabel}</span>
                        <ArrowRight className="w-4 h-4" />
                    </button>
                )}
                <button 
                    onClick={onClose}
                    className="w-full py-5 bg-gray-50 text-gray-500 rounded-2xl font-sans text-[11px] font-bold tracking-widest uppercase hover:bg-gray-100 transition-all"
                >
                    Dismiss
                </button>
            </div>
        </div>

        {/* Bottom indicator */}
        <div className="h-1.5 w-full" style={{ backgroundColor: config.accent }} />
      </div>
    </div>
  );
}
