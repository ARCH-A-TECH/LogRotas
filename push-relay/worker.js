/**
 * Log Rota – relay de push (Cloudflare Workers, plano gratuito)
 *
 * Rotas:
 *   POST /notify             – alerta de lotação crítica (Log Rota Pro)
 *   POST /notify-ocorrencia  – nova ocorrência reportada por motorista (as duas versões)
 *
 * O app chama POST /notify depois de gravar um alerta crítico no Firestore.
 * O Worker:
 *   1. valida o ID token do Firebase do usuário (cabeçalho Authorization: Bearer …);
 *   2. lê o alerta no Firestore (não confia nos dados enviados pelo app);
 *   3. lê config/regrasAlerta para saber quem recebe (pushSupervisor / pushGerente);
 *   4. envia o push pela FCM HTTP v1 API para os tópicos alertas-supervisor e alertas-gerente.
 *
 * A credencial da conta de serviço fica só aqui, como secret:
 *   npx wrangler secret put FIREBASE_SERVICE_ACCOUNT   (cole o JSON inteiro da chave)
 */

const JWKS_URL = "https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com";
const SCOPES = "https://www.googleapis.com/auth/firebase.messaging https://www.googleapis.com/auth/datastore";

let cacheToken = { valor: null, expira: 0 };
let cacheJwks = { chaves: null, expira: 0 };

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (request.method === "GET" && url.pathname === "/") return json({ ok: true, servico: "logrota-push-relay" });
    if (request.method === "POST" && url.pathname === "/notify-ocorrencia") return notificarOcorrencia(request, env);
    if (request.method !== "POST" || url.pathname !== "/notify") return json({ erro: "Rota não encontrada" }, 404);

    try {
      const projeto = env.FIREBASE_PROJECT_ID;
      if (!projeto || !env.FIREBASE_SERVICE_ACCOUNT) return json({ erro: "Worker sem configuração" }, 500);

      // 1) Quem está chamando?
      const auth = request.headers.get("Authorization") || "";
      const idToken = auth.startsWith("Bearer ") ? auth.slice(7) : null;
      if (!idToken) return json({ erro: "Sem token" }, 401);
      const usuario = await verificarIdToken(idToken, projeto);
      if (!usuario) return json({ erro: "Token inválido" }, 401);

      const corpo = await request.json().catch(() => ({}));
      const alertaId = String(corpo.alertaId || "");
      if (!/^[A-Za-z0-9_-]{1,64}$/.test(alertaId)) return json({ erro: "alertaId inválido" }, 400);

      const sa = JSON.parse(env.FIREBASE_SERVICE_ACCOUNT);
      const accessToken = await obterAccessToken(sa);

      // 2) O alerta existe e é recente?
      const alerta = await lerDocumento(projeto, `alertas/${alertaId}`, accessToken);
      if (!alerta) return json({ erro: "Alerta não encontrado" }, 404);
      const criadoEm = Date.parse(alerta.criadoEm?.timestampValue || "");
      if (!criadoEm || Date.now() - criadoEm > 10 * 60 * 1000) return json({ erro: "Alerta antigo" }, 409);
      const armazemId = alerta.armazemId?.stringValue || "";
      const percentual = String(alerta.percentual?.integerValue ?? alerta.percentual?.doubleValue ?? "");
      const armazem = await lerDocumento(projeto, `armazens/${armazemId}`, accessToken);
      const armazemNome = armazem?.nome?.stringValue || corpo.armazemNome || "Armazém";

      // 3) Quem recebe?
      const regras = (await lerDocumento(projeto, "config/regrasAlerta", accessToken)) || {};
      const topicos = [];
      if (regras.pushSupervisor?.booleanValue !== false) topicos.push("alertas-supervisor");
      if (regras.pushGerente?.booleanValue !== false) topicos.push("alertas-gerente");

      // 4) Envia (mensagem de dados: o app monta a notificação e abre a central de alertas)
      const enviados = [];
      for (const topic of topicos) {
        const r = await fetch(`https://fcm.googleapis.com/v1/projects/${projeto}/messages:send`, {
          method: "POST",
          headers: { "Authorization": `Bearer ${accessToken}`, "Content-Type": "application/json" },
          body: JSON.stringify({
            message: {
              topic,
              data: { tipo: "alerta_critico", alertaId, armazemId, armazemNome, percentual },
              android: { priority: "HIGH", ttl: "3600s" },
            },
          }),
        });
        enviados.push({ topic, status: r.status });
      }
      return json({ ok: true, enviados });
    } catch (e) {
      return json({ erro: "Falha no relay", detalhe: String(e && e.message || e) }, 500);
    }
  },
};

