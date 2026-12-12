'use strict';

const crypto = require('node:crypto');
const fs = require('node:fs');
const fsp = require('node:fs/promises');
const path = require('node:path');
const { execFile } = require('node:child_process');
const { promisify } = require('node:util');
const AdmZip = require('adm-zip');

const { request, getJson } = require('./http');
const { allowed, mavenPath, libraryKey, osName } = require('./rules');

const MANIFEST = 'https://piston-meta.mojang.com/mc/game/version_manifest_v2.json';
const FABRIC_META = 'https://meta.fabricmc.net/v2';
const MODRINTH = 'https://api.modrinth.com/v2';
const ADOPTIUM = 'https://api.adoptium.net/v3';
const ASSETS = 'https://resources.download.minecraft.net';

/**
 * Installs (and repairs) everything a launch needs under one directory:
 * versions/, libraries/, assets/, runtime/ (Java), natives/ and the game folder with its mods.
 * Every download is verified against the hash its manifest gives.
 */
class Installer {
  constructor(root, { onProgress = () => {}, log = () => {} } = {}) {
    this.root = path.resolve(root);
    this.onProgress = onProgress;
    this.log = log;
    this.env = { os: osName(), arch: process.arch === 'x64' ? 'x86_64' : process.arch, features: {} };
  }

  p(...parts) {
    return path.join(this.root, ...parts);
  }

  async json(url, cacheFile) {
    try {
      const data = await getJson(url, { timeoutMs: 30000 });

      if (cacheFile) {
        await fsp.mkdir(path.dirname(cacheFile), { recursive: true });
        await fsp.writeFile(cacheFile, JSON.stringify(data));
      }

      return data;
    } catch (e) {
      // Offline after a first install: the cached copy is enough to launch.
      if (cacheFile && fs.existsSync(cacheFile)) {
        this.log(`Using cached ${path.basename(cacheFile)} (${e.message})`);
        return JSON.parse(await fsp.readFile(cacheFile, 'utf8'));
      }

      throw e;
    }
  }

  static async sha(file, algorithm) {
    const hash = crypto.createHash(algorithm);
    await new Promise((resolve, reject) => {
      fs.createReadStream(file).on('data', (d) => hash.update(d)).on('end', resolve).on('error', reject);
    });
    return hash.digest('hex');
  }

  /** Downloads many files with limited concurrency; skips files that already match. */
  async downloadAll(phase, items, concurrency = 12) {
    let done = 0;
    let index = 0;
    const total = items.length;
    this.onProgress({ phase, done, total });

    const worker = async () => {
      while (index < items.length) {
        const item = items[index++];
        await this.download(item);
        done++;

        if (done === total || done % 8 === 0) {
          this.onProgress({ phase, done, total });
        }
      }
    };

    await Promise.all(Array.from({ length: Math.min(concurrency, items.length) }, worker));
    this.onProgress({ phase, done: total, total });
  }

  async download({ url, file, sha1, sha256, size }) {
    if (fs.existsSync(file)) {
      if (sha1 && (await Installer.sha(file, 'sha1')) === sha1) {
        return;
      }

      if (sha256 && (await Installer.sha(file, 'sha256')) === sha256) {
        return;
      }

      if (!sha1 && !sha256 && (!size || fs.statSync(file).size === size)) {
        return;
      }
    }

    await fsp.mkdir(path.dirname(file), { recursive: true });
    let lastError;

    for (let attempt = 1; attempt <= 3; attempt++) {
      try {
        const res = await request(url, { timeoutMs: 120000 });

        if (!res.ok) {
          throw new Error(`HTTP ${res.status} for ${url}`);
        }

        const buffer = Buffer.from(await res.arrayBuffer());
        const check = sha1 ? ['sha1', sha1] : sha256 ? ['sha256', sha256] : null;

        if (check && crypto.createHash(check[0]).update(buffer).digest('hex') !== check[1]) {
          throw new Error(`hash mismatch for ${url}`);
        }

        const tmp = `${file}.part`;
        await fsp.writeFile(tmp, buffer);
        await fsp.rename(tmp, file);
        return;
      } catch (e) {
        lastError = e;
        await new Promise((r) => setTimeout(r, 500 * attempt));
      }
    }

    throw new Error(`Falha ao baixar ${path.basename(file)}: ${lastError.message}`);
  }

