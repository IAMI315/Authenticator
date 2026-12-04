"""Atomic import orchestration for OTP, password-book and server data."""

from __future__ import annotations

import uuid
from collections.abc import Callable, Sequence
from copy import deepcopy
from dataclasses import dataclass
from typing import Any

from application.import_export import ImportBundle
from domain.entities import AccountGroup, OTPEntry
from domain.identifiers import account_identity
from domain.passwords import PasswordEntry, PasswordGroup, password_identity
from domain.servers import ServerAuthKind, ServerProfile


@dataclass(frozen=True)
class ImportResult:
    accounts_added: int
    groups_added: int
    duplicates_skipped: int
    passwords_added: int = 0
    password_groups_added: int = 0
    password_duplicates_skipped: int = 0
    servers_added: int = 0
    server_duplicates_skipped: int = 0
    account_conflicts_skipped: int = 0
    password_conflicts_skipped: int = 0
    server_conflicts_skipped: int = 0

    @property
    def changed(self) -> bool:
        return any((
            self.accounts_added, self.groups_added, self.passwords_added,
            self.password_groups_added, self.servers_added,
        ))

    @property
    def has_conflicts(self) -> bool:
        return any((self.account_conflicts_skipped, self.password_conflicts_skipped, self.server_conflicts_skipped))

    def summary(self, warning_count: int) -> str:
        additions = [
            f"{count} 个{label}"
            for count, label in (
                (self.accounts_added, "验证码账号"),
                (self.groups_added, "验证码分组"),
                (self.passwords_added, "密码记录"),
                (self.password_groups_added, "密码分组"),
                (self.servers_added, "服务器档案"),
            )
            if count
        ]
        lines = ["新增 " + "、".join(additions) + "。" if additions else "没有新增记录。"]
        duplicates = self.duplicates_skipped + self.password_duplicates_skipped + self.server_duplicates_skipped
        if duplicates:
            lines.append(f"跳过 {duplicates} 条重复记录。")
        if self.has_conflicts:
            conflicts = [
                f"{count} 个{label}"
                for count, label in (
                    (self.account_conflicts_skipped, "验证码账号"),
                    (self.password_conflicts_skipped, "密码记录"),
                    (self.server_conflicts_skipped, "服务器档案"),
                )
                if count
            ]
            lines.append("存在冲突并保留本机记录：" + "、".join(conflicts) + "。")
        if warning_count:
            lines.append(f"另有 {warning_count} 条记录无法导入。")
        return "\n".join(lines)


def _otp_configuration(entry: OTPEntry) -> tuple[bytes, str, str, int, int]:
    return entry.secret_bytes(), entry.otp_type, entry.algorithm, entry.digits, entry.period


def _server_credentials(profile: ServerProfile) -> tuple[ServerAuthKind, str, str]:
    if profile.auth_kind is ServerAuthKind.PASSWORD:
        return profile.auth_kind, profile.password, ""
    return profile.auth_kind, profile.private_key, profile.private_key_passphrase


