'use strict';

const test = require('node:test');
const assert = require('node:assert');
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');

const { allowed, flattenArguments, substitute, mavenPath, libraryKey } = require('../src/core/rules');
const { AccountStore, offlineUuid } = require('../src/core/accounts');
const { buildCommand } = require('../src/core/launch');
const { Installer } = require('../src/core/install');

const plain = { encrypt: (s) => `enc:${s}`, decrypt: (s) => s.replace(/^enc:/, '') };
const tmp = () => fs.mkdtempSync(path.join(os.tmpdir(), 'phantom-launcher-'));

test('rules: last matching rule wins, features must match', () => {
  const env = { os: 'windows', arch: 'x86_64', features: {} };
  assert.equal(allowed(undefined, env), true);
  assert.equal(allowed([{ action: 'allow' }, { action: 'disallow', os: { name: 'osx' } }], env), true);
  assert.equal(allowed([{ action: 'allow', os: { name: 'linux' } }], env), false);
  assert.equal(allowed([{ action: 'allow', features: { is_demo_user: true } }], env), false);
  const args = flattenArguments(['--a', { rules: [{ action: 'allow', os: { name: 'windows' } }], value: ['-Dwin=1'] }, { rules: [{ action: 'allow', features: { has_custom_resolution: true } }], value: '--width' }], env);
  assert.deepEqual(args, ['--a', '-Dwin=1']);
});

test('placeholders and maven paths', () => {
  assert.equal(substitute('--username ${auth_player_name} ${missing}', { auth_player_name: 'Meln' }), '--username Meln ${missing}');
  assert.equal(mavenPath('net.fabricmc:fabric-loader:0.20.1'), 'net/fabricmc/fabric-loader/0.20.1/fabric-loader-0.20.1.jar');
  assert.equal(mavenPath('org.lwjgl:lwjgl:3.4.0:natives-windows'), 'org/lwjgl/lwjgl/3.4.0/lwjgl-3.4.0-natives-windows.jar');
  assert.equal(libraryKey('org.ow2.asm:asm:9.8'), 'org.ow2.asm:asm');
});

test('offline UUID matches the vanilla offline-mode algorithm', () => {
  // Known value: UUID.nameUUIDFromBytes("OfflinePlayer:Notch") = b50ad385-829d-3141-a216-7e7d7539ba7f
  assert.equal(offlineUuid('Notch'), 'b50ad385829d3141a2167e7d7539ba7f');
});

test('offline accounts need a verified Microsoft account first; tokens stay encrypted', () => {
  const file = path.join(tmp(), 'accounts.json');
  const store = new AccountStore(file, plain);
  assert.throws(() => store.addOffline('Meln'), /conta Microsoft/);
  store.putMicrosoft({ uuid: 'abc', name: 'Meln', accessToken: 'mc-token', expiresAt: 1, xuid: '1' }, 'ms-refresh');
  assert.equal(store.list().offlineAllowed, true);
  assert.throws(() => store.addOffline('a b'), /nick/);
  store.addOffline('Herobrine_2');
  const reloaded = new AccountStore(file, plain);
  assert.equal(reloaded.list().accounts.length, 2);
  assert.equal(reloaded.selected().name, 'Herobrine_2');
  assert.ok(!JSON.stringify(reloaded.list()).includes('mc-token'), 'list() exposes no tokens');
  assert.ok(fs.readFileSync(file, 'utf8').includes('enc:ms-refresh'), 'tokens are stored through the cipher');
});

test('command line: Fabric main class, Fabric libraries replace vanilla ones, placeholders filled', () => {
  const root = tmp();
  const installer = new Installer(root);
  const vanilla = {
    id: '26.4', type: 'release', mainClass: 'net.minecraft.client.main.Main', assetIndex: { id: '30' },
    libraries: [
      { name: 'org.ow2.asm:asm:9.6', downloads: { artifact: { path: 'org/ow2/asm/asm/9.6/asm-9.6.jar', url: 'u', sha1: 'x' } } },
      { name: 'org.lwjgl:lwjgl:3.4.0:natives-linux', rules: [{ action: 'allow', os: { name: 'linux' } }], downloads: { artifact: { path: 'l.jar', url: 'u' } } },
    ],
    arguments: { jvm: ['-Djava.library.path=${natives_directory}', '-cp', '${classpath}'], game: ['--username', '${auth_player_name}', '--uuid', '${auth_uuid}', '--accessToken', '${auth_access_token}', '--userType', '${user_type}'] },
  };
  const fabric = { id: 'fabric-loader-0.20.1-26.4', mainClass: 'net.fabricmc.loader.impl.launch.knot.KnotClient', libraries: [{ name: 'org.ow2.asm:asm:9.8', url: 'https://maven.fabricmc.net/' }], arguments: { jvm: ['-DFabricMcEmu= net.minecraft.client.main.Main '], game: [] } };
  installer.env = { os: 'windows', arch: 'x86_64', features: {} };
  const libs = installer.libraries(vanilla, fabric);
  assert.equal(libs.length, 1, 'vanilla ASM replaced by Fabric ASM; linux natives skipped on windows');
  assert.ok(libs[0].file.includes('9.8'));
  const cmd = buildCommand({ vanilla, fabric, clientJar: '/c.jar', libs, nativesDir: '/n', assetsDir: '/a' },
    { account: { type: 'offline', name: 'Meln', uuid: 'u1', accessToken: 't0' }, gameDir: '/g', env: installer.env });
  assert.equal(cmd.mainClass, 'net.fabricmc.loader.impl.launch.knot.KnotClient');
  assert.ok(cmd.jvm.includes('-Djava.library.path=/n'));
  assert.deepEqual(cmd.game.slice(0, 2), ['--username', 'Meln']);
  assert.ok(cmd.game.includes('legacy'));
});
