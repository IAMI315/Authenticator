@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class,
)

package com.authenticatordesktop.mobile

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

private enum class MobileModule(val label: String, val icon: ImageVector) {
    OTP("验证码", Icons.Rounded.Key),
    PASSWORDS("密码本", Icons.Rounded.Password),
    SERVERS("服务器", Icons.Rounded.Computer),
    SETTINGS("设置", Icons.Rounded.Settings),
}

@Composable
fun AuthenticatorMobileApp(viewModel: AppViewModel) {
    val ext = LocalExtendedColors.current
    val state by viewModel.state.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var module by remember { mutableStateOf(MobileModule.OTP) }
    var copiedTag by remember { mutableStateOf<String?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var accountEditor by remember { mutableStateOf<JSONObject?>(null) }
    var showNewAccount by remember { mutableStateOf(false) }
    var passwordEditor by remember { mutableStateOf<JSONObject?>(null) }
    var showNewPassword by remember { mutableStateOf(false) }
    var serverEditor by remember { mutableStateOf<JSONObject?>(null) }
    var showNewServer by remember { mutableStateOf(false) }
    var deleteServer by remember { mutableStateOf<ServerRow?>(null) }
    var privateKeyReceiver by remember { mutableStateOf<((String) -> Unit)?>(null) }
    var assignmentAccount by remember { mutableStateOf<AccountRow?>(null) }
    var assignmentPassword by remember { mutableStateOf<PasswordRow?>(null) }
    var changeMasterPassword by remember { mutableStateOf(false) }
    var showScanner by remember { mutableStateOf(false) }
    var showUriImport by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<String?>(null) }
    var importSummary by remember { mutableStateOf<String?>(null) }
    var pendingExport by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var accountUri by remember { mutableStateOf<String?>(null) }
    var revealedPassword by remember { mutableStateOf<Pair<String, String>?>(null) }
    var deleteAccountId by remember { mutableStateOf<String?>(null) }
    var deletePasswordId by remember { mutableStateOf<String?>(null) }
    var assignSelectedAccounts by remember { mutableStateOf(false) }
    var assignSelectedPasswords by remember { mutableStateOf(false) }
    var deleteSelectedAccounts by remember { mutableStateOf(false) }
    var deleteSelectedPasswords by remember { mutableStateOf(false) }
    var confirmPlainExport by remember { mutableStateOf(false) }
    var confirmGoogleExport by remember { mutableStateOf(false) }
    var selectedExportDialog by remember { mutableStateOf(false) }
    var exportAccountIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var googleExport by remember { mutableStateOf<JSONObject?>(null) }

    LaunchedEffect(module) {
        viewModel.setOtpTabActive(module == MobileModule.OTP)
    }

    LaunchedEffect(copiedTag) {
        if (copiedTag != null) {
            delay(1_400)
            copiedTag = null
        }
    }

    fun notify(message: String) {
        scope.launch { snackbar.showSnackbar(message) }
    }

    fun copy(label: String, value: String, tag: String? = null) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (tag != null) {
            copiedTag = tag
        } else {
            notify("已复制$label")
        }
    }

    val openDocument = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val content = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }
                if (content.isNullOrBlank()) notify("文件为空或无法读取")
                else viewModel.importBackup(content, "") { required -> if (required) pendingImport = content }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                notify("读取备份失败，请检查文件和访问权限")
            }
        }
    }

    val createDocument = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val pending = pendingExport
        pendingExport = null
        if (uri == null) return@rememberLauncherForActivityResult
        if (pending == null) {
            notify("导出已中断，请重新选择备份")
            return@rememberLauncherForActivityResult
        }
        val (content, count) = pending
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val stream = context.contentResolver.openOutputStream(uri, "w") ?: error("无法写入文件")
                    stream.bufferedWriter(Charsets.UTF_8).use { it.write(content) }
                }
                notify(if (count > 0) "已导出 $count 个验证码账号" else "完整备份已导出")
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                notify("备份写入失败，请检查存储空间和文件权限后重试")
            }
        }
    }

    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) showScanner = true else notify("需要相机权限才能扫码")
    }

    val openPrivateKey = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val receiver = privateKeyReceiver
        privateKeyReceiver = null
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val content = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }
                if (content.isNullOrBlank()) notify("无法读取私钥文件")
                else if (content.toByteArray(Charsets.UTF_8).size > 65_536) notify("私钥文件不能超过 64 KB")
                else receiver?.invoke(content)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                notify("无法读取私钥文件")
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is AppEvent.Error -> snackbar.showSnackbar(event.value)
                is AppEvent.Message -> snackbar.showSnackbar(event.value)
                is AppEvent.ImportSummary -> importSummary = event.value
            }
        }
    }

    importSummary?.let { summary ->
        AlertDialog(
            onDismissRequest = { importSummary = null },
            shape = RoundedCornerShape(22.dp),
            title = { Text("导入结果", fontWeight = FontWeight.Bold) },
            text = { Text(summary) },
            confirmButton = { Button(onClick = { importSummary = null }) { Text("完成") } },
        )
    }

    BackHandler(
        enabled = state.selectedAccountIds.isNotEmpty() || state.selectedPasswordIds.isNotEmpty(),
        onBack = viewModel::clearSelections,
    )

    when {
        state.loading -> LoadingScreen()
        state.setupRequired -> SecurityScreen("创建主密码", "首次使用需要创建本地保险库", true) { viewModel.initialize(it) }
        state.locked -> SecurityScreen("保险库已锁定", "输入主密码以查看验证码和密码", false) { viewModel.unlock(it) }
        else -> {
            Scaffold(
                containerColor = ext.canvas,
                snackbarHost = { SnackbarHost(snackbar) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = ext.topBarBg),
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AppIcon(Modifier.size(36.dp))
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("验证器", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Box(Modifier.size(6.dp).clip(CircleShape).background(ext.emerald))
                                        Text("已加密", style = MaterialTheme.typography.labelSmall, color = ext.emerald, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        },
                        actions = {
                            IconButton(onClick = { viewModel.cycleThemeMode() }) {
                                Icon(
                                    when (themeMode) {
                                        AppThemeMode.DARK -> Icons.Rounded.DarkMode
                                        AppThemeMode.LIGHT -> Icons.Rounded.LightMode
                                        AppThemeMode.SYSTEM -> Icons.Rounded.SettingsBrightness
                                    },
                                    contentDescription = "切换主题",
                                )
                            }
                            IconButton(onClick = { viewModel.lock() }) {
                                Icon(Icons.Rounded.Lock, "锁定保险库")
                            }
                        },
                    )
                },
                bottomBar = {
                    val accounts = state.selectedAccountIds.isNotEmpty()
                    if (accounts || state.selectedPasswordIds.isNotEmpty()) {
                        SelectionActionBar(
                            count = if (accounts) state.selectedAccountIds.size else state.selectedPasswordIds.size,
                            total = if (accounts) state.snapshot.accounts.size else state.snapshot.passwords.size,
                            clear = viewModel::clearSelections,
                            selectAll = { if (accounts) viewModel.selectAllAccounts() else viewModel.selectAllPasswords() },
                            favorite = { if (accounts) viewModel.setSelectedAccountsFavorite(it) else viewModel.setSelectedPasswordsFavorite(it) },
                            pin = { if (accounts) viewModel.setSelectedAccountsPinned(it) else viewModel.setSelectedPasswordsPinned(it) },
                            group = { if (accounts) assignSelectedAccounts = true else assignSelectedPasswords = true },
                            delete = { if (accounts) deleteSelectedAccounts = true else deleteSelectedPasswords = true },
                            export = if (accounts) ({ selectedExportDialog = true }) else null,
                        )
                    } else {
                        NavigationBar(
                            containerColor = ext.navBarBg,
                            tonalElevation = 0.dp,
                            modifier = Modifier.navigationBarsPadding(),
                        ) {
                            MobileModule.entries.forEach { item ->
                                NavigationBarItem(
                                    selected = module == item,
                                    onClick = { viewModel.clearSelections(); module = item },
                                    icon = { Icon(item.icon, item.label) },
                                    label = { Text(item.label, fontWeight = if (module == item) FontWeight.SemiBold else FontWeight.Normal) },
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (state.selectedAccountIds.isNotEmpty() || state.selectedPasswordIds.isNotEmpty()) Unit
                    else when (module) {
                        MobileModule.OTP -> ExtendedFloatingActionButton(
                            onClick = { showAddSheet = true },
                            shape = RoundedCornerShape(18.dp),
                            containerColor = ext.accentContainer,
                            contentColor = ext.accent,
                            icon = { Icon(Icons.Rounded.QrCodeScanner, null) },
                            text = { Text("添加", fontWeight = FontWeight.SemiBold) },
                        )
                        MobileModule.PASSWORDS -> ExtendedFloatingActionButton(
                            onClick = { showNewPassword = true },
                            shape = RoundedCornerShape(18.dp),
                            containerColor = ext.purple,
                            contentColor = Color.White,
                            icon = { Icon(Icons.Rounded.Add, null) },
                            text = { Text("新增密码", fontWeight = FontWeight.SemiBold) },
                        )
                        MobileModule.SERVERS -> Unit
                        MobileModule.SETTINGS -> Unit
                    }
                },
            ) { padding ->
                Box(Modifier.fillMaxSize().padding(padding)) {
                    Crossfade(
                        targetState = module,
                        animationSpec = tween(durationMillis = 160),
                        label = "module-crossfade",
                    ) { currentModule ->
                        when (currentModule) {
                            MobileModule.OTP -> OtpScreen(
                                state = state,
                                dynamicFlow = viewModel.otpDynamicValues,
                                viewModel = viewModel,
                                copiedTag = copiedTag,
                                onOpenFilterSort = { showFilterSheet = true },
                                copy = ::copy,
                                edit = { row -> viewModel.getAccount(row.id) { accountEditor = it } },
                                showUri = { row -> viewModel.exportAccountUri(row.id) { accountUri = it } },
                                assign = { assignmentAccount = it },
                                requestDelete = { deleteAccountId = it.id },
                            )
                            MobileModule.PASSWORDS -> PasswordScreen(
                                state = state,
                                viewModel = viewModel,
                                copiedTag = copiedTag,
                                onOpenFilterSort = { showFilterSheet = true },
                                copy = ::copy,
                                edit = { row -> viewModel.getPassword(row.id) { passwordEditor = it } },
                                assign = { assignmentPassword = it },
                                reveal = { row -> viewModel.getPassword(row.id) { revealedPassword = row.title to it.optString("password") } },
                                requestDelete = { deletePasswordId = it.id },
                            )
                            MobileModule.SERVERS -> ServerScreen(
                                state = state,
                                viewModel = viewModel,
                                onCreate = { showNewServer = true },
                                onEdit = { row -> viewModel.getServer(row.id) { serverEditor = it } },
                                onDelete = { deleteServer = it },
                            )
                            MobileModule.SETTINGS -> SettingsScreen(
                                themeMode = themeMode,
                                onThemeMode = viewModel::setThemeMode,
                                autoLock = viewModel.autoLockMinutes(),
                                onAutoLock = viewModel::setAutoLockMinutes,
                                accountSort = state.accountSort,
                                passwordSort = state.passwordSort,
                                onAccountSort = viewModel::setAccountSort,
                                onPasswordSort = viewModel::setPasswordSort,
                                onChangePassword = { changeMasterPassword = true },
                                onImport = { openDocument.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) },
                                onImportUri = { showUriImport = true },
                                onGoogleExport = { confirmGoogleExport = true },
                                onExport = { encrypted ->
                                    if (!encrypted) {
                                        exportAccountIds = emptySet()
                                        confirmPlainExport = true
                                    } else {
                                        viewModel.exportBackup(true, emptySet()) { content ->
                                            pendingExport = content to 0
                                            createDocument.launch("authenticator-backup.authbak")
                                        }
                                    }
                                },
                                groups = state.snapshot.groups,
                                passwordGroups = state.snapshot.passwordGroups,
                                viewModel = viewModel,
                            )
                        }
                    }
                    if (state.privacyShield) PrivacyShield()
                }
            }
        }
    }

    if (showAddSheet) {
        AddAccountActionSheet(
            onClose = { showAddSheet = false },
            onScanQr = { cameraPermission.launch(Manifest.permission.CAMERA) },
            onManual = { showNewAccount = true },
            onImportUri = { showUriImport = true },
        )
    }
    if (showFilterSheet) {
        if (module == MobileModule.OTP) {
            FilterSortSheet(
                title = "筛选与排序",
                showPinned = state.accountShowPinned,
                onShowPinned = viewModel::setAccountShowPinned,
                fields = AccountSortField.entries.map { it.value to it.label },
                selectedField = state.accountSort.sortField.value,
                selectedDirection = state.accountSort.direction,
                onApplySort = { f, d -> viewModel.setAccountSort(AccountSortPreference(AccountSortField.fromValue(f), d)) },
                providers = state.snapshot.accountProviders,
                selectedProviderKey = state.accountProviderKey,
                otherProvidersOnly = state.accountOtherProvidersOnly,
                otherProviderCount = state.snapshot.otherProviderCount,
                onProvider = viewModel::setAccountProvider,
                onOtherProviders = viewModel::setOtherAccountProvidersOnly,
                onClose = { showFilterSheet = false },
            )
        } else {
            FilterSortSheet(
                title = "密码筛选与排序",
                showPinned = state.passwordShowPinned,
                onShowPinned = viewModel::setPasswordShowPinned,
                fields = PasswordSortField.entries.map { it.value to it.label },
                selectedField = state.passwordSort.sortField.value,
                selectedDirection = state.passwordSort.direction,
                onApplySort = { f, d -> viewModel.setPasswordSort(PasswordSortPreference(PasswordSortField.fromValue(f), d)) },
                onClose = { showFilterSheet = false },
            )
        }
    }
    if (showScanner) QrScannerScreen(
        onDecoded = { value ->
            showScanner = false
            viewModel.processQrPayload(value) { parsed ->
                if (parsed != null) {
                    accountEditor = parsed
                    showNewAccount = true
                }
            }
        },
        onClose = { showScanner = false },
    )
    if (showUriImport) UriImportDialog(
        onClose = { showUriImport = false },
        onImport = { uri ->
            showUriImport = false
            viewModel.processQrPayload(uri) { parsed ->
                if (parsed != null) {
                    accountEditor = parsed
                    showNewAccount = true
                }
            }
        },
    )
    if (showNewAccount || accountEditor != null) AccountEditorDialog(
        initial = accountEditor,
        groups = state.snapshot.groups,
        onClose = { showNewAccount = false; accountEditor = null },
        onSave = { data ->
            if (showNewAccount) viewModel.createAccount(data) else viewModel.updateAccount(data)
            showNewAccount = false; accountEditor = null
        },
    )
    if (showNewPassword || passwordEditor != null) PasswordEditorDialog(
        initial = passwordEditor,
        groups = state.snapshot.passwordGroups,
        generatedPassword = viewModel::generatePassword,
        onClose = { showNewPassword = false; passwordEditor = null },
        onSave = { data ->
            val id = passwordEditor?.optString("id").orEmpty()
            if (id.isBlank()) viewModel.createPassword(data) else viewModel.updatePassword(id, data)
            showNewPassword = false; passwordEditor = null
        },
    )
    if (showNewServer || serverEditor != null) ServerEditorDialog(
        initial = serverEditor,
        onPickPrivateKey = { receiver ->
            privateKeyReceiver = receiver
            openPrivateKey.launch(arrayOf("application/octet-stream", "text/plain", "application/x-pem-file", "*/*"))
        },
        onClose = {
            privateKeyReceiver = null
            showNewServer = false
            serverEditor = null
        },
        onSave = { data ->
            if (data.optString("id").isBlank()) viewModel.createServer(data) else viewModel.updateServer(data)
            privateKeyReceiver = null
            showNewServer = false
            serverEditor = null
        },
    )
    assignmentAccount?.let { item ->
        GroupAssignmentDialog("调整账号分组", state.snapshot.groups, listOf(item.groupIds), "default", { assignmentAccount = null }) {
            viewModel.assignAccountGroups(item.id, it); assignmentAccount = null
        }
    }
    assignmentPassword?.let { item ->
        GroupAssignmentDialog("调整密码分组", state.snapshot.passwordGroups, listOf(item.groupIds), "password-default", { assignmentPassword = null }) {
            viewModel.assignPasswordGroups(item.id, it); assignmentPassword = null
        }
    }
    if (assignSelectedAccounts) {
        val selected = state.snapshot.accounts.filter { it.id in state.selectedAccountIds }
        GroupAssignmentDialog("批量调整账号分组", state.snapshot.groups, selected.map { it.groupIds }, "default", { assignSelectedAccounts = false }) {
            viewModel.assignSelectedAccountGroups(it); assignSelectedAccounts = false
        }
    }
    if (assignSelectedPasswords) {
        val selected = state.snapshot.passwords.filter { it.id in state.selectedPasswordIds }
        GroupAssignmentDialog("批量调整密码分组", state.snapshot.passwordGroups, selected.map { it.groupIds }, "password-default", { assignSelectedPasswords = false }) {
            viewModel.assignSelectedPasswordGroups(it); assignSelectedPasswords = false
        }
    }
    if (changeMasterPassword) MasterPasswordDialog("修改主密码", true, { changeMasterPassword = false }) { current, next ->
        viewModel.changeMasterPassword(current, next); changeMasterPassword = false
    }
    pendingImport?.let { content ->
        PasswordInputDialog("输入备份主密码", { pendingImport = null }) { password ->
            viewModel.importBackup(content, password) { required -> if (!required) pendingImport = null }
        }
    }
    revealedPassword?.let { (title, password) ->
        SecretDialog(title, password, { revealedPassword = null }) { copy("密码", password) }
    }
    accountUri?.let { uri ->
        SecretDialog("otpauth URI", uri, { accountUri = null }) { copy("URI", uri) }
    }
    deleteAccountId?.let { id ->
        ConfirmDialog("删除验证码账号？", "此操作会从本机保险库永久删除该账号。", { deleteAccountId = null }) {
            viewModel.deleteAccount(id); deleteAccountId = null
        }
    }
    deletePasswordId?.let { id ->
        ConfirmDialog("删除密码记录？", "此操作会从本机保险库永久删除该密码记录。", { deletePasswordId = null }) {
            viewModel.deletePassword(id); deletePasswordId = null
        }
    }
    deleteServer?.let { profile ->
        ConfirmDialog(
            "删除服务器？",
            "将删除“${profile.name}”及其中保存的认证资料，并断开相关 SSH 终端。",
            { deleteServer = null },
        ) {
            viewModel.deleteServer(profile.id)
            deleteServer = null
        }
    }
    if (deleteSelectedAccounts) {
        ConfirmDialog("删除所选账号？", "将永久删除所选 ${state.selectedAccountIds.size} 个账号。", { deleteSelectedAccounts = false }) {
            viewModel.deleteSelectedAccounts(); deleteSelectedAccounts = false
        }
    }
    if (deleteSelectedPasswords) {
        ConfirmDialog("删除所选密码？", "将永久删除所选 ${state.selectedPasswordIds.size} 条密码记录。", { deleteSelectedPasswords = false }) {
            viewModel.deleteSelectedPasswords(); deleteSelectedPasswords = false
        }
    }
    if (selectedExportDialog && state.selectedAccountIds.isNotEmpty()) SelectedAccountExportDialog(
        count = state.selectedAccountIds.size,
        onClose = { selectedExportDialog = false },
        onEncrypted = {
            selectedExportDialog = false
            val ids = state.selectedAccountIds
            viewModel.exportBackup(true, ids) { content ->
                pendingExport = content to ids.size
                createDocument.launch("authenticator-selected-accounts.authbak")
            }
        },
        onPlain = {
            selectedExportDialog = false
            exportAccountIds = state.selectedAccountIds
            confirmPlainExport = true
        },
        onGoogle = {
            selectedExportDialog = false
            viewModel.exportGoogleAuthenticator(state.selectedAccountIds) { googleExport = it }
        },
    )
    if (confirmPlainExport) {
        ConfirmDialog("导出明文 JSON？", "文件会直接包含验证码密钥和密码，请只保存到可信位置。", { confirmPlainExport = false }, confirmLabel = "继续导出") {
            confirmPlainExport = false
            val ids = exportAccountIds
            viewModel.exportBackup(false, ids) { content ->
                pendingExport = content to ids.size
                createDocument.launch("authenticator-backup.json")
            }
            exportAccountIds = emptySet()
        }
    }
    if (confirmGoogleExport) {
        ConfirmDialog(
            "生成 Google 导入二维码？",
            "二维码会直接包含验证码账号密钥，请确保周围没有他人，并只使用可信设备扫描。",
            { confirmGoogleExport = false },
            confirmLabel = "生成二维码",
        ) {
            confirmGoogleExport = false
            viewModel.exportGoogleAuthenticator { googleExport = it }
        }
    }
    googleExport?.let { export ->
        GoogleAuthenticatorExportDialog(export, onClose = { googleExport = null })
    }
}

@Composable
private fun LoadingScreen() {
    val ext = LocalExtendedColors.current
    Box(Modifier.fillMaxSize().background(ext.canvas), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            AppIcon(Modifier.size(64.dp))
            Text("验证器", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("正在加载本地加密保险库...", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
            CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.8.dp, color = ext.accent)
        }
    }
}

@Composable
private fun PrivacyShield() {
    val ext = LocalExtendedColors.current
    Box(
        Modifier.fillMaxSize().background(ext.canvas).semantics { contentDescription = "敏感内容已隐藏" },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AppIcon(Modifier.size(56.dp))
            Text("验证器", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("敏感内容已隐藏", color = ext.mutedText)
        }
    }
}

@Composable
private fun SecurityScreen(title: String, subtitle: String, confirm: Boolean, submit: (String) -> Unit) {
    val ext = LocalExtendedColors.current
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    Box(Modifier.fillMaxSize().background(ext.canvas).padding(24.dp), contentAlignment = Alignment.Center) {
        Card(
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = ext.cardSurface),
            border = BorderStroke(1.dp, ext.cardBorder),
        ) {
            Column(Modifier.padding(26.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                AppIcon(Modifier.size(68.dp))
                Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(subtitle, color = ext.mutedText, style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    password, { password = it }, label = { Text("主密码") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true, shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (confirm) OutlinedTextField(
                    confirmation, { confirmation = it }, label = { Text("确认主密码") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true, shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = { submit(password) },
                    enabled = password.length >= 8 && (!confirm || password == confirmation),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    Text(if (confirm) "创建保险库" else "解锁", fontWeight = FontWeight.SemiBold)
                }
                Text("数据只保存在本机并经过加密", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
            }
        }
    }
}

@Composable
private fun PillSearchBar(
    value: String,
    placeholder: String,
    onChange: (String) -> Unit,
    hasActiveFilter: Boolean,
    onOpenFilterSort: () -> Unit,
) {
    val ext = LocalExtendedColors.current
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(28.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = ext.cardSurface,
            unfocusedContainerColor = ext.cardSurface,
            unfocusedBorderColor = ext.cardBorder,
            focusedBorderColor = ext.accent,
        ),
        leadingIcon = { Icon(Icons.Rounded.Search, null, tint = ext.mutedText) },
        placeholder = { Text(placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis, color = ext.mutedText) },
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 4.dp)) {
                if (value.isNotEmpty()) {
                    IconButton(onClick = { onChange("") }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.Clear, "清除搜索", tint = ext.mutedText, modifier = Modifier.size(18.dp))
                    }
                }
                Surface(
                    onClick = onOpenFilterSort,
                    shape = CircleShape,
                    color = if (hasActiveFilter) ext.accentContainer else ext.mutedSurface,
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = "筛选与排序",
                            tint = if (hasActiveFilter) ext.accent else ext.mutedText,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        },
    )
}

@Composable
private fun CompactFilterChips(
    groups: List<GroupRow>,
    selectedGroup: String,
    favoriteOnly: Boolean,
    onGroup: (String) -> Unit,
    onFavorite: (Boolean) -> Unit,
    providers: List<ProviderFilterRow> = emptyList(),
    selectedProviderKey: String = "",
    onProvider: (String) -> Unit = {},
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item(key = "all") {
            FilterChip(
                selected = selectedGroup.isBlank() && !favoriteOnly && selectedProviderKey.isBlank(),
                onClick = {
                    onGroup("")
                    if (favoriteOnly) onFavorite(false)
                    if (selectedProviderKey.isNotBlank()) onProvider(selectedProviderKey)
                },
                shape = RoundedCornerShape(99.dp),
                label = { Text("全部") },
            )
        }
        item(key = "fav") {
            FilterChip(
                selected = favoriteOnly,
                onClick = { onFavorite(!favoriteOnly) },
                shape = RoundedCornerShape(99.dp),
                leadingIcon = { Icon(Icons.Rounded.Star, null, tint = WarmOrange, modifier = Modifier.size(16.dp)) },
                label = { Text("收藏") },
            )
        }
        items(groups.filterNot { it.id == "default" || it.id == "password-default" }, key = { "g:${it.id}" }) { group ->
            FilterChip(
                selected = selectedGroup == group.id,
                onClick = { onGroup(if (selectedGroup == group.id) "" else group.id) },
                shape = RoundedCornerShape(99.dp),
                label = { Text(group.name) },
            )
        }
        items(providers.take(4), key = { "p:${it.key}" }) { provider ->
            FilterChip(
                selected = selectedProviderKey == provider.key,
                onClick = { onProvider(provider.key) },
                shape = RoundedCornerShape(99.dp),
                label = { Text(provider.label) },
            )
        }
    }
}

/**
 * Isolated 60fps-smooth local countdown ring. Subscribing to wall-clock ticks
 * strictly inside this small composable avoids recomposing the surrounding card
 * or LazyColumn every second.
 */
@Composable
private fun OtpCountdownRing(period: Int, modifier: Modifier = Modifier) {
    val ext = LocalExtendedColors.current
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(period) {
        while (true) {
            nowMs = System.currentTimeMillis()
            val sleepMs = 200L - (nowMs % 200L)
            delay(sleepMs.coerceAtLeast(50L))
        }
    }
    val periodMs = (period.coerceAtLeast(1)) * 1_000L
    val remainingMs = periodMs - (nowMs % periodMs)
    val seconds = ((remainingMs + 999L) / 1_000L).toInt().coerceIn(1, period.coerceAtLeast(1))
    val targetProgress = (remainingMs.toFloat() / periodMs.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 190),
        label = "otp-ring",
    )
    val warning = seconds <= 10
    Box(contentAlignment = Alignment.Center, modifier = modifier.size(44.dp)) {
        CircularProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier.size(40.dp),
            strokeWidth = 3.2.dp,
            strokeCap = StrokeCap.Round,
            color = if (warning) ext.warning else ext.accent,
            trackColor = ext.cardBorder,
        )
        Text(
            text = "${seconds}s",
            style = TextStyle(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                fontFeatureSettings = "tnum",
            ),
            color = if (warning) ext.warning else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun OtpLiveCodeText(
    accountId: String,
    fallbackCode: String,
    period: Int,
    hasTimer: Boolean,
    dynamicFlow: StateFlow<Map<String, OtpDynamicValue>>,
    copied: Boolean,
) {
    val ext = LocalExtendedColors.current
    val dynamics by dynamicFlow.collectAsState()
    val liveCode = dynamics[accountId]?.code ?: fallbackCode
    var warning by remember { mutableStateOf(false) }

    if (hasTimer) {
        LaunchedEffect(period) {
            while (true) {
                val nowSec = System.currentTimeMillis() / 1_000L
                val p = period.coerceAtLeast(1)
                val rem = p - (nowSec % p).toInt()
                warning = rem <= 10
                val msToNextSec = 1_000L - (System.currentTimeMillis() % 1_000L)
                delay(msToNextSec.coerceAtLeast(80L))
            }
        }
    }

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = formatOtpCode(liveCode),
            style = TextStyle(
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace,
                fontFeatureSettings = "tnum",
                letterSpacing = 1.sp,
            ),
            color = if (warning) ext.warning else ext.accent,
            maxLines = 1,
        )
        if (copied) {
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = ext.emeraldContainer,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(Icons.Rounded.Check, null, tint = ext.emerald, modifier = Modifier.size(13.dp))
                    Text("已复制", color = ext.emerald, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun OtpScreen(
    state: AppState,
    dynamicFlow: StateFlow<Map<String, OtpDynamicValue>>,
    viewModel: AppViewModel,
    copiedTag: String?,
    onOpenFilterSort: () -> Unit,
    copy: (String, String, String?) -> Unit,
    edit: (AccountRow) -> Unit,
    showUri: (AccountRow) -> Unit,
    assign: (AccountRow) -> Unit,
    requestDelete: (AccountRow) -> Unit,
) {
    val ext = LocalExtendedColors.current
    val records = state.snapshot.accounts
    val selected = state.selectedAccountIds
    val hasActiveFilter = !state.accountShowPinned || state.accountProviderKey.isNotBlank() ||
        state.accountOtherProvidersOnly || state.accountSort != AccountSortPreference()

    Column(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PillSearchBar(
            value = state.accountQuery,
            placeholder = "搜索服务商、账号或备注...",
            onChange = viewModel::setAccountQuery,
            hasActiveFilter = hasActiveFilter,
            onOpenFilterSort = onOpenFilterSort,
        )
        CompactFilterChips(
            groups = state.snapshot.groups,
            selectedGroup = state.accountGroup,
            favoriteOnly = state.accountFavoriteOnly,
            onGroup = viewModel::setAccountGroup,
            onFavorite = viewModel::setAccountFavoriteOnly,
            providers = state.snapshot.accountProviders,
            selectedProviderKey = state.accountProviderKey,
            onProvider = viewModel::setAccountProvider,
        )
        if (records.isEmpty()) {
            EmptyState("暂无验证码", "点击右下角添加或扫码导入")
        } else {
            LazyColumn(
                contentPadding = PaddingValues(top = 2.dp, bottom = 108.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(records, key = { it.id }, contentType = { "otp" }) { item ->
                    val isSelected = item.id in selected
                    OtpAccountCard(
                        item = item,
                        dynamicFlow = dynamicFlow,
                        selected = isSelected,
                        selectionMode = selected.isNotEmpty(),
                        copied = copiedTag == "otp:${item.id}",
                        modifier = Modifier.animateItem(),
                        onToggleSelect = { viewModel.toggleAccountSelection(item.id) },
                        onCopy = { label, value, tag -> copy(label, value, tag) },
                        onEdit = { edit(item) },
                        onShowUri = { showUri(item) },
                        onAssign = { assign(item) },
                        onFavorite = { viewModel.setAccountFavorite(item.id, !item.favorite) },
                        onPin = { viewModel.toggleAccountPinned(item.id) },
                        onNextHotp = { viewModel.incrementHotp(item.id) },
                        onDelete = { requestDelete(item) },
                    )
                }
            }
        }
    }
}

@Composable
private fun OtpAccountCard(
    item: AccountRow,
    dynamicFlow: StateFlow<Map<String, OtpDynamicValue>>,
    selected: Boolean,
    selectionMode: Boolean,
    copied: Boolean,
    modifier: Modifier = Modifier,
    onToggleSelect: () -> Unit,
    onCopy: (String, String, String?) -> Unit,
    onEdit: () -> Unit,
    onShowUri: () -> Unit,
    onAssign: () -> Unit,
    onFavorite: () -> Unit,
    onPin: () -> Unit,
    onNextHotp: () -> Unit,
    onDelete: () -> Unit,
) {
    val ext = LocalExtendedColors.current
    val title = item.issuer.ifBlank { "未命名服务" }
    val visual = remember(title) { brandVisualFor(title) }
    var menu by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                onClick = {
                    if (selectionMode) {
                        onToggleSelect()
                    } else {
                        val live = dynamicFlow.value[item.id]?.code ?: item.code
                        onCopy("验证码", live, "otp:${item.id}")
                    }
                },
                onLongClick = onToggleSelect,
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) ext.accentContainer.copy(alpha = 0.55f) else ext.cardSurface,
        ),
        border = BorderStroke(
            width = if (selected || copied) 1.5.dp else 1.dp,
            color = if (copied) ext.emerald else if (selected) ext.accent else ext.cardBorder,
        ),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selectionMode) {
                Checkbox(checked = selected, onCheckedChange = null, modifier = Modifier.padding(end = 8.dp))
            }
            // Brand Badge
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (ext.isDark) visual.darkBg else visual.lightBg,
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = visual.badge,
                        color = if (ext.isDark) visual.darkFg else visual.lightFg,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (visual.badge.length >= 3) 12.sp else 15.sp,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (item.favorite) {
                        Icon(Icons.Rounded.Star, "已收藏", tint = WarmOrange, modifier = Modifier.size(14.dp))
                    }
                    if (item.pinned) {
                        Icon(Icons.Rounded.PushPin, "已置顶", tint = ext.accent, modifier = Modifier.size(13.dp))
                    }
                }
                Text(
                    text = item.account.ifBlank { "未填写账号" },
                    color = ext.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = if (selectionMode || item.account.isBlank()) Modifier else Modifier.clickable {
                        onCopy("账号", item.account, null)
                    },
                )
                if (item.notes.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ext.noteBg,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .let { mod ->
                                if (selectionMode) mod else mod.clickable { onCopy("备注", item.notes, null) }
                            },
                    ) {
                        Text(
                            text = "备注：${item.notes}",
                            color = ext.noteText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                OtpLiveCodeText(
                    accountId = item.id,
                    fallbackCode = item.code,
                    period = item.period,
                    hasTimer = item.remaining != null,
                    dynamicFlow = dynamicFlow,
                    copied = copied,
                )
            }
            Spacer(Modifier.width(4.dp))
            if (item.remaining != null) {
                OtpCountdownRing(period = item.period)
            }
            if (!selectionMode) {
                Box {
                    IconButton(onClick = { menu = true }) {
                        Icon(Icons.Rounded.MoreVert, "更多操作", tint = ext.mutedText)
                    }
                    DropdownMenu(menu, { menu = false }) {
                        DropdownMenuItem({ Text("复制账号") }, { menu = false; onCopy("账号", item.account, null) }, leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) })
                        if (item.notes.isNotBlank()) {
                            DropdownMenuItem({ Text("复制备注") }, { menu = false; onCopy("备注", item.notes, null) }, leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) })
                        }
                        DropdownMenuItem({ Text("编辑") }, { menu = false; onEdit() }, leadingIcon = { Icon(Icons.Rounded.Edit, null) })
                        DropdownMenuItem({ Text("查看 URI") }, { menu = false; onShowUri() }, leadingIcon = { Icon(Icons.Rounded.QrCodeScanner, null) })
                        DropdownMenuItem({ Text("分组") }, { menu = false; onAssign() }, leadingIcon = { Icon(Icons.Rounded.Folder, null) })
                        DropdownMenuItem({ Text(if (item.favorite) "取消收藏" else "收藏") }, { menu = false; onFavorite() }, leadingIcon = { Icon(Icons.Rounded.Star, null) })
                        DropdownMenuItem({ Text(if (item.pinned) "取消置顶" else "置顶") }, { menu = false; onPin() }, leadingIcon = { Icon(Icons.Rounded.PushPin, null) })
                        if (item.otpType == "hotp") {
                            DropdownMenuItem({ Text("下一个 HOTP") }, { menu = false; onNextHotp() })
                        }
                        DropdownMenuItem(
                            { Text("删除", color = MaterialTheme.colorScheme.error) },
                            { menu = false; onDelete() },
                            leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PasswordScreen(
    state: AppState,
    viewModel: AppViewModel,
    copiedTag: String?,
    onOpenFilterSort: () -> Unit,
    copy: (String, String, String?) -> Unit,
    edit: (PasswordRow) -> Unit,
    assign: (PasswordRow) -> Unit,
    reveal: (PasswordRow) -> Unit,
    requestDelete: (PasswordRow) -> Unit,
) {
    val records = state.snapshot.passwords
    val selected = state.selectedPasswordIds
    val hasActiveFilter = !state.passwordShowPinned || state.passwordSort != PasswordSortPreference()

    Column(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PillSearchBar(
            value = state.passwordQuery,
            placeholder = "搜索名称、用户名、网址或备注...",
            onChange = viewModel::setPasswordQuery,
            hasActiveFilter = hasActiveFilter,
            onOpenFilterSort = onOpenFilterSort,
        )
        CompactFilterChips(
            groups = state.snapshot.passwordGroups,
            selectedGroup = state.passwordGroup,
            favoriteOnly = state.passwordFavoriteOnly,
            onGroup = viewModel::setPasswordGroup,
            onFavorite = viewModel::setPasswordFavoriteOnly,
        )
        if (records.isEmpty()) {
            EmptyState("密码本为空", "点击右下角添加第一条密码")
        } else {
            LazyColumn(
                contentPadding = PaddingValues(top = 2.dp, bottom = 108.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(records, key = { it.id }, contentType = { "password" }) { item ->
                    PasswordRecordCard(
                        item = item,
                        selected = item.id in selected,
                        selectionMode = selected.isNotEmpty(),
                        copiedUser = copiedTag == "pwu:${item.id}",
                        copiedPass = copiedTag == "pwp:${item.id}",
                        modifier = Modifier.animateItem(),
                        onToggleSelect = { viewModel.togglePasswordSelection(item.id) },
                        onCopyUser = { copy("用户名", item.username, "pwu:${item.id}") },
                        onCopyPass = {
                            viewModel.getPassword(item.id) { copy("密码", it.optString("password"), "pwp:${item.id}") }
                        },
                        onCopyNote = { copy("备注", item.notes, null) },
                        onReveal = { reveal(item) },
                        onEdit = { edit(item) },
                        onAssign = { assign(item) },
                        onFavorite = { viewModel.setPasswordFavorite(item, !item.favorite) },
                        onPin = { viewModel.togglePasswordPinned(item) },
                        onDelete = { requestDelete(item) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PasswordRecordCard(
    item: PasswordRow,
    selected: Boolean,
    selectionMode: Boolean,
    copiedUser: Boolean,
    copiedPass: Boolean,
    modifier: Modifier = Modifier,
    onToggleSelect: () -> Unit,
    onCopyUser: () -> Unit,
    onCopyPass: () -> Unit,
    onCopyNote: () -> Unit,
    onReveal: () -> Unit,
    onEdit: () -> Unit,
    onAssign: () -> Unit,
    onFavorite: () -> Unit,
    onPin: () -> Unit,
    onDelete: () -> Unit,
) {
    val ext = LocalExtendedColors.current
    val context = LocalContext.current
    val visual = remember(item.title) { brandVisualFor(item.title) }
    val host = remember(item.url) { extractUrlHost(item.url) }
    var menu by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                onClick = { if (selectionMode) onToggleSelect() else onCopyPass() },
                onLongClick = onToggleSelect,
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) ext.purpleContainer.copy(alpha = 0.55f) else ext.cardSurface,
        ),
        border = BorderStroke(
            width = if (selected || copiedPass) 1.5.dp else 1.dp,
            color = if (copiedPass) ext.emerald else if (selected) ext.purple else ext.cardBorder,
        ),
    ) {
        Column(modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 13.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (selectionMode) {
                    Checkbox(checked = selected, onCheckedChange = null, modifier = Modifier.padding(end = 8.dp))
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (ext.isDark) visual.darkBg else visual.lightBg,
                    modifier = Modifier.size(42.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = visual.badge,
                            color = if (ext.isDark) visual.darkFg else visual.lightFg,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = if (visual.badge.length >= 3) 12.sp else 15.sp,
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            item.title,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (item.favorite) Icon(Icons.Rounded.Star, "已收藏", tint = WarmOrange, modifier = Modifier.size(14.dp))
                        if (item.pinned) Icon(Icons.Rounded.PushPin, "已置顶", tint = ext.accent, modifier = Modifier.size(13.dp))
                    }
                    Text(
                        item.username.ifBlank { "未填写用户名" },
                        color = ext.mutedText,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!selectionMode) {
                    Box {
                        IconButton(onClick = { menu = true }) {
                            Icon(Icons.Rounded.MoreVert, "更多操作", tint = ext.mutedText)
                        }
                        DropdownMenu(menu, { menu = false }) {
                            DropdownMenuItem({ Text("显示密码") }, { menu = false; onReveal() })
                            if (isSafeWebUrl(item.url)) {
                                DropdownMenuItem({ Text("打开网站") }, {
                                    menu = false
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.url)))
                                })
                            }
                            DropdownMenuItem({ Text("编辑") }, { menu = false; onEdit() }, leadingIcon = { Icon(Icons.Rounded.Edit, null) })
                            DropdownMenuItem({ Text("分组") }, { menu = false; onAssign() }, leadingIcon = { Icon(Icons.Rounded.Folder, null) })
                            DropdownMenuItem({ Text(if (item.favorite) "取消收藏" else "收藏") }, { menu = false; onFavorite() }, leadingIcon = { Icon(Icons.Rounded.Star, null) })
                            DropdownMenuItem({ Text(if (item.pinned) "取消置顶" else "置顶") }, { menu = false; onPin() }, leadingIcon = { Icon(Icons.Rounded.PushPin, null) })
                            DropdownMenuItem(
                                { Text("删除", color = MaterialTheme.colorScheme.error) },
                                { menu = false; onDelete() },
                                leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error) },
                            )
                        }
                    }
                }
            }
            if (host.isNotBlank() || item.notes.isNotBlank()) {
                Row(
                    modifier = Modifier.padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (host.isNotBlank()) {
                        Surface(shape = RoundedCornerShape(8.dp), color = ext.mutedSurface) {
                            Text(
                                host,
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                    if (item.notes.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ext.noteBg,
                            modifier = Modifier.weight(1f, fill = false).clickable(enabled = !selectionMode, onClick = onCopyNote),
                        ) {
                            Text(
                                item.notes,
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.noteText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }
            if (!selectionMode) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "••••••••••••",
                        color = ext.mutedText,
                        letterSpacing = 1.2.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.weight(1f),
                    )
                    QuickCopyPill(
                        label = if (copiedUser) "已复制" else "复制账号",
                        copied = copiedUser,
                        enabled = item.username.isNotBlank(),
                        onClick = onCopyUser,
                    )
                    QuickCopyPill(
                        label = if (copiedPass) "已复制" else "复制密码",
                        copied = copiedPass,
                        enabled = true,
                        accent = true,
                        onClick = onCopyPass,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickCopyPill(
    label: String,
    copied: Boolean,
    enabled: Boolean,
    accent: Boolean = false,
    onClick: () -> Unit,
) {
    val ext = LocalExtendedColors.current
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(99.dp),
        color = when {
            copied -> ext.emeraldContainer
            accent -> ext.purpleContainer
            else -> ext.mutedSurface
        },
        border = BorderStroke(
            1.dp,
            when {
                copied -> ext.emerald.copy(alpha = 0.4f)
                accent -> ext.purple.copy(alpha = 0.3f)
                else -> ext.cardBorder
            },
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                contentDescription = null,
                tint = when {
                    copied -> ext.emerald
                    accent -> ext.purple
                    else -> ext.mutedText
                },
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = when {
                    copied -> ext.emerald
                    accent -> ext.purple
                    else -> MaterialTheme.colorScheme.onSurface
                },
            )
        }
    }
}

@Composable
private fun SelectionActionBar(
    count: Int,
    total: Int,
    clear: () -> Unit,
    selectAll: () -> Unit,
    favorite: (Boolean) -> Unit,
    pin: (Boolean) -> Unit,
    group: () -> Unit,
    delete: () -> Unit,
    export: (() -> Unit)?,
) {
    val ext = LocalExtendedColors.current
    var more by remember { mutableStateOf(false) }
    Surface(color = ext.navBarBg, border = BorderStroke(1.dp, ext.cardBorder)) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 12.dp, vertical = 4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("已选 $count / $total", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                TextButton(onClick = selectAll, enabled = count < total) { Text("全选") }
                TextButton(onClick = clear) { Text("取消选择") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                if (export != null) TextButton(onClick = export) { Text("导出") }
                TextButton(onClick = group) { Text("分组") }
                Box {
                    TextButton(onClick = { more = true }) { Text("更多") }
                    DropdownMenu(more, { more = false }) {
                        DropdownMenuItem({ Text("收藏") }, { more = false; favorite(true) })
                        DropdownMenuItem({ Text("取消收藏") }, { more = false; favorite(false) })
                        DropdownMenuItem({ Text("置顶") }, { more = false; pin(true) })
                        DropdownMenuItem({ Text("取消置顶") }, { more = false; pin(false) })
                    }
                }
                TextButton(onClick = delete) { Text("删除", color = MaterialTheme.colorScheme.error) }
            }
        }
    }
}

@Composable
private fun SelectedAccountExportDialog(
    count: Int,
    onClose: () -> Unit,
    onEncrypted: () -> Unit,
    onPlain: () -> Unit,
    onGoogle: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onClose,
        shape = RoundedCornerShape(22.dp),
        title = { Text("导出所选账号", fontWeight = FontWeight.Bold) },
        text = { Text("已选择 $count 个账号，请选择导出格式。") },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                TextButton(onClick = onEncrypted) { Text("加密备份（推荐）") }
                TextButton(onClick = onPlain) { Text("明文 JSON") }
                TextButton(onClick = onGoogle) { Text("Google Authenticator 二维码") }
            }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("取消") } },
    )
}

@Composable
private fun EmptyState(title: String, subtitle: String) {
    val ext = LocalExtendedColors.current
    Box(Modifier.fillMaxWidth().fillMaxHeight(0.7f), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Shield, null, tint = ext.cardBorder, modifier = Modifier.size(56.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = ext.mutedText, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun SettingsScreen(
    themeMode: AppThemeMode,
    onThemeMode: (AppThemeMode) -> Unit,
    autoLock: Int,
    onAutoLock: (Int) -> Unit,
    accountSort: AccountSortPreference,
    passwordSort: PasswordSortPreference,
    onAccountSort: (AccountSortPreference) -> Unit,
    onPasswordSort: (PasswordSortPreference) -> Unit,
    onChangePassword: () -> Unit,
    onImport: () -> Unit,
    onImportUri: () -> Unit,
    onGoogleExport: () -> Unit,
    onExport: (Boolean) -> Unit,
    groups: List<GroupRow>,
    passwordGroups: List<GroupRow>,
    viewModel: AppViewModel,
) {
    val ext = LocalExtendedColors.current
    var sortTarget by remember { mutableStateOf<String?>(null) }
    var selectedMinutes by remember { mutableIntStateOf(autoLock) }
    var groupName by remember { mutableStateOf("") }
    var passwordGroupName by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SettingsSection("外观主题") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AppThemeMode.entries.forEach { option ->
                        FilterChip(
                            selected = themeMode == option,
                            onClick = { onThemeMode(option) },
                            shape = RoundedCornerShape(12.dp),
                            label = { Text(option.label) },
                        )
                    }
                }
            }
        }
        item {
            SettingsSection("安全") {
                SettingsAction(Icons.Rounded.Lock, "修改主密码", "重新包装数据密钥，不重新加密全部记录", onChangePassword)
                Text("自动锁定", fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                    items(listOf(0, 1, 5, 15, 30)) { minutes ->
                        FilterChip(
                            selected = selectedMinutes == minutes,
                            onClick = { selectedMinutes = minutes; onAutoLock(minutes) },
                            shape = RoundedCornerShape(12.dp),
                            label = { Text(if (minutes == 0) "关闭" else "$minutes 分钟") },
                        )
                    }
                }
            }
        }
        item {
            SettingsSection("列表排序") {
                SettingsAction(Icons.AutoMirrored.Rounded.Sort, "验证码排序", accountSort.summary) {
                    sortTarget = "accounts"
                }
                SettingsAction(Icons.AutoMirrored.Rounded.Sort, "密码本排序", passwordSort.summary) {
                    sortTarget = "passwords"
                }
            }
        }
        item {
            SettingsSection("备份与迁移") {
                SettingsAction(Icons.Rounded.FileUpload, "增量导入", "合并备份中的新增记录，保留本机已有数据", onImport)
                SettingsAction(Icons.Rounded.QrCodeScanner, "粘贴 otpauth URI", "直接导入单条验证码或 Google 迁移 URI", onImportUri)
                SettingsAction(Icons.Rounded.FileDownload, "加密备份", "推荐，跨设备时使用主密码恢复") { onExport(true) }
                SettingsAction(Icons.Rounded.FileDownload, "明文 JSON", "文件将直接包含密钥和密码") { onExport(false) }
                SettingsAction(
                    Icons.Rounded.QrCodeScanner,
                    "Google Authenticator 二维码",
                    "生成迁移二维码供另一台设备扫描",
                    onGoogleExport,
                )
            }
        }
        item {
            SettingsSection("验证码分组") {
                GroupQuickManager(groups, "default", groupName, { groupName = it }, { viewModel.createGroup(groupName); groupName = "" }, viewModel::renameGroup, viewModel::deleteGroup)
            }
        }
        item {
            SettingsSection("密码本分组") {
                GroupQuickManager(passwordGroups, "password-default", passwordGroupName, { passwordGroupName = it }, { viewModel.createPasswordGroup(passwordGroupName); passwordGroupName = "" }, viewModel::renamePasswordGroup, viewModel::deletePasswordGroup)
            }
        }
        item {
            SettingsSection("关于") {
                Text("验证器 ${BuildConfig.VERSION_NAME}", fontWeight = FontWeight.SemiBold)
                Text("离线生成验证码并管理本地密码。数据不会上传云端。", color = ext.mutedText, style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    when (sortTarget) {
        "accounts" -> SortSettingsDialog(
            title = "验证码排序",
            fields = AccountSortField.entries.map { it.value to it.label },
            selectedField = accountSort.sortField.value,
            selectedDirection = accountSort.direction,
            onClose = { sortTarget = null },
            onConfirm = { field, direction ->
                onAccountSort(AccountSortPreference(AccountSortField.fromValue(field), direction))
                sortTarget = null
            },
        )
        "passwords" -> SortSettingsDialog(
            title = "密码本排序",
            fields = PasswordSortField.entries.map { it.value to it.label },
            selectedField = passwordSort.sortField.value,
            selectedDirection = passwordSort.direction,
            onClose = { sortTarget = null },
            onConfirm = { field, direction ->
                onPasswordSort(PasswordSortPreference(PasswordSortField.fromValue(field), direction))
                sortTarget = null
            },
        )
    }
}

private fun isSafeWebUrl(value: String): Boolean {
    val scheme = runCatching { Uri.parse(value).scheme?.lowercase() }.getOrNull()
    return scheme == "http" || scheme == "https"
}

@Composable
private fun SortSettingsDialog(
    title: String,
    fields: List<Pair<String, String>>,
    selectedField: String,
    selectedDirection: MobileSortDirection,
    onClose: () -> Unit,
    onConfirm: (String, MobileSortDirection) -> Unit,
) {
    val ext = LocalExtendedColors.current
    var field by remember(title, selectedField) { mutableStateOf(selectedField) }
    var direction by remember(title, selectedDirection) { mutableStateOf(selectedDirection) }
    AlertDialog(
        onDismissRequest = onClose,
        shape = RoundedCornerShape(22.dp),
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("排序字段", fontWeight = FontWeight.Medium)
                fields.forEach { (value, label) ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable {
                            field = value
                            direction = if (value == "created") MobileSortDirection.DESCENDING else MobileSortDirection.ASCENDING
                        }.padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = field == value, onClick = null)
                        Text(label)
                    }
                }
                HorizontalDivider(color = ext.cardBorder, modifier = Modifier.padding(vertical = 4.dp))
                Text("排序方向", fontWeight = FontWeight.Medium)
                MobileSortDirection.entries.forEach { option ->
                    val label = when (option) {
                        MobileSortDirection.ASCENDING -> if (field == "created") "最早优先" else "升序"
                        MobileSortDirection.DESCENDING -> if (field == "created") "最新优先" else "降序"
                    }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { direction = option }.padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = direction == option, onClick = null)
                        Text(label)
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { onConfirm(field, direction) }) { Text("确定") } },
        dismissButton = { TextButton(onClick = onClose) { Text("取消") } },
    )
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    val ext = LocalExtendedColors.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ext.cardSurface),
        border = BorderStroke(1.dp, ext.cardBorder),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            HorizontalDivider(color = ext.cardBorder)
            content()
        }
    }
}

@Composable
private fun SettingsAction(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val ext = LocalExtendedColors.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 9.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = ext.accent)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Medium)
            Text(subtitle, color = ext.mutedText, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun GroupQuickManager(
    groups: List<GroupRow>, defaultId: String, name: String, onName: (String) -> Unit, onAdd: () -> Unit,
    onRename: (String, String) -> Unit, onDelete: (String) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(name, onName, placeholder = { Text("新分组名称") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
        Button(onClick = onAdd, enabled = name.isNotBlank(), shape = RoundedCornerShape(12.dp)) { Text("添加") }
    }
    groups.filterNot { it.id == defaultId }.forEach { group ->
        var editing by remember(group.id) { mutableStateOf(false) }
        var editedName by remember(group.id) { mutableStateOf(group.name) }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (editing) OutlinedTextField(editedName, { editedName = it }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
            else Text(group.name, modifier = Modifier.weight(1f))
            IconButton(onClick = { if (editing) { onRename(group.id, editedName); editing = false } else editing = true }) { Icon(Icons.Rounded.Edit, "重命名") }
            IconButton(onClick = { onDelete(group.id) }) { Icon(Icons.Rounded.Delete, "删除", tint = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable
private fun PasswordInputDialog(title: String, onClose: () -> Unit, onSubmit: (String) -> Unit) {
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onClose,
        shape = RoundedCornerShape(22.dp),
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { OutlinedTextField(password, { password = it }, visualTransformation = PasswordVisualTransformation(), label = { Text("主密码") }, singleLine = true, shape = RoundedCornerShape(12.dp)) },
        confirmButton = { Button(onClick = { onSubmit(password) }, enabled = password.isNotBlank()) { Text("解密并导入") } },
        dismissButton = { TextButton(onClick = onClose) { Text("取消") } },
    )
}

private fun googleAuthenticatorQrBitmap(content: String, size: Int): Bitmap {
    val hints: Map<EncodeHintType, Any> = mapOf(
        EncodeHintType.CHARACTER_SET to "UTF-8",
        EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.L,
        EncodeHintType.MARGIN to 4,
    )
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints)
    val pixels = IntArray(size * size)
    for (y in 0 until size) {
        val row = y * size
        for (x in 0 until size) {
            pixels[row + x] = if (matrix[x, y]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        }
    }
    return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
}

@Composable
private fun GoogleAuthenticatorExportDialog(export: JSONObject, onClose: () -> Unit) {
    val ext = LocalExtendedColors.current
    val uris = export.getJSONArray("uris").strings()
    val warnings = export.optJSONArray("warnings")?.strings().orEmpty()
    var page by remember(export) { mutableIntStateOf(0) }
    AlertDialog(
        onDismissRequest = onClose,
        shape = RoundedCornerShape(22.dp),
        title = {
            Column {
                Text("Google Authenticator", fontWeight = FontWeight.Bold)
                Text(
                    "${export.optInt("accounts_exported")} 个账号 · 第 ${page + 1}/${uris.size} 张",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText,
                )
            }
        },
        text = {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val imageSize = if (maxWidth > 420.dp) 420.dp else maxWidth
                val imagePixels = with(LocalDensity.current) {
                    imageSize.roundToPx().coerceIn(320, 1_200)
                }
                val bitmap = remember(uris[page], imagePixels) {
                    googleAuthenticatorQrBitmap(uris[page], imagePixels)
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Google Authenticator 导入二维码，第 ${page + 1} 张",
                        modifier = Modifier.size(imageSize).clip(RoundedCornerShape(12.dp)).background(Color.White),
                        filterQuality = FilterQuality.None,
                    )
                    Text("二维码包含账号密钥，请只允许可信设备扫描。", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                    if (warnings.isNotEmpty()) {
                        HorizontalDivider(color = ext.cardBorder)
                        Text("已跳过 ${warnings.size} 个不兼容账号", style = MaterialTheme.typography.labelLarge, color = ext.warning)
                        warnings.take(2).forEach { warning ->
                            Text(warning, style = MaterialTheme.typography.bodySmall, color = ext.mutedText, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                IconButton(onClick = { page -= 1 }, enabled = page > 0) { Icon(Icons.Rounded.ChevronLeft, "上一张") }
                TextButton(onClick = onClose) { Text("关闭") }
                IconButton(onClick = { page += 1 }, enabled = page + 1 < uris.size) { Icon(Icons.Rounded.ChevronRight, "下一张") }
            }
        },
    )
}

@Composable
private fun SecretDialog(title: String, password: String, onClose: () -> Unit, onCopy: () -> Unit) {
    val ext = LocalExtendedColors.current
    AlertDialog(
        onDismissRequest = onClose,
        shape = RoundedCornerShape(22.dp),
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Surface(shape = RoundedCornerShape(14.dp), color = ext.mutedSurface, modifier = Modifier.fillMaxWidth()) {
                Text(
                    password,
                    modifier = Modifier.padding(16.dp),
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        },
        confirmButton = { Button(onClick = onCopy) { Icon(Icons.Rounded.ContentCopy, null); Spacer(Modifier.width(8.dp)); Text("复制") } },
        dismissButton = { TextButton(onClick = onClose) { Text("关闭") } },
    )
}

@Composable
private fun ConfirmDialog(
    title: String,
    message: String,
    onClose: () -> Unit,
    confirmLabel: String = "删除",
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onClose,
        shape = RoundedCornerShape(22.dp),
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(message) },
        confirmButton = { Button(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onClose) { Text("取消") } },
    )
}
