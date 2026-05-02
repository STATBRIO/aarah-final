'use client';

import { useRef, useState, useEffect, useCallback } from 'react';
import Link from 'next/link';
import { ChevronLeft, ChevronRight, ArrowRight } from 'lucide-react';

const FABRICS = [
  { name: 'Cotton',     slug: 'Cotton',    image: '/assets/images/fabrics/cotton.png' },
  { name: 'Mul Mul',    slug: 'Mul-Mul',   image: '/assets/images/fabrics/mul-mul.png' },
  { name: 'Denim',      slug: 'Denim',     image: '/assets/images/fabrics/denim.png' },
  { name: 'Hakoba',     slug: 'Hakoba',    image: '/assets/images/fabrics/hakoba.png' },
  { name: 'Linen',      slug: 'Linen',     image: '/assets/images/fabrics/linen.png' },
];

const CARD_W = 320;
const GAP = 24; // gap-6 = 24px

export default function FabricGrid() {
  const trackRef = useRef<HTMLDivElement>(null);
  const [active, setActive] = useState(0);
  const [locked, setLocked] = useState(false);

  const N = FABRICS.length;
  const TOTAL = N + 2;
  const STEP = CARD_W + GAP;

  const scrollTo = useCallback((index: number, smooth = true) => {
    const t = trackRef.current;
    if (!t) return;
    t.scrollTo({ left: index * STEP, behavior: smooth ? 'smooth' : 'instant' });
  }, []);

  const jump = useCallback((index: number) => {
    const t = trackRef.current;
    if (!t) return;
    t.scrollLeft = index * STEP;
  }, []);

  const prev = useCallback(() => {
    if (locked) return;
    setActive(a => {
      const next = a === 0 ? N - 1 : a - 1;
      scrollTo(next + 1);
      return next;
    });
  }, [locked, scrollTo]);

  const next = useCallback(() => {
    if (locked) return;
    setActive(a => {
      const next = a === N - 1 ? 0 : a + 1;
      scrollTo(next + 1);
      return next;
    });
  }, [locked, scrollTo]);

  const handleScroll = useCallback(() => {
    const t = trackRef.current;
    if (!t) return;
    const raw = Math.round(t.scrollLeft / STEP);
    if (raw === 0) {
      setLocked(true);
      jump(N);
      setTimeout(() => setLocked(false), 50);
      setActive(0);
    } else if (raw === TOTAL - 1) {
      setLocked(true);
      jump(1);
      setTimeout(() => setLocked(false), 50);
      setActive(0);
    } else {
      setActive(raw - 1);
    }
  }, [N, TOTAL, STEP, jump]);

  useEffect(() => {
    jump(1);
  }, [jump]);

  useEffect(() => {
    const t = trackRef.current;
    if (!t) return;
    t.addEventListener('scroll', handleScroll, { passive: true });
    return () => t.removeEventListener('scroll', handleScroll);
  }, [handleScroll]);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'ArrowLeft') prev();
      if (e.key === 'ArrowRight') next();
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [prev, next]);

  const items = [FABRICS[N - 1], ...FABRICS, FABRICS[0]];

  return (
    <section className="w-full py-24 bg-[#FAFAFA] overflow-hidden">
      <div className="max-w-[1400px] mx-auto px-4 sm:px-6 lg:px-8">

        {/* Header */}
        <div className="flex flex-col items-center mb-16 text-center">
          <span className="font-sans text-[10px] tracking-[0.25em] font-bold uppercase text-gray-400 mb-4">
            Curated Collections
          </span>
          <h2 className="font-serif text-4xl md:text-5xl text-primary-dark tracking-wide">
            Shop by Fabric
          </h2>
          <div className="w-16 h-[2px] bg-gray-200 mt-8" />
        </div>

        {/* Carousel wrapper */}
        <div className="relative group/carousel mx-auto">

          {/* Left arrow */}
          <button
            onClick={prev}
            className="absolute left-4 top-1/2 -translate-y-1/2 z-20 w-14 h-14 rounded-full bg-white/80 backdrop-blur-md border border-white shadow-xl flex items-center justify-center transition-all duration-300 hover:bg-white hover:scale-110 opacity-0 group-hover/carousel:opacity-100 disabled:opacity-0 text-primary-dark hover:text-black"
            aria-label="Previous"
          >
            <ChevronLeft className="w-6 h-6" strokeWidth={1.5} />
          </button>

          {/* Right arrow */}
          <button
            onClick={next}
            className="absolute right-4 top-1/2 -translate-y-1/2 z-20 w-14 h-14 rounded-full bg-white/80 backdrop-blur-md border border-white shadow-xl flex items-center justify-center transition-all duration-300 hover:bg-white hover:scale-110 opacity-0 group-hover/carousel:opacity-100 disabled:opacity-0 text-primary-dark hover:text-black"
            aria-label="Next"
          >
            <ChevronRight className="w-6 h-6" strokeWidth={1.5} />
          </button>

          {/* Track */}
          <div
            ref={trackRef}
            className="flex gap-6 overflow-x-auto pb-8 pt-4 px-4 cursor-grab active:cursor-grabbing select-none"
            style={{ scrollBehavior: 'auto', scrollbarWidth: 'none', msOverflowStyle: 'none' }}
          >
            {items.map((f, i) => (
              <Link
                key={`${f.slug}-${i}`}
                href={`/fabrics/${encodeURIComponent(f.slug)}`}
                className="flex-shrink-0 group/card relative block"
                style={{ width: CARD_W }}
              >
                <div className="relative w-full aspect-[4/5] overflow-hidden bg-gray-200 shadow-md transition-shadow duration-500 group-hover/card:shadow-2xl">
                  {/* eslint-disable-next-line @next/next/no-img-element */}
                  <img
                    src={f.image}
                    alt={f.name}
                    className="w-full h-full object-cover transition-transform duration-700 ease-out group-hover/card:scale-105"
                    draggable={false}
                  />
                  {/* Gradient Overlay */}
                  <div className="absolute inset-0 bg-gradient-to-t from-black/80 via-black/20 to-black/5 opacity-80 group-hover/card:opacity-90 transition-opacity duration-500" />
                  
                  {/* Text Container */}
                  <div className="absolute inset-x-0 bottom-0 p-8 flex flex-col items-center text-center transform transition-transform duration-500 translate-y-6 group-hover/card:translate-y-0">
                    <h3 className="font-serif text-white text-3xl tracking-wide mb-3 block drop-shadow-sm">
                      {f.name}
                    </h3>
                    <span className="font-sans text-[10px] font-bold tracking-[0.2em] text-white/90 uppercase opacity-0 group-hover/card:opacity-100 transition-all duration-500 flex items-center gap-2">
                      Explore Collection <ArrowRight className="w-3.5 h-3.5" />
                    </span>
                  </div>

                  {/* Subtle Top Inner Border for Premium Feel */}
                  <div className="absolute inset-0 border border-white/10 pointer-events-none" />
                </div>
              </Link>
            ))}
          </div>
        </div>

        {/* Custom Progress Dots */}
        <div className="flex items-center justify-center gap-3 mt-8">
          {FABRICS.map((_, i) => (
            <button
              key={i}
              onClick={() => scrollTo(i + 1)}
              className="relative rounded-full transition-all duration-500 ease-out overflow-hidden"
              style={{
                width: i === active ? 32 : 8,
                height: 8,
                background: i === active ? '#191919' : '#E5E7EB',
              }}
              aria-label={`Go to ${FABRICS[i].name}`}
            />
          ))}
        </div>

        {/* CTA */}
        <div className="flex justify-center mt-16">
          <Link
            href="/shop"
            className="group inline-flex items-center gap-4 bg-[#191919] text-white px-10 py-4.5 font-sans text-[10px] font-bold tracking-[0.2em] uppercase hover:bg-black transition-all duration-300 shadow-md"
          >
            View All Fabrics
          </Link>
        </div>
      </div>
    </section>
  );
}
