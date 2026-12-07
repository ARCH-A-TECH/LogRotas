// Testes das regras de segurança (firestore.rules) no emulador oficial.
// Rodar:  npm install && npm test
import test, { before, after, beforeEach } from "node:test";
import { readFileSync } from "node:fs";
import { initializeTestEnvironment, assertSucceeds, assertFails } from "@firebase/rules-unit-testing";
import { doc, getDoc, setDoc, updateDoc, getDocs, collection, query, where, writeBatch, arrayUnion } from "firebase/firestore";

let env;
before(async () => {
  env = await initializeTestEnvironment({ projectId: "demo-logrota", firestore: { rules: readFileSync("../firestore.rules", "utf8") } });
});
after(async () => env?.cleanup());

const usuarios = {
  joao: { nome: "João Silva", usuario: "joao.silva", perfil: "MOTORISTA", ativo: true },
  carlos: { nome: "Carlos Souza", usuario: "carlos.souza", perfil: "MOTORISTA", ativo: true },
  marcos: { nome: "Marcos Rocha", usuario: "marcos.rocha", perfil: "MOTORISTA", ativo: false },
  ana: { nome: "Ana Costa", usuario: "ana.costa", perfil: "SUPERVISOR", ativo: true },
  roberto: { nome: "Roberto Mendes", usuario: "roberto.mendes", perfil: "GERENTE", ativo: true },
};

async function semear() {
  await env.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    for (const [uid, u] of Object.entries(usuarios)) await setDoc(doc(db, "usuarios", uid), u);
    await setDoc(doc(db, "config", "regrasAlerta"), { limiteAtencao: 70, limiteCritico: 85, pushSupervisor: true, pushGerente: true });
    await setDoc(doc(db, "armazens", "a_araguaina"), { nome: "Armazém Araguaína", ocupado: 46000, capacidade: 50000, unidade: "TONELADA", nivelAtual: "CRITICO", porTipo: { GRAOS: 34000 } });
    await setDoc(doc(db, "entregas", "e1024"), { numero: 1024, motoristaId: "joao", armazemId: "a_araguaina", status: "PENDENTE", historico: [] });
    await setDoc(doc(db, "entregas", "e1028"), { numero: 1028, motoristaId: "carlos", armazemId: "a_araguaina", status: "EM_ROTA", historico: [] });
    await setDoc(doc(db, "alertas", "al1"), { armazemId: "a_araguaina", percentual: 92, lidoPor: [] });
  });
}
beforeEach(async () => { await env.clearFirestore(); await semear(); });
const db = (uid) => env.authenticatedContext(uid).firestore();

test("motorista lê só as próprias entregas", async () => {
  await assertSucceeds(getDocs(query(collection(db("joao"), "entregas"), where("motoristaId", "==", "joao"))));
  await assertFails(getDocs(collection(db("joao"), "entregas")));
  await assertFails(getDoc(doc(db("joao"), "entregas", "e1028")));
});

test("status só avança e motorista só mexe em status/histórico", async () => {
  const d = db("joao");
  await assertFails(updateDoc(doc(d, "entregas", "e1024"), { status: "CONCLUIDA" }));       // pula etapa
  await assertSucceeds(updateDoc(doc(d, "entregas", "e1024"), { status: "EM_ROTA", historico: arrayUnion({ status: "EM_ROTA" }) }));
  await assertFails(updateDoc(doc(d, "entregas", "e1024"), { status: "PENDENTE" }));        // volta
  await assertFails(updateDoc(doc(d, "entregas", "e1024"), { armazemId: "a_palmas" }));     // redirecionar é do supervisor
  await assertSucceeds(updateDoc(doc(d, "entregas", "e1024"), { status: "CONCLUIDA" }));
  await assertFails(updateDoc(doc(d, "entregas", "e1028"), { status: "CONCLUIDA" }));       // entrega de outro motorista
});

test("motorista não lê alertas; supervisor lê, marca lido e redireciona", async () => {
  await assertFails(getDoc(doc(db("joao"), "alertas", "al1")));
  await assertSucceeds(getDoc(doc(db("ana"), "alertas", "al1")));
  await assertSucceeds(updateDoc(doc(db("ana"), "alertas", "al1"), { lidoPor: arrayUnion("ana") }));
  await assertSucceeds(updateDoc(doc(db("ana"), "entregas", "e1024"), { armazemId: "a_guarai" }));
  await assertFails(updateDoc(doc(db("ana"), "entregas", "e1028"), { status: "PENDENTE" })); // nem o supervisor volta status
});

test("só o gerente gerencia usuários e regras", async () => {
  await assertFails(updateDoc(doc(db("ana"), "usuarios", "carlos"), { ativo: false }));
  await assertFails(setDoc(doc(db("ana"), "config", "regrasAlerta"), { limiteAtencao: 80, limiteCritico: 90 }));
  await assertSucceeds(updateDoc(doc(db("roberto"), "usuarios", "carlos"), { ativo: false }));
  await assertSucceeds(setDoc(doc(db("roberto"), "config", "regrasAlerta"), { limiteAtencao: 80, limiteCritico: 90 }));
  await assertSucceeds(updateDoc(doc(db("joao"), "usuarios", "joao"), { fcmToken: "abc" }));   // só o próprio token
  await assertFails(updateDoc(doc(db("joao"), "usuarios", "joao"), { perfil: "GERENTE" }));
});

test("usuário desativado não lê nem escreve nada (RN09)", async () => {
  await assertSucceeds(getDoc(doc(db("marcos"), "usuarios", "marcos")));                    // lê o próprio cadastro para ver que está desativado
  await assertFails(getDoc(doc(db("marcos"), "armazens", "a_araguaina")));
  await assertFails(setDoc(doc(db("marcos"), "ocorrencias", "o9"), { motoristaId: "marcos", tipo: "ATRASO" }));
});

