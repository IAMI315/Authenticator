package com.authenticatordesktop.mobile

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import java.net.URI
import org.json.JSONArray
import org.json.JSONObject

enum class MobileSortDirection(val value: String, val label: String) {
    ASCENDING("ascending", "升序"),
    DESCENDING("descending", "降序");

    companion object {
        fun fromValue(value: String?): MobileSortDirection =
            entries.firstOrNull { it.value == value } ?: DESCENDING
    }
}

enum class AccountSortField(val value: String, val label: String) {
    CREATED("created", "创建时间"),
    SERVICE("service", "服务商"),
    ACCOUNT("account", "账号"),
    TYPE("type", "验证码类型");

    companion object {
        fun fromValue(value: String?): AccountSortField =
            entries.firstOrNull { it.value == value } ?: CREATED
    }
}

enum class PasswordSortField(val value: String, val label: String) {
    CREATED("created", "创建时间"),
    NAME("name", "名称/服务"),
    USERNAME("username", "用户名"),
    URL("url", "网址");

    companion object {
        fun fromValue(value: String?): PasswordSortField =
            entries.firstOrNull { it.value == value } ?: CREATED
    }
}

private fun MobileSortDirection.directionLabel(created: Boolean): String = when (this) {
    MobileSortDirection.ASCENDING -> if (created) "最早优先" else "升序"
    MobileSortDirection.DESCENDING -> if (created) "最新优先" else "降序"
}

@Immutable
data class AccountSortPreference(
    val sortField: AccountSortField = AccountSortField.CREATED,
    val direction: MobileSortDirection = MobileSortDirection.DESCENDING,
) {
    val summary: String
        get() = "${sortField.label} · ${direction.directionLabel(sortField == AccountSortField.CREATED)}"
}

@Immutable
data class PasswordSortPreference(
    val sortField: PasswordSortField = PasswordSortField.CREATED,
    val direction: MobileSortDirection = MobileSortDirection.DESCENDING,
) {
    val summary: String
        get() = "${sortField.label} · ${direction.directionLabel(sortField == PasswordSortField.CREATED)}"
}

@Immutable
sealed interface ListRecord {
    val id: String
    val favorite: Boolean
    val pinned: Boolean
    val notes: String
}

/**
 * Immutable OTP account row without mutable JSONObject references so Jetpack
 * Compose can skip unchanged list cards during scroll and timer ticks.
 */
@Immutable
data class AccountRow(
    override val id: String,
    val issuer: String,
    val account: String,
    val code: String,
    val otpType: String,
    val typeLabel: String,
    val remaining: Int?,
    val period: Int,
    override val favorite: Boolean,
    override val pinned: Boolean,
    val createdAt: String?,
    val groupIds: List<String>,
    override val notes: String = "",
) : ListRecord

@Immutable
data class PasswordRow(
    override val id: String,
    val title: String,
    val name: String,
    val username: String,
    val url: String,
    override val favorite: Boolean,
    override val pinned: Boolean,
    val createdAt: String?,
    val groupIds: List<String>,
    override val notes: String = "",
) : ListRecord

/** Metadata-only server profile used by the Compose UI.
 * Credentials and private keys are intentionally excluded from snapshots.
 */
@Immutable
data class ServerRow(
    val id: String,
    val name: String,
    val host: String,
    val port: Int,
    val username: String,
    val authKind: String,
    val credentialsConfigured: Boolean,
    val notes: String,
    val trustedFingerprint: String,
    val trustedAlgorithm: String,
    val createdAt: String?,
    val updatedAt: String?,
)

@Immutable
data class GroupRow(val id: String, val name: String)

@Immutable
data class ProviderFilterRow(val key: String, val label: String, val count: Int)

@Immutable
data class OtpDynamicValue(
    val code: String,
    val remaining: Int?,
    val error: String,
)

@Immutable
data class VaultSnapshot(
    val locked: Boolean = true,
    val accounts: List<AccountRow> = emptyList(),
    val groups: List<GroupRow> = emptyList(),
    val accountProviders: List<ProviderFilterRow> = emptyList(),
    val otherProviderCount: Int = 0,
    val passwords: List<PasswordRow> = emptyList(),
    val passwordGroups: List<GroupRow> = emptyList(),
    val servers: List<ServerRow> = emptyList(),
)

