'use client';

import React from 'react';
import { AlertCircle, X } from 'lucide-react';

interface AuthErrorDisplayProps {
  message: string | null;
  onClear?: () => void;
  className?: string;
}

export default function AuthErrorDisplay({ message, onClear, className = "" }: AuthErrorDisplayProps) {
  if (!message) return null;

  return (
    <div 
      className={`relative group animate-in fade-in slide-in-from-top-2 duration-300 ${className}`}
    >
      <div className="flex items-start gap-3 p-4 bg-red-50 border border-red-100 rounded-xl">
        <AlertCircle className="w-4 h-4 text-red-500 mt-0.5 flex-shrink-0" />
        
        <div className="flex-1 min-w-0">
          <p className="font-sans text-[11px] font-bold tracking-widest text-red-600 uppercase mb-0.5">
            Verification Error
          </p>
          <p className="font-sans text-[12px] text-red-500 leading-relaxed">
            {message}
          </p>
        </div>

        {onClear && (
          <button 
            onClick={onClear}
            className="p-1 -mr-1 text-red-300 hover:text-red-500 transition-colors"
            title="Dismiss"
          >
            <X className="w-3.5 h-3.5" />
          </button>
        )}
      </div>
      
      {/* Decorative side accent */}
      <div className="absolute left-0 top-3 bottom-3 w-1 bg-red-500 rounded-full opacity-50" />
    </div>
  );
}