/** Nova ocorrência: lê no Firestore (não confia no app) e avisa supervisor e gerente conforme config/regrasAlerta. */
async function notificarOcorrencia(request, env) {
  try {
    const projeto = env.FIREBASE_PROJECT_ID;
    if (!projeto || !env.FIREBASE_SERVICE_ACCOUNT) return json({ erro: "Worker sem configuração" }, 500);
    const auth = request.headers.get("Authorization") || "";
    const idToken = auth.startsWith("Bearer ") ? auth.slice(7) : null;
    const usuario = idToken && (await verificarIdToken(idToken, projeto));
    if (!usuario) return json({ erro: "Token inválido" }, 401);

    const corpo = await request.json().catch(() => ({}));
    const ocorrenciaId = String(corpo.ocorrenciaId || "");
    if (!/^[A-Za-z0-9_-]{1,64}$/.test(ocorrenciaId)) return json({ erro: "ocorrenciaId inválido" }, 400);

    const accessToken = await obterAccessToken(JSON.parse(env.FIREBASE_SERVICE_ACCOUNT));
    const o = await lerDocumento(projeto, `ocorrencias/${ocorrenciaId}`, accessToken);
    if (!o) return json({ erro: "Ocorrência não encontrada" }, 404);
    // Só quem reportou pode disparar o aviso, e só para ocorrências recentes
    if (o.motoristaId?.stringValue !== usuario.sub) return json({ erro: "Sem permissão" }, 403);
    const criada = Date.parse(o.criadaEm?.timestampValue || "");
    if (!criada || Date.now() - criada > 10 * 60 * 1000) return json({ erro: "Ocorrência antiga" }, 409);

    const motorista = await lerDocumento(projeto, `usuarios/${usuario.sub}`, accessToken);
    const entregaId = o.entregaId?.stringValue || "";
    const entrega = entregaId ? await lerDocumento(projeto, `entregas/${entregaId}`, accessToken) : null;
    const regras = (await lerDocumento(projeto, "config/regrasAlerta", accessToken)) || {};
    const topicos = [];
    if (regras.ocorrenciaSupervisor?.booleanValue !== false) topicos.push("alertas-supervisor");
    if (regras.ocorrenciaGerente?.booleanValue !== false) topicos.push("alertas-gerente");

    const tipos = { ATRASO: "Atraso", ARMAZEM_LOTADO: "Armazém lotado", PROBLEMA_CAMINHAO: "Problema no caminhão", OUTRO: "Outro" };
    const data = {
      tipo: "ocorrencia",
      ocorrenciaId,
      tipoOcorrencia: tipos[o.tipo?.stringValue] || "Ocorrência",
      motorista: motorista?.nome?.stringValue || "Motorista",
      numeroEntrega: String(entrega?.numero?.integerValue ?? ""),
      observacao: (o.observacao?.stringValue || "").slice(0, 120),
      temFoto: String(o.temFoto?.booleanValue === true),
    };
    const enviados = [];
    for (const topic of topicos) {
      const r = await fetch(`https://fcm.googleapis.com/v1/projects/${projeto}/messages:send`, {
        method: "POST",
        headers: { "Authorization": `Bearer ${accessToken}`, "Content-Type": "application/json" },
        body: JSON.stringify({ message: { topic, data, android: { priority: "HIGH", ttl: "3600s" } } }),
      });
      enviados.push({ topic, status: r.status });
    }
    return json({ ok: true, enviados });
  } catch (e) {
    return json({ erro: "Falha no relay", detalhe: String(e && e.message || e) }, 500);
  }
}

// ---------------- utilitários ----------------

function json(obj, status = 200) {
  return new Response(JSON.stringify(obj), { status, headers: { "Content-Type": "application/json; charset=utf-8" } });
}