@Immutable
data class BrandVisual(
    val badge: String,
    val lightBg: Color,
    val lightFg: Color,
    val darkBg: Color,
    val darkFg: Color,
)

fun formatOtpCode(code: String): String {
    val clean = code.filterNot(Char::isWhitespace)
    return when {
        clean.length == 6 && clean.all(Char::isDigit) -> "${clean.substring(0, 3)} ${clean.substring(3)}"
        clean.length == 8 && clean.all(Char::isDigit) -> "${clean.substring(0, 4)} ${clean.substring(4)}"
        else -> code
    }
}

fun extractUrlHost(url: String): String {
    val trimmed = url.trim()
    if (trimmed.isBlank()) return ""
    return runCatching {
        val candidate = if ("://" in trimmed) trimmed else "https://$trimmed"
        URI(candidate).host?.removePrefix("www.") ?: trimmed
    }.getOrDefault(trimmed)
}

private val FallbackBrands = listOf(
    BrandVisual("", Color(0xFFE8F2FF), Color(0xFF2563EB), Color(0xFF1A3354), Color(0xFF60A5FA)),
    BrandVisual("", Color(0xFFE7F9F1), Color(0xFF0E9A73), Color(0xFF133834), Color(0xFF34D399)),
    BrandVisual("", Color(0xFFF1ECFF), Color(0xFF7657D8), Color(0xFF2A224B), Color(0xFFA78BFA)),
    BrandVisual("", Color(0xFFFFF4E6), Color(0xFFD97706), Color(0xFF3C2812), Color(0xFFFBBF24)),
    BrandVisual("", Color(0xFFFDF2F8), Color(0xFFDB2777), Color(0xFF3F1E33), Color(0xFFF472B6)),
)

fun brandVisualFor(title: String): BrandVisual {
    val key = title.trim().lowercase()
    return when {
        "github" in key -> BrandVisual("GH", Color(0xFF1E293B), Color.White, Color(0xFF2C3A52), Color(0xFFF8FAFC))
        "google" in key || "gmail" in key -> BrandVisual("G", Color(0xFFEBF4FF), Color(0xFF2563EB), Color(0xFF1A3256), Color(0xFF7CC0FF))
        "openai" in key || "chatgpt" in key -> BrandVisual("AI", Color(0xFFE7F9F3), Color(0xFF0F766E), Color(0xFF133B36), Color(0xFF5EEAD4))
        "microsoft" in key || "outlook" in key || "office" in key -> BrandVisual("MS", Color(0xFFEAF4FF), Color(0xFF0284C7), Color(0xFF153452), Color(0xFF60B2FF))
        "aws" in key || "amazon" in key -> BrandVisual("AWS", Color(0xFFFFF5E6), Color(0xFFD97706), Color(0xFF3D2912), Color(0xFFFBBF24))
        "steam" in key -> BrandVisual("ST", Color(0xFFE8EEF7), Color(0xFF1B2838), Color(0xFF1E324D), Color(0xFF93C5FD))
        "discord" in key -> BrandVisual("DC", Color(0xFFEEF2FF), Color(0xFF5865F2), Color(0xFF252A56), Color(0xFFA5B4FC))
        "cloudflare" in key -> BrandVisual("CF", Color(0xFFFFF3E8), Color(0xFFEA580C), Color(0xFF3D2312), Color(0xFFFB923C))
        "aliyun" in key || "阿里" in key -> BrandVisual("阿里", Color(0xFFFFF3E8), Color(0xFFEA580C), Color(0xFF3D2312), Color(0xFFFB923C))
        "battle" in key -> BrandVisual("BN", Color(0xFFE0F2FE), Color(0xFF0074E0), Color(0xFF14324E), Color(0xFF38BDF8))
        else -> {
            val glyph = title.trim().take(1).uppercase().ifBlank { "?" }
            val pick = FallbackBrands[kotlin.math.abs(key.hashCode()) % FallbackBrands.size]
            pick.copy(badge = glyph)
        }
    }
}

fun JSONArray.strings(): List<String> = buildList {
    repeat(length()) { add(optString(it)) }
}

