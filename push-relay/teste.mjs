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
