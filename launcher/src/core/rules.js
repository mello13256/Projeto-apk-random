'use strict';

/** Mojang version-JSON rules and argument templates. */

function osName(platform = process.platform) {
  return platform === 'win32' ? 'windows' : platform === 'darwin' ? 'osx' : 'linux';
}

/** Evaluates a "rules" array: the last matching rule wins; no rules = allowed. */
function allowed(rules, env) {
  if (!Array.isArray(rules) || rules.length === 0) {
    return true;
  }

  let result = false;

  for (const rule of rules) {
    let matches = true;

    if (rule.os) {
      if (rule.os.name && rule.os.name !== env.os) {
        matches = false;
      }

      if (rule.os.arch && rule.os.arch !== env.arch) {
        matches = false;
      }
    }

    if (rule.features) {
      for (const [feature, value] of Object.entries(rule.features)) {
        if (Boolean(env.features?.[feature]) !== value) {
          matches = false;
        }
      }
    }

    if (matches) {
      result = rule.action === 'allow';
    }
  }

  return result;
}

/** Flattens "arguments.jvm/game" entries (strings or {rules, value}) for this environment. */
function flattenArguments(list, env) {
  const out = [];

  for (const entry of list || []) {
    if (typeof entry === 'string') {
      out.push(entry);
    } else if (allowed(entry.rules, env)) {
      out.push(...(Array.isArray(entry.value) ? entry.value : [entry.value]));
    }
  }

  return out;
}

function substitute(arg, values) {
  return arg.replace(/\$\{([a-zA-Z_]+)\}/g, (match, key) => (key in values ? String(values[key]) : match));
}

/** "group:artifact:version[:classifier][@ext]" → relative maven path. */
function mavenPath(coordinate) {
  let [coords, ext = 'jar'] = coordinate.split('@');
  const [group, artifact, version, classifier] = coords.split(':');
  const file = `${artifact}-${version}${classifier ? `-${classifier}` : ''}.${ext}`;
  return `${group.replace(/\./g, '/')}/${artifact}/${version}/${file}`;
}

/** group:artifact[:classifier] — the identity used to let Fabric's libraries replace vanilla ones. */
function libraryKey(coordinate) {
  const [group, artifact, , classifier] = coordinate.split('@')[0].split(':');
  return `${group}:${artifact}${classifier ? `:${classifier}` : ''}`;
}

module.exports = { osName, allowed, flattenArguments, substitute, mavenPath, libraryKey };
