import json

import pytest

from application.backup_service import BackupService
from application.import_export import BackupPasswordRequiredError
from application.import_service import ImportService
from domain.entities import AccountGroup, OTPEntry
from domain.passwords import PasswordEntry, PasswordGroup
from domain.servers import ServerProfile
from infrastructure.backup_codec import BackupCodec
from infrastructure.backup_files import JsonBackupFileStore
from infrastructure.errors import VaultError
from infrastructure.vault_repository import JsonVaultRepository
from infrastructure.vault_store import Vault

SECRET = "JBSWY3DPEHPK3PXP"


class FakeProtector:
    def __init__(self, identity: bytes) -> None:
        self.identity = identity

    def protect(self, value: bytes) -> bytes:
        return self.identity + b":" + value

    def unprotect(self, value: bytes) -> bytes:
        prefix = self.identity + b":"
        if not value.startswith(prefix):
            raise VaultError("different device")
        return value.removeprefix(prefix)


def make_service(tmp_path, identity: bytes = b"device"):
    protector = FakeProtector(identity)
    repository = JsonVaultRepository(tmp_path / "vault.json", Vault, protector)
    return repository, BackupService(
        BackupCodec(protector),
        JsonBackupFileStore(),
        repository.store,
        lambda: "2026-08-29T00:00:00+00:00",
    )


def test_plain_and_encrypted_backup_service_round_trip(tmp_path):
    repository, service = make_service(tmp_path)
    vault = repository.create()
    vault.entries.append(
        OTPEntry(id="otp-1", issuer="Example", account="alice@example.com", secret=SECRET)
    )
    vault.secure_settings = {
        "api_token": "api-token-that-must-not-be-exported",
        "compact_clipboard": "private clipboard",
    }
    repository.initialize(vault, "master-password")

    plain_path = tmp_path / "backup.json"
    encrypted_path = tmp_path / "backup.authbak"
    service.export_plain(str(plain_path), vault)
    service.export_encrypted(str(encrypted_path), vault)

    plain_text = plain_path.read_text(encoding="utf-8")
    encrypted_text = encrypted_path.read_text(encoding="utf-8")
    assert SECRET in plain_text
    assert "alice@example.com" in plain_text
    assert SECRET not in encrypted_text
    for excluded in ("api-token-that-must-not-be-exported", "private clipboard"):
        assert excluded not in plain_text
        assert excluded not in encrypted_text
    assert json.loads(plain_text)["encrypted"] is False
    assert service.load(str(plain_path)).otp_entries[0].secret == SECRET
    assert service.load(str(encrypted_path)).otp_entries[0].secret == SECRET


def test_encrypted_backup_service_requests_password_only_after_device_failure(tmp_path):
    repository, service = make_service(tmp_path, b"source")
    vault = repository.create()
    vault.entries.append(OTPEntry(id="otp-1", issuer="Example", account="alice", secret=SECRET))
    repository.initialize(vault, "master-password")
    backup_path = tmp_path / "backup.authbak"
    service.export_encrypted(str(backup_path), vault)

    _moved_repository, moved_service = make_service(tmp_path / "moved", b"other")
    with pytest.raises(BackupPasswordRequiredError):
        moved_service.load(str(backup_path))
    bundle = moved_service.load(str(backup_path), "master-password")
    assert bundle.otp_entries[0].account == "alice"


@pytest.mark.parametrize("encrypted", [False, True])
def test_backup_service_can_export_only_selected_accounts(tmp_path, encrypted):
    repository, service = make_service(tmp_path)
    vault = repository.create()
    vault.entries.extend(
        [
            OTPEntry(id="otp-1", issuer="Example", account="alice", secret=SECRET),
            OTPEntry(id="otp-2", issuer="Example", account="bob", secret=SECRET, group_ids=["default", "selected-group"]),
        ],
    )
    vault.groups.extend([AccountGroup("selected-group", "Selected"), AccountGroup("other-group", "Other")])
    vault.password_entries.append(PasswordEntry(id="private-password", username="private", password="private"))
    repository.initialize(vault, "master-password")

    path = tmp_path / "selected.json"
    export = service.export_encrypted if encrypted else service.export_plain
    export(str(path), vault, {"otp-2"})

    bundle = service.load(str(path))
    assert [entry.id for entry in bundle.otp_entries] == ["otp-2"]
    assert [entry.account for entry in bundle.otp_entries] == ["bob"]
    assert {group.id for group in bundle.otp_groups} == {"default", "selected-group"}
    assert bundle.password_entries == []
    assert bundle.server_profiles == []


