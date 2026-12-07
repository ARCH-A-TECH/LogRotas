package com.logrota.app.data

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.QuerySnapshot
import com.logrota.app.data.push.PushRelayClient
import com.logrota.app.data.push.TopicManager
import com.logrota.app.domain.AlertEngine
import com.logrota.app.domain.OccupancyRules
import com.logrota.app.domain.StatusRules
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

/**
 * Implementação com Firebase (Auth + Firestore em tempo real + FCM via relay).
 * Funciona inteira no plano gratuito (Spark), sem Cloud Functions.
 */
/** @param almoxarifado true na versão Pro (lotação, entrada/saída, alertas e push de estoque). */
class FirestoreRepository(private val context: Context, private val almoxarifado: Boolean = com.logrota.app.Recursos.almoxarifado) : LogRotaRepository {

    override val modoDemo = false
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _sessao = MutableStateFlow<Usuario?>(null)
    override val sessao: StateFlow<Usuario?> = _sessao.asStateFlow()
    private val _motivoSaida = MutableStateFlow<String?>(null)
    override val motivoSaida: StateFlow<String?> = _motivoSaida.asStateFlow()
    private val _dados = MutableStateFlow(Dados(carregando = false))
    override val dados: StateFlow<Dados> = _dados.asStateFlow()
    private val _novosAlertas = MutableSharedFlow<Alerta>(extraBufferCapacity = 8)
    override val novosAlertas = _novosAlertas.asSharedFlow()
    private val _novasOcorrencias = MutableSharedFlow<Ocorrencia>(extraBufferCapacity = 8)
    override val novasOcorrencias = _novasOcorrencias.asSharedFlow()
    private var ocorrenciasVistas = mutableSetOf<String>()

    private val listeners = mutableListOf<ListenerRegistration>()
    private var alertasVistos = mutableSetOf<String>()
    private var inicioSessao = 0L

    private val col get() = Colecoes
    private val MOVIMENTACOES = "movimentacoes"

    private object Colecoes {
        const val USUARIOS = "usuarios"; const val ARMAZENS = "armazens"; const val VEICULOS = "veiculos"
        const val ENTREGAS = "entregas"; const val OCORRENCIAS = "ocorrencias"; const val ALERTAS = "alertas"
        const val CONFIG = "config"; const val REGRAS = "regrasAlerta"
    }

    // ---------------- Sessão ----------------

    override suspend fun entrar(usuario: String, senha: String): Result<Usuario> = runCatching {
        try {
            withTimeout(15_000) { auth.signInWithEmailAndPassword(emailDe(usuario), senha).await() }
        } catch (e: FirebaseAuthInvalidCredentialsException) { throw ErroApp.Credenciais()
        } catch (e: FirebaseAuthInvalidUserException) { throw ErroApp.Credenciais()
        } catch (e: FirebaseNetworkException) { throw ErroApp.SemConexao()
        } catch (e: kotlinx.coroutines.TimeoutCancellationException) { throw ErroApp.SemConexao() }

        val uid = auth.currentUser!!.uid
        val doc = try { db.collection(col.USUARIOS).document(uid).get().await() } catch (e: Exception) {
            auth.signOut(); throw mapear(e)
        }
        if (!doc.exists()) { auth.signOut(); throw ErroApp.Generico("Cadastro do usuário não encontrado. Rode \"Popular dados de demonstração\".") }
        val u = doc.toUsuario()
        if (!u.ativo) { auth.signOut(); throw ErroApp.Desativado() }

        _motivoSaida.value = null
        _sessao.value = u
        iniciarListeners(u)
        TopicManager.assinar(u.perfil)   // alertas de ocorrência (as duas versões) e de lotação (Pro)
        TopicManager.salvarToken(db, uid)
        u
    }

    override suspend fun sair() {
        _sessao.value?.let { TopicManager.cancelar(it.perfil) }
        encerrar(null)
    }

    private fun encerrar(motivo: String?) {
        listeners.forEach { it.remove() }; listeners.clear()
        auth.signOut()
        _motivoSaida.value = motivo
        _sessao.value = null
        _dados.value = Dados(carregando = false)
    }

