import { Box, Typography, useTheme } from "@mui/material";
import { memo } from "react";
import { useOtpNowMs } from "./OtpClockContext";
import { MONO_FONT, formatOtpCode } from "./theme";
import { computeRemaining } from "./useOtpClock";

export const OtpCountdownRing = memo(function OtpCountdownRing({
  period,
  hasTimer,
  size = 34,
}: {
  period?: number | null;
  hasTimer: boolean;
  size?: number;
}) {
  const theme = useTheme();
  const nowMs = useOtpNowMs();
  const { seconds, progress } = computeRemaining(period, hasTimer, nowMs);
  if (seconds === null) {
    return (
      <Typography variant="caption" color="text.secondary" sx={{ fontFamily: MONO_FONT, px: 0.75, fontWeight: 600 }}>
        HOTP
      </Typography>
    );
  }
  const warning = seconds <= 10;
  const strokeColor = warning ? theme.palette.warning.main : theme.palette.primary.main;
  const trackColor = theme.palette.mode === "dark" ? "rgba(148,175,214,0.16)" : "rgba(38,132,242,0.14)";
  const strokeWidth = 2.8;
  const radius = (size - strokeWidth) / 2;
  const circumference = 2 * Math.PI * radius;
  const offset = circumference * (1 - progress);

  return (
    <Box
      sx={{
        position: "relative",
        width: size,
        height: size,
        display: "inline-flex",
        alignItems: "center",
        justifyContent: "center",
        flexShrink: 0,
      }}
      title={`剩余 ${seconds} 秒`}
    >
      <svg width={size} height={size} style={{ transform: "rotate(-90deg)" }}>
        <circle
          cx={size / 2}
          cy={size / 2}
          r={radius}
          fill="none"
          stroke={trackColor}
          strokeWidth={strokeWidth}
        />
        <circle
          cx={size / 2}
          cy={size / 2}
          r={radius}
          fill="none"
          stroke={strokeColor}
          strokeWidth={strokeWidth}
          strokeLinecap="round"
          strokeDasharray={circumference}
          strokeDashoffset={offset}
        />
      </svg>
      <Typography
        component="span"
        sx={{
          position: "absolute",
          fontSize: 10.5,
          fontWeight: 700,
          fontFamily: MONO_FONT,
          fontVariantNumeric: "tabular-nums",
          color: warning ? theme.palette.warning.main : theme.palette.text.primary,
          lineHeight: 1,
        }}
      >
        {seconds}s
      </Typography>
    </Box>
  );
});

export const OtpCodeDisplay = memo(function OtpCodeDisplay({
  code,
  visible,
  invalid,
  period,
  hasTimer,
  fontSize = 19,
}: {
  code?: string;
  visible: boolean;
  invalid?: boolean;
  period?: number | null;
  hasTimer: boolean;
  fontSize?: number;
}) {
  const theme = useTheme();
  const nowMs = useOtpNowMs();
  const { seconds } = computeRemaining(period, hasTimer, nowMs);
  const warning = seconds !== null && seconds <= 10;
  const text = visible || invalid ? formatOtpCode(code, invalid) : "••• •••";

  return (
    <Box
      component="span"
      sx={{
        fontFamily: MONO_FONT,
        fontVariantNumeric: "tabular-nums",
        fontSize,
        fontWeight: 800,
        letterSpacing: visible || invalid ? 0.6 : 1.5,
        lineHeight: 1.1,
        color: invalid
          ? theme.palette.error.main
          : warning
            ? theme.palette.warning.main
            : theme.palette.primary.main,
        transition: "color 180ms ease",
        whiteSpace: "nowrap",
      }}
    >
      {text}
    </Box>
  );
});

export const CompactCountdownText = memo(function CompactCountdownText({
  period,
  hasTimer,
}: {
  period?: number | null;
  hasTimer: boolean;
}) {
  const theme = useTheme();
  const nowMs = useOtpNowMs();
  const { seconds } = computeRemaining(period, hasTimer, nowMs);
  if (seconds === null) {
    return (
      <Typography variant="caption" color="text.secondary" sx={{ fontFamily: MONO_FONT, fontSize: 11 }}>
        HOTP
      </Typography>
    );
  }
  const warning = seconds <= 10;
  return (
    <Typography
      variant="caption"
      sx={{
        fontFamily: MONO_FONT,
        fontVariantNumeric: "tabular-nums",
        fontWeight: 700,
        fontSize: 11.5,
        color: warning ? theme.palette.warning.main : theme.palette.text.secondary,
      }}
    >
      {seconds}s
    </Typography>
  );
});

export const CompactProgressBar = memo(function CompactProgressBar({
  period,
  hasTimer,
}: {
  period?: number | null;
  hasTimer: boolean;
}) {
  const theme = useTheme();
  const nowMs = useOtpNowMs();
  const { seconds, progress } = computeRemaining(period, hasTimer, nowMs);
  if (seconds === null) return null;
  const warning = seconds <= 10;
  return (
    <Box
      sx={{
        position: "absolute",
        left: 0,
        right: 0,
        bottom: 0,
        height: 2.5,
        bgcolor: theme.palette.mode === "dark" ? "rgba(148,175,214,0.12)" : "rgba(38,132,242,0.10)",
        overflow: "hidden",
      }}
    >
      <Box
        sx={{
          height: "100%",
          width: `${Math.round(progress * 1000) / 10}%`,
          background: warning
            ? "linear-gradient(90deg, #F59E0B, #EF4444)"
            : theme.palette.mode === "dark"
              ? "linear-gradient(90deg, #4DA3FF, #2DD4A8)"
              : "linear-gradient(90deg, #2684F2, #0E9A73)",
          borderRadius: "0 2px 2px 0",
        }}
      />
    </Box>
  );
});
