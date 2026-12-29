@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.authenticatordesktop.mobile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

@Composable
private fun DialogActions(onClose: () -> Unit, enabled: Boolean = true, onSave: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = onClose) { Text("取消") }
        Button(onClick = onSave, enabled = enabled) { Text("保存") }
    }
}

@Composable
private fun SheetHeader(title: String, onClose: () -> Unit, saveEnabled: Boolean, onSave: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onClose) { Text("取消") }
        Spacer(Modifier.width(4.dp))
        Button(onClick = onSave, enabled = saveEnabled, shape = RoundedCornerShape(12.dp)) {
            Text("保存")
        }
    }
}

@Composable
fun AddAccountActionSheet(
    onClose: () -> Unit,
    onScanQr: () -> Unit,
    onManual: () -> Unit,
    onImportUri: () -> Unit,
) {
    val ext = LocalExtendedColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheetState,
        containerColor = ext.cardSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "添加验证码账号",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            AddActionTile(
                icon = Icons.Rounded.QrCodeScanner,
                title = "扫描二维码",
                subtitle = "支持标准 otpauth 与 Google Authenticator 迁移码",
                highlighted = true,
                onClick = { onClose(); onScanQr() },
            )
            AddActionTile(
                icon = Icons.Rounded.Edit,
                title = "手动录入密钥",
                subtitle = "输入服务商、账号、备注与 Base32/Hex 密钥",
                highlighted = false,
                onClick = { onClose(); onManual() },
            )
            AddActionTile(
                icon = Icons.Rounded.Link,
                title = "粘贴 otpauth URI",
                subtitle = "从剪贴板导入单条或批量迁移链接",
                highlighted = false,
                onClick = { onClose(); onImportUri() },
            )
        }
    }
}

@Composable
private fun AddActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    highlighted: Boolean,
    onClick: () -> Unit,
) {
    val ext = LocalExtendedColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (highlighted) ext.accentContainer else ext.mutedSurface,
        border = BorderStroke(1.dp, if (highlighted) ext.accent.copy(alpha = 0.35f) else ext.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (highlighted) ext.accent else ext.cardSurface,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (highlighted) MaterialTheme.colorScheme.onPrimary else ext.accent,
                    modifier = Modifier.padding(10.dp).size(22.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FilterSortSheet(
    title: String,
    showPinned: Boolean,
    onShowPinned: (Boolean) -> Unit,
    fields: List<Pair<String, String>>,
    selectedField: String,
    selectedDirection: MobileSortDirection,
    onApplySort: (String, MobileSortDirection) -> Unit,
    providers: List<ProviderFilterRow> = emptyList(),
    selectedProviderKey: String = "",
    otherProvidersOnly: Boolean = false,
    otherProviderCount: Int = 0,
    onProvider: (String) -> Unit = {},
    onOtherProviders: () -> Unit = {},
    onClose: () -> Unit,
) {
    val ext = LocalExtendedColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var field by remember(selectedField) { mutableStateOf(selectedField) }
    var direction by remember(selectedDirection) { mutableStateOf(selectedDirection) }

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheetState,
        containerColor = ext.cardSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Button(
                    onClick = { onApplySort(field, direction); onClose() },
                    shape = RoundedCornerShape(12.dp),
                ) { Text("应用") }
            }
            GeneratorToggle("显示置顶记录", showPinned, onShowPinned)
            if (providers.isNotEmpty() || otherProviderCount > 0) {
                HorizontalDivider(color = ext.cardBorder)
                Text("按服务商筛选", style = MaterialTheme.typography.labelLarge, color = ext.mutedText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    providers.forEach { provider ->
                        FilterChip(
                            selected = selectedProviderKey == provider.key,
                            onClick = { onProvider(provider.key) },
                            label = { Text("${provider.label} ${provider.count}") },
                        )
                    }
                    if (otherProviderCount > 0) {
                        FilterChip(
                            selected = otherProvidersOnly,
                            onClick = onOtherProviders,
                            label = { Text("其他服务商 $otherProviderCount") },
                        )
                    }
                }
            }
            HorizontalDivider(color = ext.cardBorder)
            Text("排序字段", style = MaterialTheme.typography.labelLarge, color = ext.mutedText)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                fields.forEach { (value, label) ->
                    FilterChip(
                        selected = field == value,
                        onClick = {
                            field = value
                            direction = if (value == "created") MobileSortDirection.DESCENDING else MobileSortDirection.ASCENDING
                        },
                        label = { Text(label) },
                    )
                }
            }
            Text("排序方向", style = MaterialTheme.typography.labelLarge, color = ext.mutedText)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MobileSortDirection.entries.forEach { option ->
                    val label = when (option) {
                        MobileSortDirection.ASCENDING -> if (field == "created") "最早优先" else "升序"
                        MobileSortDirection.DESCENDING -> if (field == "created") "最新优先" else "降序"
                    }
                    FilterChip(
                        selected = direction == option,
                        onClick = { direction = option },
                        label = { Text(label) },
                    )
                }
            }
        }
    }
}

