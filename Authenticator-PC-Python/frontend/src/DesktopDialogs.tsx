import {
  ContentCopyRounded,
  DarkModeRounded,
  LightModeRounded,
  PushPinRounded,
  QrCodeScannerRounded,
  SettingsBrightnessRounded,
  StarRounded,
} from "@mui/icons-material";
import {
  Box,
  Button,
  Checkbox,
  Chip,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Divider,
  FormControl,
  IconButton,
  InputAdornment,
  MenuItem,
  Select,
  Stack,
  Switch,
  TextField,
  ToggleButton,
  ToggleButtonGroup,
  Tooltip,
  Typography,
} from "@mui/material";
import { useEffect, useState, type ReactNode } from "react";
import type { Group, ModuleName, RecordRow, Snapshot, ThemeMode } from "./types";

export interface RecordForm {
  id?: string;
  issuer: string;
  account: string;
  secret: string;
  otpType: string;
  counter: string;
  period: string;
  digits: string;
  algorithm: string;
  name: string;
  username: string;
  password: string;
  url: string;
  notes: string;
  favorite: boolean;
  pinned: boolean;
  groupIds: string[];
}

export const emptyForm = (_module: ModuleName, groups: Group[]): RecordForm => ({
  issuer: "",
  account: "",
  secret: "",
  otpType: "totp",
  counter: "0",
  period: "30",
  digits: "6",
  algorithm: "SHA1",
  name: "",
  username: "",
  password: "",
  url: "",
  notes: "",
  favorite: false,
  pinned: false,
  groupIds: groups.filter((group) => group.system).map((group) => group.id),
});

export function RecordDialog({
  open,
  module,
  form,
  groups,
  onClose,
  onChange,
  onSave,
  onScan,
  onGenerate,
}: {
  open: boolean;
  module: ModuleName;
  form: RecordForm | null;
  groups: Group[];
  onClose: () => void;
  onChange: (value: RecordForm) => void;
  onSave: () => void;
  onScan: () => void;
  onGenerate: () => void;
}) {
  if (!form) return null;
  function set<K extends keyof RecordForm>(key: K, value: RecordForm[K]) {
    onChange({ ...form, [key]: value } as RecordForm);
  }
  const passwordModule = module === "passwords";
  return (
    <Dialog open={open} onClose={onClose} fullWidth maxWidth="sm">
      <DialogTitle sx={{ fontWeight: 800 }}>
        {form.id ? "编辑" : "新增"}
        {passwordModule ? "密码记录" : "验证码账号"}
      </DialogTitle>
      <DialogContent dividers>
        <Stack spacing={1.4} sx={{ pt: 0.5 }}>
          {passwordModule ? (
            <>
              <TextField label="名称/服务（选填）" value={form.name} onChange={(event) => set("name", event.target.value)} autoFocus />
              <TextField required label="用户名" value={form.username} onChange={(event) => set("username", event.target.value)} />
              <TextField
                required
                label="密码"
                type="password"
                value={form.password}
                onChange={(event) => set("password", event.target.value)}
                slotProps={{
                  input: {
                    endAdornment: (
                      <InputAdornment position="end">
                        <Button size="small" onClick={onGenerate}>
                          生成
                        </Button>
                      </InputAdornment>
                    ),
                  },
                }}
              />
              <TextField label="网址（选填）" value={form.url} onChange={(event) => set("url", event.target.value)} />
              <TextField label="备注（选填）" value={form.notes} multiline minRows={3} onChange={(event) => set("notes", event.target.value)} />
            </>
          ) : (
            <>
              <TextField label="服务商（选填）" value={form.issuer} onChange={(event) => set("issuer", event.target.value)} autoFocus />
              <TextField required label="账号" value={form.account} onChange={(event) => set("account", event.target.value)} />
              <TextField
                label="备注（选填）"
                value={form.notes}
                onChange={(event) => set("notes", event.target.value)}
                slotProps={{ htmlInput: { maxLength: 1000 } }}
              />
              <TextField
                required
                label="密钥"
                value={form.secret}
                onChange={(event) => set("secret", event.target.value)}
                slotProps={{
                  input: {
                    endAdornment: (
                      <InputAdornment position="end">
                        <Tooltip title="扫码识别">
                          <IconButton onClick={onScan}>
                            <QrCodeScannerRounded />
                          </IconButton>
                        </Tooltip>
                      </InputAdornment>
                    ),
                  },
                }}
              />
              <FormControl fullWidth>
                <Select value={form.otpType} onChange={(event) => set("otpType", event.target.value)}>
                  <MenuItem value="totp">基于时间（TOTP）</MenuItem>
                  <MenuItem value="hotp">基于计数器（HOTP）</MenuItem>
                  <MenuItem value="steam">Steam 令牌</MenuItem>
                  <MenuItem value="battle">Battle.net</MenuItem>
                </Select>
              </FormControl>
              <Stack direction="row" spacing={1}>
                <TextField label="周期" value={form.period} onChange={(event) => set("period", event.target.value)} fullWidth disabled={form.otpType === "hotp"} />
                <TextField label="位数" value={form.digits} onChange={(event) => set("digits", event.target.value)} fullWidth />
                <TextField label="计数器" value={form.counter} onChange={(event) => set("counter", event.target.value)} fullWidth disabled={form.otpType !== "hotp"} />
              </Stack>
            </>
          )}
          <Divider />
          <Typography variant="subtitle2" sx={{ fontWeight: 700 }}>
            分组
          </Typography>
          <Stack direction="row" spacing={0.6} sx={{ flexWrap: "wrap", rowGap: 0.6 }}>
            {groups.map((group) => (
              <Chip
                key={group.id}
                label={group.name}
                variant={form.groupIds.includes(group.id) ? "filled" : "outlined"}
                color={form.groupIds.includes(group.id) ? "primary" : "default"}
                onClick={() =>
                  set(
                    "groupIds",
                    form.groupIds.includes(group.id)
                      ? form.groupIds.filter((id) => id !== group.id)
                      : [...form.groupIds, group.id],
                  )
                }
              />
            ))}
          </Stack>
          <Stack direction="row" spacing={1}>
            <Button
              variant={form.favorite ? "contained" : "outlined"}
              color={form.favorite ? "warning" : "inherit"}
              size="small"
              startIcon={<StarRounded />}
              onClick={() => set("favorite", !form.favorite)}
            >
              收藏
            </Button>
            <Button
              variant={form.pinned ? "contained" : "outlined"}
              size="small"
              startIcon={<PushPinRounded />}
              onClick={() => set("pinned", !form.pinned)}
            >
              置顶
            </Button>
          </Stack>
        </Stack>
      </DialogContent>
      <DialogActions sx={{ px: 2.5, py: 1.5 }}>
        <Button onClick={onClose}>取消</Button>
        <Button variant="contained" onClick={onSave}>
          保存
        </Button>
      </DialogActions>
    </Dialog>
  );
}

