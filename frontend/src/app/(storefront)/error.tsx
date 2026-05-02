'use client';

import { useEffect } from 'react';

export default function Error({
  error,
  reset,
}: {
  error: Error & { digest?: string };
  reset: () => void;
}) {
  useEffect(() => {
    console.error('[AARAH_ERROR]', error);
  }, [error]);

  return (
    <div className="min-h-screen flex flex-col items-center justify-center gap-6 bg-[#FAFAFA] px-4">
      <div className="text-center max-w-md p-10 bg-white rounded-[2.5rem] shadow-[0_24px_48px_-12px_rgba(0,0,0,0.05)] border border-red-50">
        <div className="w-16 h-16 bg-red-50 rounded-2xl flex items-center justify-center mx-auto mb-6 border border-red-100/50">
          <svg className="w-8 h-8 text-red-500" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={1.5}>
            <path strokeLinecap="round" strokeLinejoin="round" d="M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-3L13.732 4c-.77-1.333-2.694-1.333-3.464 0L3.34 16c-.77 1.333.192 3 1.732 3z" />
          </svg>
        </div>
        <h1 className="font-serif text-2xl md:text-3xl text-[#191919] mb-4 font-bold">
          An error occurred
        </h1>
        <p className="font-sans text-[13px] text-gray-500 mb-8 leading-relaxed">
          We encountered an unexpected technical issue. Please rest assured your cart and saved items remain secure.
        </p>
        <button
          onClick={reset}
          className="w-full bg-[#191919] hover:bg-black text-white text-[11px] font-bold tracking-widest uppercase py-4 rounded-2xl transition-all active:scale-[0.98] shadow-lg shadow-black/10"
        >
          Reload Page
        </button>
      </div>
    </div>
  );
}
