@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.authenticatordesktop.mobile

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ServerScreen(
    state: AppState,
    viewModel: AppViewModel,
    onCreate: () -> Unit,
    onEdit: (ServerRow) -> Unit,
    onDelete: (ServerRow) -> Unit,
) {
    val ext = LocalExtendedColors.current
    val profiles = state.snapshot.servers
    val sessions = state.serverTerminalSessions
    var expandedProfileId by remember { mutableStateOf<String?>(null) }
    var activeTerminalId by remember { mutableStateOf<String?>(null) }
    var knownTerminalIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val activeTerminal = sessions.firstOrNull { it.id == activeTerminalId }
    val terminalProfileId = activeTerminal?.profileId
    val activeTerminalProfile = terminalProfileId?.let { profileId -> profiles.firstOrNull { it.id == profileId } }

    LaunchedEffect(profiles) {
        if (expandedProfileId != null && profiles.none { it.id == expandedProfileId }) {
            expandedProfileId = null
            activeTerminalId = null
        }
    }
    LaunchedEffect(sessions.map { it.id }) {
        val currentIds = sessions.mapTo(linkedSetOf()) { it.id }
        sessions.lastOrNull { it.id !in knownTerminalIds }?.let { session ->
            expandedProfileId = session.profileId
            activeTerminalId = session.id
        }
        if (activeTerminalId != null && activeTerminalId !in currentIds) activeTerminalId = null
        knownTerminalIds = currentIds
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text("服务器", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("SSH 档案与安全终端", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
            }
            OutlinedButton(onClick = onCreate, shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("新增")
            }
        }

        if (profiles.isEmpty()) {
            EmptyServers(onCreate)
        } else if (activeTerminal != null && activeTerminalProfile != null) {
            ServerTerminalWorkspace(
                profile = activeTerminalProfile,
                sessions = sessions.filter { it.profileId == activeTerminalProfile.id },
                activeSession = activeTerminal,
                onConnect = { viewModel.connectServer(activeTerminalProfile.id) },
                onShowDetails = {
                    activeTerminalId = null
                    expandedProfileId = activeTerminalProfile.id
                },
                onShowTerminal = { sessionId -> activeTerminalId = sessionId },
                onCloseTerminal = { sessionId ->
                    viewModel.disconnectTerminal(sessionId)
                    if (activeTerminalId == sessionId) activeTerminalId = null
                },
                onCollapse = {
                    activeTerminalId = null
                    expandedProfileId = null
                },
                onReconnect = { viewModel.connectServer(activeTerminalProfile.id) },
                onSendTerminal = viewModel::sendTerminalInput,
                onResizeTerminal = viewModel::resizeTerminal,
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(profiles, key = { it.id }, contentType = { "server" }) { profile ->
                    val profileSessions = sessions.filter { it.profileId == profile.id }
                    ServerAccordion(
                        profile = profile,
                        sessions = profileSessions,
                        expanded = expandedProfileId == profile.id,
                        onToggleExpanded = {
                            val expanding = expandedProfileId != profile.id
                            expandedProfileId = if (expanding) profile.id else null
                        },
                        onConnect = { viewModel.connectServer(profile.id) },
                        onEdit = { onEdit(profile) },
                        onDelete = { onDelete(profile) },
                        onResetTrust = { viewModel.resetServerHostKey(profile.id) },
                        onShowTerminal = { sessionId ->
                            expandedProfileId = profile.id
                            activeTerminalId = sessionId
                        },
                        onCloseTerminal = viewModel::disconnectTerminal,
                    )
                }
            }
        }
    }

    sessions.firstOrNull { it.hostKeyPrompt != null }?.let { session ->
        val prompt = session.hostKeyPrompt ?: return@let
        AlertDialog(
            onDismissRequest = { viewModel.rejectServerHostKey(session.id) },
            shape = RoundedCornerShape(22.dp),
            icon = { Icon(Icons.Rounded.Warning, null, tint = ext.warning) },
            title = { Text("确认服务器主机指纹", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${session.username}@${session.host}:${session.port}", fontWeight = FontWeight.SemiBold)
                    Text(prompt.algorithm, style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                    SelectionContainer {
                        Text(prompt.fingerprint, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                    }
                    Text(
                        "仅在确认这是目标服务器时继续。主机密钥变更会被阻止并需要重新确认。",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                    )
                }
            },
            confirmButton = { Button(onClick = { viewModel.approveServerHostKey(session.id) }) { Text("信任并连接") } },
            dismissButton = { TextButton(onClick = { viewModel.rejectServerHostKey(session.id) }) { Text("拒绝") } },
        )
    }
}

@Composable
private fun EmptyServers(onCreate: () -> Unit) {
    val ext = LocalExtendedColors.current
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = RoundedCornerShape(20.dp), color = ext.emeraldContainer) {
                Icon(Icons.Rounded.Computer, null, tint = ext.emerald, modifier = Modifier.padding(18.dp).size(36.dp))
            }
            Text("尚未添加服务器", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("服务器凭据会加密保存在本机保险库中。", color = ext.mutedText, style = MaterialTheme.typography.bodySmall)
            Button(onClick = onCreate, shape = RoundedCornerShape(14.dp)) { Text("新增服务器") }
        }
    }
}