@Composable
fun AccountEditorDialog(
    initial: JSONObject? = null,
    groups: List<GroupRow>,
    onClose: () -> Unit,
    onSave: (JSONObject) -> Unit,
) {
    val ext = LocalExtendedColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var issuer by remember(initial) { mutableStateOf(initial?.optString("issuer") ?: "") }
    var account by remember(initial) { mutableStateOf(initial?.optString("account") ?: "") }
    var secret by remember(initial) { mutableStateOf(initial?.optString("secret") ?: "") }
    var otpType by remember(initial) { mutableStateOf(initial?.optString("otp_type", "totp") ?: "totp") }
    var counter by remember(initial) { mutableStateOf((initial?.optInt("counter", 0) ?: 0).toString()) }
    var period by remember(initial) { mutableStateOf((initial?.optInt("period", 30) ?: 30).toString()) }
    var digits by remember(initial) { mutableStateOf((initial?.optInt("digits", 6) ?: 6).toString()) }
    var accountNotes by remember(initial) { mutableStateOf(initial?.optString("notes") ?: "") }
    var favorite by remember(initial) { mutableStateOf(initial?.optBoolean("favorite") ?: false) }
    var pinned by remember(initial) { mutableStateOf(initial?.optBoolean("pinned") ?: false) }
    var typeExpanded by remember { mutableStateOf(false) }
    val initialGroups = initial?.optJSONArray("group_ids")?.strings()?.toSet() ?: setOf("default")
    var selectedGroups by remember(initial) { mutableStateOf(initialGroups) }
    val labels = mapOf("totp" to "基于时间 (TOTP)", "hotp" to "基于计数器 (HOTP)", "steam" to "Steam 令牌", "battle" to "Battle.net")

    fun submit() {
        val result = JSONObject().apply {
            initial?.let { put("id", it.optString("id")); put("created_at", it.optString("created_at")) }
            put("issuer", issuer); put("account", account); put("secret", secret)
            put("otp_type", otpType); put("secret_encoding", initial?.optString("secret_encoding", "base32") ?: "base32")
            put("counter", counter.toLongOrNull() ?: 0L); put("period", period.toIntOrNull() ?: 30)
            put("digits", digits.toIntOrNull() ?: 6); put("algorithm", initial?.optString("algorithm", "SHA1") ?: "SHA1")
            put("favorite", favorite); put("pinned", pinned); put("notes", accountNotes)
            put("group_ids", JSONArray((selectedGroups + "default").toList()))
        }
        onSave(result)
    }

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheetState,
        containerColor = ext.cardSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
        ) {
            SheetHeader(
                title = if (initial == null) "新增验证码" else "编辑验证码",
                onClose = onClose,
                saveEnabled = secret.isNotBlank(),
                onSave = ::submit,
            )
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { OutlinedTextField(issuer, { issuer = it }, label = { Text("服务商") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(account, { account = it }, label = { Text("账号") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(accountNotes, { accountNotes = it.take(1000) }, label = { Text("备注（选填）") }, minLines = 2, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(secret, { secret = it }, label = { Text("密钥 *") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) }
                item {
                    ExposedDropdownMenuBox(expanded = typeExpanded, onExpandedChange = { typeExpanded = !typeExpanded }) {
                        OutlinedTextField(
                            labels[otpType].orEmpty(), {}, readOnly = true,
                            label = { Text("验证码类型") },
                            shape = RoundedCornerShape(14.dp),
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(typeExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                        )
                        ExposedDropdownMenu(expanded = typeExpanded, onDismissRequest = { typeExpanded = false }) {
                            labels.forEach { (value, label) ->
                                DropdownMenuItem(text = { Text(label) }, onClick = { otpType = value; typeExpanded = false })
                            }
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        if (otpType == "hotp") {
                            OutlinedTextField(counter, { counter = it.filter(Char::isDigit) }, label = { Text("计数器") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
                        } else {
                            OutlinedTextField(period, { period = it.filter(Char::isDigit) }, label = { Text("周期（秒）") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(digits, { digits = it.filter(Char::isDigit) }, label = { Text("位数") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
                    }
                }
                item { GeneratorToggle("收藏", favorite) { favorite = it } }
                item { GeneratorToggle("置顶", pinned) { pinned = it } }
                item { Text("分组", style = MaterialTheme.typography.labelLarge, color = ext.mutedText) }
                groupChoices(groups, "default", selectedGroups) { selectedGroups = it }
                item { Spacer(Modifier.height(8.dp)) }
            }
        }
    }
}

@Composable
fun PasswordEditorDialog(
    initial: JSONObject? = null,
    groups: List<GroupRow>,
    generatedPassword: ((JSONObject, (String) -> Unit) -> Unit),
    onClose: () -> Unit,
    onSave: (JSONObject) -> Unit,
) {
    val ext = LocalExtendedColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(initial) { mutableStateOf(initial?.optString("name") ?: "") }
    var username by remember(initial) { mutableStateOf(initial?.optString("username") ?: "") }
    var password by remember(initial) { mutableStateOf(initial?.optString("password") ?: "") }
    var url by remember(initial) { mutableStateOf(initial?.optString("url") ?: "") }
    var notes by remember(initial) { mutableStateOf(initial?.optString("notes") ?: "") }
    var pinned by remember(initial) { mutableStateOf(initial?.optBoolean("pinned") ?: false) }
    var favorite by remember(initial) { mutableStateOf(initial?.optBoolean("favorite") ?: false) }
    var reveal by remember { mutableStateOf(false) }
    var generatorExpanded by remember { mutableStateOf(false) }
    var generatorLength by remember { mutableStateOf("20") }
    var useLowercase by remember { mutableStateOf(true) }
    var useUppercase by remember { mutableStateOf(true) }
    var useDigits by remember { mutableStateOf(true) }
    var useSymbols by remember { mutableStateOf(true) }
    var excludeAmbiguous by remember { mutableStateOf(true) }
    var selectedGroups by remember(initial) {
        mutableStateOf(initial?.optJSONArray("group_ids")?.strings()?.toSet() ?: setOf("password-default"))
    }

    fun submit() {
        onSave(
            JSONObject().apply {
                put("name", name); put("username", username); put("password", password); put("url", url)
                put("notes", notes); put("favorite", favorite); put("pinned", pinned)
                put("group_ids", JSONArray((selectedGroups + "password-default").toList()))
            },
        )
    }

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheetState,
        containerColor = ext.cardSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
        ) {
            SheetHeader(
                title = if (initial == null) "新增密码" else "编辑密码",
                onClose = onClose,
                saveEnabled = username.isNotBlank() && password.isNotBlank(),
                onSave = ::submit,
            )
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 580.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { OutlinedTextField(name, { name = it }, label = { Text("名称/服务（选填）") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(username, { username = it }, label = { Text("用户名 *") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) }
                item {
                    OutlinedTextField(
                        password, { password = it }, label = { Text("密码 *") }, singleLine = true, shape = RoundedCornerShape(14.dp),
                        visualTransformation = if (reveal) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = { TextButton(onClick = { reveal = !reveal }) { Text(if (reveal) "隐藏" else "显示") } },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = generatorExpanded, onClick = { generatorExpanded = !generatorExpanded }, label = { Text("安全密码生成器") })
                    }
                }
                if (generatorExpanded) {
                    item { OutlinedTextField(generatorLength, { generatorLength = it.filter(Char::isDigit) }, label = { Text("长度（8-128）") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) }
                    item { GeneratorToggle("小写字母", useLowercase) { useLowercase = it } }
                    item { GeneratorToggle("大写字母", useUppercase) { useUppercase = it } }
                    item { GeneratorToggle("数字", useDigits) { useDigits = it } }
                    item { GeneratorToggle("符号", useSymbols) { useSymbols = it } }
                    item { GeneratorToggle("排除易混淆字符", excludeAmbiguous) { excludeAmbiguous = it } }
                    item {
                        Button(
                            enabled = (generatorLength.toIntOrNull() ?: 0) in 8..128 && (useLowercase || useUppercase || useDigits || useSymbols),
                            onClick = {
                                val options = JSONObject()
                                    .put("length", generatorLength.toIntOrNull() ?: 20)
                                    .put("lowercase", useLowercase)
                                    .put("uppercase", useUppercase)
                                    .put("digits", useDigits)
                                    .put("symbols", useSymbols)
                                    .put("exclude_ambiguous", excludeAmbiguous)
                                generatedPassword(options) { password = it; reveal = true }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("生成并填入") }
                    }
                }
                item { OutlinedTextField(url, { url = it }, label = { Text("网址") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(notes, { notes = it }, label = { Text("备注") }, minLines = 3, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) }
                item { GeneratorToggle("收藏", favorite) { favorite = it } }
                item { GeneratorToggle("置顶", pinned) { pinned = it } }
                item { Text("分组", style = MaterialTheme.typography.labelLarge, color = ext.mutedText) }
                groupChoices(groups, "password-default", selectedGroups) { selectedGroups = it }
                item { Spacer(Modifier.height(8.dp)) }
            }
        }
    }
}

@Composable
fun ServerEditorDialog(
    initial: JSONObject? = null,
    onPickPrivateKey: ((String) -> Unit) -> Unit,
    onClose: () -> Unit,
    onSave: (JSONObject) -> Unit,
) {
    val ext = LocalExtendedColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(initial) { mutableStateOf(initial?.optString("name") ?: "") }
    var host by remember(initial) { mutableStateOf(initial?.optString("host") ?: "") }
    var port by remember(initial) { mutableStateOf((initial?.optInt("port", 22) ?: 22).toString()) }
    var username by remember(initial) { mutableStateOf(initial?.optString("username") ?: "") }
    var authKind by remember(initial) { mutableStateOf(initial?.optString("auth_kind", "password") ?: "password") }
    var password by remember { mutableStateOf("") }
    var privateKey by remember { mutableStateOf("") }
    var privateKeyPassphrase by remember { mutableStateOf("") }
    var notes by remember(initial) { mutableStateOf(initial?.optString("notes") ?: "") }
    var replaceCredentials by remember(initial) { mutableStateOf(initial == null) }
    var authExpanded by remember { mutableStateOf(false) }
    val needsCredentials = initial == null || replaceCredentials
    val credentialsValid = when (authKind) {
        "private_key" -> privateKey.isNotBlank()
        else -> password.isNotBlank()
    }
    val canSave = name.trim().isNotBlank() && host.trim().isNotBlank() && username.trim().isNotBlank() &&
        (port.toIntOrNull() ?: 0) in 1..65_535 && (!needsCredentials || credentialsValid)

    fun submit() {
        onSave(
            JSONObject().apply {
                initial?.let { put("id", it.optString("id")) }
                put("name", name)
                put("host", host)
                put("port", port.toIntOrNull() ?: 22)
                put("username", username)
                put("auth_kind", authKind)
                put("password", password)
                put("private_key", privateKey)
                put("private_key_passphrase", privateKeyPassphrase)
                put("notes", notes)
                put("replace_credentials", replaceCredentials)
            },
        )
    }

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheetState,
        containerColor = ext.cardSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
        ) {
            SheetHeader(
                title = if (initial == null) "新增服务器" else "编辑服务器",
                onClose = onClose,
                saveEnabled = canSave,
                onSave = ::submit,
            )
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 580.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { OutlinedTextField(name, { name = it }, label = { Text("名称 *") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(host, { host = it }, label = { Text("IP 或域名 *") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(2.2f))
                        OutlinedTextField(port, { port = it.filter(Char::isDigit) }, label = { Text("端口") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
                    }
                }
                item { OutlinedTextField(username, { username = it }, label = { Text("用户名 *") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) }
                if (initial != null) item {
                    GeneratorToggle("更新认证资料", replaceCredentials) { enabled ->
                        replaceCredentials = enabled
                        if (enabled) {
                            password = ""
                            privateKey = ""
                            privateKeyPassphrase = ""
                        }
                    }
                }
                item {
                    ExposedDropdownMenuBox(
                        expanded = authExpanded,
                        onExpandedChange = { if (needsCredentials) authExpanded = !authExpanded },
                    ) {
                        OutlinedTextField(
                            value = if (authKind == "private_key") "私钥" else "密码",
                            onValueChange = {},
                            label = { Text("认证方式") },
                            readOnly = true,
                            enabled = needsCredentials,
                            shape = RoundedCornerShape(14.dp),
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(authExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                        )
                        ExposedDropdownMenu(expanded = authExpanded, onDismissRequest = { authExpanded = false }) {
                            DropdownMenuItem(text = { Text("密码") }, onClick = { authKind = "password"; authExpanded = false })
                            DropdownMenuItem(text = { Text("私钥") }, onClick = { authKind = "private_key"; authExpanded = false })
                        }
                    }
                }
                if (needsCredentials && authKind == "password") item {
                    OutlinedTextField(
                        password,
                        { password = it },
                        label = { Text("SSH 密码 *") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (needsCredentials && authKind == "private_key") {
                    item {
                        OutlinedButton(onClick = { onPickPrivateKey { privateKey = it } }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(if (privateKey.isBlank()) "导入私钥文件" else "已选择私钥文件")
                        }
                    }
                    item {
                        OutlinedTextField(
                            privateKeyPassphrase,
                            { privateKeyPassphrase = it },
                            label = { Text("私钥口令（如有）") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                item { OutlinedTextField(notes, { notes = it }, label = { Text("备注") }, minLines = 3, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) }
                item { Spacer(Modifier.height(8.dp)) }
            }
        }
    }
}

@Composable
private fun GeneratorToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun MasterPasswordDialog(
    title: String,
    requireCurrent: Boolean,
    onClose: (() -> Unit)?,
    onSubmit: (String, String) -> Unit,
) {
    val ext = LocalExtendedColors.current
    var current by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { onClose?.invoke() },
        shape = RoundedCornerShape(22.dp),
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (requireCurrent) OutlinedTextField(current, { current = it }, label = { Text("当前主密码") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, shape = RoundedCornerShape(12.dp))
                OutlinedTextField(password, { password = it }, label = { Text(if (requireCurrent) "新主密码" else "主密码") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, shape = RoundedCornerShape(12.dp))
                if (!requireCurrent || title.contains("创建")) {
                    OutlinedTextField(confirmation, { confirmation = it }, label = { Text("确认主密码") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, shape = RoundedCornerShape(12.dp))
                }
                Text("至少 8 个字符。忘记主密码且设备凭据失效后，数据无法恢复。", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
            }
        },
        confirmButton = {
            Button(
                enabled = password.length >= 8 && (confirmation.isEmpty() || confirmation == password),
                onClick = { onSubmit(current, password) },
            ) { Text("确认") }
        },
        dismissButton = { onClose?.let { TextButton(onClick = it) { Text("取消") } } },
    )
}

@Composable
fun UriImportDialog(onClose: () -> Unit, onImport: (String) -> Unit) {
    var uri by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onClose,
        shape = RoundedCornerShape(22.dp),
        title = { Text("导入 otpauth URI", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("粘贴标准 otpauth:// URI 或 Google Authenticator 迁移 URI。", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = uri,
                    onValueChange = { uri = it },
                    label = { Text("URI") },
                    minLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onImport(uri.trim()) }, enabled = uri.trim().isNotBlank()) { Text("导入") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("取消") } },
    )
}

@Composable
fun GroupAssignmentDialog(
    title: String,
    groups: List<GroupRow>,
    memberships: List<List<String>>,
    defaultId: String,
    onClose: () -> Unit,
    onSave: (Map<String, Boolean>) -> Unit,
) {
    var changes by remember { mutableStateOf(emptyMap<String, Boolean>()) }
    AlertDialog(
        onDismissRequest = onClose,
        shape = RoundedCornerShape(22.dp),
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn {
                items(groups, key = { it.id }) { group ->
                    val count = memberships.count { group.id in it }
                    val state = when {
                        group.id == defaultId -> ToggleableState.On
                        group.id in changes -> ToggleableState(changes.getValue(group.id))
                        count == 0 -> ToggleableState.Off
                        count == memberships.size -> ToggleableState.On
                        else -> ToggleableState.Indeterminate
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = group.id != defaultId) {
                                changes = if (state == ToggleableState.Off && count in 1 until memberships.size) {
                                    changes - group.id
                                } else changes + (group.id to (state != ToggleableState.On))
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TriStateCheckbox(
                            state = state,
                            enabled = group.id != defaultId,
                            onClick = {
                                changes = if (state == ToggleableState.Off && count in 1 until memberships.size) {
                                    changes - group.id
                                } else changes + (group.id to (state != ToggleableState.On))
                            },
                        )
                        Text(group.name)
                    }
                }
            }
        },
        confirmButton = { DialogActions(onClose) { onSave(changes) } },
    )
}

private fun androidx.compose.foundation.lazy.LazyListScope.groupChoices(
    groups: List<GroupRow>, defaultId: String, selected: Set<String>, update: (Set<String>) -> Unit,
) {
    items(groups, key = { it.id }) { group ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = group.id == defaultId || group.id in selected,
                enabled = group.id != defaultId,
                onCheckedChange = { update(if (it) selected + group.id else selected - group.id) },
            )
            Text(group.name)
        }
    }
}