    override fun tentarNovamente() {
        _sessao.value?.let { u -> listeners.forEach { it.remove() }; listeners.clear(); iniciarListeners(u) }
    }

    private fun iniciarListeners(u: Usuario) {
        inicioSessao = System.currentTimeMillis()
        alertasVistos = mutableSetOf()
        ocorrenciasVistas = mutableSetOf()
        _dados.value = Dados(carregando = true)
        val sup = u.perfil != Perfil.MOTORISTA

        // Próprio cadastro: se for desativado durante o uso, a sessão cai na hora (RN09).
        listeners += db.collection(col.USUARIOS).document(u.uid).addSnapshotListener { s, e ->
            if (e != null || s == null) return@addSnapshotListener
            val atual = if (s.exists()) s.toUsuario() else null
            if (atual == null || !atual.ativo) {
                TopicManager.cancelar(u.perfil)
                encerrar(ErroApp.Desativado().message)
            } else {
                _sessao.value = atual
                if (!sup) _dados.update { it.copy(usuarios = listOf(atual)) }
            }
        }

        fun ouvir(q: com.google.firebase.firestore.Query, aplicar: (QuerySnapshot) -> Unit) {
            listeners += q.addSnapshotListener(MetadataChanges.INCLUDE) { s, e ->
                if (e != null) {
                    if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED && _sessao.value == null) return@addSnapshotListener
                    _dados.update { it.copy(carregando = false, erro = mapear(e).message) }
                    return@addSnapshotListener
                }
                if (s == null) return@addSnapshotListener
                aplicar(s)
                _dados.update { it.copy(carregando = false, erro = null, semConexao = s.metadata.isFromCache) }
            }
        }