fun parseSnapshot(raw: String): VaultSnapshot {
    val root = JSONObject(raw)
    fun groups(name: String): List<GroupRow> = root.optJSONArray(name)?.let { array ->
        buildList {
            repeat(array.length()) {
                val item = array.getJSONObject(it)
                add(GroupRow(item.getString("id"), item.getString("name")))
            }
        }
    } ?: emptyList()
    val accounts = root.optJSONArray("accounts")?.let { array ->
        buildList {
            repeat(array.length()) {
                val item = array.getJSONObject(it)
                add(
                    AccountRow(
                        id = item.getString("id"),
                        issuer = item.optString("issuer"),
                        account = item.optString("account"),
                        code = item.optString("code", "------"),
                        otpType = item.optString("otp_type", "totp"),
                        typeLabel = item.optString("type_label"),
                        remaining = if (item.isNull("remaining")) null else item.optInt("remaining"),
                        period = item.optInt("period", 30),
                        favorite = item.optBoolean("favorite"),
                        pinned = item.optBoolean("pinned"),
                        createdAt = item.optString("created_at").ifBlank { null },
                        groupIds = item.optJSONArray("group_ids")?.strings() ?: emptyList(),
                        notes = item.optString("notes"),
                    ),
                )
            }
        }
    } ?: emptyList()
    val passwords = root.optJSONArray("passwords")?.let { array ->
        buildList {
            repeat(array.length()) {
                val item = array.getJSONObject(it)
                add(
                    PasswordRow(
                        id = item.getString("id"),
                        title = item.optString("title"),
                        name = item.optString("name"),
                        username = item.optString("username"),
                        notes = item.optString("notes"),
                        url = item.optString("url"),
                        favorite = item.optBoolean("favorite"),
                        pinned = item.optBoolean("pinned"),
                        createdAt = item.optString("created_at").ifBlank { null },
                        groupIds = item.optJSONArray("group_ids")?.strings() ?: emptyList(),
                    ),
                )
            }
        }
    } ?: emptyList()
    val accountProviders = root.optJSONArray("account_providers")?.let { array ->
        buildList {
            repeat(array.length()) {
                val item = array.getJSONObject(it)
                add(
                    ProviderFilterRow(
                        key = item.getString("key"),
                        label = item.getString("label"),
                        count = item.optInt("count"),
                    ),
                )
            }
        }
    } ?: emptyList()
    val servers = root.optJSONArray("servers")?.let { array ->
        buildList {
            repeat(array.length()) {
                val item = array.getJSONObject(it)
                add(
                    ServerRow(
                        id = item.getString("id"),
                        name = item.optString("name"),
                        host = item.optString("host"),
                        port = item.optInt("port", 22),
                        username = item.optString("username"),
                        authKind = item.optString("auth_kind", "password"),
                        credentialsConfigured = item.optBoolean("credentials_configured"),
                        notes = item.optString("notes"),
                        trustedFingerprint = item.optString("trusted_fingerprint"),
                        trustedAlgorithm = item.optString("trusted_algorithm"),
                        createdAt = item.optString("created_at").ifBlank { null },
                        updatedAt = item.optString("updated_at").ifBlank { null },
                    ),
                )
            }
        }
    } ?: emptyList()
    return VaultSnapshot(
        locked = root.optBoolean("locked", true),
        accounts = accounts,
        groups = groups("groups"),
        accountProviders = accountProviders,
        otherProviderCount = root.optInt("other_provider_count"),
        passwords = passwords,
        passwordGroups = groups("password_groups"),
        servers = servers,
    )
}

fun parseOtpDynamicValues(raw: String): Pair<Boolean, Map<String, OtpDynamicValue>> {
    val root = JSONObject(raw)
    val values = root.optJSONArray("values") ?: return root.optBoolean("locked") to emptyMap()
    return root.optBoolean("locked") to buildMap {
        repeat(values.length()) {
            val item = values.getJSONObject(it)
            put(
                item.getString("id"),
                OtpDynamicValue(
                    code = item.optString("code", "------"),
                    remaining = if (item.isNull("remaining")) null else item.optInt("remaining"),
                    error = item.optString("error"),
                ),
            )
        }
    }
}

fun VaultSnapshot.withOtpDynamicValues(values: Map<String, OtpDynamicValue>): VaultSnapshot = copy(
    accounts = accounts.map { account ->
        values[account.id]?.let { dynamic ->
            account.copy(code = dynamic.code, remaining = dynamic.remaining)
        } ?: account
    },
)