  async vanilla(gameVersion) {
    const manifest = await this.json(MANIFEST, this.p('versions', 'version_manifest_v2.json'));
    const entry = manifest.versions.find((v) => v.id === gameVersion);

    if (!entry) {
      throw new Error(`A versão ${gameVersion} não existe no manifesto da Mojang.`);
    }

    return this.json(entry.url, this.p('versions', gameVersion, `${gameVersion}.json`));
  }

  async fabric(gameVersion, loaderVersion) {
    const loader = loaderVersion || (await this.json(`${FABRIC_META}/versions/loader/${gameVersion}`)).find((l) => l.loader.stable)?.loader.version;

    if (!loader) {
      throw new Error(`O Fabric ainda não tem loader para ${gameVersion}.`);
    }

    const id = `fabric-loader-${loader}-${gameVersion}`;
    return this.json(`${FABRIC_META}/versions/loader/${gameVersion}/${loader}/profile/json`, this.p('versions', id, `${id}.json`));
  }

  /** Vanilla + Fabric libraries, with Fabric's copy winning when both ship the same library. */
  libraries(vanilla, fabric) {
    const byKey = new Map();

    for (const lib of fabric?.libraries || []) {
      const rel = mavenPath(lib.name);
      byKey.set(libraryKey(lib.name), { name: lib.name, file: this.p('libraries', rel), url: `${(lib.url || 'https://maven.fabricmc.net/').replace(/\/?$/, '/')}${rel}`, sha1: lib.sha1, size: lib.size });
    }

    for (const lib of vanilla.libraries || []) {
      if (!allowed(lib.rules, this.env) || !lib.downloads?.artifact) {
        continue;
      }

      const key = libraryKey(lib.name);

      if (byKey.has(key)) {
        continue;
      }

      const a = lib.downloads.artifact;
      byKey.set(key, { name: lib.name, file: this.p('libraries', a.path), url: a.url, sha1: a.sha1, size: a.size, natives: /natives-/.test(lib.name) });
    }

    return [...byKey.values()];
  }

  async assets(vanilla) {
    const index = vanilla.assetIndex;
    const indexFile = this.p('assets', 'indexes', `${index.id}.json`);
    await this.download({ url: index.url, file: indexFile, sha1: index.sha1 });
    const objects = JSON.parse(await fsp.readFile(indexFile, 'utf8')).objects;
    const items = Object.values(objects).map(({ hash, size }) => ({
      url: `${ASSETS}/${hash.slice(0, 2)}/${hash}`, file: this.p('assets', 'objects', hash.slice(0, 2), hash), sha1: hash, size,
    }));
    await this.downloadAll('assets', items, 24);
  }

  /** Eclipse Temurin JRE of the major version the game asks for, from the Adoptium API. */
  async java(major) {
    const dir = this.p('runtime', `java-${major}`);
    const exe = process.platform === 'win32' ? 'javaw.exe' : 'java';
    const existing = findFile(dir, exe);

    if (existing) {
      return existing;
    }

    this.onProgress({ phase: 'java', done: 0, total: 1 });
    const os = process.platform === 'win32' ? 'windows' : process.platform === 'darwin' ? 'mac' : 'linux';
    const arch = process.arch === 'arm64' ? 'aarch64' : 'x64';
    let assets = await getJson(`${ADOPTIUM}/assets/latest/${major}/hotspot?architecture=${arch}&image_type=jre&os=${os}&vendor=eclipse`);

    if (!assets.length) {
      assets = await getJson(`${ADOPTIUM}/assets/latest/${major}/hotspot?architecture=${arch}&image_type=jdk&os=${os}&vendor=eclipse`);
    }

    if (!assets.length) {
      throw new Error(`Não encontrei Java ${major} para ${os}/${arch}.`);
    }

    const pkg = assets[0].binary.package;
    const archive = this.p('runtime', pkg.name);
    await this.download({ url: pkg.link, file: archive, sha256: pkg.checksum, size: pkg.size });
    await fsp.mkdir(dir, { recursive: true });
    await promisify(execFile)('tar', ['-xf', archive, '-C', dir]);
    await fsp.rm(archive, { force: true });
    const java = findFile(dir, exe);

    if (!java) {
      throw new Error('O Java baixado não tem o executável esperado.');
    }

    this.onProgress({ phase: 'java', done: 1, total: 1 });
    return java;
  }

