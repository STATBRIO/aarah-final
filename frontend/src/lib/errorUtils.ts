import { ApiError } from './apiClient';

/**
 * Maps technical error messages from the backend to user-friendly, 
 * production-ready feedback for the Aarah platform.
 */
export function getFriendlyErrorMessage(err: unknown, fallback = 'Something went wrong. Please try again.'): string {
  // Log for debugging (production environments would typically use a dedicated logger)
  console.error('[API Error Debug]:', err);

  if (err instanceof ApiError) {
    const msg = err.message.toLowerCase();

    // Authentication Errors
    if (err.status === 401) {
      if (msg.includes('expired')) {
        return 'Your session has expired. Please sign in again to continue.';
      }
      return err.message;
    }
    if (msg.includes('bad credentials') || msg.includes('invalid email or password') || msg.includes('invalid credentials')) {
      return 'The email or password you entered is incorrect. Please try again.';
    }
    if (msg.includes('unauthorized') || msg.includes('access denied')) {
      return "You don't have permission to perform this action.";
    }

    // OTP / Verification Errors
    if (msg.includes('invalid otp') || msg.includes('otp expired')) {
      return 'The verification code is invalid or has expired. Please request a new one.';
    }
    if (msg.includes('user not found')) {
      return "We couldn't find an account with that email address.";
    }
    if (msg.includes('user already exists') || msg.includes('email already in use') || msg.includes('already registered')) {
      return 'An account with this email or phone number already exists. Try signing in instead.';
    }

    // Validation Errors
    if (msg.includes('validation failed')) {
      return 'Please check the information provided and ensure all fields are correct.';
    }

    // Generic Errors
    if (msg.includes('internal server error')) {
      return 'Our servers are experiencing a temporary issue. Please try again in a moment.';
    }

    // Return the original message if it seems descriptive enough, otherwise the fallback
    return err.message.length > 5 && err.message.length < 100 ? err.message : fallback;
  }

  if (err instanceof Error) {
    if (err.message.includes('fetch')) {
      return 'Unable to connect to our servers. Please check your internet connection.';
    }
    return err.message;
  }

  return fallback;
}