@pytest.mark.parametrize("encrypted", [False, True])
def test_backup_merges_into_existing_vault_and_can_be_reimported(tmp_path, encrypted):
    repository, backup = make_service(tmp_path)
    source = repository.create()
    source.groups.append(AccountGroup("shared-group", "Source group"))
    source.password_groups.append(PasswordGroup("shared-group", "Source passwords"))
    source.entries.extend([
        OTPEntry("conflict-source", "Example", "shared", "GEZDGNBVGY3TQOJQ"),
        OTPEntry("local-id", "Example", "source-only", SECRET, group_ids=["shared-group"]),
        OTPEntry("duplicate", "Example", "duplicate", SECRET),
    ])
    source.password_entries.extend([
        PasswordEntry("conflict-source", "shared", "source-password"),
        PasswordEntry("local-id", "source-only", "new-password", group_ids=["shared-group"]),
        PasswordEntry("duplicate", "duplicate", "duplicate-password"),
    ])
    source.server_profiles.extend([
        ServerProfile("conflict-source", "Shared", "shared.example", username="test", password="source-password"),
        ServerProfile("local-id", "Source", "source.example", username="test", password="new-password"),
        ServerProfile("duplicate", "Duplicate", "duplicate.example", username="test", password="duplicate-password"),
    ])
    repository.initialize(source, "source-password")
    path = tmp_path / ("full.authbak" if encrypted else "full.json")
    export = backup.export_encrypted if encrypted else backup.export_plain
    export(str(path), source)

    target_repository, target_backup = make_service(tmp_path / "target", b"other-device")
    target = target_repository.create()
    target.groups.append(AccountGroup("shared-group", "Local group"))
    target.password_groups.append(PasswordGroup("shared-group", "Local passwords"))
    target.entries.extend([
        OTPEntry("conflict-target", "Example", "shared", SECRET),
        OTPEntry("local-id", "Example", "local-only", SECRET, group_ids=["shared-group"]),
        OTPEntry("duplicate-local", "Example", "duplicate", SECRET),
    ])
    target.password_entries.extend([
        PasswordEntry("conflict-target", "shared", "local-password"),
        PasswordEntry("local-id", "local-only", "only-local", group_ids=["shared-group"]),
        PasswordEntry("duplicate-local", "duplicate", "duplicate-password"),
    ])
    target.server_profiles.extend([
        ServerProfile("conflict-target", "Shared", "shared.example", username="test", password="local-password"),
        ServerProfile("local-id", "Local", "local.example", username="test", password="only-local"),
        ServerProfile("duplicate-local", "Duplicate", "duplicate.example", username="test", password="duplicate-password"),
    ])
    target_repository.initialize(target, "target-password")
    save_count = 0

    def save():
        nonlocal save_count
        target_repository.save(target)
        save_count += 1

    importer = ImportService(target, save, lambda: "2026-12-04T00:00:00Z")
    bundle = target_backup.load(str(path), "source-password" if encrypted else None)
    result = importer.import_bundle(bundle)
    assert result.accounts_added == result.passwords_added == result.servers_added == 1
    assert result.groups_added == result.password_groups_added == 1
    assert result.duplicates_skipped == result.password_duplicates_skipped == 1
    assert result.account_conflicts_skipped == result.password_conflicts_skipped == 1
    assert result.server_conflicts_skipped == int(encrypted)
    assert result.server_duplicates_skipped == 2 - int(encrypted)

    restored = target_repository.create()
    target_repository.load(restored)
    assert [entry.account for entry in restored.entries] == ["shared", "local-only", "duplicate", "source-only"]
    assert [entry.username for entry in restored.password_entries] == ["shared", "local-only", "duplicate", "source-only"]
    assert [profile.name for profile in restored.server_profiles] == ["Shared", "Local", "Duplicate", "Source"]
    assert restored.entries[0].secret == SECRET
    assert restored.password_entries[0].password == restored.server_profiles[0].password == "local-password"
    assert restored.server_profiles[-1].password == ("new-password" if encrypted else "")
    assert restored.entries[-1].id != "local-id"
    assert restored.password_entries[-1].id != "local-id"
    assert restored.server_profiles[-1].id != "local-id"
    assert restored.entries[1].group_ids == ["default", "shared-group"]
    assert restored.password_entries[1].group_ids == ["password-default", "shared-group"]
    assert restored.entries[-1].group_ids == ["default", restored.groups[-1].id]
    assert restored.password_entries[-1].group_ids == ["password-default", restored.password_groups[-1].id]
    assert restored.groups[-1].name == "Source group"
    assert restored.password_groups[-1].name == "Source passwords"

    repeated = importer.import_bundle(bundle)
    assert not repeated.changed
    assert repeated.has_conflicts
    assert save_count == 1
