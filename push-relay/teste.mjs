// Testes locais do relay (node --test teste.mjs): validação de token e assinatura do JWT de serviço.
import test from "node:test";
import assert from "node:assert/strict";
import { verificarIdToken, assinarJwtServico } from "./worker.js";

const enc = (o) => Buffer.from(JSON.stringify(o)).toString("base64url");

async function gerarChaves() {
  const par = await crypto.subtle.generateKey({ name: "RSASSA-PKCS1-v1_5", modulusLength: 2048, publicExponent: new Uint8Array([1, 0, 1]), hash: "SHA-256" }, true, ["sign", "verify"]);
  const jwk = { ...(await crypto.subtle.exportKey("jwk", par.publicKey)), kid: "k1", alg: "RS256", use: "sig" };
  return { par, jwk };
}

async function token(par, payload, kid = "k1") {
  const entrada = `${enc({ alg: "RS256", kid, typ: "JWT" })}.${enc(payload)}`;
  const sig = await crypto.subtle.sign("RSASSA-PKCS1-v1_5", par.privateKey, new TextEncoder().encode(entrada));
  return `${entrada}.${Buffer.from(sig).toString("base64url")}`;
}

const agora = () => Math.floor(Date.now() / 1000);
const base = (p) => ({ aud: p, iss: `https://securetoken.google.com/${p}`, sub: "uid123", iat: agora() - 10, exp: agora() + 3600 });

test("aceita token válido", async () => {
  const { par, jwk } = await gerarChaves();
  const p = await verificarIdToken(await token(par, base("proj")), "proj", [jwk]);
  assert.equal(p.sub, "uid123");
});

test("recusa projeto errado, token vencido e assinatura de outra chave", async () => {
  const { par, jwk } = await gerarChaves();
  const outro = await gerarChaves();
  assert.equal(await verificarIdToken(await token(par, base("outro")), "proj", [jwk]), null);
  assert.equal(await verificarIdToken(await token(par, { ...base("proj"), exp: agora() - 1 }), "proj", [jwk]), null);
  assert.equal(await verificarIdToken(await token(outro.par, base("proj")), "proj", [jwk]), null);
});

test("assina o JWT da conta de serviço (PKCS8)", async () => {
  const { par } = await gerarChaves();
  const pkcs8 = Buffer.from(await crypto.subtle.exportKey("pkcs8", par.privateKey)).toString("base64");
  const pem = `-----BEGIN PRIVATE KEY-----\n${pkcs8.match(/.{1,64}/g).join("\n")}\n-----END PRIVATE KEY-----\n`;
  const jwt = await assinarJwtServico({ private_key: pem, private_key_id: "x", client_email: "sa@proj.iam.gserviceaccount.com" });
  const [h, p, s] = jwt.split(".");
  const ok = await crypto.subtle.verify("RSASSA-PKCS1-v1_5", par.publicKey, Buffer.from(s, "base64url"), new TextEncoder().encode(`${h}.${p}`));
  assert.ok(ok);
  assert.equal(JSON.parse(Buffer.from(p, "base64url")).aud, "https://oauth2.googleapis.com/token");
});

// ---------- /notify-ocorrencia com Google/Firestore/FCM simulados ----------
import worker from "./worker.js";

// O worker guarda as chaves públicas em cache entre chamadas: os testes usam sempre o mesmo par.
const chavesFixas = gerarChaves();

async function ambiente({ motoristaDaOcorrencia = "uid123", ocorrenciaSupervisor = true } = {}) {
  const { par, jwk } = await chavesFixas;
  const sa = await gerarChaves();
  const pkcs8 = Buffer.from(await crypto.subtle.exportKey("pkcs8", sa.par.privateKey)).toString("base64");
  const env = {
    FIREBASE_PROJECT_ID: "proj",
    FIREBASE_SERVICE_ACCOUNT: JSON.stringify({ private_key: `-----BEGIN PRIVATE KEY-----\n${pkcs8}\n-----END PRIVATE KEY-----\n`, private_key_id: "x", client_email: "sa@proj.iam.gserviceaccount.com" }),
  };
  const docs = {
    "ocorrencias/o1": { motoristaId: { stringValue: motoristaDaOcorrencia }, entregaId: { stringValue: "e1028" }, tipo: { stringValue: "ATRASO" },
      observacao: { stringValue: "Trânsito parado" }, temFoto: { booleanValue: true }, criadaEm: { timestampValue: new Date().toISOString() } },
    "usuarios/uid123": { nome: { stringValue: "Carlos Souza" } },
    "entregas/e1028": { numero: { integerValue: "1028" } },
    "config/regrasAlerta": { ocorrenciaSupervisor: { booleanValue: ocorrenciaSupervisor }, ocorrenciaGerente: { booleanValue: true } },
  };
  const enviados = [];
  globalThis.fetch = async (url, opts = {}) => {
    const u = String(url);
    if (u.includes("securetoken")) return new Response(JSON.stringify({ keys: [jwk] }));
    if (u.includes("oauth2.googleapis.com/token")) return new Response(JSON.stringify({ access_token: "tok", expires_in: 3600 }));
    if (u.includes("firestore.googleapis.com")) {
      const caminho = u.split("/documents/")[1];
      return docs[caminho] ? new Response(JSON.stringify({ fields: docs[caminho] })) : new Response("{}", { status: 404 });
    }
    if (u.includes("fcm.googleapis.com")) { enviados.push(JSON.parse(opts.body).message); return new Response("{}"); }
    throw new Error("URL inesperada " + u);
  };
  const idToken = await token(par, base("proj"));
  const chamar = () => worker.fetch(new Request("https://relay/notify-ocorrencia", {
    method: "POST", headers: { Authorization: `Bearer ${idToken}`, "Content-Type": "application/json" }, body: JSON.stringify({ ocorrenciaId: "o1" }),
  }), env);
  return { chamar, enviados };
}

test("ocorrência nova notifica supervisor e gerente com os dados da ocorrência", async () => {
  const { chamar, enviados } = await ambiente();
  const r = await chamar();
  assert.equal(r.status, 200);
  assert.deepEqual(enviados.map((m) => m.topic).sort(), ["alertas-gerente", "alertas-supervisor"]);
  assert.equal(enviados[0].data.tipo, "ocorrencia");
  assert.equal(enviados[0].data.motorista, "Carlos Souza");
  assert.equal(enviados[0].data.numeroEntrega, "1028");
  assert.equal(enviados[0].data.temFoto, "true");
});

test("respeita a chave do supervisor desligada nas Regras de alerta", async () => {
  const { chamar, enviados } = await ambiente({ ocorrenciaSupervisor: false });
  assert.equal((await chamar()).status, 200);
  assert.deepEqual(enviados.map((m) => m.topic), ["alertas-gerente"]);
});

test("só quem reportou pode disparar o aviso", async () => {
  const { chamar, enviados } = await ambiente({ motoristaDaOcorrencia: "outro" });
  assert.equal((await chamar()).status, 403);
  assert.equal(enviados.length, 0);
});
