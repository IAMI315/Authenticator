import {
  AddRounded,
  CheckRounded,
  ChevronLeftRounded,
  ChevronRightRounded,
  ClearRounded,
  ContentCopyRounded,
  DarkModeRounded,
  DeleteOutlineRounded,
  DownloadRounded,
  ExpandMoreRounded,
  FolderOutlined,
  HelpOutlineRounded,
  KeyRounded,
  LightModeRounded,
  LockOpenRounded,
  LockOutlined,
  MoreHorizRounded,
  OpenInFullRounded,
  PasswordRounded,
  PhonelinkLockRounded,
  PushPinRounded,
  QrCodeScannerRounded,
  SearchRounded,
  SettingsBrightnessRounded,
  SettingsOutlined,
  ShieldRounded,
  StarRounded,
  TerminalRounded,
  UploadRounded,
  VisibilityOffOutlined,
  VisibilityOutlined,
} from "@mui/icons-material";
import {
  Alert,
  AppBar,
  Avatar,
  Box,
  Button,
  Chip,
  CircularProgress,
  CssBaseline,
  Divider,
  Drawer,
  Fade,
  IconButton,
  InputAdornment,
  List,
  ListItemButton,
  ListItemIcon,
  ListItemText,
  Menu,
  MenuItem,
  Paper,
  Snackbar,
  Stack,
  TableContainer,
  TextField,
  ThemeProvider,
  ToggleButton,
  ToggleButtonGroup,
  Tooltip,
  Typography,
  useMediaQuery,
} from "@mui/material";
import {
  lazy,
  memo,
  Suspense,
  useCallback,
  useEffect,
  useMemo,
  useRef,
  useState,
  type UIEvent,
} from "react";
import { AppIcon } from "./AppIcon";
import { dynamicSnapshot, invoke, snapshot } from "./bridge";
import {
  ConfirmDialog,
  emptyForm,
  GroupDialog,
  InfoDialog,
  RecordDialog,
  SettingsDialog,
  UnlockDialog,
  type RecordForm,
} from "./DesktopDialogs";
import { DesktopMetricsBar } from "./DesktopMetricsBar";
import { OtpClockProvider } from "./OtpClockContext";
import { CompactCountdownText, CompactProgressBar, OtpCodeDisplay } from "./OtpCountdown";
import { RecordTable, TABLE_ROW_HEIGHT, type CopyField } from "./RecordTable";
import { brandColors, buildAppTheme, MONO_FONT } from "./theme";
import type {
  DynamicRecordRow,
  ModuleName,
  NavigationItem,
  QueryState,
  RecordRow,
  Snapshot,
  SortState,
  ThemeMode,
} from "./types";
import { nextSort, selectAllRows, toggleRowSelection, virtualRowRange } from "./uiModel";
import { useRecordColumns } from "./useRecordColumns";
import { useWorkspaceModule } from "./useWorkspaceModule";

const NAV_WIDTH = 216;
const TABLE_OVERSCAN = 8;
const ServerWorkspace = lazy(() =>
  import("./ServerWorkspace").then((module) => ({ default: module.ServerWorkspace })),
);

const EMPTY_SNAPSHOT: Snapshot = {
  ready: false,
  locked: false,
  busy: false,
  module: "otp",
  security: "正在读取本地保险库...",
  status: "正在准备界面...",
  summary: "",
  showPinned: true,
  onTop: false,
  compactAvailable: true,
  navigation: [],
  groups: [],
  stats: [],
  rows: [],
  sort: { field: "created", direction: "descending" },
  apiEndpoint: "",
  autolockMinutes: 0,
  otpCodesVisible: true,
  passwordsVisible: true,
  themeMode: "system",
};

type DialogKind = "record" | "groups" | "settings" | "unlock" | "password" | "help" | "confirm" | null;

function navIcon(item: NavigationItem, dark: boolean) {
  if (item.iconUrl) {
    return (
      <Avatar
        variant="rounded"
        src={item.iconUrl}
        alt=""
        sx={{
          width: 21,
          height: 21,
          bgcolor: "transparent",
          color: "primary.main",
          fontSize: 11,
          fontWeight: 800,
          "& img": { objectFit: "contain" },
        }}
      >
        {item.label.trim().slice(0, 1).toUpperCase() || "?"}
      </Avatar>
    );
  }
  if (item.icon === "star") return <StarRounded fontSize="small" />;
  if (item.icon === "folder") return <FolderOutlined fontSize="small" />;
  if (item.icon === "grid") return <MoreHorizRounded fontSize="small" />;
  if (item.kind === "providers") {
    const colors = brandColors(item.brandKey, item.label, dark);
    return (
      <Avatar
        variant="rounded"
        sx={{ width: 21, height: 21, bgcolor: colors.bg, color: colors.fg, fontSize: 11, fontWeight: 800 }}
      >
        {item.label.trim().slice(0, 1).toUpperCase() || "?"}
      </Avatar>
    );
  }
  return <ShieldRounded fontSize="small" />;
}

const compactPage = new URLSearchParams(window.location.search).get("mode") === "compact";

function usePageActivity(): boolean {
  const [active, setActive] = useState(
    () => (window as Window & { __authenticatorPageActive?: boolean }).__authenticatorPageActive !== false,
  );
  useEffect(() => {
    const onActivity = (event: Event) => {
      const detail = (event as CustomEvent<{ active?: boolean }>).detail;
      setActive(detail?.active !== false);
    };
    window.addEventListener("authenticator-page-activity", onActivity);
    return () => window.removeEventListener("authenticator-page-activity", onActivity);
  }, []);
  return active;
}

function useResolvedTheme(serverMode?: ThemeMode) {
  const prefersDark = useMediaQuery("(prefers-color-scheme: dark)");
  const [override, setOverride] = useState<ThemeMode | null>(null);
  const mode: ThemeMode = override ?? serverMode ?? "system";
  const resolved: "light" | "dark" = mode === "system" ? (prefersDark ? "dark" : "light") : mode;
  const theme = useMemo(() => buildAppTheme(resolved), [resolved]);

  useEffect(() => {
    if (serverMode && override === serverMode) setOverride(null);
  }, [serverMode, override]);

  useEffect(() => {
    document.documentElement.dataset.theme = resolved;
  }, [resolved]);

  const cycleTheme = useCallback(async () => {
    const next: ThemeMode = mode === "system" ? "light" : mode === "light" ? "dark" : "system";
    setOverride(next);
    try {
      await invoke("set_theme_mode", { themeMode: next });
    } catch {
      setOverride(null);
    }
  }, [mode]);

  const applyTheme = useCallback((next: ThemeMode) => {
    setOverride(next);
  }, []);

  return { mode, resolved, dark: resolved === "dark", theme, cycleTheme, applyTheme };
}

function themeLabel(mode: ThemeMode): string {
  if (mode === "dark") return "主题：深色（点击切换为跟随系统）";
  if (mode === "light") return "主题：浅色（点击切换为深色）";
  return "主题：跟随系统（点击切换为浅色）";
}

function ThemeModeIcon({ mode }: { mode: ThemeMode }) {
  if (mode === "dark") return <DarkModeRounded fontSize="small" />;
  if (mode === "light") return <LightModeRounded fontSize="small" />;
  return <SettingsBrightnessRounded fontSize="small" />;
}

export default function App() {
  return compactPage ? <CompactApp /> : <FullApp />;
}

function usePasswordPreview(
  active: boolean,
  data: Snapshot,
  visiblePasswordIds: string[],
  setVisiblePasswords: React.Dispatch<React.SetStateAction<Record<string, string>>>,
  setError: (error: string) => void,
) {
  const idsKey = visiblePasswordIds.join(",");
  useEffect(() => {
    if (!active || data.module !== "passwords" || data.locked || !idsKey) {
      setVisiblePasswords({});
      return;
    }
    const ids = idsKey.split(",");
    let cancelled = false;
    setVisiblePasswords((current) =>
      Object.fromEntries(Object.entries(current).filter(([id]) => ids.includes(id))),
    );
    const timer = window.setTimeout(() => {
      void invoke<{ passwords: Record<string, string> }>("visible_passwords", { ids })
        .then((result) => {
          if (!cancelled) setVisiblePasswords(result.passwords);
        })
        .catch((caught) => {
          if (!cancelled) setError(caught instanceof Error ? caught.message : "无法读取密码");
        });
    }, 35);
    return () => {
      cancelled = true;
      window.clearTimeout(timer);
    };
  }, [active, data.module, data.locked, idsKey, setVisiblePasswords, setError]);
}