@Composable
private fun ServerAccordion(
    profile: ServerRow,
    sessions: List<AndroidTerminalSession>,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onConnect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onResetTrust: () -> Unit,
    onShowTerminal: (String) -> Unit,
    onCloseTerminal: (String) -> Unit,
) {
    val ext = LocalExtendedColors.current
    val connecting = sessions.any { it.status in setOf("connecting", "awaiting_host_key") }
    val connected = sessions.any { it.status == "connected" }
    Surface(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        shape = RoundedCornerShape(18.dp),
        color = ext.cardSurface,
        border = BorderStroke(
            1.dp,
            if (connected) ext.emerald.copy(alpha = 0.5f)
            else if (expanded) ext.accent.copy(alpha = 0.45f)
            else ext.cardBorder,
        ),
    ) {
        Column {
            ServerHeader(profile, connecting, connected, onConnect) {
                IconButton(onClick = onToggleExpanded) {
                    Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, if (expanded) "收起详情" else "展开详情")
                }
            }
            if (expanded) {
                HorizontalDivider(color = ext.cardBorder)
                if (sessions.isEmpty()) {
                    ServerDetails(profile, connecting, onConnect, onEdit, onDelete, onResetTrust)
                } else {
                    ServerTabs(
                        profile = profile,
                        sessions = sessions,
                        onShowTerminal = onShowTerminal,
                        onCloseTerminal = onCloseTerminal,
                        onConnect = onConnect,
                        onEdit = onEdit,
                        onDelete = onDelete,
                        onResetTrust = onResetTrust,
                    )
                }
            }
        }
    }
}

@Composable
private fun ServerTabs(
    profile: ServerRow,
    sessions: List<AndroidTerminalSession>,
    onShowTerminal: (String) -> Unit,
    onCloseTerminal: (String) -> Unit,
    onConnect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onResetTrust: () -> Unit,
) {
    ScrollableTabRow(selectedTabIndex = 0, edgePadding = 8.dp, containerColor = Color.Transparent) {
        Tab(selected = true, onClick = {}, text = { Text("详情") })
        sessions.forEach { session ->
            Tab(
                selected = false,
                onClick = { onShowTerminal(session.id) },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Terminal, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(terminalTabLabel(session), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(68.dp))
                        IconButton(onClick = { onCloseTerminal(session.id) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Close, "关闭终端", modifier = Modifier.size(16.dp))
                        }
                    }
                },
            )
        }
    }
    ServerDetails(
        profile,
        sessions.any { it.status in setOf("connecting", "awaiting_host_key") },
        onConnect,
        onEdit,
        onDelete,
        onResetTrust,
    )
}

private fun terminalTabLabel(session: AndroidTerminalSession): String = when (session.status) {
    "connected" -> "终端"
    "connecting" -> "连接中"
    "awaiting_host_key" -> "待确认"
    "host_key_changed" -> "指纹变化"
    "closed" -> "已关闭"
    else -> "连接失败"
}

