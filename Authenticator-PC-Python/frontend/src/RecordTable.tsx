import {
  ArrowDownwardRounded,
  ArrowUpwardRounded,
  CheckRounded,
  EditOutlined,
  LaunchRounded,
  MoreHorizRounded,
  PushPinRounded,
  StarBorderRounded,
  StarRounded,
  VisibilityOffOutlined,
  VisibilityOutlined,
} from "@mui/icons-material";
import {
  Avatar,
  Box,
  Checkbox,
  Chip,
  IconButton,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableRow,
  Tooltip,
  useTheme,
} from "@mui/material";
import { memo, type RefObject } from "react";
import { OtpCodeDisplay, OtpCountdownRing } from "./OtpCountdown";
import { MONO_FONT, brandColors } from "./theme";
import type { RecordRow, SortState } from "./types";
import type { Column, useRecordColumns } from "./useRecordColumns";

export const TABLE_ROW_HEIGHT = 58;

export type CopyField = "account" | "username" | "notes" | "code" | "password";

interface Props {
  tableRef: RefObject<HTMLTableElement | null>;
  layout: ReturnType<typeof useRecordColumns>;
  isOtp: boolean;
  sort: SortState;
  changeSort: (field: string) => void;
  rows: RecordRow[];
  total: number;
  start: number;
  selectedSet: ReadonlySet<string>;
  selectedCount: number;
  copiedKey: string | null;
  selectAll: () => void;
  toggleSelected: (id: string, additive?: boolean) => void;
  copy: (field: CopyField, id: string) => void;
  toggleFavorite: (row: RecordRow) => void;
  togglePinned: (row: RecordRow) => void;
  onEdit: (id: string) => void;
  onOpenWebsite: (id: string) => void;
  onOpenMenu: (anchor: HTMLElement, row: RecordRow) => void;
  secretVisible: (row: RecordRow) => boolean;
  password: (row: RecordRow) => string | undefined;
  toggleSecret: (id: string) => void;
}

const CopiedBadge = memo(function CopiedBadge() {
  const theme = useTheme();
  const dark = theme.palette.mode === "dark";
  return (
    <Box
      component="span"
      className="copied-pop"
      sx={{
        display: "inline-flex",
        alignItems: "center",
        gap: 0.3,
        px: 0.75,
        py: 0.2,
        ml: 0.75,
        borderRadius: 99,
        fontSize: 11,
        fontWeight: 700,
        lineHeight: 1.2,
        flexShrink: 0,
        bgcolor: dark ? "rgba(45, 212, 168, 0.16)" : "#E7F9F0",
        color: dark ? "#34D399" : "#0E8A5F",
      }}
    >
      <CheckRounded sx={{ fontSize: 12 }} />
      已复制
    </Box>
  );
});

