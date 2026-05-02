'use client';

import { useEffect, useRef } from 'react';
import JsBarcode from 'jsbarcode';

interface BarcodeProps {
  value: string;
  height?: number;
  fontSize?: number;
  width?: number;
}

export default function Barcode({ value, height = 30, fontSize = 10, width = 2 }: BarcodeProps) {
  const inputRef = useRef<SVGSVGElement>(null);

  useEffect(() => {
    if (inputRef.current && value) {
      try {
        JsBarcode(inputRef.current, value, {
          format: "CODE128",
          displayValue: true,
          fontSize: fontSize,
          height: height,
          width: width,
          margin: 5,
          background: "#ffffff",
          lineColor: "#000000"
        });
      } catch (e) {
        console.error("Barcode generation failed", e);
      }
    }
  }, [value, height, fontSize, width]);

  if (!value) return null;

  return <svg ref={inputRef} className="max-w-full" />;
}
