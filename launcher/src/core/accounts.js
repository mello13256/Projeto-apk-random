'use strict';

const crypto = require('node:crypto');
const fs = require('node:fs');
const path = require('node:path');

const NAME = /^[A-Za-z0-9_]{3,16}$/;

/** Same UUID the vanilla server gives an offline player: UUID v3 of "OfflinePlayer:<name>". */
function offlineUuid(name) {
  const hash = crypto.createHash('md5').update(`OfflinePlayer:${name}`, 'utf8').digest();
  hash[6] = (hash[6] & 0x0f) | 0x30;
  hash[8] = (hash[8] & 0x3f) | 0x80;
  return hash.toString('hex');
}

/**
 * Accounts on disk. Microsoft tokens are encrypted with the provided cipher (Electron safeStorage: DPAPI on
 * Windows). Offline profiles are only allowed once a Microsoft account that owns Minecraft has been verified
 * on this launcher, the same rule other launchers such as Prism Launcher follow.
 */
class AccountStore {
  constructor(file, cipher) {
    this.file = file;
    this.cipher = cipher;
    this.data = { accounts: [], selected: null, ownershipVerified: false };
    this.load();
  }

  load() {
    try {
      const raw = JSON.parse(fs.readFileSync(this.file, 'utf8'));
      this.data = { accounts: [], selected: null, ownershipVerified: false, ...raw };
    } catch {
      // First start or unreadable file: start empty.
    }
  }

  save() {
    fs.mkdirSync(path.dirname(this.file), { recursive: true });
    const tmp = `${this.file}.tmp`;
    fs.writeFileSync(tmp, JSON.stringify(this.data, null, 2));
    fs.renameSync(tmp, this.file);
  }

  /** Account list without any token, safe to send to the interface. */
  list() {
    return {
      selected: this.data.selected,
      offlineAllowed: this.offlineAllowed(),
      accounts: this.data.accounts.map((a) => ({ id: a.id, type: a.type, name: a.name, uuid: a.uuid, addedAt: a.addedAt })),
    };
  }

  offlineAllowed() {
    return this.data.ownershipVerified === true;
  }

  get(id) {
    return this.data.accounts.find((a) => a.id === id) || null;
  }

  selected() {
    return this.get(this.data.selected) || this.data.accounts[0] || null;
  }

  select(id) {
    if (this.get(id)) {
      this.data.selected = id;
      this.save();
    }
  }

  remove(id) {
    this.data.accounts = this.data.accounts.filter((a) => a.id !== id);

    if (this.data.selected === id) {
      this.data.selected = this.data.accounts[0]?.id || null;
    }

    this.save();
  }

  /** Stores a verified Microsoft login (the caller has already checked game ownership). */
  putMicrosoft(login, msRefreshToken) {
    const id = `ms:${login.uuid}`;
    const existing = this.get(id);
    const account = {
      id,
      type: 'microsoft',
      name: login.name,
      uuid: login.uuid,
      xuid: login.xuid,
      addedAt: existing?.addedAt || Date.now(),
      refreshToken: this.cipher.encrypt(msRefreshToken),
      accessToken: this.cipher.encrypt(login.accessToken),
      expiresAt: login.expiresAt,
    };
    this.data.accounts = this.data.accounts.filter((a) => a.id !== id).concat(account);
    this.data.selected = id;
    this.data.ownershipVerified = true;
    this.save();
    return account;
  }

  addOffline(name) {
    if (!this.offlineAllowed()) {
      throw new Error('Para jogar offline, entre antes com uma conta Microsoft que tenha o Minecraft.');
    }

    if (!NAME.test(name)) {
      throw new Error('O nick precisa ter de 3 a 16 caracteres: letras, números ou _.');
    }

    const id = `offline:${name.toLowerCase()}`;
    const account = { id, type: 'offline', name, uuid: offlineUuid(name), addedAt: Date.now() };
    this.data.accounts = this.data.accounts.filter((a) => a.id !== id).concat(account);
    this.data.selected = id;
    this.save();
    return account;
  }

  secrets(account) {
    return {
      refreshToken: account.refreshToken ? this.cipher.decrypt(account.refreshToken) : null,
      accessToken: account.accessToken ? this.cipher.decrypt(account.accessToken) : null,
    };
  }

  updateTokens(id, login, msRefreshToken) {
    const a = this.get(id);

    if (!a) {
      return;
    }

    a.name = login.name;
    a.accessToken = this.cipher.encrypt(login.accessToken);
    a.refreshToken = this.cipher.encrypt(msRefreshToken);
    a.expiresAt = login.expiresAt;
    this.save();
  }
}

module.exports = { AccountStore, offlineUuid, NAME };