export function GroupDialog({
  module,
  groups,
  targets,
  onClose,
  onRun,
}: {
  module: ModuleName;
  groups: Group[];
  targets: RecordRow[];
  onClose: () => void;
  onRun: (action: string, payload?: Record<string, unknown>, success?: string) => Promise<unknown>;
}) {
  const [name, setName] = useState("");
  const [changes, setChanges] = useState<Record<string, boolean>>({});
  const apply = async () => {
    const updates = Object.fromEntries(
      groups.filter((group) => !group.system && group.id in changes).map((group) => [group.id, changes[group.id]]),
    );
    const result = await onRun("assign_groups", { module, ids: targets.map((row) => row.id), changes: updates }, "分组已更新");
    if (result) onClose();
  };
  return (
    <Dialog open onClose={onClose} fullWidth maxWidth="xs">
      <DialogTitle sx={{ fontWeight: 800 }}>分组管理</DialogTitle>
      <DialogContent dividers>
        <Stack spacing={1.2}>
          <Stack direction="row" spacing={1}>
            <TextField label="新建分组" size="small" value={name} onChange={(event) => setName(event.target.value)} fullWidth />
            <Button
              variant="contained"
              disabled={!name.trim()}
              onClick={async () => {
                if (await onRun("create_group", { module, name }, "分组已创建")) setName("");
              }}
            >
              新建
            </Button>
          </Stack>
          {groups.map((group) => {
            const count = targets.filter((row) => row.groupIds?.includes(group.id)).length;
            const mixed = count > 0 && count < targets.length;
            const checked = group.system || (changes[group.id] ?? (count > 0 && count === targets.length));
            return (
              <Stack key={group.id} direction="row" sx={{ alignItems: "center" }}>
                <Checkbox
                  checked={checked}
                  indeterminate={mixed && !(group.id in changes)}
                  disabled={group.system || !targets.length}
                  slotProps={{ input: { "aria-label": group.name } }}
                  onChange={() =>
                    setChanges((current) => {
                      const next = { ...current };
                      if (mixed && current[group.id] === false) delete next[group.id];
                      else next[group.id] = !checked;
                      return next;
                    })
                  }
                />
                <Typography sx={{ flex: 1 }}>
                  {group.name} · {group.count}
                </Typography>
                {!group.system && (
                  <Button color="error" size="small" onClick={() => void onRun("delete_group", { module, id: group.id }, "分组已删除")}>
                    删除
                  </Button>
                )}
              </Stack>
            );
          })}
          <Typography variant="caption" color="text.secondary">
            {targets.length ? "半选表示部分记录属于该组。仅更改手动调整的分组。" : "选择记录后可调整分组。"}
          </Typography>
        </Stack>
      </DialogContent>
      <DialogActions sx={{ px: 2.5, py: 1.5 }}>
        <Button onClick={onClose}>关闭</Button>
        <Button variant="contained" disabled={!targets.length || !Object.keys(changes).length} onClick={apply}>
          应用到所选记录
        </Button>
      </DialogActions>
    </Dialog>
  );
}

