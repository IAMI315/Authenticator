import { createTheme, type Theme } from "@mui/material";

export const MONO_FONT = '"Cascadia Mono", "JetBrains Mono", "Consolas", "SFMono-Regular", monospace';
export const UI_FONT = '"Segoe UI Variable Text", "Segoe UI", "Microsoft YaHei UI", sans-serif';

export function formatOtpCode(code?: string, invalid?: boolean): string {
  if (!code || invalid) return code || "------";
  const clean = code.replace(/\s+/g, "");
  if (/^\d{6}$/.test(clean)) return `${clean.slice(0, 3)} ${clean.slice(3)}`;
  if (/^\d{8}$/.test(clean)) return `${clean.slice(0, 4)} ${clean.slice(4)}`;
  return code;
}

const BRAND_STYLES: Record<string, { bg: string; fg: string; darkBg: string; darkFg: string }> = {
  github: { bg: "#1E293B", fg: "#FFFFFF", darkBg: "#2A364B", darkFg: "#F8FAFC" },
  google: { bg: "#EBF4FF", fg: "#2563EB", darkBg: "#1B3154", darkFg: "#7CC0FF" },
  openai: { bg: "#ECFDF5", fg: "#0F766E", darkBg: "#143A35", darkFg: "#5EEAD4" },
  microsoft: { bg: "#EFF6FF", fg: "#0284C7", darkBg: "#15324E", darkFg: "#60A5FA" },
  microsoftoutlook: { bg: "#E8F4FD", fg: "#0078D4", darkBg: "#143352", darkFg: "#60B2FF" },
  amazon: { bg: "#FFF7ED", fg: "#D97706", darkBg: "#3C2812", darkFg: "#FBBF24" },
  steam: { bg: "#E8EEF7", fg: "#1B2838", darkBg: "#1E304A", darkFg: "#93C5FD" },
  discord: { bg: "#EEF2FF", fg: "#5865F2", darkBg: "#252A54", darkFg: "#A5B4FC" },
  battledotnet: { bg: "#E0F2FE", fg: "#0074E0", darkBg: "#14324D", darkFg: "#38BDF8" },
  xai: { bg: "#F1F5F9", fg: "#0F172A", darkBg: "#273449", darkFg: "#E2E8F0" },
};

const FALLBACK_PALETTE = [
  { bg: "#EAF3FF", fg: "#2563EB", darkBg: "#1A3254", darkFg: "#60A5FA" },
  { bg: "#EAF9F3", fg: "#0E9A73", darkBg: "#143A33", darkFg: "#34D399" },
  { bg: "#F3EEFF", fg: "#7C3AED", darkBg: "#2C2350", darkFg: "#A78BFA" },
  { bg: "#FFF4E8", fg: "#D97706", darkBg: "#3D2A15", darkFg: "#FBBF24" },
  { bg: "#FDF2F8", fg: "#DB2777", darkBg: "#3F1E33", darkFg: "#F472B6" },
];

export function brandColors(brandKey: string | null | undefined, title: string, dark: boolean) {
  const known = brandKey ? BRAND_STYLES[brandKey.toLowerCase()] : undefined;
  if (known) return dark ? { bg: known.darkBg, fg: known.darkFg } : { bg: known.bg, fg: known.fg };
  let hash = 0;
  for (let i = 0; i < title.length; i += 1) hash = (hash * 31 + title.charCodeAt(i)) | 0;
  const pick = FALLBACK_PALETTE[Math.abs(hash) % FALLBACK_PALETTE.length];
  return dark ? { bg: pick.darkBg, fg: pick.darkFg } : { bg: pick.bg, fg: pick.fg };
}