        if (sup) {
            ouvir(db.collection(col.USUARIOS)) { s -> _dados.update { d -> d.copy(usuarios = s.documents.map { it.toUsuario() }.sortedBy { it.nome }) } }
            ouvir(db.collection(col.ENTREGAS)) { s -> _dados.update { d -> d.copy(entregas = s.documents.map { it.toEntrega() }.sortedBy { it.numero }) } }
            ouvir(db.collection(col.OCORRENCIAS)) { s ->
                val lista = s.documents.map { it.toOcorrencia() }.sortedByDescending { it.criadaEm }
                // Ocorrência nova durante a sessão -> banner no topo (o push chega pelo relay)
                lista.filter { it.id !in ocorrenciasVistas && it.criadaEm >= inicioSessao - 5_000 && it.situacao == SituacaoOcorrencia.ABERTA && !s.metadata.hasPendingWrites() }
                    .forEach { _novasOcorrencias.tryEmit(it) }
                ocorrenciasVistas.addAll(lista.map { it.id })
                _dados.update { d -> d.copy(ocorrencias = lista) }
            }
            ouvir(db.collection(col.VEICULOS)) { s -> _dados.update { d -> d.copy(veiculos = s.documents.map { it.toVeiculo() }) } }
            if (almoxarifado) ouvir(db.collection(MOVIMENTACOES).orderBy("em", com.google.firebase.firestore.Query.Direction.DESCENDING).limit(200)) { s ->
                _dados.update { d -> d.copy(movimentacoes = s.documents.map { it.toMovimentacao() }) }
            }
            if (almoxarifado) ouvir(db.collection(col.ALERTAS)) { s ->
                val lista = s.documents.map { it.toAlerta() }.sortedByDescending { it.criadoEm }
                // Alerta novo durante a sessão -> banner no topo
                lista.filter { it.id !in alertasVistos && it.criadoEm >= inicioSessao - 5_000 && !s.metadata.hasPendingWrites() }
                    .forEach { _novosAlertas.tryEmit(it) }
                alertasVistos.addAll(lista.map { it.id })
                _dados.update { d -> d.copy(alertas = lista) }
            }
        } else {
            ouvir(db.collection(col.ENTREGAS).whereEqualTo("motoristaId", u.uid)) { s ->
                _dados.update { d -> d.copy(entregas = s.documents.map { it.toEntrega() }.sortedBy { it.numero }) }
            }
            ouvir(db.collection(col.OCORRENCIAS).whereEqualTo("motoristaId", u.uid)) { s ->
                _dados.update { d -> d.copy(ocorrencias = s.documents.map { it.toOcorrencia() }.sortedByDescending { it.criadaEm }) }
            }
            ouvir(db.collection(col.VEICULOS).whereEqualTo("motoristaId", u.uid)) { s ->
                _dados.update { d -> d.copy(veiculos = s.documents.map { it.toVeiculo() }) }
            }
        }
        ouvir(db.collection(col.ARMAZENS)) { s ->
            _dados.update { d -> d.copy(armazens = s.documents.map { it.toArmazem() }.sortedBy { it.nome }) }
        }
        listeners += db.collection(col.CONFIG).document(col.REGRAS).addSnapshotListener { s, _ ->
            if (s != null && s.exists()) _dados.update { it.copy(regras = s.toRegras()) }
        }
    }

    private fun mapear(e: Throwable): ErroApp = when {
        e is ErroApp -> e
        e.cause is ErroApp -> e.cause as ErroApp
        e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED -> ErroApp.SemPermissao()
        e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.UNAVAILABLE -> ErroApp.SemConexao()
        e is FirebaseNetworkException -> ErroApp.SemConexao()
        else -> ErroApp.Generico(e.message ?: "Erro inesperado.")
    }

    private suspend fun <T> op(bloco: suspend () -> T): Result<T> = runCatching {
        try { bloco() } catch (e: Exception) { throw mapear(e) }
    }

    private fun eu() = _sessao.value ?: throw ErroApp.Generico("Sessão encerrada.")
    private fun exigir(vararg p: Perfil) { if (eu().perfil !in p) throw ErroApp.SemPermissao() }

    // ---------------- Entregas ----------------

    override suspend fun iniciarRota(entregaId: String): Result<Unit> = op {
        val u = eu()
        val ref = db.collection(col.ENTREGAS).document(entregaId)
        db.runTransaction { t ->
            val e = t.get(ref).toEntrega()
            if (!StatusRules.podeMudar(e.status, StatusEntrega.EM_ROTA)) throw ErroApp.Regra("O status só avança: pendente, em rota, concluída.")
            t.update(ref, mapOf(
                "status" to StatusEntrega.EM_ROTA.name,
                "historico" to FieldValue.arrayUnion(EventoHistorico(StatusEntrega.EM_ROTA, System.currentTimeMillis(), u.uid).toMap()),
            ))
        }.await()
        Unit
    }

    override suspend fun concluirEntrega(entregaId: String): Result<Alerta?> = op {
        val u = eu()
        val refE = db.collection(col.ENTREGAS).document(entregaId)
        val alerta = db.runTransaction { t ->
            val e = t.get(refE).toEntrega()
            if (!StatusRules.podeConcluir(e.status)) throw ErroApp.Regra("Só é possível concluir uma entrega em rota.")
            if (!almoxarifado) {
                // Versão gratuita: sem estoque, concluir só muda o status da entrega
                t.update(refE, mapOf(
                    "status" to StatusEntrega.CONCLUIDA.name,
                    "historico" to FieldValue.arrayUnion(EventoHistorico(StatusEntrega.CONCLUIDA, System.currentTimeMillis(), u.uid).toMap()),
                ))
                return@runTransaction null
            }
            val refA = db.collection(col.ARMAZENS).document(e.armazemId)
            val a = t.get(refA).toArmazem()
            val regrasDoc = t.get(db.collection(col.CONFIG).document(col.REGRAS))
            val regras = if (regrasDoc.exists()) regrasDoc.toRegras() else RegrasAlerta()
            val agora = System.currentTimeMillis()
            // Soma a carga ao armazém quando as unidades são compatíveis (ex.: kg -> t). Pallets em armazém medido em t não somam.
            val somar = e.unidade.converter(e.quantidade, a.unidade) ?: 0.0
            val novo = a.copy(ocupado = a.ocupado + somar)
            val nivel = OccupancyRules.nivel(novo.percentual, regras)

            t.update(refE, mapOf(
                "status" to StatusEntrega.CONCLUIDA.name,
                "historico" to FieldValue.arrayUnion(EventoHistorico(StatusEntrega.CONCLUIDA, agora, u.uid).toMap()),
            ))
            t.update(refA, mapOf(
                "ocupado" to novo.ocupado,
                "porTipo.${tipoFs(e.tipo)}" to FieldValue.increment(somar),
                "nivelAtual" to nivel.name,
            ))
            if (somar > 0) {
                val refM = db.collection(MOVIMENTACOES).document()
                t.set(refM, Movimentacao(refM.id, a.id, TipoMov.ENTRADA, e.tipo, somar, a.unidade, "Entrega #${e.numero}", u.uid, agora, OrigemMov.ENTREGA, e.id).toMap())
            }
            if (AlertEngine.deveAlertar(a.nivelAtual, nivel)) {
                val refAl = db.collection(col.ALERTAS).document()
                val al = Alerta(refAl.id, a.id, novo.percentual, agora)
                t.set(refAl, al.toMap())
                al to a.nome
            } else null
        }.await()

        alerta?.let { (al, nome) ->
            scope.launch { PushRelayClient.notificar(auth, al, nome) }
            al
        }
    }

    override suspend fun reportarOcorrencia(entregaId: String, tipo: TipoOcorrencia, observacao: String, foto: ByteArray?): Result<Ocorrencia> = op {
        val u = eu()
        if (foto != null && foto.size > FOTO_MAX_BYTES) throw ErroApp.Regra("Foto muito grande.")
        val ref = db.collection(col.OCORRENCIAS).document()
        val motorista = if (u.perfil == Perfil.MOTORISTA) u.uid else (_dados.value.entrega(entregaId)?.motoristaId ?: u.uid)
        val o = Ocorrencia(ref.id, tipo, observacao.trim().take(200), entregaId, motorista, System.currentTimeMillis(), temFoto = foto != null)
        // Foto em documento separado (Base64), para a lista de ocorrências continuar leve. Sem Firebase Storage (plano grátis).
        val lote = db.batch()
        lote.set(ref, o.toMap())
        if (foto != null) lote.set(db.collection("fotos").document(ref.id), mapOf(
            "jpegBase64" to android.util.Base64.encodeToString(foto, android.util.Base64.NO_WRAP),
            "motoristaId" to motorista, "criadaEm" to o.criadaEm.ts(),
        ))
        lote.commit().await()
        if (u.perfil == Perfil.MOTORISTA) scope.launch { PushRelayClient.notificarOcorrencia(auth, o.id) }
        o
    }

    override suspend fun fotoOcorrencia(ocorrenciaId: String): Result<ByteArray?> = op {
        val d = db.collection("fotos").document(ocorrenciaId).get().await()
        d.getString("jpegBase64")?.let { android.util.Base64.decode(it, android.util.Base64.DEFAULT) }
    }

    override suspend fun tratarOcorrencia(id: String): Result<Unit> = op {
        exigir(Perfil.SUPERVISOR, Perfil.GERENTE)
        db.collection(col.OCORRENCIAS).document(id).update(mapOf(
            "situacao" to SituacaoOcorrencia.TRATADA.name, "tratadaPor" to eu().uid, "tratadaEm" to System.currentTimeMillis().ts(),
        )).await()
        Unit
    }

    override suspend fun marcarAlertaLido(id: String): Result<Unit> = op {
        db.collection(col.ALERTAS).document(id).update("lidoPor", FieldValue.arrayUnion(eu().uid)).await()
        Unit
    }

    override suspend fun reatribuir(entregaId: String, motoristaId: String): Result<Unit> = op {
        exigir(Perfil.SUPERVISOR, Perfil.GERENTE)
        val m = _dados.value.usuario(motoristaId) ?: throw ErroApp.Generico("Motorista não encontrado.")
        val e = _dados.value.entrega(entregaId) ?: throw ErroApp.Generico("Entrega não encontrada.")
        db.collection(col.ENTREGAS).document(entregaId).update(mapOf(
            "motoristaId" to motoristaId,
            "veiculoId" to (m.veiculoId ?: e.veiculoId),
            "historico" to FieldValue.arrayUnion(EventoHistorico(e.status, System.currentTimeMillis(), eu().uid, "Reatribuída para ${m.nome}").toMap()),
        )).await()
        Unit
    }

    override suspend fun criarEntrega(nova: NovaEntrega): Result<Entrega> = op {
        exigir(Perfil.SUPERVISOR, Perfil.GERENTE)
        val u = eu()
        val m = _dados.value.usuario(nova.motoristaId) ?: throw ErroApp.Generico("Motorista não encontrado.")
        val refContador = db.collection("contadores").document("entregas")
        // Número sequencial gerado numa transação: dois supervisores lançando ao mesmo tempo não repetem o número.
        db.runTransaction { t ->
            val c = t.get(refContador)
            val ultimo = (c.get("ultimo") as? Number)?.toInt() ?: (_dados.value.entregas.maxOfOrNull { it.numero } ?: 1000)
            val numero = ultimo + 1
            val e = Entrega(
                "e$numero", numero, nova.cliente.trim(), nova.tipo, nova.descricao.trim(), nova.quantidade, nova.unidade,
                nova.origemNome, nova.origemLat, nova.origemLng, nova.armazemId, nova.motoristaId, m.veiculoId ?: "",
                nova.previsao, StatusEntrega.PENDENTE, false,
                listOf(EventoHistorico(StatusEntrega.PENDENTE, System.currentTimeMillis(), u.uid, "Lançada e atribuída a ${m.nome}")),
            )
            t.set(refContador, mapOf("ultimo" to numero))
            t.set(db.collection(col.ENTREGAS).document(e.id), e.toMap())
            e
        }.await()
    }

    override suspend fun redirecionar(entregaId: String, armazemId: String): Result<Unit> = op {
        exigir(Perfil.SUPERVISOR, Perfil.GERENTE)
        val a = _dados.value.armazem(armazemId) ?: throw ErroApp.Generico("Armazém não encontrado.")
        val e = _dados.value.entrega(entregaId) ?: throw ErroApp.Generico("Entrega não encontrada.")
        db.collection(col.ENTREGAS).document(entregaId).update(mapOf(
            "armazemId" to armazemId,
            "historico" to FieldValue.arrayUnion(EventoHistorico(e.status, System.currentTimeMillis(), eu().uid, "Redirecionada para ${a.nome}").toMap()),
        )).await()
        Unit
    }

    // ---------------- Gerente ----------------

    /** Segunda instância do Firebase: cria contas sem derrubar a sessão do gerente. */
    private fun authSecundario(): FirebaseAuth {
        val app = FirebaseApp.getApps(context).firstOrNull { it.name == "secundario" }
            ?: FirebaseApp.initializeApp(context, FirebaseApp.getInstance().options, "secundario")
        return FirebaseAuth.getInstance(app)
    }

    override suspend fun criarUsuario(nome: String, usuario: String, perfil: Perfil, senha: String, ativo: Boolean): Result<Usuario> = op {
        exigir(Perfil.GERENTE)
        val login = usuario.trim().lowercase()
        val sec = authSecundario()
        val uid = try {
            sec.createUserWithEmailAndPassword(emailDe(login), senha).await().user!!.uid
        } catch (e: FirebaseAuthUserCollisionException) {
            throw ErroApp.Regra("Já existe um usuário \"$login\".")
        } finally { sec.signOut() }
        val u = Usuario(uid, nome.trim(), login, perfil, ativo)
        db.collection(col.USUARIOS).document(uid).set(u.toMap() + ("criadoEm" to FieldValue.serverTimestamp())).await()
        u
    }

    override suspend fun editarUsuario(uid: String, nome: String, perfil: Perfil, ativo: Boolean): Result<Unit> = op {
        exigir(Perfil.GERENTE)
        if (uid == eu().uid && !ativo) throw ErroApp.Regra("Você não pode desativar a si mesmo.")
        db.collection(col.USUARIOS).document(uid).update(mapOf("nome" to nome.trim(), "perfil" to perfil.name, "ativo" to ativo)).await()
        Unit
    }

    override suspend fun definirAtivo(uid: String, ativo: Boolean): Result<Unit> = op {
        exigir(Perfil.GERENTE)
        if (uid == eu().uid) throw ErroApp.Regra("Você não pode desativar a si mesmo.")
        db.collection(col.USUARIOS).document(uid).update("ativo", ativo).await()
        Unit
    }

    override suspend fun salvarArmazem(nome: String, cidade: String, capacidade: Double, unidade: Unidade): Result<Unit> = op {
        exigir(Perfil.GERENTE)
        val ref = db.collection(col.ARMAZENS).document()
        ref.set(Armazem(ref.id, nome.trim(), cidade.trim(), -8.5, -48.4, capacidade, 0.0, unidade = unidade).toMap()).await()
        Unit
    }

    override suspend fun salvarVeiculo(placa: String, capacidade: Double, unidade: Unidade, motoristaId: String?): Result<Unit> = op {
        exigir(Perfil.GERENTE)
        val ref = db.collection(col.VEICULOS).document()
        val batch = db.batch()
        batch.set(ref, Veiculo(ref.id, placa, capacidade, motoristaId, unidade).toMap())
        if (motoristaId != null) batch.update(db.collection(col.USUARIOS).document(motoristaId), "veiculoId", ref.id)
        batch.commit().await()
        Unit
    }

    override suspend fun movimentarEstoque(armazemId: String, tipo: TipoMov, carga: TipoCarga, quantidade: Double, observacao: String): Result<Alerta?> = op {
        if (!almoxarifado) throw ErroApp.Regra("Módulo de almoxarifado disponível no Log Rota Pro.")
        exigir(Perfil.SUPERVISOR)
        val u = eu()
        val refA = db.collection(col.ARMAZENS).document(armazemId)
        val res = db.runTransaction { t ->
            val a = t.get(refA).toArmazem()
            com.logrota.app.domain.EstoqueRules.validar(a, tipo, carga, quantidade)?.let { throw ErroApp.Regra(it) }
            val regrasDoc = t.get(db.collection(col.CONFIG).document(col.REGRAS))
            val regras = if (regrasDoc.exists()) regrasDoc.toRegras() else RegrasAlerta()
            val agora = System.currentTimeMillis()
            val novo = com.logrota.app.domain.EstoqueRules.aplicar(a, tipo, carga, quantidade)
            val nivel = OccupancyRules.nivel(novo.percentual, regras)
            t.update(refA, mapOf("ocupado" to novo.ocupado, "porTipo" to novo.porTipo.toFs(), "nivelAtual" to nivel.name))
            val refM = db.collection(MOVIMENTACOES).document()
            t.set(refM, Movimentacao(refM.id, a.id, tipo, carga, quantidade, a.unidade, observacao.trim().take(120), u.uid, agora).toMap())
            if (AlertEngine.deveAlertar(a.nivelAtual, nivel)) {
                val refAl = db.collection(col.ALERTAS).document()
                val al = Alerta(refAl.id, a.id, novo.percentual, agora)
                t.set(refAl, al.toMap())
                al to a.nome
            } else null
        }.await()
        res?.let { (al, nome) -> scope.launch { PushRelayClient.notificar(auth, al, nome) }; al }
    }

    override suspend fun salvarRegras(regras: RegrasAlerta): Result<Unit> = op {
        exigir(Perfil.GERENTE)
        val batch = db.batch()
        batch.set(db.collection(col.CONFIG).document(col.REGRAS), regras.toMap())
        if (almoxarifado) _dados.value.armazens.forEach { a ->
            batch.update(db.collection(col.ARMAZENS).document(a.id), "nivelAtual", OccupancyRules.nivel(a.percentual, regras).name)
        }
        batch.commit().await()
        Unit
    }

    // ---------------- Popular / restaurar dados ----------------

    override suspend fun popularDados(progresso: (String) -> Unit): Result<Unit> = op {
        // 1) Contas no Auth (instância secundária)
        val sec = authSecundario()
        val uids = mutableMapOf<String, String>()
        for (s in SeedData.usuarios) {
            progresso("Conta: ${s.usuario}")
            val email = emailDe(s.usuario)
            val uid = try {
                sec.createUserWithEmailAndPassword(email, SeedData.SENHA_PADRAO).await().user!!.uid
            } catch (e: FirebaseAuthUserCollisionException) {
                try { sec.signInWithEmailAndPassword(email, SeedData.SENHA_PADRAO).await().user!!.uid }
                catch (e2: Exception) { throw ErroApp.Generico("A conta ${s.usuario} já existe com outra senha. Apague-a no console do Firebase (Authentication) e tente de novo.") }
            }
            uids[s.usuario] = uid
            sec.signOut()
        }

        // 2) Entra como gerente na instância principal
        progresso("Entrando como gerente…")
        listeners.forEach { it.remove() }; listeners.clear()
        auth.signInWithEmailAndPassword(emailDe("roberto.mendes"), SeedData.SENHA_PADRAO).await()

        // 3) Apaga dados antigos (restauração) e grava tudo de novo
        val existe = db.collection(col.CONFIG).document(col.REGRAS).get().await().exists()
        if (existe) {
            progresso("Apagando dados antigos…")
            // garante que o gerente esteja ativo antes de apagar
            db.collection(col.USUARIOS).document(uids.getValue("roberto.mendes"))
                .set(mapOf("ativo" to true, "perfil" to Perfil.GERENTE.name, "nome" to "Roberto Mendes", "usuario" to "roberto.mendes"),
                    com.google.firebase.firestore.SetOptions.merge()).await()
            for (c in listOf(col.ENTREGAS, col.OCORRENCIAS, col.ALERTAS, col.ARMAZENS, col.VEICULOS, MOVIMENTACOES, "fotos")) {
                val docs = db.collection(c).get().await().documents
                docs.chunked(400).forEach { lote -> db.batch().apply { lote.forEach { delete(it.reference) } }.commit().await() }
            }
        }

        progresso("Gravando dados de demonstração…")
        val d = SeedData.montar({ uids.getValue(it) })
        val ops = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()
        d.usuarios.forEach { u -> ops += { b -> b.set(db.collection(col.USUARIOS).document(u.uid), u.toMap() + ("criadoEm" to FieldValue.serverTimestamp())) } }
        d.armazens.forEach { a -> ops += { b -> b.set(db.collection(col.ARMAZENS).document(a.id), a.toMap()) } }
        d.veiculos.forEach { v -> ops += { b -> b.set(db.collection(col.VEICULOS).document(v.id), v.toMap()) } }
        d.entregas.forEach { e -> ops += { b -> b.set(db.collection(col.ENTREGAS).document(e.id), e.toMap()) } }
        d.ocorrencias.forEach { o -> ops += { b -> b.set(db.collection(col.OCORRENCIAS).document(o.id), o.toMap()) } }
        d.alertas.forEach { a -> ops += { b -> b.set(db.collection(col.ALERTAS).document(a.id), a.toMap()) } }
        d.movimentacoes.forEach { m -> ops += { b -> b.set(db.collection(MOVIMENTACOES).document(m.id), m.toMap()) } }
        // foto de exemplo da ocorrência "o1"
        ops += { b -> b.set(db.collection("fotos").document("o1"), mapOf(
            "jpegBase64" to android.util.Base64.encodeToString(FotoUtil.fotoExemplo(), android.util.Base64.NO_WRAP),
            "motoristaId" to uids.getValue("carlos.souza"), "criadaEm" to SeedData.hoje(8, 45).ts())) }
        ops += { b -> b.set(db.collection("contadores").document("entregas"), mapOf("ultimo" to (d.entregas.maxOfOrNull { it.numero } ?: 1000))) }
        // config por último no mesmo lote: as regras de segurança liberam o primeiro povoamento enquanto ela não existe
        ops += { b -> b.set(db.collection(col.CONFIG).document(col.REGRAS), RegrasAlerta().toMap()) }
        ops.chunked(450).forEach { lote -> db.batch().apply { lote.forEach { it(this) } }.commit().await() }

        auth.signOut()
        progresso("Pronto! ${d.entregas.size} entregas, ${d.usuarios.size} usuários.")
        Unit
    }
}