export function SettingsDialog({
  open,
  snapshot,
  themeMode,
  onThemeModeChange,
  onClose,
  onRun,
}: {
  open: boolean;
  snapshot: Snapshot;
  themeMode: ThemeMode;
  onThemeModeChange: (mode: ThemeMode) => void;
  onClose: () => void;
  onRun: (action: string, payload?: Record<string, unknown>, success?: string) => Promise<unknown>;
}) {
  const [minutes, setMinutes] = useState(String(snapshot.autolockMinutes));
  const [otpCodesVisible, setOtpCodesVisible] = useState(snapshot.otpCodesVisible);
  const [passwordsVisible, setPasswordsVisible] = useState(snapshot.passwordsVisible);
  const [selectedTheme, setSelectedTheme] = useState<ThemeMode>(themeMode);

  useEffect(() => {
    if (!open) return;
    setMinutes(String(snapshot.autolockMinutes));
    setOtpCodesVisible(snapshot.otpCodesVisible);
    setPasswordsVisible(snapshot.passwordsVisible);
    setSelectedTheme(themeMode);
  }, [open, snapshot.autolockMinutes, snapshot.otpCodesVisible, snapshot.passwordsVisible, themeMode]);

  return (
    <Dialog open={open} onClose={onClose} fullWidth maxWidth="xs">
      <DialogTitle sx={{ fontWeight: 800 }}>设置</DialogTitle>
      <DialogContent dividers>
        <Stack spacing={1.5}>
          <Box>
            <Typography variant="subtitle2" sx={{ mb: 0.75, fontWeight: 700 }}>
              外观主题
            </Typography>
            <ToggleButtonGroup
              exclusive
              fullWidth
              size="small"
              value={selectedTheme}
              onChange={(_event, value: ThemeMode | null) => {
                if (!value) return;
                setSelectedTheme(value);
                onThemeModeChange(value);
              }}
            >
              <ToggleButton value="system" sx={{ gap: 0.5 }}>
                <SettingsBrightnessRounded sx={{ fontSize: 16 }} />
                跟随系统
              </ToggleButton>
              <ToggleButton value="light" sx={{ gap: 0.5 }}>
                <LightModeRounded sx={{ fontSize: 16 }} />
                浅色
              </ToggleButton>
              <ToggleButton value="dark" sx={{ gap: 0.5 }}>
                <DarkModeRounded sx={{ fontSize: 16 }} />
                深色
              </ToggleButton>
            </ToggleButtonGroup>
          </Box>
          <Divider />
          <TextField
            label="自动锁定（分钟，0 为关闭）"
            type="number"
            value={minutes}
            onChange={(event) => setMinutes(event.target.value)}
            slotProps={{ htmlInput: { min: 0, max: 1440 } }}
          />
          <Divider />
          <Typography variant="subtitle2" sx={{ fontWeight: 700 }}>
            默认显示
          </Typography>
          <Stack direction="row" sx={{ justifyContent: "space-between", alignItems: "center" }}>
            <Typography variant="body2">验证码</Typography>
            <Switch
              slotProps={{ input: { "aria-label": "默认显示验证码" } }}
              checked={otpCodesVisible}
              onChange={(event) => setOtpCodesVisible(event.target.checked)}
            />
          </Stack>
          <Stack direction="row" sx={{ justifyContent: "space-between", alignItems: "center" }}>
            <Typography variant="body2">密码本密码</Typography>
            <Switch
              slotProps={{ input: { "aria-label": "默认显示密码本密码" } }}
              checked={passwordsVisible}
              onChange={(event) => setPasswordsVisible(event.target.checked)}
            />
          </Stack>
          <Divider />
          <Stack direction="row" sx={{ justifyContent: "space-between", alignItems: "center" }}>
            <Box>
              <Typography variant="body2">窗口始终置顶</Typography>
              <Typography variant="caption" color="text.secondary">
                完整窗口与轻量窗口共享
              </Typography>
            </Box>
            <Switch checked={snapshot.onTop} onChange={() => void onRun("toggle_topmost")} />
          </Stack>
          <Divider />
          <Typography variant="body2">本机 API：{snapshot.apiEndpoint || "未启动"}</Typography>
          <Button size="small" variant="outlined" startIcon={<ContentCopyRounded />} onClick={() => void onRun("copy_api_token", {}, "API 令牌已复制")}>
            复制 API 令牌
          </Button>
          {snapshot.appVersion && (
            <Typography variant="caption" color="text.secondary">
              应用版本 {snapshot.appVersion}
            </Typography>
          )}
        </Stack>
      </DialogContent>
      <DialogActions sx={{ px: 2.5, py: 1.5 }}>
        <Button onClick={onClose}>取消</Button>
        <Button
          variant="contained"
          onClick={() =>
            void onRun(
              "save_settings",
              { autolockMinutes: minutes, otpCodesVisible, passwordsVisible, themeMode: selectedTheme },
              "设置已保存",
            ).then((result) => {
              if (result) onClose();
            })
          }
        >
          保存
        </Button>
      </DialogActions>
    </Dialog>
  );
}