const RecordRowItem = memo(function RecordRowItem({
  row,
  columns,
  isOtp,
  isSelected,
  copiedField,
  isSecretVisible,
  plainPassword,
  toggleSelected,
  copy,
  toggleFavorite,
  togglePinned,
  onEdit,
  onOpenWebsite,
  onOpenMenu,
  toggleSecret,
}: {
  row: RecordRow;
  columns: Column[];
  isOtp: boolean;
  isSelected: boolean;
  copiedField: CopyField | null;
  isSecretVisible: boolean;
  plainPassword?: string;
  toggleSelected: (id: string, additive?: boolean) => void;
  copy: (field: CopyField, id: string) => void;
  toggleFavorite: (row: RecordRow) => void;
  togglePinned: (row: RecordRow) => void;
  onEdit: (id: string) => void;
  onOpenWebsite: (id: string) => void;
  onOpenMenu: (anchor: HTMLElement, row: RecordRow) => void;
  toggleSecret: (id: string) => void;
}) {
  const theme = useTheme();
  const dark = theme.palette.mode === "dark";
  const palette = brandColors(row.brandKey, row.title, dark);

  function renderCell(field: string, label: string) {
    if (field === "service" || field === "name") {
      return (
        <TableCell key={field} title={row.title} data-copy-row>
          <Stack direction="row" spacing={1.15} sx={{ alignItems: "center", minWidth: 0 }}>
            <Avatar
              variant="rounded"
              src={row.iconUrl ?? undefined}
              alt=""
              sx={{
                width: 28,
                height: 28,
                borderRadius: 2,
                flexShrink: 0,
                bgcolor: row.iconUrl ? (dark ? "rgba(255,255,255,0.08)" : "#F8FAFC") : palette.bg,
                color: palette.fg,
                fontSize: 12.5,
                fontWeight: 800,
                border: dark ? "1px solid rgba(148,175,214,0.14)" : "1px solid rgba(226,235,243,0.9)",
                "& img": { objectFit: "contain", p: 0.35 },
              }}
            >
              {row.title.trim().slice(0, 1).toUpperCase() || "?"}
            </Avatar>
            <Box
              component="span"
              sx={{
                minWidth: 0,
                overflow: "hidden",
                textOverflow: "ellipsis",
                fontWeight: 700,
                fontSize: 13.5,
                color: "text.primary",
              }}
            >
              {row.title}
            </Box>
          </Stack>
        </TableCell>
      );
    }

    if (field === "notes") {
      const value = row.notes?.trim() ?? "";
      if (!value) {
        return (
          <TableCell key={field} sx={{ color: "text.disabled" }}>
            —
          </TableCell>
        );
      }
      return (
        <TableCell
          key={field}
          title={`${value} · 点击复制备注`}
          onClick={(event) => {
            event.stopPropagation();
            if (event.detail <= 1) copy("notes", row.id);
          }}
          sx={{ cursor: "pointer" }}
        >
          <Stack direction="row" sx={{ alignItems: "center", minWidth: 0 }}>
            <Box
              component="span"
              sx={{
                display: "inline-block",
                maxWidth: "100%",
                overflow: "hidden",
                textOverflow: "ellipsis",
                px: 1.05,
                py: 0.3,
                borderRadius: 2,
                fontSize: 12,
                fontWeight: 500,
                bgcolor: dark ? "rgba(77,163,255,0.10)" : "#F1F5FA",
                color: dark ? "#B8CBE6" : "#475569",
                border: dark ? "1px solid rgba(148,175,214,0.12)" : "1px solid #E2EBF3",
                transition: "border-color 140ms ease, color 140ms ease",
                "&:hover": {
                  borderColor: theme.palette.primary.main,
                  color: theme.palette.primary.main,
                },
              }}
            >
              {value}
            </Box>
            {copiedField === "notes" && <CopiedBadge />}
          </Stack>
        </TableCell>
      );
    }

    if (field === "account" || field === "username") {
      const value = row[field];
      const enabled = Boolean(value?.trim());
      return (
        <TableCell
          key={field}
          title={enabled ? `${value} · 点击复制${label}` : undefined}
          onClick={(event) => {
            event.stopPropagation();
            if (enabled && event.detail <= 1) copy(field, row.id);
          }}
          sx={{
            color: "text.secondary",
            fontSize: 13,
            ...(enabled && {
              cursor: "pointer",
              "&:hover": { color: "primary.main" },
            }),
          }}
        >
          <Stack direction="row" sx={{ alignItems: "center", minWidth: 0 }}>
            <Box component="span" sx={{ minWidth: 0, overflow: "hidden", textOverflow: "ellipsis" }}>
              {value || "—"}
            </Box>
            {copiedField === field && <CopiedBadge />}
          </Stack>
        </TableCell>
      );
    }

    if (field === "code" || field === "password") {
      const action = (isSecretVisible ? "隐藏" : "显示") + label;
      const passwordValue = isSecretVisible ? (plainPassword ?? row.password) : row.password;
      return (
        <TableCell
          key={field}
          onClick={(event) => {
            event.stopPropagation();
            if (event.detail <= 1) {
              if (isOtp) copy("code", row.id);
              else copy("password", row.id);
            }
          }}
          title={isOtp ? "点击复制验证码" : "点击复制密码"}
          sx={{ cursor: "pointer" }}
        >
          <Stack direction="row" spacing={0.35} sx={{ alignItems: "center", minWidth: 0 }}>
            {isOtp ? (
              <OtpCodeDisplay
                code={row.code}
                visible={isSecretVisible}
                invalid={row.invalid}
                period={row.period}
                hasTimer={row.remaining !== null && row.remaining !== undefined}
              />
            ) : (
              <Box
                component="span"
                sx={{
                  minWidth: 0,
                  flex: 1,
                  overflow: "hidden",
                  textOverflow: "ellipsis",
                  fontFamily: MONO_FONT,
                  fontSize: isSecretVisible ? 13 : 14,
                  letterSpacing: isSecretVisible ? 0.2 : 1.5,
                  color: isSecretVisible ? "text.primary" : "text.secondary",
                }}
              >
                {passwordValue}
              </Box>
            )}
            {copiedField === field && <CopiedBadge />}
            <Box sx={{ flex: isOtp ? 1 : 0 }} />
            <Tooltip title={action}>
              <IconButton
                size="small"
                aria-label={action}
                onClick={(event) => {
                  event.stopPropagation();
                  toggleSecret(row.id);
                }}
                sx={{ opacity: 0.65, "&:hover": { opacity: 1 } }}
              >
                {isSecretVisible ? <VisibilityOffOutlined sx={{ fontSize: 16 }} /> : <VisibilityOutlined sx={{ fontSize: 16 }} />}
              </IconButton>
            </Tooltip>
          </Stack>
        </TableCell>
      );
    }

    if (field === "remaining") {
      return (
        <TableCell key={field} sx={{ py: 0 }}>
          <OtpCountdownRing period={row.period} hasTimer={row.remaining !== null && row.remaining !== undefined} />
        </TableCell>
      );
    }

    if (field === "type") {
      const shortType = row.type?.includes("TOTP")
        ? "TOTP"
        : row.type?.includes("HOTP")
          ? "HOTP"
          : row.type?.includes("Steam")
            ? "Steam"
            : row.type || "-";
      return (
        <TableCell key={field} title={row.type}>
          <Chip
            size="small"
            label={shortType}
            sx={{
              height: 22,
              fontSize: 11,
              fontWeight: 700,
              borderRadius: 1.5,
              bgcolor: dark ? "rgba(148,175,214,0.12)" : "#F1F5FA",
              color: "text.secondary",
            }}
          />
        </TableCell>
      );
    }

    if (field === "url") {
      const rawUrl = row.url || "";
      let hostLabel = rawUrl;
      try {
        if (rawUrl) hostLabel = new URL(rawUrl).hostname.replace(/^www\./, "");
      } catch {
        // keep original string
      }
      return (
        <TableCell key={field} title={rawUrl || undefined} sx={{ color: "text.secondary", fontSize: 12.5 }}>
          {hostLabel || "—"}
        </TableCell>
      );
    }

    return (
      <TableCell
        key={field}
        title={row.createdAt}
        data-copy-row
        sx={{ color: "text.secondary", fontSize: 12, fontFamily: MONO_FONT, fontVariantNumeric: "tabular-nums" }}
      >
        {row.createdAt}
      </TableCell>
    );
  }

  return (
    <TableRow
      hover
      selected={isSelected}
      onClick={() => toggleSelected(row.id, false)}
      onDoubleClick={(event) => {
        if ((event.target as Element).closest("[data-copy-row]")) {
          copy(isOtp ? "code" : "password", row.id);
        }
      }}
      sx={{
        height: TABLE_ROW_HEIGHT,
        cursor: "default",
        bgcolor: row.pinned
          ? dark
            ? "rgba(77,163,255,0.05)"
            : "rgba(38,132,242,0.03)"
          : "transparent",
        "& td": {
          height: TABLE_ROW_HEIGHT,
          whiteSpace: "nowrap",
          overflow: "hidden",
          textOverflow: "ellipsis",
          py: 0.4,
        },
        "&.Mui-selected": {
          bgcolor: dark ? "rgba(77,163,255,0.14)" : "rgba(38,132,242,0.08)",
        },
        "&.Mui-selected:hover": {
          bgcolor: dark ? "rgba(77,163,255,0.19)" : "rgba(38,132,242,0.12)",
        },
      }}
    >
      <TableCell padding="checkbox" onClick={(event) => event.stopPropagation()}>
        <Checkbox size="small" checked={isSelected} onChange={() => toggleSelected(row.id)} />
      </TableCell>
      <TableCell sx={{ px: 0.5 }} onClick={(event) => event.stopPropagation()}>
        <Stack direction="row" spacing={0.15} sx={{ alignItems: "center" }}>
          <Tooltip title={row.favorite ? "取消收藏" : "收藏"}>
            <IconButton
              size="small"
              aria-label={row.favorite ? "取消收藏" : "收藏"}
              onClick={() => toggleFavorite(row)}
              sx={{
                p: 0.45,
                color: row.favorite ? "#F59E0B" : "text.disabled",
                opacity: row.favorite ? 1 : 0.45,
                "&:hover": { opacity: 1, color: "#F59E0B" },
              }}
            >
              {row.favorite ? <StarRounded sx={{ fontSize: 17 }} /> : <StarBorderRounded sx={{ fontSize: 17 }} />}
            </IconButton>
          </Tooltip>
          <Tooltip title={row.pinned ? "取消置顶" : "置顶"}>
            <IconButton
              size="small"
              aria-label={row.pinned ? "取消置顶" : "置顶"}
              onClick={() => togglePinned(row)}
              sx={{
                p: 0.45,
                color: row.pinned ? "primary.main" : "text.disabled",
                opacity: row.pinned ? 1 : 0.45,
                "&:hover": { opacity: 1, color: "primary.main" },
              }}
            >
              <PushPinRounded sx={{ fontSize: 15 }} />
            </IconButton>
          </Tooltip>
        </Stack>
      </TableCell>
      {columns.map(([field, label]) => renderCell(field, label))}
      <TableCell align="right" onClick={(event) => event.stopPropagation()} sx={{ pr: 1.25 }}>
        <Stack direction="row" spacing={0.25} sx={{ justifyContent: "flex-end", alignItems: "center" }}>
          <Tooltip title="编辑">
            <IconButton size="small" onClick={() => onEdit(row.id)} sx={{ color: "text.secondary", "&:hover": { color: "primary.main" } }}>
              <EditOutlined sx={{ fontSize: 17 }} />
            </IconButton>
          </Tooltip>
          {!isOtp && row.url && (
            <Tooltip title="打开网站">
              <IconButton size="small" onClick={() => onOpenWebsite(row.id)} sx={{ color: "text.secondary", "&:hover": { color: "primary.main" } }}>
                <LaunchRounded sx={{ fontSize: 17 }} />
              </IconButton>
            </Tooltip>
          )}
          <IconButton
            size="small"
            aria-label="更多操作"
            onClick={(event) => onOpenMenu(event.currentTarget, row)}
            sx={{ color: "text.secondary" }}
          >
            <MoreHorizRounded sx={{ fontSize: 18 }} />
          </IconButton>
        </Stack>
      </TableCell>
    </TableRow>
  );
});