const SideNav = memo(function SideNav({
  navigation,
  scope,
  locked,
  dark,
  narrowNavigation,
  navigationOpen,
  navigationWidth,
  onSelectScope,
  onToggleExpand,
}: {
  navigation: NavigationItem[];
  scope: string;
  locked: boolean;
  dark: boolean;
  narrowNavigation: boolean;
  navigationOpen: boolean;
  navigationWidth: number;
  onSelectScope: (id: string) => void;
  onToggleExpand: () => void;
}) {
  return (
    <Drawer
      variant="permanent"
      sx={{
        width: navigationWidth,
        flexShrink: 0,
        position: narrowNavigation && navigationOpen ? "absolute" : "relative",
        left: 0,
        top: 0,
        bottom: 0,
        zIndex: narrowNavigation && navigationOpen ? 20 : "auto",
        "& .MuiDrawer-paper": {
          width: navigationWidth,
          position: narrowNavigation && navigationOpen ? "absolute" : "relative",
          height: "100%",
          border: "1px solid",
          borderColor: "divider",
          borderRadius: 3,
          bgcolor: "background.paper",
          overflow: "hidden",
          transition: "width 160ms ease",
          boxShadow: dark ? "0 1px 3px rgba(0,0,0,0.28)" : "0 1px 3px rgba(15,34,64,0.04)",
        },
      }}
    >
      {narrowNavigation && (
        <Box sx={{ p: 0.75, display: "flex", justifyContent: navigationOpen ? "flex-end" : "center" }}>
          <Tooltip title={navigationOpen ? "收起导航" : "展开导航"}>
            <IconButton size="small" onClick={onToggleExpand}>
              {navigationOpen ? <ChevronLeftRounded /> : <ChevronRightRounded />}
            </IconButton>
          </Tooltip>
        </Box>
      )}
      <List dense sx={{ px: 0.9, py: 1, overflowY: "auto", flex: 1 }}>
        {navigation.map((item, idx) => {
          const prev = idx > 0 ? navigation[idx - 1] : null;
          const showDivider = Boolean(prev && prev.kind !== item.kind);
          const isSelected = scope === item.id;
          return (
            <Box key={item.id}>
              {showDivider && <Divider sx={{ my: 0.85, mx: 0.5 }} />}
              <ListItemButton
                selected={isSelected}
                onClick={() => onSelectScope(item.id)}
                sx={{
                  borderRadius: 2,
                  mb: 0.35,
                  py: 0.65,
                  justifyContent: navigationOpen ? "initial" : "center",
                  px: navigationOpen ? 1.1 : 0.5,
                  "&.Mui-selected": {
                    bgcolor: dark ? "rgba(77,163,255,0.16)" : "#EAF3FF",
                    color: "primary.main",
                  },
                  "&.Mui-selected:hover": {
                    bgcolor: dark ? "rgba(77,163,255,0.22)" : "#DFEEFF",
                  },
                }}
              >
                <ListItemIcon
                  sx={{
                    minWidth: navigationOpen ? 30 : 0,
                    color: item.id === "favorites" ? "#F59E0B" : isSelected ? "primary.main" : "text.secondary",
                  }}
                >
                  <Tooltip title={item.officialUrl ? `${item.label} · ${item.officialUrl}` : item.label}>
                    <span>{navIcon(item, dark)}</span>
                  </Tooltip>
                </ListItemIcon>
                {navigationOpen && (
                  <>
                    <ListItemText
                      primary={
                        <Typography noWrap sx={{ fontSize: 13, fontWeight: isSelected ? 700 : 500 }}>
                          {item.label}
                        </Typography>
                      }
                    />
                    <Typography
                      component="span"
                      sx={{
                        fontSize: 11.5,
                        fontWeight: 700,
                        fontFamily: MONO_FONT,
                        fontVariantNumeric: "tabular-nums",
                        px: 0.75,
                        py: 0.15,
                        borderRadius: 99,
                        color: isSelected ? "primary.main" : "text.secondary",
                        bgcolor: isSelected
                          ? dark
                            ? "rgba(77,163,255,0.18)"
                            : "rgba(38,132,242,0.12)"
                          : dark
                            ? "rgba(148,175,214,0.10)"
                            : "#F1F5FA",
                      }}
                    >
                      {item.count}
                    </Typography>
                  </>
                )}
              </ListItemButton>
            </Box>
          );
        })}
      </List>
      <Box
        sx={{
          m: navigationOpen ? 1 : 0.6,
          px: navigationOpen ? 1.2 : 0.6,
          py: 0.85,
          borderRadius: 2.2,
          border: "1px solid",
          borderColor: locked
            ? "error.main"
            : dark
              ? "rgba(45,212,168,0.22)"
              : "rgba(14,154,115,0.22)",
          bgcolor: locked
            ? dark
              ? "rgba(248,113,113,0.10)"
              : "#FEF2F2"
            : dark
              ? "rgba(45,212,168,0.08)"
              : "#EEFBF6",
        }}
      >
        <Stack direction="row" spacing={0.8} sx={{ alignItems: "center", justifyContent: navigationOpen ? "initial" : "center" }}>
          <ShieldRounded sx={{ fontSize: 16, color: locked ? "error.main" : "secondary.main" }} />
          {navigationOpen && (
            <Typography variant="caption" sx={{ fontWeight: 700, color: locked ? "error.main" : "secondary.main" }}>
              {locked ? "保险库已锁定" : "本地保险库已加密"}
            </Typography>
          )}
        </Stack>
      </Box>
    </Drawer>
  );
});