class ImportService:
    def __init__(
        self,
        vault: Any,
        save: Callable[[], None],
        now_factory: Callable[[], str],
    ) -> None:
        self.vault = vault
        self._save = save
        self._now_factory = now_factory

    def import_items(
        self,
        entries: Sequence[OTPEntry],
        groups: Sequence[AccountGroup],
        password_entries: Sequence[PasswordEntry] = (),
        password_groups: Sequence[PasswordGroup] = (),
        server_profiles: Sequence[ServerProfile] = (),
        *,
        is_backup: bool = False,
    ) -> ImportResult:
        original_entries = deepcopy(self.vault.entries)
        original_groups = deepcopy(self.vault.groups)
        original_password_entries = deepcopy(self.vault.password_entries)
        original_password_groups = deepcopy(self.vault.password_groups)
        original_server_profiles = deepcopy(self.vault.server_profiles)
        imported_at = self._now_factory()
        existing_accounts = {account_identity(entry) for entry in self.vault.entries}
        account_configurations: dict[tuple[str, str], set[tuple[bytes, str, str, int, int]]] = {}
        if is_backup:
            for entry in self.vault.entries:
                issuer, account, _, _ = account_identity(entry)
                if account:
                    account_configurations.setdefault((issuer, account), set()).add(_otp_configuration(entry))
        existing_passwords = {password_identity(entry): entry.password for entry in self.vault.password_entries}
        used_account_ids = {entry.id for entry in self.vault.entries}
        used_password_ids = {entry.id for entry in self.vault.password_entries}
        existing_servers = {profile.connection_identity: profile for profile in self.vault.server_profiles}
        used_server_ids = {profile.id for profile in self.vault.server_profiles}
        account_duplicates = 0
        password_duplicates = 0
        server_duplicates = 0
        account_conflicts = 0
        password_conflicts = 0
        server_conflicts = 0
        try:
            group_mapping = self.vault.merge_imported_groups(deepcopy(list(groups)))
            password_group_mapping = self.vault.merge_imported_password_groups(
                deepcopy(list(password_groups))
            )
            accepted_accounts: list[OTPEntry] = []
            for entry in deepcopy(list(entries)):
                identity = account_identity(entry)
                issuer, account, _, _ = identity
                if is_backup and account:
                    entry.validate()
                    configuration = _otp_configuration(entry)
                    configurations = account_configurations.setdefault((issuer, account), set())
                    if configuration in configurations:
                        account_duplicates += 1
                        continue
                    if configurations:
                        account_conflicts += 1
                        continue
                    configurations.add(configuration)
                elif identity in existing_accounts:
                    account_duplicates += 1
                    continue
                if entry.id in used_account_ids:
                    entry.id = str(uuid.uuid4())
                if not entry.created_at:
                    entry.created_at = imported_at
                entry.group_ids = self.vault.normalise_entry_group_ids(
                    [group_mapping.get(group_id, group_id) for group_id in entry.group_ids]
                )
                entry.validate()
                accepted_accounts.append(entry)
                existing_accounts.add(identity)
                used_account_ids.add(entry.id)

            accepted_passwords: list[PasswordEntry] = []
            for password_entry in deepcopy(list(password_entries)):
                password_key = password_identity(password_entry)
                if password_key in existing_passwords:
                    if password_entry.password == existing_passwords[password_key]:
                        password_duplicates += 1
                    else:
                        password_conflicts += 1
                    continue
                if password_entry.id in used_password_ids:
                    password_entry.id = str(uuid.uuid4())
                if not password_entry.created_at:
                    password_entry.created_at = imported_at
                password_entry.group_ids = self.vault.normalise_password_entry_group_ids(
                    [
                        password_group_mapping.get(group_id, group_id)
                        for group_id in password_entry.group_ids
                    ]
                )
                password_entry.validate()
                accepted_passwords.append(password_entry)
                existing_passwords[password_key] = password_entry.password
                used_password_ids.add(password_entry.id)

            accepted_servers: list[ServerProfile] = []
            for profile in deepcopy(list(server_profiles)):
                profile.validate()
                existing = existing_servers.get(profile.connection_identity)
                if existing is not None:
                    credentials_differ = (
                        profile.credentials_configured and _server_credentials(profile) != _server_credentials(existing)
                    )
                    host_key_differs = (
                        profile.trusted_host_key is not None and profile.trusted_host_key != existing.trusted_host_key
                    )
                    if credentials_differ or host_key_differs:
                        server_conflicts += 1
                    else:
                        server_duplicates += 1
                    continue
                if profile.id in used_server_ids:
                    profile.id = str(uuid.uuid4())
                if not profile.created_at:
                    profile.created_at = imported_at
                if not profile.updated_at:
                    profile.updated_at = profile.created_at
                accepted_servers.append(profile)
                existing_servers[profile.connection_identity] = profile
                used_server_ids.add(profile.id)

            groups_added = len(self.vault.groups) - len(original_groups)
            password_groups_added = len(self.vault.password_groups) - len(original_password_groups)
            self.vault.entries.extend(accepted_accounts)
            self.vault.password_entries.extend(accepted_passwords)
            self.vault.server_profiles.extend(accepted_servers)
            result = ImportResult(
                accounts_added=len(accepted_accounts),
                groups_added=groups_added,
                duplicates_skipped=account_duplicates,
                passwords_added=len(accepted_passwords),
                password_groups_added=password_groups_added,
                password_duplicates_skipped=password_duplicates,
                servers_added=len(accepted_servers),
                server_duplicates_skipped=server_duplicates,
                account_conflicts_skipped=account_conflicts,
                password_conflicts_skipped=password_conflicts,
                server_conflicts_skipped=server_conflicts,
            )
            if result.changed:
                self._save()
            return result
        except Exception:
            self.vault.entries = original_entries
            self.vault.groups = original_groups
            self.vault.password_entries = original_password_entries
            self.vault.password_groups = original_password_groups
            self.vault.server_profiles = original_server_profiles
            raise

    def import_bundle(self, bundle: ImportBundle) -> ImportResult:
        return self.import_items(
            bundle.otp_entries,
            bundle.otp_groups,
            bundle.password_entries,
            bundle.password_groups,
            bundle.server_profiles,
            is_backup=bundle.is_backup,
        )
