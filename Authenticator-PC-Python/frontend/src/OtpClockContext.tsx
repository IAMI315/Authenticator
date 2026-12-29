import { createContext, useContext, type ReactNode } from "react";
import { useOtpClock } from "./useOtpClock";

const OtpClockContext = createContext<number>(Date.now());

export function OtpClockProvider({
  enabled,
  periods,
  onBoundary,
  children,
}: {
  enabled: boolean;
  periods: number[];
  onBoundary: () => void;
  children: ReactNode;
}) {
  const nowMs = useOtpClock(enabled, periods, onBoundary);
  return <OtpClockContext.Provider value={nowMs}>{children}</OtpClockContext.Provider>;
}

export function useOtpNowMs(): number {
  return useContext(OtpClockContext);
}