function FullApp() {
  const pageActive = usePageActivity();
  const { module, ready: moduleReady, select: selectModule, error: moduleError } = useWorkspaceModule(pageActive);
  const [query, setQuery] = useState("");
  const [debouncedQuery, setDebouncedQuery] = useState("");
  const [scope, setScope] = useState("all");
  const [sort, setSort] = useState<SortState>({ field: "created", direction: "descending" });
  const [showPinned, setShowPinned] = useState(true);
  const [data, setData] = useState<Snapshot>(EMPTY_SNAPSHOT);
  const [dynamicRows, setDynamicRows] = useState<Record<string, DynamicRecordRow>>({});
  const [selected, setSelected] = useState<string[]>([]);
  const [copiedKey, setCopiedKey] = useState<string | null>(null);
  const copiedTimerRef = useRef<number | null>(null);
  const [rowMenu, setRowMenu] = useState<{ anchor: HTMLElement; row: RecordRow } | null>(null);
  const [groupTargets, setGroupTargets] = useState<RecordRow[]>([]);
  const requestNumber = useRef(0);
  const [dialog, setDialog] = useState<DialogKind>(null);
  const [recordForm, setRecordForm] = useState<RecordForm | null>(null);
  const [revealId, setRevealId] = useState<string | null>(null);
  const [revealedPassword, setRevealedPassword] = useState("");
  const [visiblePasswords, setVisiblePasswords] = useState<Record<string, string>>({});
  const [hiddenPasswordIds, setHiddenPasswordIds] = useState<string[]>([]);
  const [otpVisibilityOverrides, setOtpVisibilityOverrides] = useState<string[]>([]);
  const [toast, setToast] = useState("");
  const [error, setError] = useState("");
  const [moreAnchor, setMoreAnchor] = useState<HTMLElement | null>(null);
  const [exportAnchor, setExportAnchor] = useState<HTMLElement | null>(null);
  const [confirmAction, setConfirmAction] = useState<"delete" | null>(null);
  const [sideNavExpanded, setSideNavExpanded] = useState(false);
  const [tableWidth, setTableWidth] = useState(0);
  const tableRef = useRef<HTMLTableElement | null>(null);
  const searchInputRef = useRef<HTMLInputElement | null>(null);
  const layout = useRecordColumns(module, data, tableWidth, setError, tableRef);
  const tableContainerRef = useRef<HTMLDivElement>(null);
  const tableScrollFrame = useRef<number | null>(null);
  const pendingTableScrollTop = useRef(0);
  const [tableScrollTop, setTableScrollTop] = useState(0);
  const [tableViewportHeight, setTableViewportHeight] = useState(0);
  const narrowNavigation = useMediaQuery("(max-width:1119px)");
  const { mode: themeMode, dark, theme, cycleTheme, applyTheme } = useResolvedTheme(data.themeMode);

  useEffect(() => {
    const timer = window.setTimeout(() => setDebouncedQuery(query), 150);
    return () => window.clearTimeout(timer);
  }, [query]);

  useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => {
      if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === "f") {
        event.preventDefault();
        searchInputRef.current?.focus();
        searchInputRef.current?.select();
      }
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, []);

  useEffect(
    () => () => {
      if (copiedTimerRef.current !== null) window.clearTimeout(copiedTimerRef.current);
    },
    [],
  );

  const state: QueryState = useMemo(
    () => ({ module, query: debouncedQuery, scope, sort, showPinned }),
    [module, debouncedQuery, scope, sort, showPinned],
  );
  const currentState = useRef(state);
  currentState.current = state;

  const refresh = useCallback(async () => {
    if (currentState.current !== state) return;
    const request = ++requestNumber.current;
    try {
      const next = await snapshot({ ...state });
      if (request !== requestNumber.current || currentState.current !== state) return;
      const visible = new Set(next.rows.map((row) => row.id));
      setSelected((current) => {
        const filtered = current.filter((id) => visible.has(id));
        return filtered.length === current.length ? current : filtered;
      });
      setData(next);
      setDynamicRows({});
      setError("");
      if (next.locked) {
        setSelected([]);
        setRevealId(null);
        setRevealedPassword("");
        setVisiblePasswords({});
      }
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : "无法连接本地界面服务");
    }
  }, [state]);

  const rowIdsRef = useRef<string[]>([]);
  rowIdsRef.current = useMemo(() => data.rows.map((row) => row.id), [data.rows]);

  const refreshDynamic = useCallback(async () => {
    if (!moduleReady || !pageActive) return;
    try {
      const next = await dynamicSnapshot({
        ...currentState.current,
        rowIds: rowIdsRef.current,
      });
      if (next.structureChanged || (next.locked !== data.locked)) {
        void refresh();
        return;
      }
      if (next.rows.length > 0) {
        setDynamicRows(Object.fromEntries(next.rows.map((row) => [row.id, row])));
      }
      setData((current) =>
        current.locked === next.locked &&
        current.busy === next.busy &&
        current.onTop === next.onTop &&
        current.status === next.status
          ? current
          : { ...current, locked: next.locked, busy: next.busy, onTop: next.onTop, status: next.status },
      );
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : "无法连接本地界面服务");
    }
  }, [data.locked, moduleReady, pageActive, refresh]);

  // Initial load on state/module change (NO destructive 15s full-table rebuild!)
  useEffect(() => {
    if (!moduleReady) return;
    void refresh();
  }, [moduleReady, refresh]);

  // Lightweight heartbeat ONLY to catch external lock/API changes without wiping password previews.
  useEffect(() => {
    if (!moduleReady || !pageActive) return undefined;
    const interval = window.setInterval(() => void refreshDynamic(), 6_000);
    return () => window.clearInterval(interval);
  }, [moduleReady, pageActive, refreshDynamic]);

  useEffect(() => {
    setScope("all");
    setQuery("");
    setDebouncedQuery("");
    setSort({ field: "created", direction: "descending" });
  }, [module]);

  useEffect(() => {
    setSelected([]);
    setRevealId(null);
    setRevealedPassword("");
    setVisiblePasswords({});
    setHiddenPasswordIds([]);
    setOtpVisibilityOverrides([]);
    setRowMenu(null);
    setExportAnchor(null);
  }, [module, scope, debouncedQuery, showPinned]);

  useEffect(() => {
    setVisiblePasswords({});
    setHiddenPasswordIds([]);
    setRevealId(null);
    setRevealedPassword("");
    setOtpVisibilityOverrides([]);
  }, [data.otpCodesVisible, data.passwordsVisible]);

  useEffect(() => {
    if (pageActive) return;
    setVisiblePasswords({});
    setRevealId(null);
    setRevealedPassword("");
  }, [pageActive]);

  useEffect(() => {
    if (!narrowNavigation) setSideNavExpanded(false);
  }, [narrowNavigation]);

  useEffect(() => {
    const container = tableContainerRef.current;
    if (!container || module === "servers") return undefined;
    const updateViewport = () => {
      setTableViewportHeight(container.clientHeight);
      setTableWidth(container.clientWidth);
    };
    updateViewport();
    const observer = new ResizeObserver(updateViewport);
    observer.observe(container);
    return () => observer.disconnect();
  }, [module]);

  useEffect(
    () => () => {
      if (tableScrollFrame.current !== null) window.cancelAnimationFrame(tableScrollFrame.current);
    },
    [],
  );

  useEffect(() => {
    const container = tableContainerRef.current;
    if (container) container.scrollTop = 0;
    pendingTableScrollTop.current = 0;
    setTableScrollTop(0);
  }, [module, scope, sort, showPinned, debouncedQuery]);

  const run = useCallback(
    async (action: string, payload: Record<string, unknown> = {}, success?: string, skipRefresh = false) => {
      try {
        if (action === "lock" || action === "delete" || action === "save_record") {
          setVisiblePasswords({});
          setRevealId(null);
          setRevealedPassword("");
        }
        const result = await invoke<{ message?: string }>(action, payload);
        if (success || result?.message) setToast(success ?? result.message ?? "操作完成");
        if (!skipRefresh && !action.startsWith("copy_")) await refresh();
        return result;
      } catch (caught) {
        setError(caught instanceof Error ? caught.message : "操作失败");
        return undefined;
      }
    },
    [refresh],
  );

  const switchToCompact = async () => {
    try {
      await invoke("compact", { module });
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : "无法切换到轻量模式");
    }
  };

  const changeModule = async (next: ModuleName) => {
    if (next === module) return;
    if (!(await selectModule(next))) return;
    setQuery("");
    setDebouncedQuery("");
    setScope("all");
    setSort({ field: "created", direction: "descending" });
    setRevealId(null);
    setRevealedPassword("");
  };

  const changeSort = useCallback((field: string) => setSort((current) => nextSort(current, field)), []);
  const toggleSelected = useCallback((id: string, additive = true) => setSelected((current) => toggleRowSelection(current, id, additive)), []);
  const selectAll = useCallback(() => setSelected((current) => selectAllRows(current, rowIdsRef.current)), []);

  const selectedSet = useMemo(() => new Set(selected), [selected]);
  const oneSelected = selected.length === 1;
  const activeRow = useMemo(() => data.rows.find((row) => row.id === selected[0]), [data.rows, selected]);

  const displayRows = useMemo(
    () => data.rows.map((row) => (dynamicRows[row.id] ? { ...row, ...dynamicRows[row.id] } : row)),
    [data.rows, dynamicRows],
  );
  const virtualRange = useMemo(
    () => virtualRowRange(displayRows.length, tableScrollTop, tableViewportHeight, TABLE_ROW_HEIGHT, TABLE_OVERSCAN),
    [displayRows.length, tableScrollTop, tableViewportHeight],
  );
  const renderedRows = useMemo(
    () => displayRows.slice(virtualRange.start, virtualRange.end),
    [displayRows, virtualRange],
  );
  const visiblePasswordIds = useMemo(
    () => renderedRows.filter((row) => !hiddenPasswordIds.includes(row.id)).map((row) => row.id),
    [renderedRows, hiddenPasswordIds],
  );
  usePasswordPreview(
    pageActive && moduleReady && module === "passwords" && data.passwordsVisible && layout.visible("password"),
    data,
    visiblePasswordIds,
    setVisiblePasswords,
    setError,
  );

  const activePeriods = useMemo(
    () =>
      module === "otp"
        ? displayRows.filter((r) => r.remaining !== null && r.remaining !== undefined).map((r) => r.period ?? 30)
        : [],
    [module, displayRows],
  );
  const clockEnabled = pageActive && moduleReady && module === "otp" && !data.locked && activePeriods.length > 0;

  const handleTableScroll = useCallback((event: UIEvent<HTMLDivElement>) => {
    pendingTableScrollTop.current = event.currentTarget.scrollTop;
    if (tableScrollFrame.current !== null) return;
    tableScrollFrame.current = window.requestAnimationFrame(() => {
      tableScrollFrame.current = null;
      setTableScrollTop((current) =>
        current === pendingTableScrollTop.current ? current : pendingTableScrollTop.current,
      );
    });
  }, []);

  const navigationOpen = !narrowNavigation || sideNavExpanded;
  const navigationWidth = navigationOpen ? NAV_WIDTH : 58;

  const createRecord = () => {
    if (module === "servers") return;
    setRecordForm(emptyForm(module, data.groups));
    setDialog("record");
  };

  const editRecord = useCallback(
    async (id = selected[0]) => {
      if (!id) return;
      try {
        const form = await invoke<RecordForm>("record_details", { module, id });
        setRecordForm(form);
        setDialog("record");
      } catch (caught) {
        setError(caught instanceof Error ? caught.message : "无法读取记录");
      }
    },
    [module, selected],
  );

  const saveRecord = async () => {
    if (!recordForm) return;
    const result = await run("save_record", { module, record: recordForm }, recordForm.id ? "记录已更新" : "记录已新增");
    if (result) setDialog(null);
  };

  const revealPassword = useCallback(
    async (id: string) => {
      if (data.passwordsVisible) {
        setHiddenPasswordIds((current) => (current.includes(id) ? current.filter((item) => item !== id) : [...current, id]));
        return;
      }
      if (revealId === id) {
        setRevealId(null);
        setRevealedPassword("");
        return;
      }
      try {
        const result = await invoke<{ password: string }>("reveal_password", { id });
        setRevealId(id);
        setRevealedPassword(result.password);
      } catch (caught) {
        setError(caught instanceof Error ? caught.message : "无法显示密码");
      }
    },
    [data.passwordsVisible, revealId],
  );

  const copy = useCallback(
    (kind: CopyField, id = selected[0]) => {
      if (!id) return;
      const key = `${id}:${kind}`;
      setCopiedKey(key);
      if (copiedTimerRef.current !== null) window.clearTimeout(copiedTimerRef.current);
      copiedTimerRef.current = window.setTimeout(() => setCopiedKey(null), 1500);
      // Copy never triggers full snapshot refresh!
      void invoke(`copy_${kind}`, { id, module }).catch((caught) => {
        setCopiedKey(null);
        setError(caught instanceof Error ? caught.message : "复制失败");
      });
    },
    [module, selected],
  );

  // Optimistic toggle for instant 0ms response
  const toggleFavorite = useCallback(
    (row: RecordRow) => {
      const nextValue = !row.favorite;
      setData((current) => ({
        ...current,
        rows: current.rows.map((r) => (r.id === row.id ? { ...r, favorite: nextValue } : r)),
      }));
      void invoke("set_favorite", { module, ids: [row.id], value: nextValue })
        .then(() => refresh())
        .catch((caught) => {
          setError(caught instanceof Error ? caught.message : "更新收藏失败");
          void refresh();
        });
    },
    [module, refresh],
  );

  const togglePinned = useCallback(
    (row: RecordRow) => {
      const nextValue = !row.pinned;
      setData((current) => ({
        ...current,
        rows: current.rows.map((r) => (r.id === row.id ? { ...r, pinned: nextValue } : r)),
      }));
      void invoke("set_pinned", { module, ids: [row.id], value: nextValue })
        .then(() => refresh())
        .catch((caught) => {
          setError(caught instanceof Error ? caught.message : "更新置顶失败");
          void refresh();
        });
    },
    [module, refresh],
  );

  const handleOpenWebsite = useCallback((id: string) => void run("open_website", { id }, undefined, true), [run]);
  const handleOpenRowMenu = useCallback((anchor: HTMLElement, row: RecordRow) => setRowMenu({ anchor, row }), []);
  const handleSecretVisible = useCallback(
    (row: RecordRow) =>
      module === "otp"
        ? data.otpCodesVisible !== otpVisibilityOverrides.includes(row.id)
        : data.passwordsVisible
          ? !hiddenPasswordIds.includes(row.id)
          : revealId === row.id,
    [module, data.otpCodesVisible, data.passwordsVisible, otpVisibilityOverrides, hiddenPasswordIds, revealId],
  );
  const handlePassword = useCallback(
    (row: RecordRow) => (data.passwordsVisible ? visiblePasswords[row.id] : revealId === row.id ? revealedPassword : undefined),
    [data.passwordsVisible, visiblePasswords, revealId, revealedPassword],
  );
  const handleToggleSecret = useCallback(
    (id: string) => {
      if (module === "otp") {
        setOtpVisibilityOverrides((current) => (current.includes(id) ? current.filter((item) => item !== id) : [...current, id]));
      } else {
        void revealPassword(id);
      }
    },
    [module, revealPassword],
  );

  const openGroups = () => {
    setGroupTargets(data.rows.filter((row) => selectedSet.has(row.id)));
    setDialog("groups");
  };

  const rowAction = (action: "edit" | "copy" | "groups" | "delete") => {
    if (!rowMenu) return;
    const { row } = rowMenu;
    setRowMenu(null);
    if (action === "edit") void editRecord(row.id);
    if (action === "copy") copy(module === "otp" ? "code" : "password", row.id);
    if (action === "groups") {
      setGroupTargets([row]);
      setDialog("groups");
    }
    if (action === "delete") {
      setSelected([row.id]);
      setConfirmAction("delete");
      setDialog("confirm");
    }
  };

  const handleSelectScope = useCallback(
    (id: string) => {
      setScope(id);
      if (narrowNavigation) setSideNavExpanded(false);
    },
    [narrowNavigation],
  );
  const handleToggleExpand = useCallback(() => setSideNavExpanded((open) => !open), []);

  const isOtp = module === "otp";

  return (
    <ThemeProvider theme={theme}>
      <CssBaseline />
      <OtpClockProvider enabled={clockEnabled} periods={activePeriods} onBoundary={refreshDynamic}>
        <Box
          sx={{
            height: "100%",
            display: "flex",
            flexDirection: "column",
            bgcolor: "background.default",
          }}
        >
          {/* Unified Modern Top Bar */}
          <AppBar
            position="static"
            elevation={0}
            color="transparent"
            sx={{
              color: "text.primary",
              bgcolor: "background.paper",
              borderBottom: "1px solid",
              borderColor: "divider",
            }}
          >
            <Box sx={{ minHeight: 58, px: 2, display: "flex", alignItems: "center", gap: 1.25 }}>
              {/* Brand + Security Badge */}
              <Stack direction="row" spacing={1.1} sx={{ alignItems: "center", minWidth: 180 }}>
                <AppIcon size={34} />
                <Typography sx={{ fontWeight: 800, fontSize: 16, letterSpacing: -0.2 }}>验证器</Typography>
                <Chip
                  size="small"
                  label={data.locked ? "已锁定" : "本地已加密"}
                  sx={{
                    height: 22,
                    fontSize: 11,
                    fontWeight: 700,
                    bgcolor: data.locked
                      ? dark
                        ? "rgba(248,113,113,0.16)"
                        : "#FEE2E2"
                      : dark
                        ? "rgba(45,212,168,0.14)"
                        : "#E6F8F1",
                    color: data.locked ? "error.main" : "secondary.main",
                  }}
                />
              </Stack>

              {/* Centered Pill Segmented Navigation */}
              <Box sx={{ flex: 1, display: "flex", justifyContent: "center" }}>
                <ToggleButtonGroup
                  exclusive
                  value={module}
                  onChange={(_event, value: ModuleName | null) => value && void changeModule(value)}
                  size="small"
                  sx={{
                    bgcolor: dark ? "#0B1220" : "#EEF3F8",
                    border: "1px solid",
                    borderColor: "divider",
                    borderRadius: 99,
                    p: 0.35,
                    "& .MuiToggleButton-root": {
                      border: 0,
                      px: 2,
                      py: 0.45,
                      gap: 0.65,
                      borderRadius: 99,
                      fontSize: 13,
                      fontWeight: 700,
                      color: "text.secondary",
                      whiteSpace: "nowrap",
                    },
                  }}
                >
                  <ToggleButton
                    value="otp"
                    sx={{
                      "&.Mui-selected, &.Mui-selected:hover": {
                        bgcolor: dark ? "rgba(45,212,168,0.18)" : "#FFFFFF",
                        color: dark ? "#34D399" : "#0E8A5F",
                        boxShadow: dark ? "none" : "0 1px 4px rgba(15,34,64,0.08)",
                      },
                    }}
                  >
                    <KeyRounded sx={{ fontSize: 16 }} />
                    验证码
                  </ToggleButton>
                  <ToggleButton
                    value="passwords"
                    sx={{
                      "&.Mui-selected, &.Mui-selected:hover": {
                        bgcolor: dark ? "rgba(77,163,255,0.18)" : "#FFFFFF",
                        color: dark ? "#60A5FA" : "#1D6FD6",
                        boxShadow: dark ? "none" : "0 1px 4px rgba(15,34,64,0.08)",
                      },
                    }}
                  >
                    <PasswordRounded sx={{ fontSize: 16 }} />
                    密码本
                  </ToggleButton>
                  <ToggleButton
                    value="servers"
                    sx={{
                      "&.Mui-selected, &.Mui-selected:hover": {
                        bgcolor: dark ? "rgba(45,212,168,0.22)" : "#FFFFFF",
                        color: dark ? "#2DD4A8" : "#0C857A",
                        boxShadow: dark ? "none" : "0 1px 4px rgba(15,34,64,0.08)",
                      },
                    }}
                  >
                    <TerminalRounded sx={{ fontSize: 16 }} />
                    服务器
                  </ToggleButton>
                </ToggleButtonGroup>
              </Box>

              {/* Right Action Cluster */}
              <Stack direction="row" spacing={0.5} sx={{ alignItems: "center" }}>
                <Tooltip title={module === "servers" ? "请在服务器栏中新增" : "新增记录"}>
                  <span>
                    <Button
                      size="small"
                      variant="contained"
                      startIcon={<AddRounded sx={{ fontSize: 18 }} />}
                      onClick={createRecord}
                      disabled={data.locked || data.busy || module === "servers"}
                      sx={{ px: 1.5, mr: 0.4 }}
                    >
                      新增
                    </Button>
                  </span>
                </Tooltip>
                <Tooltip title={module === "servers" ? "服务器模块不提供轻量模式" : "切换轻量浮窗模式"}>
                  <span>
                    <IconButton
                      size="small"
                      aria-label="轻量模式"
                      onClick={() => void switchToCompact()}
                      disabled={!moduleReady || data.locked || data.busy || module === "servers"}
                    >
                      <PhonelinkLockRounded fontSize="small" />
                    </IconButton>
                  </span>
                </Tooltip>
                <Tooltip title={data.onTop ? "取消窗口置顶" : "窗口置顶"}>
                  <IconButton
                    size="small"
                    color={data.onTop ? "primary" : "default"}
                    onClick={() => {
                      setData((c) => ({ ...c, onTop: !c.onTop }));
                      void run("toggle_topmost", {}, undefined, true);
                    }}
                  >
                    <PushPinRounded fontSize="small" />
                  </IconButton>
                </Tooltip>
                <Tooltip title={themeLabel(themeMode)}>
                  <IconButton size="small" aria-label="切换主题" onClick={() => void cycleTheme()}>
                    <ThemeModeIcon mode={themeMode} />
                  </IconButton>
                </Tooltip>
                <Tooltip title={data.locked ? "解锁保险库" : "锁定保险库"}>
                  <IconButton
                    size="small"
                    color={data.locked ? "error" : "default"}
                    onClick={() => setDialog(data.locked ? "unlock" : "confirm")}
                  >
                    {data.locked ? <LockOutlined fontSize="small" /> : <LockOpenRounded fontSize="small" />}
                  </IconButton>
                </Tooltip>
                <Tooltip title="导入 / 导出 / 设置">
                  <IconButton size="small" onClick={(event) => setMoreAnchor(event.currentTarget)}>
                    <SettingsOutlined fontSize="small" />
                  </IconButton>
                </Tooltip>
              </Stack>
            </Box>
          </AppBar>

          {module === "servers" ? (
            <Suspense
              fallback={
                <Box sx={{ flex: 1, display: "grid", placeItems: "center" }}>
                  <CircularProgress size={28} />
                </Box>
              }
            >
              <ServerWorkspace snapshot={data} refresh={refresh} />
            </Suspense>
          ) : (
            <Box sx={{ flex: 1, minHeight: 0, display: "flex", p: 1.5, gap: 1.5, position: "relative" }}>
              <SideNav
                navigation={data.navigation}
                scope={scope}
                locked={data.locked}
                dark={dark}
                narrowNavigation={narrowNavigation}
                navigationOpen={navigationOpen}
                navigationWidth={navigationWidth}
                onSelectScope={handleSelectScope}
                onToggleExpand={handleToggleExpand}
              />

              <Box sx={{ minWidth: 0, flex: 1, display: "flex", flexDirection: "column", gap: 1.25, position: "relative" }}>
                <DesktopMetricsBar module={module} stats={data.stats} rows={displayRows} locked={data.locked} />

                <Paper
                  variant="outlined"
                  sx={{
                    minHeight: 0,
                    flex: 1,
                    display: "flex",
                    flexDirection: "column",
                    overflow: "hidden",
                    bgcolor: "background.paper",
                    borderRadius: 3,
                  }}
                >
                  {/* Single Unified List Toolbar (No Duplicate Sidebar Search!) */}
                  <Box
                    sx={{
                      display: "flex",
                      alignItems: "center",
                      gap: 1,
                      px: 1.8,
                      py: 1.05,
                      borderBottom: "1px solid",
                      borderColor: "divider",
                    }}
                  >
                    <Typography noWrap sx={{ fontWeight: 800, fontSize: 14.5, flexShrink: 0 }}>
                      {isOtp ? "账号列表" : "密码列表"}
                    </Typography>
                    <Typography noWrap variant="caption" color="text.secondary">
                      {data.summary}
                    </Typography>
                    <Box sx={{ flex: 1 }} />
                    <TextField
                      inputRef={searchInputRef}
                      size="small"
                      value={query}
                      onChange={(event) => setQuery(event.target.value)}
                      placeholder={isOtp ? "搜索服务商、账号或备注 (Ctrl+F)" : "搜索名称、用户名、网址或备注"}
                      sx={{
                        width: 270,
                        "& .MuiOutlinedInput-root": { height: 34, borderRadius: 99, fontSize: 13 },
                      }}
                      slotProps={{
                        input: {
                          startAdornment: (
                            <InputAdornment position="start">
                              <SearchRounded sx={{ fontSize: 18, color: "text.secondary" }} />
                            </InputAdornment>
                          ),
                          endAdornment: query ? (
                            <InputAdornment position="end">
                              <IconButton size="small" onClick={() => setQuery("")} sx={{ p: 0.25 }}>
                                <ClearRounded sx={{ fontSize: 16 }} />
                              </IconButton>
                            </InputAdornment>
                          ) : undefined,
                        },
                      }}
                    />
                    <Tooltip title="显示或隐藏置顶记录">
                      <Button
                        size="small"
                        variant={showPinned ? "contained" : "outlined"}
                        startIcon={<PushPinRounded sx={{ fontSize: 15 }} />}
                        onClick={() => {
                          const next = !showPinned;
                          setShowPinned(next);
                          void run("set_show_pinned", { module, value: next }, undefined, true);
                        }}
                        sx={{ minHeight: 32, px: 1.25 }}
                      >
                        置顶可见
                      </Button>
                    </Tooltip>
                    {layout.chooser}
                    <Button
                      size="small"
                      variant="outlined"
                      startIcon={<FolderOutlined sx={{ fontSize: 16 }} />}
                      onClick={openGroups}
                      sx={{ minHeight: 32, px: 1.25, borderColor: "divider", color: "text.primary" }}
                    >
                      分组
                    </Button>
                  </Box>

                  <TableContainer ref={tableContainerRef} onScroll={handleTableScroll} sx={{ flex: 1, overflowY: "auto" }}>
                    <RecordTable
                      tableRef={tableRef}
                      layout={layout}
                      sort={sort}
                      changeSort={changeSort}
                      isOtp={isOtp}
                      rows={renderedRows}
                      total={displayRows.length}
                      start={virtualRange.start}
                      selectedSet={selectedSet}
                      selectedCount={selected.length}
                      copiedKey={copiedKey}
                      selectAll={selectAll}
                      toggleSelected={toggleSelected}
                      copy={copy}
                      toggleFavorite={toggleFavorite}
                      togglePinned={togglePinned}
                      onEdit={editRecord}
                      onOpenWebsite={handleOpenWebsite}
                      onOpenMenu={handleOpenRowMenu}
                      secretVisible={handleSecretVisible}
                      password={handlePassword}
                      toggleSecret={handleToggleSecret}
                    />
                    {data.ready && !displayRows.length && (
                      <Box sx={{ py: 7, textAlign: "center", color: "text.secondary" }}>
                        <ShieldRounded sx={{ fontSize: 38, opacity: 0.28, mb: 1 }} />
                        <Typography variant="body2" sx={{ fontWeight: 600 }}>
                          {data.locked
                            ? "保险库已锁定，解锁后查看记录"
                            : query
                              ? "没有符合搜索条件的记录"
                              : isOtp
                                ? "暂无验证码账号"
                                : "暂无密码记录"}
                        </Typography>
                      </Box>
                    )}
                  </TableContainer>
                </Paper>

                {/* Floating Selection Bar — Only Appears When Rows Are Selected! */}
                <Fade in={selected.length > 0} unmountOnExit>
                  <Paper
                    elevation={6}
                    sx={{
                      position: "absolute",
                      left: "50%",
                      bottom: 14,
                      transform: "translateX(-50%)",
                      zIndex: 15,
                      px: 1.75,
                      py: 0.85,
                      borderRadius: 99,
                      border: "1px solid",
                      borderColor: dark ? "rgba(77,163,255,0.35)" : "#D2E3F7",
                      bgcolor: dark ? "#16253C" : "#FFFFFF",
                      boxShadow: dark ? "0 14px 38px rgba(0,0,0,0.55)" : "0 14px 34px rgba(15,34,64,0.16)",
                      display: "flex",
                      alignItems: "center",
                      gap: 0.75,
                      flexWrap: "nowrap",
                      maxWidth: "calc(100% - 24px)",
                      overflowX: "auto",
                    }}
                  >
                    <Chip
                      size="small"
                      color="primary"
                      label={`已选 ${selected.length} 项`}
                      sx={{ fontWeight: 700, height: 24 }}
                    />
                    {isOtp && (
                      <Button
                        size="small"
                        variant="contained"
                        startIcon={<DownloadRounded sx={{ fontSize: 16 }} />}
                        disabled={data.locked || data.busy}
                        onClick={(event) => setExportAnchor(event.currentTarget)}
                        sx={{ minHeight: 30, whiteSpace: "nowrap" }}
                      >
                        导出所选
                      </Button>
                    )}
                    {isOtp ? (
                      <Button
                        size="small"
                        startIcon={<ContentCopyRounded sx={{ fontSize: 15 }} />}
                        disabled={!oneSelected}
                        onClick={() => copy("code")}
                        sx={{ minHeight: 30, whiteSpace: "nowrap" }}
                      >
                        复制验证码
                      </Button>
                    ) : (
                      <>
                        <Button
                          size="small"
                          startIcon={<ContentCopyRounded sx={{ fontSize: 15 }} />}
                          disabled={!oneSelected}
                          onClick={() => copy("username")}
                          sx={{ minHeight: 30, whiteSpace: "nowrap" }}
                        >
                          复制用户名
                        </Button>
                        <Button
                          size="small"
                          variant="contained"
                          startIcon={<ContentCopyRounded sx={{ fontSize: 15 }} />}
                          disabled={!oneSelected}
                          onClick={() => copy("password")}
                          sx={{ minHeight: 30, whiteSpace: "nowrap" }}
                        >
                          复制密码
                        </Button>
                        <Button
                          size="small"
                          startIcon={
                            (data.passwordsVisible ? !hiddenPasswordIds.includes(selected[0]) : revealId === selected[0]) ? (
                              <VisibilityOffOutlined sx={{ fontSize: 15 }} />
                            ) : (
                              <VisibilityOutlined sx={{ fontSize: 15 }} />
                            )
                          }
                          disabled={!oneSelected}
                          onClick={() => activeRow && void revealPassword(activeRow.id)}
                          sx={{ minHeight: 30, whiteSpace: "nowrap" }}
                        >
                          {(data.passwordsVisible ? !hiddenPasswordIds.includes(selected[0]) : revealId === selected[0])
                            ? "隐藏"
                            : "显示"}
                        </Button>
                      </>
                    )}
                    <Button size="small" startIcon={<FolderOutlined sx={{ fontSize: 15 }} />} onClick={openGroups} sx={{ minHeight: 30 }}>
                      分组
                    </Button>
                    <Button
                      size="small"
                      startIcon={<StarRounded sx={{ fontSize: 15 }} />}
                      onClick={() => void run("set_favorite", { module, ids: selected, value: true }, "已收藏所选记录")}
                      sx={{ minHeight: 30 }}
                    >
                      收藏
                    </Button>
                    <Button
                      size="small"
                      startIcon={<PushPinRounded sx={{ fontSize: 15 }} />}
                      onClick={() => void run("set_pinned", { module, ids: selected, value: true }, "已置顶所选记录")}
                      sx={{ minHeight: 30 }}
                    >
                      置顶
                    </Button>
                    <Button
                      size="small"
                      color="error"
                      startIcon={<DeleteOutlineRounded sx={{ fontSize: 15 }} />}
                      onClick={() => {
                        setConfirmAction("delete");
                        setDialog("confirm");
                      }}
                      sx={{ minHeight: 30 }}
                    >
                      删除
                    </Button>
                    <Divider orientation="vertical" flexItem sx={{ mx: 0.25 }} />
                    <Button size="small" color="inherit" onClick={() => setSelected([])} sx={{ minHeight: 30, whiteSpace: "nowrap" }}>
                      取消
                    </Button>
                  </Paper>
                </Fade>
              </Box>
            </Box>
          )}

          <Menu anchorEl={rowMenu?.anchor} open={Boolean(rowMenu)} onClose={() => setRowMenu(null)}>
            <MenuItem onClick={() => rowAction("edit")}>编辑</MenuItem>
            <MenuItem onClick={() => rowAction("copy")}>{isOtp ? "复制验证码" : "复制密码"}</MenuItem>
            <MenuItem onClick={() => rowAction("groups")}>分组</MenuItem>
            <MenuItem sx={{ color: "error.main" }} onClick={() => rowAction("delete")}>
              删除
            </MenuItem>
          </Menu>
          <Menu anchorEl={moreAnchor} open={Boolean(moreAnchor)} onClose={() => setMoreAnchor(null)}>
            <MenuItem
              disabled={data.locked || data.busy}
              onClick={() => {
                setMoreAnchor(null);
                void run("import");
              }}
            >
              <UploadRounded fontSize="small" />
              <Box sx={{ ml: 1 }}>增量导入备份 / URI</Box>
            </MenuItem>
            <MenuItem
              disabled={data.locked || data.busy}
              onClick={(event) => {
                const anchor = moreAnchor ?? event.currentTarget;
                setMoreAnchor(null);
                setExportAnchor(anchor);
              }}
            >
              <DownloadRounded fontSize="small" />
              <Box sx={{ ml: 1 }}>导出备份…</Box>
            </MenuItem>
            <Divider />
            <MenuItem
              onClick={() => {
                setMoreAnchor(null);
                setDialog("settings");
              }}
            >
              <SettingsOutlined fontSize="small" />
              <Box sx={{ ml: 1 }}>偏好设置</Box>
            </MenuItem>
            <MenuItem
              onClick={() => {
                setMoreAnchor(null);
                setDialog("help");
              }}
            >
              <HelpOutlineRounded fontSize="small" />
              <Box sx={{ ml: 1 }}>本机 API 说明</Box>
            </MenuItem>
          </Menu>
          <Menu anchorEl={exportAnchor} open={Boolean(exportAnchor)} onClose={() => setExportAnchor(null)}>
            <MenuItem
              onClick={() => {
                setExportAnchor(null);
                void run("export_encrypted", isOtp && selected.length ? { ids: selected } : {});
              }}
            >
              {isOtp && selected.length ? `加密导出所选 ${selected.length} 个账号` : "加密备份（推荐）"}
            </MenuItem>
            <MenuItem
              onClick={() => {
                setExportAnchor(null);
                void run("export_plain", isOtp && selected.length ? { ids: selected } : {});
              }}
            >
              {isOtp && selected.length ? `明文导出所选 ${selected.length} 个账号` : "明文 JSON"}
            </MenuItem>
            <MenuItem
              onClick={() => {
                setExportAnchor(null);
                void run("export_google", isOtp && selected.length ? { ids: selected } : {});
              }}
            >
              {isOtp && selected.length ? `为所选 ${selected.length} 个账号生成 Google 二维码` : "Google Authenticator 二维码"}
            </MenuItem>
          </Menu>

          <RecordDialog
            open={dialog === "record"}
            module={module}
            form={recordForm}
            groups={data.groups}
            onClose={() => setDialog(null)}
            onChange={setRecordForm}
            onSave={() => void saveRecord()}
            onScan={() => void run("scan", {}, "请在屏幕上选择二维码区域").then(() => setDialog(null))}
            onGenerate={async () => {
              try {
                const result = await invoke<{ password: string }>("generate_password");
                setRecordForm((current) => (current ? { ...current, password: result.password } : current));
              } catch (caught) {
                setError(caught instanceof Error ? caught.message : "无法生成密码");
              }
            }}
          />
          {dialog === "groups" && (
            <GroupDialog module={module} groups={data.groups} targets={groupTargets} onClose={() => setDialog(null)} onRun={run} />
          )}
          <SettingsDialog
            open={dialog === "settings"}
            snapshot={data}
            themeMode={themeMode}
            onThemeModeChange={applyTheme}
            onClose={() => setDialog(null)}
            onRun={run}
          />
          <UnlockDialog
            open={dialog === "unlock"}
            onClose={() => setDialog(null)}
            onUnlock={async (password) => {
              const result = await run("unlock", { password }, "保险库已解锁");
              if (result) setDialog(null);
            }}
          />
          <InfoDialog open={dialog === "help"} title="本机 API" onClose={() => setDialog(null)}>
            <Typography variant="body2">服务地址：{data.apiEndpoint || "未启动"}</Typography>
            <Typography variant="body2" sx={{ mt: 1 }}>
              接口仅监听本机，保险库锁定时不会返回账号或密钥。访问令牌不会显示在网页中，可在设置中复制。
            </Typography>
          </InfoDialog>
          <ConfirmDialog
            open={dialog === "confirm"}
            locked={data.locked}
            action={confirmAction}
            count={selected.length}
            onClose={() => {
              setDialog(null);
              setConfirmAction(null);
            }}
            onConfirm={() => {
              if (data.locked) {
                setDialog("unlock");
                return;
              }
              if (confirmAction === "delete") {
                void run("delete", { module, ids: selected }, "记录已删除").then(() => {
                  setSelected([]);
                  setDialog(null);
                });
              } else {
                void run("lock", {}, "保险库已锁定").then(() => setDialog(null));
              }
            }}
          />
          <Snackbar open={Boolean(toast)} autoHideDuration={2400} onClose={() => setToast("")} message={toast} />
          <Snackbar open={Boolean(error || moduleError)} autoHideDuration={6000} onClose={() => setError("")}>
            <Alert severity="error" onClose={() => setError("")}>
              {error || moduleError}
            </Alert>
          </Snackbar>
        </Box>
      </OtpClockProvider>
    </ThemeProvider>
  );
}

