'use strict';

const USER_AGENT = 'PHANTOM-Launcher/0.1 (+https://github.com/mello13256/Projeto-apk-random)';

class HttpError extends Error {
  constructor(message, status, body) {
    super(message);
    this.status = status;
    this.body = body;
  }
}

async function request(url, { method = 'GET', headers = {}, body, form, json, timeoutMs = 30000, signal } = {}) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(new Error(`timeout after ${timeoutMs} ms: ${url}`)), timeoutMs);
  const onAbort = () => controller.abort(signal.reason);

  if (signal) {
    signal.addEventListener('abort', onAbort, { once: true });
  }

  const h = { 'User-Agent': USER_AGENT, ...headers };
  let payload = body;

  if (form) {
    h['Content-Type'] = 'application/x-www-form-urlencoded';
    payload = new URLSearchParams(form).toString();
  } else if (json !== undefined) {
    h['Content-Type'] = 'application/json';
    h.Accept = 'application/json';
    payload = JSON.stringify(json);
  }

  try {
    return await fetch(url, { method, headers: h, body: payload, signal: controller.signal });
  } finally {
    clearTimeout(timer);

    if (signal) {
      signal.removeEventListener('abort', onAbort);
    }
  }
}

async function getJson(url, options = {}) {
  const res = await request(url, options);
  const text = await res.text();
  let data = null;

  try {
    data = text ? JSON.parse(text) : null;
  } catch {
    data = null;
  }

  if (!res.ok) {
    throw new HttpError(`HTTP ${res.status} from ${new URL(url).host}`, res.status, data ?? text);
  }

  return data;
}

module.exports = { request, getJson, HttpError, USER_AGENT };