export function UnlockDialog({ open, onClose, onUnlock }: { open: boolean; onClose: () => void; onUnlock: (password: string) => void }) {
  const [password, setPassword] = useState("");
  useEffect(() => {
    if (!open) setPassword("");
  }, [open]);
  return (
    <Dialog open={open} onClose={onClose} fullWidth maxWidth="xs">
      <DialogTitle sx={{ fontWeight: 800 }}>解锁保险库</DialogTitle>
      <DialogContent>
        <TextField
          autoFocus
          fullWidth
          margin="dense"
          type="password"
          label="主密码"
          value={password}
          onChange={(event) => setPassword(event.target.value)}
          onKeyDown={(event) => event.key === "Enter" && onUnlock(password)}
        />
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose}>取消</Button>
        <Button variant="contained" disabled={!password} onClick={() => onUnlock(password)}>
          解锁
        </Button>
      </DialogActions>
    </Dialog>
  );
}

export function InfoDialog({ open, title, onClose, children }: { open: boolean; title: string; onClose: () => void; children: ReactNode }) {
  return (
    <Dialog open={open} onClose={onClose} fullWidth maxWidth="xs">
      <DialogTitle sx={{ fontWeight: 800 }}>{title}</DialogTitle>
      <DialogContent dividers>{children}</DialogContent>
      <DialogActions>
        <Button onClick={onClose}>关闭</Button>
      </DialogActions>
    </Dialog>
  );
}

export function ConfirmDialog({
  open,
  locked,
  action,
  count,
  onClose,
  onConfirm,
}: {
  open: boolean;
  locked: boolean;
  action: "delete" | null;
  count: number;
  onClose: () => void;
  onConfirm: () => void;
}) {
  const isDelete = action === "delete";
  return (
    <Dialog open={open} onClose={onClose} maxWidth="xs" fullWidth>
      <DialogTitle sx={{ fontWeight: 800 }}>{locked ? "解锁保险库" : isDelete ? "删除记录" : "锁定保险库"}</DialogTitle>
      <DialogContent>
        <Typography>
          {locked
            ? "请输入主密码后解锁本地安全数据。"
            : isDelete
              ? `确定删除所选 ${count} 条记录吗？此操作无法撤销。`
              : "锁定后，验证码、密码本和本机 API 将无法访问。"}
        </Typography>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose}>取消</Button>
        <Button color={isDelete ? "error" : "primary"} variant="contained" onClick={onConfirm}>
          {locked ? "继续" : isDelete ? "删除" : "锁定"}
        </Button>
      </DialogActions>
    </Dialog>
  );
}
