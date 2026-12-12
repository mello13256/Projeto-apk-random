'use strict';

const { spawn } = require('node:child_process');
const crypto = require('node:crypto');
const path = require('node:path');

const { flattenArguments, substitute } = require('./rules');

/** Builds the java command line from the vanilla and Fabric version JSONs. */
function buildCommand(prepared, { account, gameDir, memoryMb = 4096, launcherName = 'PHANTOM-Launcher', launcherVersion = '0.1.0', env }) {
  const { vanilla, fabric, clientJar, libs, nativesDir, assetsDir } = prepared;
  const classpath = [...libs.map((l) => l.file), clientJar].join(path.delimiter);
  const values = {
    auth_player_name: account.name,
    version_name: fabric ? fabric.id : vanilla.id,
    game_directory: gameDir,
    assets_root: assetsDir,
    game_assets: assetsDir,
    assets_index_name: vanilla.assetIndex.id,
    auth_uuid: account.uuid,
    auth_access_token: account.accessToken,
    auth_session: `token:${account.accessToken}:${account.uuid}`,
    clientid: account.clientId || '',
    auth_xuid: account.xuid || '0',
    user_type: account.type === 'microsoft' ? 'msa' : 'legacy',
    version_type: vanilla.type,
    natives_directory: nativesDir,
    launcher_name: launcherName,
    launcher_version: launcherVersion,
    classpath,
    classpath_separator: path.delimiter,
    library_directory: path.dirname(path.dirname(libs[0]?.file || assetsDir)),
    user_properties: '{}',
  };

  const vanillaJvm = vanilla.arguments ? flattenArguments(vanilla.arguments.jvm, env) : ['-Djava.library.path=${natives_directory}', '-cp', '${classpath}'];
  const vanillaGame = vanilla.arguments ? flattenArguments(vanilla.arguments.game, env) : vanilla.minecraftArguments.split(' ');
  const fabricJvm = fabric?.arguments ? flattenArguments(fabric.arguments.jvm, env) : [];
  const fabricGame = fabric?.arguments ? flattenArguments(fabric.arguments.game, env) : [];

  const jvm = [`-Xmx${memoryMb}M`, '-Xms512M', ...fabricJvm, ...vanillaJvm].map((a) => substitute(a, values));
  const game = [...vanillaGame, ...fabricGame].map((a) => substitute(a, values));
  return { mainClass: fabric?.mainClass || vanilla.mainClass, jvm, game };
}

/** Starts the game; returns the child process. Tokens never reach the log callback. */
function launch(javaPath, command, { cwd, onLine = () => {}, secrets = [] }) {
  const args = [...command.jvm, command.mainClass, ...command.game];
  const child = spawn(javaPath, args, { cwd, windowsHide: true });
  const redact = (line) => secrets.filter(Boolean).reduce((l, s) => l.split(s).join('***'), line);
  const pipe = (stream) => {
    let buffer = '';
    stream.setEncoding('utf8');
    stream.on('data', (chunk) => {
      buffer += chunk;
      const lines = buffer.split(/\r?\n/);
      buffer = lines.pop();
      lines.forEach((l) => onLine(redact(l)));
    });
  };
  pipe(child.stdout);
  pipe(child.stderr);
  return child;
}

function randomToken() {
  return crypto.randomBytes(16).toString('hex');
}

module.exports = { buildCommand, launch, randomToken };
