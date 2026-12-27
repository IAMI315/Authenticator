import { ArrowDownwardRounded, ArrowUpwardRounded, VisibilityOffOutlined, VisibilityOutlined } from "@mui/icons-material";
import { Box, Checkbox, Chip, IconButton, Stack, Table, TableBody, TableCell, TableHead, TableRow, Tooltip } from "@mui/material";
import type { ReactNode } from "react";
import type { RecordRow, SortState } from "./types";
import type { useRecordColumns } from "./useRecordColumns";

export const TABLE_ROW_HEIGHT = 64;
interface Props {
  layout: ReturnType<typeof useRecordColumns>;
  isOtp: boolean;
  sort: SortState;
  changeSort: (field: string) => void;
  rows: RecordRow[];
  total: number;
  start: number;
  selected: string[];
  selectAll: () => void;
  toggleSelected: (id: string, additive?: boolean) => void;
  copy: (field: "account" | "username" | "notes" | "code" | "password", id: string) => void;
  flags: (row: RecordRow) => ReactNode;
  actions: (row: RecordRow) => ReactNode;
  secretVisible: (row: RecordRow) => boolean;
  password: (row: RecordRow) => string | undefined;
  toggleSecret: (id: string) => void;
}

export function RecordTable(props: Props) {
  const { layout, isOtp, sort, rows, total, start, selected, copy } = props;
  const spacer = (count: number) => count > 0 && <TableRow aria-hidden="true">
    <TableCell colSpan={layout.columns.length + 3} sx={{ p: 0, border: 0, height: count * TABLE_ROW_HEIGHT, lineHeight: 0 }} />
  </TableRow>;

  function cell(row: RecordRow, field: string, label: string) {
    if (field === "notes" || field === "account" || field === "username") {
      const value = row[field];
      const enabled = Boolean(value?.trim());
      return <TableCell key={field} title={enabled ? value + " · 点击复制" + label : undefined}
        onClick={event => { event.stopPropagation(); if (enabled && event.detail <= 1) copy(field, row.id); }}
        sx={{ color: field === "notes" ? "text.secondary" : "text.primary", ...(enabled && {
          cursor: "pointer", "&:hover": { color: "primary.main", textDecoration: "underline" },
        }) }}>{value}</TableCell>;
    }
    if (field === "code" || field === "password") {
      const visible = props.secretVisible(row);
      const toggle = () => props.toggleSecret(row.id);
      const action = (visible ? "隐藏" : "显示") + label;
      const value = isOtp ? (visible || row.invalid ? row.code : "••••••")
        : (visible ? props.password(row) ?? row.password : row.password);
      return <TableCell key={field} onClick={event => {
        event.stopPropagation();
        if (event.detail <= 1) isOtp ? copy("code", row.id) : toggle();
      }} sx={{ cursor: "pointer", color: isOtp ? (row.invalid ? "error.main" : "primary.main") : (visible ? "text.primary" : "text.secondary") }}>
        <Stack direction="row" spacing={.2} sx={{ alignItems: "center" }}>
          <Box component="span" sx={{ minWidth: 0, flex: 1, overflow: "hidden", textOverflow: "ellipsis",
            ...(isOtp ? { letterSpacing: 1, fontSize: 19, fontWeight: 800 } : { letterSpacing: visible ? 0 : 1.4 }) }}>{value}</Box>
          <Tooltip title={action}><IconButton size="small" aria-label={action} onClick={event => { event.stopPropagation(); toggle(); }}>
            {visible ? <VisibilityOffOutlined fontSize="small" /> : <VisibilityOutlined fontSize="small" />}
          </IconButton></Tooltip>
        </Stack>
      </TableCell>;
    }
    if (field === "remaining") return <TableCell key={field}><Chip size="small"
      label={row.remaining == null ? "-" : row.remaining + "s"} color={(row.remaining ?? 99) <= 10 ? "warning" : "default"} /></TableCell>;
    const value = field === "created" ? row.createdAt : field === "url" ? row.url || "-" : field === "type" ? row.type : row.title;
    return <TableCell key={field} title={value} data-copy-row>{value}</TableCell>;
  }

  return <Table stickyHeader size="small" aria-label={isOtp ? "验证码账号列表" : "密码记录列表"}
    sx={{ tableLayout: "fixed", minWidth: layout.minWidth }}>
    <TableHead><TableRow>
      <TableCell padding="checkbox" style={{ width: 48 }}><Checkbox size="small" checked={total > 0 && selected.length === total}
        indeterminate={selected.length > 0 && selected.length < total} onChange={props.selectAll} /></TableCell>
      <TableCell sx={{ width: 60 }} />
      {layout.columns.map(column => {
        const [field, label, , , , sortable] = column;
        const Arrow = sort.direction === "ascending" ? ArrowUpwardRounded : ArrowDownwardRounded;
        return <TableCell key={field} style={{ width: layout.sizes[field], userSelect: "none" }}
          onClick={() => sortable && props.changeSort(field)} sx={{ cursor: sortable ? "pointer" : "default", whiteSpace: "nowrap" }}>
          {label}{sort.field === field && <Arrow sx={{ fontSize: 14, verticalAlign: "middle", ml: .3 }} />}{layout.handle(column)}
        </TableCell>;
      })}
      <TableCell align="right">操作</TableCell>
    </TableRow></TableHead>
    <TableBody>
      {spacer(start)}
      {rows.map(row => <TableRow hover key={row.id} selected={selected.includes(row.id)}
        onClick={() => props.toggleSelected(row.id, false)}
        onDoubleClick={event => { if ((event.target as Element).closest("[data-copy-row]")) copy(isOtp ? "code" : "password", row.id); }}
        sx={{ height: TABLE_ROW_HEIGHT, cursor: "default", "& td": { height: TABLE_ROW_HEIGHT, whiteSpace: "nowrap", overflow: "hidden", textOverflow: "ellipsis" } }}>
        <TableCell padding="checkbox" onClick={event => event.stopPropagation()}><Checkbox size="small" checked={selected.includes(row.id)} onChange={() => props.toggleSelected(row.id)} /></TableCell>
        {props.flags(row)}
        {layout.columns.map(([field, label]) => cell(row, field, label))}
        {props.actions(row)}
      </TableRow>)}
      {spacer(total - start - rows.length)}
    </TableBody>
  </Table>;
}