  /** Extracts native libraries (dll/so/dylib) of natives-* jars, skipping META-INF. */
  extractNatives(libs, dir) {
    fs.rmSync(dir, { recursive: true, force: true });
    fs.mkdirSync(dir, { recursive: true });

    for (const lib of libs.filter((l) => l.natives)) {
      const zip = new AdmZip(lib.file);

      for (const entry of zip.getEntries()) {
        if (!entry.isDirectory && !entry.entryName.startsWith('META-INF/') && /\.(dll|so|dylib|jnilib)$/.test(entry.entryName)) {
          fs.writeFileSync(path.join(dir, path.basename(entry.entryName)), entry.getData());
        }
      }
    }
  }

  /** Fabric API from Modrinth and the bundled PHANTOM jar into the game's mods folder. */
  async mods(gameVersion, gameDir, bundledJars) {
    const modsDir = path.join(gameDir, 'mods');
    await fsp.mkdir(modsDir, { recursive: true });
    const query = `loaders=${encodeURIComponent('["fabric"]')}&game_versions=${encodeURIComponent(JSON.stringify([gameVersion]))}`;
    const versions = await this.json(`${MODRINTH}/project/fabric-api/version?${query}`, this.p('cache', `fabric-api-${gameVersion}.json`));

    if (!versions.length) {
      throw new Error(`O Fabric API ainda não tem versão para ${gameVersion}.`);
    }

    const file = versions[0].files.find((f) => f.primary) || versions[0].files[0];

    for (const old of fs.readdirSync(modsDir).filter((f) => f.startsWith('fabric-api-') && f !== file.filename)) {
      fs.rmSync(path.join(modsDir, old));
    }

    await this.download({ url: file.url, file: path.join(modsDir, file.filename), sha1: file.hashes.sha1 });

    for (const jar of bundledJars) {
      const name = path.basename(jar);
      const prefix = name.replace(/-\d.*$/, '-');

      for (const old of fs.readdirSync(modsDir).filter((f) => f.startsWith(prefix) && f !== name)) {
        fs.rmSync(path.join(modsDir, old));
      }

      fs.copyFileSync(jar, path.join(modsDir, name));
    }
  }

  /** Full install for one profile; returns what the launch step needs. */
  async prepare({ gameVersion, loaderVersion, gameDir, bundledJars = [], javaPath }) {
    this.onProgress({ phase: 'metadata', done: 0, total: 1 });
    const vanilla = await this.vanilla(gameVersion);
    const fabric = await this.fabric(gameVersion, loaderVersion);
    this.onProgress({ phase: 'metadata', done: 1, total: 1 });

    const java = javaPath || (await this.java(vanilla.javaVersion?.majorVersion || 25));
    const clientJar = this.p('versions', gameVersion, `${gameVersion}.jar`);
    const libs = this.libraries(vanilla, fabric);
    await this.downloadAll('libraries', [{ url: vanilla.downloads.client.url, file: clientJar, sha1: vanilla.downloads.client.sha1 }, ...libs]);
    await this.assets(vanilla);
    this.onProgress({ phase: 'mods', done: 0, total: 1 });
    await this.mods(gameVersion, gameDir, bundledJars);
    this.onProgress({ phase: 'mods', done: 1, total: 1 });
    const nativesDir = this.p('natives', gameVersion);
    this.extractNatives(libs, nativesDir);
    return { vanilla, fabric, java, clientJar, libs, nativesDir, assetsDir: this.p('assets') };
  }
}

function findFile(dir, name) {
  if (!fs.existsSync(dir)) {
    return null;
  }

  const stack = [dir];

  while (stack.length) {
    const current = stack.pop();

    for (const entry of fs.readdirSync(current, { withFileTypes: true })) {
      const full = path.join(current, entry.name);

      if (entry.isDirectory()) {
        stack.push(full);
      } else if (entry.name === name && path.basename(path.dirname(full)) === 'bin') {
        return full;
      }
    }
  }

  return null;
}

module.exports = { Installer, findFile };
