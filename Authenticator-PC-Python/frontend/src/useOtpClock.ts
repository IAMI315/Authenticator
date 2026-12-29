import { useEffect, useRef, useState } from "react";

/**
 * Lightweight local wall-clock hook for smooth TOTP countdown visuals.
 * Avoids 1-second HTTP bridge round-trips; notifies a callback only when
 * any active TOTP period boundary actually rolls over.
 */
export function useOtpClock(
  enabled: boolean,
  periods: number[],
  onBoundary: () => void,
) {
  const [nowMs, setNowMs] = useState(() => Date.now());
  const onBoundaryRef = useRef(onBoundary);
  onBoundaryRef.current = onBoundary;

  const uniquePeriodsKey = Array.from(new Set(periods.filter((p) => p >= 1))).sort((a, b) => a - b).join(",");
  const lastBucketsRef = useRef<string>("");

  useEffect(() => {
    if (!enabled) return undefined;
    const activePeriods = uniquePeriodsKey ? uniquePeriodsKey.split(",").map(Number) : [30];
    const bucketSignature = (ms: number) => {
      const sec = Math.floor(ms / 1000);
      return activePeriods.map((p) => Math.floor(sec / p)).join(",");
    };
    const initialNow = Date.now();
    setNowMs(initialNow);
    lastBucketsRef.current = bucketSignature(initialNow);

    // 100ms cadence gives smooth progress bars & accurate second transitions
    // with minimal CPU wakeups (~10fps is silky for a 30s countdown ring).
    const timer = window.setInterval(() => {
      const current = Date.now();
      setNowMs(current);
      const nextSignature = bucketSignature(current);
      if (nextSignature !== lastBucketsRef.current) {
        lastBucketsRef.current = nextSignature;
        onBoundaryRef.current();
      }
    }, 100);
    return () => window.clearInterval(timer);
  }, [enabled, uniquePeriodsKey]);

  return nowMs;
}

export function computeRemaining(period: number | null | undefined, hasTimer: boolean, nowMs: number): {
  seconds: number | null;
  progress: number;
} {
  if (!hasTimer || !period || period < 1) return { seconds: null, progress: 0 };
  const periodMs = period * 1000;
  const elapsedMs = ((nowMs % periodMs) + periodMs) % periodMs;
  const remainingMs = periodMs - elapsedMs;
  const seconds = Math.max(1, Math.ceil(remainingMs / 1000));
  const progress = Math.max(0, Math.min(1, remainingMs / periodMs));
  return { seconds, progress };
}