export const RecordTable = memo(function RecordTable(props: Props) {
  const { tableRef, layout, isOtp, sort, rows, total, start, selectedSet, selectedCount, copiedKey } = props;
  const spacer = (count: number) =>
    count > 0 && (
      <TableRow aria-hidden="true">
        <TableCell
          colSpan={layout.columns.length + 3}
          sx={{ p: 0, border: 0, height: count * TABLE_ROW_HEIGHT, lineHeight: 0 }}
        />
      </TableRow>
    );

  return (
    <Table
      ref={tableRef}
      stickyHeader
      size="small"
      aria-label={isOtp ? "验证码账号列表" : "密码记录列表"}
      sx={{ tableLayout: "fixed", minWidth: layout.minWidth }}
    >
      <TableHead>
        <TableRow>
          <TableCell padding="checkbox" style={{ width: 44 }}>
            <Checkbox
              size="small"
              checked={total > 0 && selectedCount === total}
              indeterminate={selectedCount > 0 && selectedCount < total}
              onChange={props.selectAll}
            />
          </TableCell>
          <TableCell style={{ width: 68 }} />
          {layout.columns.map((column) => {
            const [field, label, , , , sortable] = column;
            const Arrow = sort.direction === "ascending" ? ArrowUpwardRounded : ArrowDownwardRounded;
            return (
              <TableCell
                key={field}
                style={{ width: `var(--col-w-${field}, ${layout.sizes[field]}px)`, userSelect: "none" }}
                onClick={() => sortable && props.changeSort(field)}
                sx={{ cursor: sortable ? "pointer" : "default", whiteSpace: "nowrap" }}
              >
                {label}
                {sort.field === field && <Arrow sx={{ fontSize: 14, verticalAlign: "middle", ml: 0.3 }} />}
                {layout.handle(column)}
              </TableCell>
            );
          })}
          <TableCell align="right" style={{ width: isOtp ? 96 : 124 }}>
            操作
          </TableCell>
        </TableRow>
      </TableHead>
      <TableBody>
        {spacer(start)}
        {rows.map((row) => {
          const copiedPrefix = `${row.id}:`;
          const copiedField = copiedKey && copiedKey.startsWith(copiedPrefix)
            ? (copiedKey.slice(copiedPrefix.length) as CopyField)
            : null;
          return (
            <RecordRowItem
              key={row.id}
              row={row}
              columns={layout.columns}
              isOtp={isOtp}
              isSelected={selectedSet.has(row.id)}
              copiedField={copiedField}
              isSecretVisible={props.secretVisible(row)}
              plainPassword={props.password(row)}
              toggleSelected={props.toggleSelected}
              copy={props.copy}
              toggleFavorite={props.toggleFavorite}
              togglePinned={props.togglePinned}
              onEdit={props.onEdit}
              onOpenWebsite={props.onOpenWebsite}
              onOpenMenu={props.onOpenMenu}
              toggleSecret={props.toggleSecret}
            />
          );
        })}
        {spacer(total - start - rows.length)}
      </TableBody>
    </Table>
  );
});
