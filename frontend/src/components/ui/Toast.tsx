'use client';

import React, { useState, useCallback } from 'react';
import { CheckCircle2, AlertCircle, Info, X } from 'lucide-react';

export type ToastType = 'success' | 'error' | 'info';

export interface ToastItem {
  id: string;
  type: ToastType;
  message: string;
}

const uid = () => Math.random().toString(36).substring(2, 9);

export function useToast() {
  const [items, setItems] = useState<ToastItem[]>([]);

  const add = useCallback((type: ToastType, message: string) => {
    const id = uid();
    setItems((p) => [...p, { id, type, message }]);
    setTimeout(() => setItems((p) => p.filter((t) => t.id !== id)), 3800);
  }, []);

  const remove = useCallback((id: string) => {
    setItems((p) => p.filter((t) => t.id !== id));
  }, []);

  const toast = {
    success: (m: string) => add('success', m),
    error: (m: string) => add('error', m),
    info: (m: string) => add('info', m),
  };

  return { items, toast, remove };
}

export function ToastContainer({ items, remove }: { items: ToastItem[]; remove: (id: string) => void }) {
  if (items.length === 0) return null;

  return (
    <div className="fixed bottom-6 right-6 z-[9999] flex flex-col gap-2 pointer-events-none">
      <style>{`
        @keyframes fadeUp {
          from { opacity: 0; transform: translateY(10px); }
          to { opacity: 1; transform: translateY(0); }
        }
      `}</style>
      {items.map((t) => (
        <div
          key={t.id}
          className="flex items-center gap-4 px-4 py-4 rounded-xl pointer-events-auto"
          style={{
            background: t.type === 'success' ? '#f0fdf4' : t.type === 'error' ? '#fef2f2' : '#f8fafc',
            border: `1px solid ${t.type === 'success' ? '#bbf7d0' : t.type === 'error' ? '#fecaca' : '#e2e8f0'}`,
            color: t.type === 'success' ? '#166534' : t.type === 'error' ? '#991b1b' : '#334155',
            boxShadow: '0 10px 40px rgba(0,0,0,0.08)',
            animation: 'fadeUp 250ms ease forwards',
          }}
        >
          {t.type === 'success' && <CheckCircle2 className="w-4 h-4 shrink-0 text-green-600" />}
          {t.type === 'error' && <AlertCircle className="w-4 h-4 shrink-0 text-red-600" />}
          {t.type === 'info' && <Info className="w-4 h-4 shrink-0 text-slate-600" />}
          
          <span className="text-[13px] font-semibold">{t.message}</span>
          
          <button onClick={() => remove(t.id)} className="ml-2 opacity-40 hover:opacity-100 transition-opacity">
            <X className="w-3.5 h-3.5" />
          </button>
        </div>
      ))}
    </div>
  );
}