@Composable
private fun ServerTerminalWorkspace(
    profile: ServerRow,
    sessions: List<AndroidTerminalSession>,
    activeSession: AndroidTerminalSession,
    onConnect: () -> Unit,
    onShowDetails: () -> Unit,
    onShowTerminal: (String) -> Unit,
    onCloseTerminal: (String) -> Unit,
    onCollapse: () -> Unit,
    onReconnect: () -> Unit,
    onSendTerminal: (String, String) -> Unit,
    onResizeTerminal: (String, Int, Int) -> Unit,
    modifier: Modifier,
) {
    val ext = LocalExtendedColors.current
    val connecting = sessions.any { it.status in setOf("connecting", "awaiting_host_key") }
    val connected = sessions.any { it.status == "connected" }
    Column(
        modifier = modifier.imePadding(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = ext.cardSurface,
            border = BorderStroke(1.dp, if (connected) ext.emerald.copy(alpha = 0.45f) else ext.cardBorder),
        ) {
            ServerHeader(profile, connecting, connected, onConnect) {
                IconButton(onClick = onCollapse) {
                    Icon(Icons.Rounded.ExpandLess, "返回服务器列表")
                }
            }
        }

        ScrollableTabRow(
            selectedTabIndex = sessions.indexOfFirst { it.id == activeSession.id }.coerceAtLeast(0) + 1,
            edgePadding = 8.dp,
            containerColor = Color.Transparent,
        ) {
            Tab(selected = false, onClick = onShowDetails, text = { Text("详情") })
            sessions.forEach { session ->
                Tab(
                    selected = session.id == activeSession.id,
                    onClick = { onShowTerminal(session.id) },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Terminal, null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(terminalTabLabel(session), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(68.dp))
                            IconButton(
                                onClick = { onCloseTerminal(session.id) },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(Icons.Rounded.Close, "关闭终端", modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                )
            }
        }

        TerminalPanel(
            session = activeSession,
            onReconnect = onReconnect,
            onSend = onSendTerminal,
            onResize = onResizeTerminal,
            modifier = Modifier.fillMaxWidth().weight(1f),
        )
    }
}

@Composable
private fun ServerDetails(
    profile: ServerRow,
    connecting: Boolean,
    onConnect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onResetTrust: () -> Unit,
) {
    val ext = LocalExtendedColors.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AssistChip(
                onClick = {},
                label = { Text(if (profile.authKind == "private_key") "私钥认证" else "密码认证") },
                leadingIcon = { Icon(Icons.Rounded.Key, null, modifier = Modifier.size(16.dp)) },
            )
            AssistChip(onClick = {}, label = { Text(if (profile.credentialsConfigured) "凭据已配置" else "需要凭据") })
        }
        if (profile.notes.isNotBlank()) {
            Text(profile.notes, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
        }
        if (profile.trustedFingerprint.isNotBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "已信任：${profile.trustedFingerprint}",
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = ext.emerald,
                )
                TextButton(onClick = onResetTrust) { Text("重置信任") }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onConnect,
                enabled = profile.credentialsConfigured && !connecting,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (connecting) "正在连接" else "连接")
            }
            OutlinedButton(onClick = onEdit, shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(3.dp))
                Text("编辑")
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, "删除服务器", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun TerminalPanel(
    session: AndroidTerminalSession,
    onReconnect: () -> Unit,
    onSend: (String, String) -> Unit,
    onResize: (String, Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var command by remember(session.id) { mutableStateOf("") }
    val listState = rememberLazyListState()
    val shortcutScroll = rememberScrollState()
    val density = LocalDensity.current

    // Auto-scroll smoothly only when already near the tail so inspecting logs stays stable.
    LaunchedEffect(session.revision, session.lines.size) {
        val lastIdx = (session.lines.size - 1).coerceAtLeast(0)
        val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
        if (session.lines.size <= 3 || lastIdx - lastVisible <= 6) {
            listState.scrollToItem(lastIdx)
        }
    }

    fun submit() {
        val value = command
        if (value.isBlank() || session.status != "connected") return
        command = ""
        onSend(session.id, "$value\n")
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF091322))
            .onSizeChanged { size ->
                val characterWidth = with(density) { 8.sp.toPx() }
                val lineHeight = with(density) { 18.dp.toPx() }
                onResize(
                    session.id,
                    (size.width / characterWidth).toInt().coerceIn(24, 240),
                    (size.height / lineHeight).toInt().coerceIn(10, 120),
                )
            },
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (session.status == "connected") Color(0xFF2DD4A8) else Color(0xFFF59E0B)),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                terminalStatusLabel(session.status),
                color = if (session.status == "connected") Color(0xFF74D7B0) else Color(0xFFAFC9E6),
                style = MaterialTheme.typography.labelMedium,
            )
            Spacer(Modifier.weight(1f))
            if (session.status in setOf("error", "closed", "host_key_changed")) {
                TextButton(onClick = onReconnect) {
                    Icon(Icons.Rounded.Refresh, null, tint = Color(0xFFAFC9E6), modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("重连", color = Color(0xFFAFC9E6))
                }
            }
        }
        HorizontalDivider(color = Color(0xFF1F3550))
        // Virtualized line list with ANSI color rendering prevents main-thread stalls on heavy output.
        SelectionContainer(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            ) {
                itemsIndexed(session.lines, key = { index, _ -> index }) { _, rawLine ->
                    val styled = remember(rawLine) { parseAnsiLine(rawLine) }
                    Text(
                        text = styled,
                        color = Color(0xFFEAF3FF),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                    )
                }
            }
        }
        HorizontalDivider(color = Color(0xFF1F3550))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(shortcutScroll).padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val connected = session.status == "connected"
            TerminalKey("Ctrl+C", connected) { onSend(session.id, "\u0003") }
            TerminalKey("Esc", connected) { onSend(session.id, "\u001B") }
            TerminalKey("Tab", connected) { onSend(session.id, "\t") }
            TerminalKey("|", connected) { command += "|" }
            TerminalKey("/", connected) { command += "/" }
            TerminalKey("-", connected) { command += "-" }
            TerminalKey("~", connected) { command += "~" }
            TerminalKey("↑", connected) { onSend(session.id, "\u001B[A") }
            TerminalKey("↓", connected) { onSend(session.id, "\u001B[B") }
            TerminalKey("←", connected) { onSend(session.id, "\u001B[D") }
            TerminalKey("→", connected) { onSend(session.id, "\u001B[C") }
        }
        HorizontalDivider(color = Color(0xFF1F3550))
        Surface(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFF11263D),
            border = BorderStroke(1.dp, Color(0xFF2C4D6E)),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "›",
                    color = Color(0xFF2DD4A8),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 20.sp,
                    modifier = Modifier.padding(end = 8.dp),
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (command.isEmpty()) {
                        Text(
                            "输入命令",
                            color = Color(0xFF7895B5),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 14.5.sp,
                        )
                    }
                    BasicTextField(
                        value = command,
                        onValueChange = { command = it },
                        enabled = session.status == "connected",
                        textStyle = TextStyle(
                            color = Color(0xFFF3F8FF),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 14.5.sp,
                        ),
                        cursorBrush = SolidColor(Color(0xFF2DD4A8)),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { submit() }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = ::submit,
                    enabled = session.status == "connected" && command.isNotBlank(),
                    shape = RoundedCornerShape(10.dp),
                ) { Text("发送") }
            }
        }
    }
}