function CompactApp() {
  const pageActive = usePageActivity();
  const { module, ready: moduleReady, select: selectModule, error: moduleError } = useWorkspaceModule(pageActive, true);
  const [query, setQuery] = useState("");
  const [debouncedQuery, setDebouncedQuery] = useState("");
  const [data, setData] = useState<Snapshot>(EMPTY_SNAPSHOT);
  const [dynamicRows, setDynamicRows] = useState<Record<string, DynamicRecordRow>>({});
  const [shownCodeIds, setShownCodeIds] = useState<string[]>([]);
  const [passwordVisibilityOverrides, setPasswordVisibilityOverrides] = useState<string[]>([]);
  const [visiblePasswords, setVisiblePasswords] = useState<Record<string, string>>({});
  const [copiedId, setCopiedId] = useState<string | null>(null);
  const copiedTimerRef = useRef<number | null>(null);
  const [clipboard, setClipboard] = useState("");
  const [editingClipboard, setEditingClipboard] = useState(false);
  const [recordForm, setRecordForm] = useState<RecordForm | null>(null);
  const [addAnchor, setAddAnchor] = useState<HTMLElement | null>(null);
  const [toast, setToast] = useState("");
  const [error, setError] = useState("");
  const clipboardClickTimer = useRef<number | null>(null);
  const listRef = useRef<HTMLDivElement>(null);
  const scrollFrame = useRef<number | null>(null);
  const pendingScrollTop = useRef(0);
  const [scrollTop, setScrollTop] = useState(0);
  const [viewportHeight, setViewportHeight] = useState(180);
  const refreshGeneration = useRef(0);
  const isOtp = module === "otp";
  const { dark, theme } = useResolvedTheme(data.themeMode);

  useEffect(() => {
    const timer = window.setTimeout(() => setDebouncedQuery(query), 150);
    return () => window.clearTimeout(timer);
  }, [query]);

  const refresh = useCallback(async () => {
    const request = ++refreshGeneration.current;
    try {
      const next = await snapshot({
        module,
        query: debouncedQuery,
        scope: "all",
        sort: { field: "created", direction: "descending" },
        showPinned: true,
        compact: true,
      });
      if (request !== refreshGeneration.current) return;
      setData(next);
      setDynamicRows({});
      if (next.locked) {
        setShownCodeIds([]);
        setVisiblePasswords({});
        setPasswordVisibilityOverrides([]);
        setRecordForm(null);
      }
      if (!editingClipboard) setClipboard(next.compactClipboard ?? "");
      setError("");
    } catch (caught) {
      if (request === refreshGeneration.current) {
        setError(caught instanceof Error ? caught.message : "无法连接本地界面服务");
      }
    }
  }, [module, editingClipboard, debouncedQuery]);

  const rowIdsRef = useRef<string[]>([]);
  rowIdsRef.current = useMemo(() => data.rows.map((row) => row.id), [data.rows]);

  const refreshDynamic = useCallback(async () => {
    if (!moduleReady || !pageActive) return;
    try {
      const next = await dynamicSnapshot({
        module,
        compact: true,
        query: debouncedQuery,
        rowIds: rowIdsRef.current,
      });
      if (next.structureChanged || next.locked !== data.locked) {
        void refresh();
        return;
      }
      if (next.rows.length > 0) {
        setDynamicRows(Object.fromEntries(next.rows.map((row) => [row.id, row])));
      }
      setData((current) =>
        current.locked === next.locked && current.busy === next.busy && current.onTop === next.onTop
          ? current
          : { ...current, locked: next.locked, busy: next.busy, onTop: next.onTop },
      );
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : "无法连接本地界面服务");
    }
  }, [data.locked, debouncedQuery, module, moduleReady, pageActive, refresh]);

  useEffect(() => {
    if (!moduleReady) return;
    void refresh();
  }, [moduleReady, refresh]);

  useEffect(() => {
    if (!moduleReady || !pageActive) return undefined;
    const timer = window.setInterval(() => void refreshDynamic(), 4_000);
    return () => window.clearInterval(timer);
  }, [moduleReady, pageActive, refreshDynamic]);

  useEffect(() => {
    setShownCodeIds([]);
    setPasswordVisibilityOverrides([]);
    setVisiblePasswords({});
    setRecordForm(null);
    setAddAnchor(null);
    setScrollTop(0);
    if (listRef.current) listRef.current.scrollTop = 0;
  }, [module]);

  useEffect(() => {
    if (!pageActive) {
      setVisiblePasswords({});
      setRecordForm(null);
    }
  }, [pageActive]);

  useEffect(() => {
    const container = listRef.current;
    if (!container) return undefined;
    setViewportHeight(container.clientHeight);
    const observer = new ResizeObserver(() => setViewportHeight(container.clientHeight));
    observer.observe(container);
    return () => observer.disconnect();
  }, []);

  useEffect(
    () => () => {
      if (clipboardClickTimer.current !== null) window.clearTimeout(clipboardClickTimer.current);
      if (copiedTimerRef.current !== null) window.clearTimeout(copiedTimerRef.current);
      if (scrollFrame.current !== null) window.cancelAnimationFrame(scrollFrame.current);
    },
    [],
  );

  const handleScroll = useCallback((event: UIEvent<HTMLDivElement>) => {
    pendingScrollTop.current = event.currentTarget.scrollTop;
    if (scrollFrame.current !== null) return;
    scrollFrame.current = window.requestAnimationFrame(() => {
      scrollFrame.current = null;
      setScrollTop((current) => (current === pendingScrollTop.current ? current : pendingScrollTop.current));
    });
  }, []);

  const run = async (action: string, payload: Record<string, unknown> = {}, success?: string) => {
    try {
      const result = await invoke<{ message?: string }>(action, payload);
      if (success || result.message) setToast(success ?? result.message ?? "操作完成");
      if (!action.startsWith("copy_")) await refresh();
      return result;
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : "操作失败");
      return undefined;
    }
  };

  const switchToFull = async () => {
    try {
      await invoke("return_full", { module });
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : "无法返回完整界面");
    }
  };

  const scan = async () => {
    const result = await run("scan", { compact: true }, "正在扫描屏幕中的二维码");
    if (result) setRecordForm(null);
  };

  const saveRecord = async () => {
    if (!recordForm) return;
    const result = await run("save_record", { module, record: recordForm }, isOtp ? "账号已新增" : "密码记录已新增");
    if (result) setRecordForm(null);
  };

  const copy = (kind: "account" | "code" | "username" | "password" | "notes", id: string) => {
    setCopiedId(`${id}:${kind}`);
    if (copiedTimerRef.current !== null) window.clearTimeout(copiedTimerRef.current);
    copiedTimerRef.current = window.setTimeout(() => setCopiedId(null), 1400);
    void invoke(`copy_${kind}`, { id, module }).catch((caught) => {
      setCopiedId(null);
      setError(caught instanceof Error ? caught.message : "复制失败");
    });
  };

  const changeModule = async (next: ModuleName) => {
    if (next === module) return;
    if (await selectModule(next)) {
      setQuery("");
      setDebouncedQuery("");
    }
  };

  const generatePassword = async () => {
    try {
      const result = await invoke<{ password: string }>("generate_password");
      setRecordForm((current) => (current ? { ...current, password: result.password } : null));
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : "无法生成密码");
    }
  };

  const copyClipboard = () => {
    if (editingClipboard) return;
    if (clipboardClickTimer.current !== null) window.clearTimeout(clipboardClickTimer.current);
    clipboardClickTimer.current = window.setTimeout(() => {
      clipboardClickTimer.current = null;
      void run("copy_compact_clipboard", { value: clipboard }, "已复制常驻剪贴板内容");
    }, 210);
  };

  const editClipboard = () => {
    if (clipboardClickTimer.current !== null) {
      window.clearTimeout(clipboardClickTimer.current);
      clipboardClickTimer.current = null;
    }
    setEditingClipboard(true);
  };

  const saveClipboard = async () => {
    if (!editingClipboard) return;
    const result = await run("set_compact_clipboard", { value: clipboard }, "常驻剪贴板已保存");
    if (result) setEditingClipboard(false);
  };

  const displayRows = useMemo(
    () =>
      data.module === module && !data.locked
        ? data.rows.map((row) => (isOtp && dynamicRows[row.id] ? { ...row, ...dynamicRows[row.id] } : row))
        : [],
    [data.rows, data.module, data.locked, module, isOtp, dynamicRows],
  );
  const rowStride = 80;
  const virtualRange = virtualRowRange(displayRows.length, scrollTop, viewportHeight, rowStride, 3);
  const renderedRows = useMemo(
    () => displayRows.slice(virtualRange.start, virtualRange.end),
    [displayRows, virtualRange.start, virtualRange.end],
  );
  const visiblePasswordIds = useMemo(
    () =>
      renderedRows
        .filter((row) => data.passwordsVisible !== passwordVisibilityOverrides.includes(row.id))
        .map((row) => row.id),
    [renderedRows, data.passwordsVisible, passwordVisibilityOverrides],
  );
  usePasswordPreview(pageActive && moduleReady && !isOtp, data, visiblePasswordIds, setVisiblePasswords, setError);

  const activePeriods = useMemo(
    () =>
      isOtp
        ? displayRows.filter((r) => r.remaining !== null && r.remaining !== undefined).map((r) => r.period ?? 30)
        : [],
    [isOtp, displayRows],
  );
  const clockEnabled = pageActive && moduleReady && isOtp && !data.locked && activePeriods.length > 0;

  return (
    <ThemeProvider theme={theme}>
      <CssBaseline />
      <OtpClockProvider enabled={clockEnabled} periods={activePeriods} onBoundary={refreshDynamic}>
        <Box
          sx={{
            height: "100%",
            p: 1,
            display: "flex",
            flexDirection: "column",
            gap: 0.85,
            overflow: "hidden",
            bgcolor: "background.default",
          }}
        >
          {/* Compact Top Header */}
          <Paper
            variant="outlined"
            sx={{ p: 0.7, flexShrink: 0, borderRadius: 2.5, bgcolor: "background.paper" }}
          >
            <Stack direction="row" spacing={0.65} sx={{ alignItems: "center" }}>
              <AppIcon size={24} />
              <ToggleButtonGroup
                exclusive
                value={module}
                size="small"
                aria-label="轻量窗口模块"
                onChange={(_event, value: ModuleName | null) => value && void changeModule(value)}
                sx={{
                  p: 0.25,
                  bgcolor: dark ? "#0B1220" : "#EEF3F8",
                  borderRadius: 99,
                  "& .MuiToggleButton-root": {
                    border: 0,
                    borderRadius: 99,
                    px: 1.15,
                    py: 0.3,
                    minHeight: 26,
                    fontSize: 12,
                    fontWeight: 700,
                    whiteSpace: "nowrap",
                  },
                }}
              >
                <ToggleButton
                  value="otp"
                  sx={{
                    "&.Mui-selected, &.Mui-selected:hover": {
                      bgcolor: dark ? "rgba(45,212,168,0.20)" : "#FFFFFF",
                      color: dark ? "#34D399" : "#0E8A5F",
                    },
                  }}
                >
                  验证码
                </ToggleButton>
                <ToggleButton
                  value="passwords"
                  sx={{
                    "&.Mui-selected, &.Mui-selected:hover": {
                      bgcolor: dark ? "rgba(77,163,255,0.20)" : "#FFFFFF",
                      color: dark ? "#60A5FA" : "#1D6FD6",
                    },
                  }}
                >
                  密码本
                </ToggleButton>
              </ToggleButtonGroup>
              <Box sx={{ flex: 1 }} />
              <Tooltip title={data.onTop ? "取消置顶" : "窗口置顶"}>
                <IconButton
                  size="small"
                  color={data.onTop ? "primary" : "default"}
                  onClick={() => void run("toggle_topmost")}
                >
                  <PushPinRounded sx={{ fontSize: 17 }} />
                </IconButton>
              </Tooltip>
              <Tooltip title="返回完整界面">
                <IconButton size="small" aria-label="完整界面" onClick={() => void switchToFull()}>
                  <OpenInFullRounded sx={{ fontSize: 17 }} />
                </IconButton>
              </Tooltip>
            </Stack>
          </Paper>

          {/* Compact Search + Quick Add */}
          <Stack direction="row" spacing={0.65} sx={{ flexShrink: 0, alignItems: "center" }}>
            <TextField
              size="small"
              value={query}
              onChange={(event) => {
                setQuery(event.target.value);
                setScrollTop(0);
                if (listRef.current) listRef.current.scrollTop = 0;
              }}
              placeholder={isOtp ? "搜索服务商、账号或备注..." : "搜索密码本..."}
              fullWidth
              sx={{
                "& .MuiOutlinedInput-root": { height: 34, borderRadius: 99, fontSize: 12.5 },
              }}
              slotProps={{
                input: {
                  startAdornment: (
                    <InputAdornment position="start">
                      <SearchRounded sx={{ fontSize: 17, color: "text.secondary" }} />
                    </InputAdornment>
                  ),
                },
              }}
            />
            <Button
              variant="contained"
              size="small"
              startIcon={isOtp ? <QrCodeScannerRounded sx={{ fontSize: 16 }} /> : <AddRounded sx={{ fontSize: 17 }} />}
              disabled={!moduleReady || data.module !== module || data.locked || data.busy}
              onClick={() => (isOtp ? void scan() : setRecordForm(emptyForm(module, data.groups)))}
              sx={{ minHeight: 34, px: 1.25, fontSize: 12.5, whiteSpace: "nowrap", flexShrink: 0 }}
            >
              {isOtp ? "扫码新增" : "新增"}
            </Button>
            {isOtp && (
              <IconButton
                size="small"
                aria-label="新增方式"
                disabled={data.locked || data.busy}
                onClick={(event) => setAddAnchor(event.currentTarget)}
              >
                <ExpandMoreRounded fontSize="small" />
              </IconButton>
            )}
          </Stack>

          <Menu anchorEl={addAnchor} open={Boolean(addAnchor)} onClose={() => setAddAnchor(null)}>
            <MenuItem
              onClick={() => {
                setAddAnchor(null);
                void scan();
              }}
            >
              <QrCodeScannerRounded fontSize="small" />
              <Box sx={{ ml: 1 }}>扫码添加</Box>
            </MenuItem>
            <MenuItem
              onClick={() => {
                setAddAnchor(null);
                setRecordForm(emptyForm("otp", data.groups));
              }}
            >
              <AddRounded fontSize="small" />
              <Box sx={{ ml: 1 }}>手动添加</Box>
            </MenuItem>
          </Menu>

          {/* Compact Persistent Clipboard */}
          <Stack direction="row" spacing={0.85} sx={{ alignItems: "center", minWidth: 0, flexShrink: 0, px: 0.4 }}>
            <Typography variant="caption" color="text.secondary" sx={{ fontWeight: 700, whiteSpace: "nowrap", fontSize: 11 }}>
              便签
            </Typography>
            {editingClipboard ? (
              <TextField
                autoFocus
                size="small"
                value={clipboard}
                onChange={(event) => setClipboard(event.target.value)}
                onBlur={() => void saveClipboard()}
                onKeyDown={(event) => {
                  if (event.key === "Enter") void saveClipboard();
                  if (event.key === "Escape") {
                    setClipboard(data.compactClipboard ?? "");
                    setEditingClipboard(false);
                  }
                }}
                sx={{ flex: 1, "& .MuiOutlinedInput-root": { height: 26, fontSize: 12 } }}
              />
            ) : (
              <Typography
                onClick={copyClipboard}
                onDoubleClick={editClipboard}
                title="单击复制，双击编辑"
                noWrap
                sx={{
                  flex: 1,
                  minWidth: 0,
                  cursor: "pointer",
                  color: clipboard ? "text.primary" : "text.secondary",
                  fontSize: 12,
                  borderBottom: "1px dashed",
                  borderColor: "divider",
                  py: 0.15,
                  "&:hover": { color: "primary.main" },
                }}
              >
                {clipboard || "常驻剪贴板（双击编辑）"}
              </Typography>
            )}
          </Stack>

          {/* Virtualized Cards with Smooth Bottom-Edge Progress Bars */}
          <Box ref={listRef} onScroll={handleScroll} sx={{ minHeight: 0, flex: 1, overflowY: "auto", pr: 0.25 }}>
            <Box sx={{ height: virtualRange.start * rowStride }} />
            {renderedRows.map((row) => {
              const colors = brandColors(row.brandKey, row.title, dark);
              const noteText = row.notes?.trim() ?? "";
              const codeVisible = row.invalid || data.otpCodesVisible || shownCodeIds.includes(row.id);
              const copied = copiedId === `${row.id}:${isOtp ? "code" : "password"}`;
              return (
                <Paper
                  key={row.id}
                  variant="outlined"
                  onClick={() => copy(isOtp ? "code" : "password", row.id)}
                  sx={{
                    position: "relative",
                    px: 1.15,
                    py: 0.85,
                    height: 73,
                    mb: "7px",
                    borderRadius: 2.5,
                    overflow: "hidden",
                    cursor: "pointer",
                    bgcolor: "background.paper",
                    borderColor: row.highlighted ? "secondary.main" : copied ? "secondary.main" : "divider",
                    boxShadow: row.highlighted
                      ? "0 0 0 2px rgba(45,212,168,0.25)"
                      : undefined,
                    transition: "border-color 150ms ease",
                    "&:hover": {
                      borderColor: "primary.main",
                    },
                  }}
                >
                  <Stack direction="row" spacing={1} sx={{ alignItems: "center", height: "100%" }}>
                    <Avatar
                      variant="rounded"
                      src={row.iconUrl ?? undefined}
                      alt=""
                      sx={{
                        width: 30,
                        height: 30,
                        borderRadius: 2,
                        flexShrink: 0,
                        bgcolor: row.iconUrl ? (dark ? "rgba(255,255,255,0.08)" : "#F8FAFC") : colors.bg,
                        color: colors.fg,
                        fontSize: 13,
                        fontWeight: 800,
                        "& img": { objectFit: "contain", p: 0.3 },
                      }}
                    >
                      {row.title.trim().slice(0, 1).toUpperCase() || "?"}
                    </Avatar>
                    <Box sx={{ minWidth: 0, flex: 1 }}>
                      <Stack direction="row" spacing={0.5} sx={{ alignItems: "center" }}>
                        <Typography noWrap sx={{ fontWeight: 700, fontSize: 13, lineHeight: 1.2 }}>
                          {row.title}
                        </Typography>
                        {row.pinned && <PushPinRounded color="primary" sx={{ fontSize: 12.5, flexShrink: 0 }} />}
                      </Stack>
                      <Typography
                        noWrap
                        onClick={(event) => {
                          event.stopPropagation();
                          copy(isOtp ? "account" : "username", row.id);
                        }}
                        title={isOtp ? "点击复制账号" : "点击复制用户名"}
                        sx={{
                          fontSize: 11.5,
                          color: "text.secondary",
                          lineHeight: 1.3,
                          "&:hover": { color: "primary.main", textDecoration: "underline" },
                        }}
                      >
                        {isOtp ? row.account : row.username}
                      </Typography>
                      {noteText && (
                        <Typography
                          noWrap
                          onClick={(event) => {
                            event.stopPropagation();
                            copy("notes", row.id);
                          }}
                          title={`备注：${noteText} · 点击复制`}
                          sx={{
                            display: "inline-block",
                            maxWidth: "100%",
                            mt: 0.25,
                            px: 0.65,
                            borderRadius: 1,
                            fontSize: 10.5,
                            lineHeight: 1.35,
                            bgcolor: dark ? "rgba(77,163,255,0.12)" : "#F1F5FA",
                            color: "text.secondary",
                          }}
                        >
                          {noteText}
                        </Typography>
                      )}
                    </Box>

                    {/* Right: OTP Code or Password + Countdown */}
                    <Stack sx={{ alignItems: "flex-end", flexShrink: 0 }}>
                      {isOtp ? (
                        <>
                          <Stack direction="row" spacing={0.3} sx={{ alignItems: "center" }}>
                            {copied ? (
                              <Chip
                                size="small"
                                icon={<CheckRounded sx={{ fontSize: 13 }} />}
                                label="已复制"
                                className="copied-pop"
                                sx={{
                                  height: 22,
                                  fontSize: 11,
                                  fontWeight: 700,
                                  bgcolor: dark ? "rgba(45,212,168,0.18)" : "#E7F9F0",
                                  color: dark ? "#34D399" : "#0E8A5F",
                                }}
                              />
                            ) : (
                              <OtpCodeDisplay
                                code={row.code}
                                visible={codeVisible}
                                invalid={row.invalid}
                                period={row.period}
                                hasTimer={row.remaining !== null && row.remaining !== undefined}
                                fontSize={18}
                              />
                            )}
                            {!data.otpCodesVisible && (
                              <IconButton
                                size="small"
                                aria-label={shownCodeIds.includes(row.id) ? "隐藏验证码" : "显示验证码"}
                                onClick={(event) => {
                                  event.stopPropagation();
                                  setShownCodeIds((current) =>
                                    current.includes(row.id) ? current.filter((id) => id !== row.id) : [...current, row.id],
                                  );
                                }}
                                sx={{ p: 0.25 }}
                              >
                                {shownCodeIds.includes(row.id) ? (
                                  <VisibilityOffOutlined sx={{ fontSize: 14 }} />
                                ) : (
                                  <VisibilityOutlined sx={{ fontSize: 14 }} />
                                )}
                              </IconButton>
                            )}
                          </Stack>
                          <CompactCountdownText period={row.period} hasTimer={row.remaining !== null && row.remaining !== undefined} />
                        </>
                      ) : (
                        <Stack direction="row" spacing={0.3} sx={{ alignItems: "center" }}>
                          <Typography
                            noWrap
                            sx={{
                              maxWidth: 118,
                              fontFamily: MONO_FONT,
                              fontSize: 13,
                              fontWeight: 600,
                              color: copied ? "secondary.main" : "text.primary",
                            }}
                          >
                            {copied ? "✓ 已复制" : (visiblePasswords[row.id] ?? "••••••••")}
                          </Typography>
                          <IconButton
                            size="small"
                            aria-label={visiblePasswordIds.includes(row.id) ? "隐藏密码" : "显示密码"}
                            onClick={(event) => {
                              event.stopPropagation();
                              setPasswordVisibilityOverrides((current) =>
                                current.includes(row.id) ? current.filter((id) => id !== row.id) : [...current, row.id],
                              );
                            }}
                            sx={{ p: 0.25 }}
                          >
                            {visiblePasswordIds.includes(row.id) ? (
                              <VisibilityOffOutlined sx={{ fontSize: 15 }} />
                            ) : (
                              <VisibilityOutlined sx={{ fontSize: 15 }} />
                            )}
                          </IconButton>
                        </Stack>
                      )}
                    </Stack>
                  </Stack>

                  {isOtp && (
                    <CompactProgressBar period={row.period} hasTimer={row.remaining !== null && row.remaining !== undefined} />
                  )}
                </Paper>
              );
            })}
            <Box sx={{ height: (displayRows.length - virtualRange.end) * rowStride }} />
            {moduleReady && data.module === module && !displayRows.length && (
              <Typography variant="body2" color="text.secondary" sx={{ textAlign: "center", pt: 3 }}>
                {data.locked ? "保险库已锁定" : query ? "没有符合搜索条件的记录" : isOtp ? "暂无账号" : "暂无密码记录"}
              </Typography>
            )}
          </Box>

          <RecordDialog
            open={recordForm !== null}
            module={module}
            form={recordForm}
            groups={data.groups}
            onClose={() => setRecordForm(null)}
            onChange={setRecordForm}
            onSave={() => void saveRecord()}
            onScan={() => void scan()}
            onGenerate={() => void generatePassword()}
          />
          <Snackbar
            open={Boolean(toast)}
            autoHideDuration={2000}
            onClose={() => setToast("")}
            anchorOrigin={{ vertical: "bottom", horizontal: "center" }}
            message={toast}
            sx={{
              bottom: "10px !important",
              "& .MuiSnackbarContent-root": {
                minWidth: 0,
                width: "fit-content",
                maxWidth: "calc(100vw - 44px)",
                px: 1.25,
                py: 0.5,
                borderRadius: 2,
                fontSize: 12,
              },
            }}
          />
          <Snackbar open={Boolean(error || moduleError)} autoHideDuration={6000} onClose={() => setError("")}>
            <Alert severity="error" onClose={() => setError("")}>
              {error || moduleError}
            </Alert>
          </Snackbar>
        </Box>
      </OtpClockProvider>
    </ThemeProvider>
  );
}