export function buildAppTheme(mode: "light" | "dark"): Theme {
  const dark = mode === "dark";
  return createTheme({
    palette: {
      mode,
      primary: { main: dark ? "#4DA3FF" : "#2684F2", light: dark ? "#7CC0FF" : "#5AA3FA", dark: dark ? "#2575D6" : "#1867C7" },
      secondary: { main: dark ? "#2DD4A8" : "#0E9A73" },
      warning: { main: dark ? "#F59E0B" : "#EA7A1F" },
      error: { main: dark ? "#F87171" : "#DC3545" },
      success: { main: dark ? "#34D399" : "#10B981" },
      background: {
        default: dark ? "#0B1220" : "#F3F7FB",
        paper: dark ? "#131D2E" : "#FFFFFF",
      },
      text: {
        primary: dark ? "#EDF4FF" : "#162238",
        secondary: dark ? "#8FA3C1" : "#64748B",
      },
      divider: dark ? "rgba(148, 175, 214, 0.14)" : "rgba(148, 163, 184, 0.22)",
    },
    shape: { borderRadius: 12 },
    typography: {
      fontFamily: UI_FONT,
      button: { textTransform: "none", fontWeight: 600, letterSpacing: 0 },
    },
    components: {
      MuiCssBaseline: {
        styleOverrides: {
          body: {
            backgroundColor: dark ? "#0B1220" : "#F3F7FB",
            color: dark ? "#EDF4FF" : "#162238",
          },
        },
      },
      MuiButton: {
        styleOverrides: {
          root: {
            minHeight: 34,
            borderRadius: 10,
            boxShadow: "none",
            "&:hover": { boxShadow: "none" },
            "&.MuiButton-containedPrimary": {
              background: dark
                ? "linear-gradient(135deg, #3B9BFF 0%, #267CE0 100%)"
                : "linear-gradient(135deg, #2D8CFF 0%, #1F72DE 100%)",
            },
          },
        },
      },
      MuiPaper: {
        styleOverrides: {
          root: { backgroundImage: "none" },
          outlined: {
            borderColor: dark ? "rgba(148, 175, 214, 0.14)" : "#E2EBF3",
            boxShadow: dark ? "0 1px 2px rgba(0, 0, 0, 0.26)" : "0 1px 3px rgba(15, 34, 64, 0.04)",
          },
        },
      },
      MuiDialog: {
        styleOverrides: {
          paper: {
            borderRadius: 16,
            border: dark ? "1px solid rgba(148, 175, 214, 0.18)" : "1px solid #E2EBF3",
            backgroundColor: dark ? "#142034" : "#FFFFFF",
            boxShadow: dark ? "0 24px 72px rgba(0, 0, 0, 0.56)" : "0 24px 72px rgba(22, 42, 74, 0.18)",
          },
        },
      },
      MuiMenu: {
        styleOverrides: {
          paper: {
            borderRadius: 12,
            border: dark ? "1px solid rgba(148, 175, 214, 0.18)" : "1px solid #E2EBF3",
            backgroundColor: dark ? "#162338" : "#FFFFFF",
            boxShadow: dark ? "0 14px 36px rgba(0, 0, 0, 0.45)" : "0 14px 36px rgba(15, 34, 64, 0.12)",
          },
        },
      },
      MuiTableCell: {
        styleOverrides: {
          root: { borderColor: dark ? "rgba(148, 175, 214, 0.10)" : "rgba(226, 235, 243, 0.9)" },
          head: {
            backgroundColor: dark ? "#162235" : "#F8FBFE",
            color: dark ? "#8FA3C1" : "#64748B",
            fontWeight: 700,
            fontSize: 12.5,
          },
        },
      },
      MuiOutlinedInput: {
        styleOverrides: {
          root: {
            borderRadius: 10,
            backgroundColor: dark ? "rgba(11, 18, 32, 0.55)" : "#F8FBFE",
            "& fieldset": { borderColor: dark ? "rgba(148, 175, 214, 0.18)" : "#DDE7F0" },
            "&:hover fieldset": { borderColor: dark ? "rgba(77, 163, 255, 0.45)" : "#B5CAE0" },
          },
        },
      },
      MuiTooltip: {
        styleOverrides: {
          tooltip: {
            borderRadius: 8,
            fontSize: 12,
            backgroundColor: dark ? "#22334D" : "#1E293B",
          },
        },
      },
    },
  });
}