function b64urlParaBytes(s) {
  s = s.replace(/-/g, "+").replace(/_/g, "/");
  while (s.length % 4) s += "=";
  const bin = atob(s);
  return Uint8Array.from(bin, (c) => c.charCodeAt(0));
}

function bytesParaB64url(bytes) {
  let bin = "";
  new Uint8Array(bytes).forEach((b) => (bin += String.fromCharCode(b)));
  return btoa(bin).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

const textoB64url = (t) => bytesParaB64url(new TextEncoder().encode(t));
const decodificarJson = (parte) => JSON.parse(new TextDecoder().decode(b64urlParaBytes(parte)));

/** Valida o ID token do Firebase Auth (RS256, chaves públicas do Google). Retorna o payload ou null. */
export async function verificarIdToken(token, projeto, jwksFornecido) {
  const partes = token.split(".");
  if (partes.length !== 3) return null;
  const [h, p, s] = partes;
  const header = decodificarJson(h);
  const payload = decodificarJson(p);
  if (header.alg !== "RS256") return null;

  const agora = Math.floor(Date.now() / 1000);
  if (payload.aud !== projeto) return null;
  if (payload.iss !== `https://securetoken.google.com/${projeto}`) return null;
  if (!payload.sub || payload.exp <= agora || payload.iat > agora + 300) return null;

  const jwks = jwksFornecido || (await buscarJwks());
  const jwk = jwks.find((k) => k.kid === header.kid);
  if (!jwk) return null;
  const chave = await crypto.subtle.importKey("jwk", jwk, { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["verify"]);
  const ok = await crypto.subtle.verify("RSASSA-PKCS1-v1_5", chave, b64urlParaBytes(s), new TextEncoder().encode(`${h}.${p}`));
  return ok ? payload : null;
}

async function buscarJwks() {
  if (cacheJwks.chaves && Date.now() < cacheJwks.expira) return cacheJwks.chaves;
  const r = await fetch(JWKS_URL);
  const { keys } = await r.json();
  cacheJwks = { chaves: keys, expira: Date.now() + 60 * 60 * 1000 };
  return keys;
}

/** Assina um JWT com a conta de serviço e troca por um access token OAuth2. */
export async function assinarJwtServico(sa, agora = Math.floor(Date.now() / 1000)) {
  const header = { alg: "RS256", typ: "JWT", kid: sa.private_key_id };
  const claims = { iss: sa.client_email, scope: SCOPES, aud: "https://oauth2.googleapis.com/token", iat: agora, exp: agora + 3600 };
  const entrada = `${textoB64url(JSON.stringify(header))}.${textoB64url(JSON.stringify(claims))}`;
  const pem = sa.private_key.replace(/-----[^-]+-----/g, "").replace(/\s+/g, "");
  const der = Uint8Array.from(atob(pem), (c) => c.charCodeAt(0));
  const chave = await crypto.subtle.importKey("pkcs8", der, { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["sign"]);
  const assinatura = await crypto.subtle.sign("RSASSA-PKCS1-v1_5", chave, new TextEncoder().encode(entrada));
  return `${entrada}.${bytesParaB64url(assinatura)}`;
}

async function obterAccessToken(sa) {
  if (cacheToken.valor && Date.now() < cacheToken.expira) return cacheToken.valor;
  const jwt = await assinarJwtServico(sa);
  const r = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: `grant_type=${encodeURIComponent("urn:ietf:params:oauth:grant-type:jwt-bearer")}&assertion=${jwt}`,
  });
  const dados = await r.json();
  if (!dados.access_token) throw new Error("OAuth falhou: " + JSON.stringify(dados));
  cacheToken = { valor: dados.access_token, expira: Date.now() + (dados.expires_in - 120) * 1000 };
  return dados.access_token;
}

async function lerDocumento(projeto, caminho, accessToken) {
  const r = await fetch(`https://firestore.googleapis.com/v1/projects/${projeto}/databases/(default)/documents/${caminho}`, {
    headers: { "Authorization": `Bearer ${accessToken}` },
  });
  if (r.status === 404) return null;
  if (!r.ok) throw new Error(`Firestore ${r.status}`);
  return (await r.json()).fields || {};
}
