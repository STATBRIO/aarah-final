import { useStoreSettings } from '@/context/StoreContext';

/**
 * Formats a number as a price string with currency symbol.
 * Uses the currency from StoreContext.
 */
export function formatPrice(price: number, currency: string = 'INR') {
  // Map currency codes to symbols if needed, or just use the code
  const symbols: Record<string, string> = {
    'INR': '₹',
    'USD': '$',
    'EUR': '€',
    'GBP': '£',
  };

  const symbol = symbols[currency] || currency;
  
  // Format based on locale
  const locale = currency === 'INR' ? 'en-IN' : 'en-US';
  
  return `${symbol}${price.toLocaleString(locale)}`;
}

/**
 * Hook to use the formatter with current settings.
 */
export function usePriceFormatter() {
  const { settings } = useStoreSettings();
  
  return (price: number) => formatPrice(price, settings.currency);
}
