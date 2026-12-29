import {
  CheckCircleRounded,
  FolderOutlined,
  KeyRounded,
  LanguageRounded,
  PushPinRounded,
  ScheduleRounded,
  ShieldRounded,
} from "@mui/icons-material";
import { Box, Paper, Stack, Typography, useTheme } from "@mui/material";
import { memo } from "react";
import { useOtpNowMs } from "./OtpClockContext";
import { MONO_FONT } from "./theme";
import type { DashboardStat, ModuleName, RecordRow } from "./types";
import { computeRemaining } from "./useOtpClock";

const LiveExpiringMetric = memo(function LiveExpiringMetric({
  rows,
  locked,
  fallback,
}: {
  rows: RecordRow[];
  locked: boolean;
  fallback: string;
}) {
  const nowMs = useOtpNowMs();
  if (locked) return <>--</>;
  let expiring = 0;
  for (const row of rows) {
    if (row.invalid || row.remaining === null || row.remaining === undefined) continue;
    const { seconds } = computeRemaining(row.period, true, nowMs);
    if (seconds !== null && seconds <= 10) expiring += 1;
  }
  return <>{rows.length > 0 ? expiring : fallback}</>;
});

function metricStyle(tone: DashboardStat["tone"], dark: boolean) {
  if (dark) {
    return {
      blue: { bg: "rgba(77,163,255,0.10)", border: "rgba(77,163,255,0.22)", fg: "#60A5FA" },
      green: { bg: "rgba(45,212,168,0.10)", border: "rgba(45,212,168,0.22)", fg: "#34D399" },
      orange: { bg: "rgba(245,158,11,0.10)", border: "rgba(245,158,11,0.22)", fg: "#FBBF24" },
      purple: { bg: "rgba(167,139,250,0.10)", border: "rgba(167,139,250,0.22)", fg: "#A78BFA" },
    }[tone];
  }
  return {
    blue: { bg: "#F4F9FF", border: "#D7E8FC", fg: "#2563EB" },
    green: { bg: "#F2FBF7", border: "#CCEFE0", fg: "#0E9A73" },
    orange: { bg: "#FFF9F2", border: "#FDE0C2", fg: "#EA7A1F" },
    purple: { bg: "#F7F4FF", border: "#E3D9FD", fg: "#7C3AED" },
  }[tone];
}

function metricIcon(module: ModuleName, index: number) {
  if (module === "otp") {
    if (index === 0) return <KeyRounded sx={{ fontSize: 16 }} />;
    if (index === 1) return <CheckCircleRounded sx={{ fontSize: 16 }} />;
    if (index === 2) return <ScheduleRounded sx={{ fontSize: 16 }} />;
    return <ShieldRounded sx={{ fontSize: 16 }} />;
  }
  if (index === 0) return <KeyRounded sx={{ fontSize: 16 }} />;
  if (index === 1) return <PushPinRounded sx={{ fontSize: 16 }} />;
  if (index === 2) return <LanguageRounded sx={{ fontSize: 16 }} />;
  return <FolderOutlined sx={{ fontSize: 16 }} />;
}

export const DesktopMetricsBar = memo(function DesktopMetricsBar({
  module,
  stats,
  rows,
  locked,
}: {
  module: ModuleName;
  stats: DashboardStat[];
  rows: RecordRow[];
  locked: boolean;
}) {
  const theme = useTheme();
  const dark = theme.palette.mode === "dark";
  if (!stats.length) return null;

  return (
    <Box
      sx={{
        display: "grid",
        gridTemplateColumns: "repeat(4, minmax(0, 1fr))",
        gap: 1.1,
        flexShrink: 0,
      }}
    >
      {stats.map((stat, index) => {
        const colors = metricStyle(stat.tone, dark);
        const isLiveExpiring = module === "otp" && index === 2;
        return (
          <Paper
            key={stat.label}
            variant="outlined"
            title={stat.detail}
            sx={{
              px: 1.35,
              py: 0.85,
              minWidth: 0,
              borderRadius: 2.5,
              bgcolor: colors.bg,
              borderColor: colors.border,
              boxShadow: "none",
            }}
          >
            <Stack direction="row" spacing={1} sx={{ alignItems: "center", minWidth: 0 }}>
              <Box
                sx={{
                  width: 28,
                  height: 28,
                  borderRadius: "50%",
                  bgcolor: dark ? "rgba(11,18,32,0.55)" : "#FFFFFF",
                  color: colors.fg,
                  display: "grid",
                  placeItems: "center",
                  flexShrink: 0,
                }}
              >
                {metricIcon(module, index)}
              </Box>
              <Typography
                noWrap
                sx={{
                  fontWeight: 800,
                  fontSize: 16,
                  fontFamily: MONO_FONT,
                  fontVariantNumeric: "tabular-nums",
                  color: colors.fg,
                  lineHeight: 1.1,
                  flexShrink: 0,
                }}
              >
                {isLiveExpiring ? (
                  <LiveExpiringMetric rows={rows} locked={locked} fallback={stat.value} />
                ) : (
                  stat.value
                )}
              </Typography>
              <Typography
                noWrap
                sx={{
                  fontSize: 12.5,
                  fontWeight: 600,
                  color: "text.secondary",
                  minWidth: 0,
                }}
              >
                {stat.label}
              </Typography>
            </Stack>
          </Paper>
        );
      })}
    </Box>
  );
});