@Composable
private fun TerminalKey(label: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = { if (enabled) onClick() },
        shape = RoundedCornerShape(7.dp),
        color = if (enabled) Color(0xFF17314C) else Color(0xFF112336),
        border = BorderStroke(1.dp, if (enabled) Color(0xFF2D4F70) else Color(0xFF1E364F)),
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            color = if (enabled) Color(0xFFCDE1F5) else Color(0xFF66819E),
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
        )
    }
}

private fun terminalStatusLabel(status: String): String = when (status) {
    "connected" -> "SSH 已连接"
    "awaiting_host_key" -> "等待确认主机指纹"
    "connecting" -> "正在连接"
    "host_key_changed" -> "主机指纹已变化"
    "closed" -> "终端已关闭"
    else -> "连接失败"
}

@Composable
private fun ServerHeader(
    profile: ServerRow,
    connecting: Boolean,
    connected: Boolean,
    onConnect: () -> Unit,
    trailing: @Composable () -> Unit,
) {
    val ext = LocalExtendedColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(if (connected) ext.emerald else ext.mutedText.copy(alpha = 0.35f)),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(profile.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${profile.username}@${profile.host}:${profile.port}",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = ext.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Button(
            onClick = onConnect,
            enabled = profile.credentialsConfigured && !connecting,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.heightIn(min = 38.dp),
        ) {
            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(2.dp))
            Text(if (connecting) "连接中" else "连接")
        }
        trailing()
    }
}
