import { ViewColumnRounded } from "@mui/icons-material";
import { Button, Checkbox, Divider, Menu, MenuItem } from "@mui/material";
import { useRef, useState, type RefObject } from "react";
import { invoke } from "./bridge";
import type { Snapshot } from "./types";

// key, label, minimum width, initial width, flexible, sortable
export type Column = readonly [string, string, number, number, boolean, boolean];
const notes: Column = ["notes", "备注", 84, 140, true, false];
const created: Column = ["created", "创建时间", 110, 152, false, true];
const layouts: Record<string, Column[]> = {
  otp: [
    ["service", "服务", 116, 156, true, true],
    ["account", "账号", 104, 184, true, true],
    notes,
    ["code", "验证码", 174, 188, false, false],
    ["remaining", "剩余", 68, 72, false, false],
    ["type", "类型", 78, 86, false, true],
    created,
  ],
  passwords: [
    ["name", "名称/服务", 120, 158, true, true],
    ["username", "用户名", 100, 166, true, true],
    ["password", "密码", 148, 176, false, false],
    ["url", "网址", 92, 162, true, true],
    notes,
    created,
  ],
};
const maxWidth = 2048;
type Widths = Record<string, number>;

export function useRecordColumns(
  module: string,
  data: Snapshot,
  viewport: number,
  onError: (message: string) => void,
  tableRef?: RefObject<HTMLTableElement | null>,
) {
  const fields = layouts[module] ?? layouts.otp;
  const fixedWidth = 44 + 68 + (module === "passwords" ? 124 : 96);
  const [edited, setEdited] = useState<Record<string, Widths>>({});
  const drag = useRef<{ field: string; x: number; width: number; lastWidth: number } | null>(null);
  const pending = useRef(Promise.resolve());
  const widths = edited[module] ?? (data.module === module ? data.columnWidths : undefined) ?? {};
  const [anchor, setAnchor] = useState<HTMLElement | null>(null);
  const [hiddenOverride, setHiddenOverride] = useState<Record<string, string[]>>({});
  const hidden = hiddenOverride[module] ?? (data.module === module ? data.hiddenColumns : undefined) ?? [];
  const visible = (field: string) => !hidden.includes(field);
  const columns = fields.filter(([field]) => visible(field));
  const sizes: Widths = {};
  for (const [field, , minimum, initial] of columns) {
    sizes[field] = Math.max(minimum, widths[field] ?? initial);
  }
  const extra = viewport - fixedWidth - Object.values(sizes).reduce((sum, width) => sum + width, 0);
  const flexible = columns
    .filter((column) => column[4])
    .map(([field]) => field)
    .filter((field) => !(field in widths));
  if (extra > 0 && flexible.length) {
    const share = Math.floor(extra / flexible.length);
    for (const field of flexible) sizes[field] += share;
    sizes[flexible[0]] += extra % flexible.length;
  }

  function persist(payload: Record<string, unknown>) {
    pending.current = pending.current.then(async () => {
      try {
        await invoke("set_columns", { module, ...payload });
      } catch {
        onError("列设置保存失败，当前调整仅在本次使用中生效");
      }
    });
  }

  function save(next: Widths) {
    setEdited((current) => ({ ...current, [module]: next }));
    persist({ widths: next });
  }

  function setHidden(next: string[]) {
    setHiddenOverride((current) => ({ ...current, [module]: next }));
    persist({ hidden: next });
  }

  const chooser = (
    <>
      <Button
        size="small"
        variant="outlined"
        startIcon={<ViewColumnRounded sx={{ fontSize: 16 }} />}
        aria-haspopup="menu"
        aria-expanded={Boolean(anchor)}
        onClick={(event) => setAnchor(event.currentTarget)}
        sx={{ minHeight: 32, px: 1.25, borderColor: "divider", color: "text.primary" }}
      >
        显示列
      </Button>
      <Menu anchorEl={anchor} open={Boolean(anchor)} onClose={() => setAnchor(null)}>
        {fields.map(([field, label]) => (
          <MenuItem
            key={field}
            role="menuitemcheckbox"
            aria-checked={visible(field)}
            disabled={visible(field) && columns.length === 1}
            onClick={() => setHidden(visible(field) ? [...hidden, field] : hidden.filter((item) => item !== field))}
          >
            <Checkbox checked={visible(field)} tabIndex={-1} size="small" disableRipple sx={{ pointerEvents: "none" }} />
            {label}
          </MenuItem>
        ))}
        <Divider />
        <MenuItem disabled={!hidden.length} onClick={() => setHidden([])}>
          显示全部列
        </MenuItem>
      </Menu>
    </>
  );

  function handle([field, label, minimum]: Column) {
    const clamp = (width: number) => Math.round(Math.min(maxWidth, Math.max(minimum, width)));
    const reset = () => {
      tableRef?.current?.style.removeProperty(`--col-w-${field}`);
      const next = { ...widths };
      delete next[field];
      save(next);
    };
    return (
      <span
        className="column-resizer"
        role="separator"
        tabIndex={0}
        aria-orientation="vertical"
        aria-label={label + "列宽"}
        aria-valuenow={sizes[field]}
        aria-valuemin={minimum}
        aria-valuemax={maxWidth}
        title="拖动调整列宽，双击恢复默认宽度"
        onClick={(event) => event.stopPropagation()}
        onDoubleClick={reset}
        onKeyDown={(event) => {
          if (event.key === "Enter") reset();
          if (event.key !== "ArrowLeft" && event.key !== "ArrowRight") return;
          event.preventDefault();
          save({ ...widths, [field]: clamp(sizes[field] + (event.key === "ArrowLeft" ? -10 : 10)) });
        }}
        onPointerDown={(event) => {
          if (event.button !== 0 || !event.isPrimary) return;
          event.preventDefault();
          event.currentTarget.setPointerCapture(event.pointerId);
          drag.current = { field, x: event.clientX, width: sizes[field], lastWidth: sizes[field] };
        }}
        onPointerMove={(event) => {
          const state = drag.current;
          if (!state || !event.currentTarget.hasPointerCapture(event.pointerId)) return;
          const nextWidth = clamp(state.width + event.clientX - state.x);
          state.lastWidth = nextWidth;
          // Direct CSS variable write avoids React re-rendering the entire table on every pixel.
          tableRef?.current?.style.setProperty(`--col-w-${field}`, `${nextWidth}px`);
        }}
        onPointerUp={(event) => {
          const state = drag.current;
          if (state && event.currentTarget.hasPointerCapture(event.pointerId)) {
            tableRef?.current?.style.removeProperty(`--col-w-${field}`);
            if (state.lastWidth !== state.width) {
              save({ ...widths, [field]: state.lastWidth });
            }
          }
          drag.current = null;
        }}
        onLostPointerCapture={() => {
          if (drag.current) {
            tableRef?.current?.style.removeProperty(`--col-w-${drag.current.field}`);
          }
          drag.current = null;
        }}
      />
    );
  }

  const minWidth = Object.values(sizes).reduce((total, width) => total + width, fixedWidth);
  return { sizes, minWidth, handle, chooser, visible, columns };
}
