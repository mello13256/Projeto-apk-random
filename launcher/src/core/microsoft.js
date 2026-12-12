'use strict';

/**
 * Microsoft → Xbox Live → Minecraft sign-in (device code flow), as documented in the Minecraft Wiki's
 * "Microsoft Authentication Scheme". Needs an Azure application (client) ID that Mojang has approved for the
 * Minecraft services API; unapproved IDs get HTTP 403 from login_with_xbox.
 */
const { request, getJson, HttpError } = require('./http');

const AUTHORITY = 'https://login.microsoftonline.com/consumers/oauth2/v2.0';
const SCOPE = 'XboxLive.signin offline_access';

class AuthError extends Error {
  constructor(code, message) {
    super(message);
    this.code = code;
  }
}

async function startDeviceCode(clientId) {
  if (!clientId) {
    throw new AuthError('no_client_id', 'Configure o Client ID do Azure em Configurações antes de entrar com a Microsoft.');
  }

  const data = await getJson(`${AUTHORITY}/devicecode`, { method: 'POST', form: { client_id: clientId, scope: SCOPE } });
  return {
    deviceCode: data.device_code,
    userCode: data.user_code,
    verificationUri: data.verification_uri,
    expiresIn: data.expires_in,
    interval: data.interval || 5,
  };
}

const sleep = (ms, signal) => new Promise((resolve, reject) => {
  const t = setTimeout(resolve, ms);
  signal?.addEventListener('abort', () => {
    clearTimeout(t);
    reject(new AuthError('cancelled', 'Login cancelado.'));
  }, { once: true });
});

/** Polls until the user finishes signing in at the verification page. Returns Microsoft OAuth tokens. */
async function pollDeviceCode(clientId, code, signal) {
  let interval = code.interval;
  const deadline = Date.now() + code.expiresIn * 1000;

  while (Date.now() < deadline) {
    await sleep(interval * 1000, signal);
    const res = await request(`${AUTHORITY}/token`, {
      method: 'POST',
      form: { grant_type: 'urn:ietf:params:oauth:grant-type:device_code', client_id: clientId, device_code: code.deviceCode },
      signal,
    });
    const data = await res.json().catch(() => ({}));

    if (res.ok) {
      return { accessToken: data.access_token, refreshToken: data.refresh_token };
    }

    switch (data.error) {
      case 'authorization_pending':
        break;
      case 'slow_down':
        interval += 5;
        break;
      case 'authorization_declined':
        throw new AuthError('declined', 'Você recusou o login na página da Microsoft.');
      case 'expired_token':
        throw new AuthError('expired', 'O código expirou. Tente de novo.');
      default:
        throw new AuthError('microsoft', `Microsoft recusou o login: ${data.error_description || data.error || res.status}`);
    }
  }

  throw new AuthError('expired', 'O código expirou. Tente de novo.');
}

async function refreshMicrosoft(clientId, refreshToken) {
  try {
    const data = await getJson(`${AUTHORITY}/token`, {
      method: 'POST',
      form: { grant_type: 'refresh_token', client_id: clientId, refresh_token: refreshToken, scope: SCOPE },
    });
    return { accessToken: data.access_token, refreshToken: data.refresh_token || refreshToken };
  } catch (e) {
    throw new AuthError('refresh', 'A sessão Microsoft expirou. Entre de novo nessa conta.');
  }
}

const XSTS_ERRORS = {
  2148916233: 'Essa conta Microsoft não tem perfil Xbox. Entre uma vez em xbox.com para criar.',
  2148916235: 'O Xbox Live não está disponível no país da conta.',
  2148916236: 'A conta precisa de verificação de idade (Coreia do Sul).',
  2148916237: 'A conta precisa de verificação de idade (Coreia do Sul).',
  2148916238: 'Conta de menor de idade: um adulto precisa adicioná-la a uma Família Microsoft.',
};

/** Microsoft access token → Minecraft access token, ownership and profile. */
async function minecraftLogin(msAccessToken) {
  const xbl = await getJson('https://user.auth.xboxlive.com/user/authenticate', {
    method: 'POST',
    json: { Properties: { AuthMethod: 'RPS', SiteName: 'user.auth.xboxlive.com', RpsTicket: `d=${msAccessToken}` }, RelyingParty: 'http://auth.xboxlive.com', TokenType: 'JWT' },
  });

  let xsts;

  try {
    xsts = await getJson('https://xsts.auth.xboxlive.com/xsts/authorize', {
      method: 'POST',
      json: { Properties: { SandboxId: 'RETAIL', UserTokens: [xbl.Token] }, RelyingParty: 'rp://api.minecraftservices.com/', TokenType: 'JWT' },
    });
  } catch (e) {
    const code = e.body && e.body.XErr;
    throw new AuthError('xsts', XSTS_ERRORS[code] || `O Xbox Live recusou o login (${code || e.status}).`);
  }

  const uhs = xsts.DisplayClaims.xui[0].uhs;
  let mc;

  try {
    mc = await getJson('https://api.minecraftservices.com/authentication/login_with_xbox', {
      method: 'POST',
      json: { identityToken: `XBL3.0 x=${uhs};${xsts.Token}` },
    });
  } catch (e) {
    if (e instanceof HttpError && e.status === 403) {
      throw new AuthError('app_not_permitted', 'Este Client ID ainda não foi aprovado pela Mojang para a API do Minecraft (aka.ms/AppRegInfo).');
    }

    throw new AuthError('minecraft', `Os servidores do Minecraft recusaram o login (${e.status || e.message}).`);
  }

  const auth = { Authorization: `Bearer ${mc.access_token}` };
  const ent = await getJson('https://api.minecraftservices.com/entitlements/mcstore', { headers: auth });
  const owns = Array.isArray(ent.items) && ent.items.some((i) => i.name === 'game_minecraft' || i.name === 'product_minecraft');

  if (!owns) {
    throw new AuthError('not_owned', 'Essa conta Microsoft não tem o Minecraft: Java Edition.');
  }

  let profile;

  try {
    profile = await getJson('https://api.minecraftservices.com/minecraft/profile', { headers: auth });
  } catch (e) {
    if (e.status === 404) {
      throw new AuthError('no_profile', 'A conta tem o jogo mas ainda não escolheu um nome. Abra o launcher oficial uma vez para criar o perfil.');
    }

    throw e;
  }

  return {
    accessToken: mc.access_token,
    expiresAt: Date.now() + (mc.expires_in || 86400) * 1000,
    uuid: profile.id,
    name: profile.name,
    xuid: xsts.DisplayClaims.xui[0].xid || '0',
  };
}

module.exports = { startDeviceCode, pollDeviceCode, refreshMicrosoft, minecraftLogin, AuthError };