test("motorista cria ocorrência própria e atualiza ocupação ao concluir", async () => {
  await assertSucceeds(setDoc(doc(db("joao"), "ocorrencias", "o1"), { motoristaId: "joao", tipo: "ARMAZEM_LOTADO", entregaId: "e1024", situacao: "ABERTA" }));
  await assertFails(setDoc(doc(db("joao"), "ocorrencias", "o2"), { motoristaId: "carlos", tipo: "ATRASO" }));
  await assertSucceeds(updateDoc(doc(db("joao"), "armazens", "a_araguaina"), { ocupado: 46032, nivelAtual: "CRITICO" }));
  await assertFails(updateDoc(doc(db("joao"), "armazens", "a_araguaina"), { capacidade: 99999 }));
  await assertSucceeds(setDoc(doc(db("joao"), "alertas", "al2"), { armazemId: "a_araguaina", percentual: 93 }));
  await assertSucceeds(updateDoc(doc(db("ana"), "ocorrencias", "o1"), { situacao: "TRATADA" }));
});

test("supervisor lança entrega com numeração; motorista não lança", async () => {
  const ana = db("ana");
  await assertSucceeds(setDoc(doc(ana, "contadores", "entregas"), { ultimo: 1034 }));
  await assertSucceeds(setDoc(doc(ana, "entregas", "e1034"), { numero: 1034, motoristaId: "joao", armazemId: "a_araguaina", status: "PENDENTE", historico: [] }));
  await assertFails(setDoc(doc(db("joao"), "entregas", "e1035"), { numero: 1035, motoristaId: "joao", status: "PENDENTE" }));
  await assertFails(setDoc(doc(db("joao"), "contadores", "entregas"), { ultimo: 9999 }));
});

test("entrada e baixa no estoque: só o supervisor lança movimento manual", async () => {
  const mov = (uid, origem = "MANUAL", tipo = "SAIDA") => ({ armazemId: "a_araguaina", tipo, tipoCarga: "GRAOS", quantidade: 100, unidade: "TONELADA", origem, porUid: uid });
  await assertSucceeds(setDoc(doc(db("ana"), "movimentacoes", "m1"), mov("ana")));
  await assertSucceeds(updateDoc(doc(db("ana"), "armazens", "a_araguaina"), { ocupado: 45900, porTipo: { GRAOS: 33900 }, nivelAtual: "CRITICO" }));
  await assertFails(setDoc(doc(db("roberto"), "movimentacoes", "m2"), mov("roberto")));        // gerente não lança manual
  await assertFails(setDoc(doc(db("joao"), "movimentacoes", "m3"), mov("joao")));              // motorista não lança manual
  await assertSucceeds(setDoc(doc(db("joao"), "movimentacoes", "m4"), { ...mov("joao", "ENTREGA", "ENTRADA"), entregaId: "e1024" })); // automática ao concluir
  await assertFails(setDoc(doc(db("joao"), "movimentacoes", "m5"), mov("joao", "ENTREGA", "SAIDA")));
  await assertFails(getDoc(doc(db("joao"), "movimentacoes", "m1")));                          // motorista não vê o histórico
  await assertSucceeds(getDoc(doc(db("roberto"), "movimentacoes", "m1")));                    // gerente vê
  await assertFails(updateDoc(doc(db("ana"), "movimentacoes", "m1"), { quantidade: 1 }));     // histórico imutável
});

test("foto da ocorrência: motorista anexa na própria ocorrência; supervisor vê; outro motorista não", async () => {
  const joao = db("joao");
  const lote = writeBatch(joao);
  lote.set(doc(joao, "ocorrencias", "oc1"), { motoristaId: "joao", tipo: "ATRASO", entregaId: "e1024", situacao: "ABERTA", temFoto: true });
  lote.set(doc(joao, "fotos", "oc1"), { motoristaId: "joao", jpegBase64: "AAAA" });
  await assertSucceeds(lote.commit());
  await assertSucceeds(getDoc(doc(db("ana"), "fotos", "oc1")));
  await assertFails(getDoc(doc(db("carlos"), "fotos", "oc1")));
  // não pode anexar foto em ocorrência de outro motorista
  await assertFails(setDoc(doc(db("carlos"), "fotos", "oc1"), { motoristaId: "carlos", jpegBase64: "BBBB" }));
  // foto grande demais é recusada
  const c = db("carlos"); const l2 = writeBatch(c);
  l2.set(doc(c, "ocorrencias", "oc2"), { motoristaId: "carlos", tipo: "OUTRO", situacao: "ABERTA" });
  l2.set(doc(c, "fotos", "oc2"), { motoristaId: "carlos", jpegBase64: "x".repeat(950000) });
  await assertFails(l2.commit());
});

test("primeiro povoamento liberado só com o banco vazio", async () => {
  await env.clearFirestore();
  const r = db("roberto");
  const lote = writeBatch(r);
  lote.set(doc(r, "usuarios", "roberto"), usuarios.roberto);
  lote.set(doc(r, "entregas", "e1"), { motoristaId: "joao", status: "PENDENTE" });
  lote.set(doc(r, "config", "regrasAlerta"), { limiteAtencao: 70, limiteCritico: 85 });
  await assertSucceeds(lote.commit());
  // depois que a config existe, um usuário sem cadastro não consegue mais gravar
  await assertFails(setDoc(doc(db("intruso"), "entregas", "e2"), { motoristaId: "x", status: "PENDENTE" }));
});
