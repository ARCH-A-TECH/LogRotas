package com.logrota.app.data

import com.logrota.app.domain.AlertEngine
import com.logrota.app.domain.OccupancyRules
import com.logrota.app.domain.StatusRules
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Modo demonstração (offline): tudo em memória, no próprio aparelho.
 * O "banco" é compartilhado entre logins enquanto o app estiver aberto.
 */
/** @param almoxarifado true na versão Pro (lotação, entrada/saída e alertas de estoque). */
class FakeRepository(private val almoxarifado: Boolean = com.logrota.app.Recursos.almoxarifado) : LogRotaRepository {

    private object Banco {
        val estado = MutableStateFlow(SeedData.montar(SeedData::uidDemo))
        val senhas = mutableMapOf<String, String>().apply {
            SeedData.usuarios.forEach { put(it.usuario, SeedData.SENHA_PADRAO) }
        }
        val alertasNovos = MutableSharedFlow<Alerta>(extraBufferCapacity = 8)
        val ocorrenciasNovas = MutableSharedFlow<Ocorrencia>(extraBufferCapacity = 8)
        val fotos = mutableMapOf<String, ByteArray>()
        var seq = 100
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    override val modoDemo = true

    private val _sessao = MutableStateFlow<Usuario?>(null)
    override val sessao: StateFlow<Usuario?> = _sessao.asStateFlow()
    private val _motivoSaida = MutableStateFlow<String?>(null)
    override val motivoSaida: StateFlow<String?> = _motivoSaida.asStateFlow()
    override val novosAlertas = Banco.alertasNovos.asSharedFlow()
    override val novasOcorrencias = Banco.ocorrenciasNovas.asSharedFlow()

    override val dados: StateFlow<Dados> = combine(Banco.estado, _sessao) { d, u -> filtrar(d, u) }
        .stateIn(scope, SharingStarted.Eagerly, Dados())

    init {
        // RN09: se o usuário logado for desativado, a sessão cai na hora.
        scope.launchCollect(Banco.estado) { d ->
            val u = _sessao.value ?: return@launchCollect
            val atual = d.usuario(u.uid)
            if (atual == null || !atual.ativo) {
                _motivoSaida.value = ErroApp.Desativado().message
                _sessao.value = null
            } else if (atual != u) _sessao.value = atual
        }
    }

    private fun filtrar(d: Dados, u: Usuario?): Dados {
        if (u == null) return Dados(carregando = false)
        if (u.perfil != Perfil.MOTORISTA) return d.copy(carregando = false)
        val minhas = d.entregas.filter { it.motoristaId == u.uid }
        val destinos = minhas.map { it.armazemId }.toSet()
        return d.copy(
            entregas = minhas,
            armazens = d.armazens.filter { it.id in destinos },
            ocorrencias = d.ocorrencias.filter { it.motoristaId == u.uid },
            alertas = emptyList(),
            movimentacoes = emptyList(),
            usuarios = d.usuarios.filter { it.uid == u.uid },
            carregando = false,
        )
    }

    private fun proximoId(p: String) = p + (Banco.seq++)
    private fun eu() = _sessao.value ?: throw ErroApp.Generico("Sessão encerrada.")
    private fun exigir(vararg perfis: Perfil) { if (eu().perfil !in perfis) throw ErroApp.SemPermissao() }

    override suspend fun entrar(usuario: String, senha: String): Result<Usuario> = runCatching {
        delay(350)
        val login = usuario.trim().lowercase()
        val u = Banco.estado.value.usuarios.firstOrNull { it.usuario == login }
        if (u == null || Banco.senhas[login] != senha) throw ErroApp.Credenciais()
        if (!u.ativo) throw ErroApp.Desativado()
        _motivoSaida.value = null
        _sessao.value = u
        u
    }

    override suspend fun sair() { _sessao.value = null }
    override fun tentarNovamente() {}

    private fun mudar(entregaId: String, para: StatusEntrega) {
        val u = eu()
        Banco.estado.update { d ->
            val e = d.entrega(entregaId) ?: throw ErroApp.Generico("Entrega não encontrada.")
            if (u.perfil == Perfil.MOTORISTA && e.motoristaId != u.uid) throw ErroApp.SemPermissao()
            if (!StatusRules.podeMudar(e.status, para)) throw ErroApp.Regra("O status só avança: pendente, em rota, concluída.")
            val nova = e.copy(status = para, historico = e.historico + EventoHistorico(para, System.currentTimeMillis(), u.uid))
            d.copy(entregas = d.entregas.map { if (it.id == e.id) nova else it })
        }
    }

    override suspend fun iniciarRota(entregaId: String) = runCatching { mudar(entregaId, StatusEntrega.EM_ROTA) }

    override suspend fun concluirEntrega(entregaId: String): Result<Alerta?> = runCatching {
        val u = eu()
        var alerta: Alerta? = null
        Banco.estado.update { d ->
            val e = d.entrega(entregaId) ?: throw ErroApp.Generico("Entrega não encontrada.")
            if (u.perfil == Perfil.MOTORISTA && e.motoristaId != u.uid) throw ErroApp.SemPermissao()
            if (!StatusRules.podeConcluir(e.status)) throw ErroApp.Regra("Só é possível concluir uma entrega em rota.")
            val agora = System.currentTimeMillis()
            val nova = e.copy(status = StatusEntrega.CONCLUIDA, historico = e.historico + EventoHistorico(StatusEntrega.CONCLUIDA, agora, u.uid))
            if (!almoxarifado) {
                // Versão gratuita: sem estoque, concluir só muda o status da entrega
                return@update d.copy(entregas = d.entregas.map { if (it.id == e.id) nova else it })
            }
            val a = d.armazem(e.armazemId)!!
            // Só soma se as unidades forem compatíveis (ex.: kg -> t); pallets não somam em armazém medido em toneladas.
            val somar = e.unidade.converter(e.quantidade, a.unidade) ?: 0.0
            val porTipo = a.porTipo.toMutableMap().apply { put(e.tipo, (get(e.tipo) ?: 0.0) + somar) }
            val arm = a.copy(ocupado = a.ocupado + somar, porTipo = porTipo)
            val nivelNovo = OccupancyRules.nivel(arm.percentual, d.regras)
            val armFinal = arm.copy(nivelAtual = nivelNovo)
            if (AlertEngine.deveAlertar(a.nivelAtual, nivelNovo)) {
                alerta = Alerta(proximoId("al"), a.id, armFinal.percentual, agora)
            }
            val mov = if (somar > 0) Movimentacao(proximoId("m"), a.id, TipoMov.ENTRADA, e.tipo, somar, a.unidade, "Entrega #${e.numero}", u.uid, agora, OrigemMov.ENTREGA, e.id) else null
            d.copy(
                entregas = d.entregas.map { if (it.id == e.id) nova else it },
                armazens = d.armazens.map { if (it.id == a.id) armFinal else it },
                alertas = listOfNotNull(alerta) + d.alertas,
                movimentacoes = listOfNotNull(mov) + d.movimentacoes,
            )
        }
        alerta?.let { Banco.alertasNovos.tryEmit(it) }
        alerta
    }

    override suspend fun reportarOcorrencia(entregaId: String, tipo: TipoOcorrencia, observacao: String, foto: ByteArray?) = runCatching {
        val u = eu()
        val e = Banco.estado.value.entrega(entregaId) ?: throw ErroApp.Generico("Entrega não encontrada.")
        if (foto != null && foto.size > FOTO_MAX_BYTES) throw ErroApp.Regra("Foto muito grande.")
        val o = Ocorrencia(proximoId("o"), tipo, observacao.trim().take(200), entregaId, e.motoristaId.takeIf { u.perfil != Perfil.MOTORISTA } ?: u.uid,
            System.currentTimeMillis(), temFoto = foto != null)
        foto?.let { Banco.fotos[o.id] = it }
        Banco.estado.update { it.copy(ocorrencias = listOf(o) + it.ocorrencias) }
        if (u.perfil == Perfil.MOTORISTA) Banco.ocorrenciasNovas.tryEmit(o)
        o
    }

    override suspend fun fotoOcorrencia(ocorrenciaId: String): Result<ByteArray?> = runCatching {
        Banco.fotos[ocorrenciaId] ?: if (ocorrenciaId == "o1") FotoUtil.fotoExemplo().also { Banco.fotos["o1"] = it } else null
    }

    override suspend fun tratarOcorrencia(id: String) = runCatching {
        exigir(Perfil.SUPERVISOR, Perfil.GERENTE)
        val u = eu()
        Banco.estado.update { d ->
            d.copy(ocorrencias = d.ocorrencias.map {
                if (it.id == id) it.copy(situacao = SituacaoOcorrencia.TRATADA, tratadaPor = u.uid, tratadaEm = System.currentTimeMillis()) else it
            })
        }
    }

    override suspend fun marcarAlertaLido(id: String) = runCatching {
        val u = eu()
        Banco.estado.update { d -> d.copy(alertas = d.alertas.map { if (it.id == id && u.uid !in it.lidoPor) it.copy(lidoPor = it.lidoPor + u.uid) else it }) }
    }

    override suspend fun reatribuir(entregaId: String, motoristaId: String) = runCatching {
        exigir(Perfil.SUPERVISOR, Perfil.GERENTE)
        val u = eu()
        Banco.estado.update { d ->
            val m = d.usuario(motoristaId) ?: throw ErroApp.Generico("Motorista não encontrado.")
            d.copy(entregas = d.entregas.map {
                if (it.id == entregaId) it.copy(
                    motoristaId = motoristaId, veiculoId = m.veiculoId ?: it.veiculoId,
                    historico = it.historico + EventoHistorico(it.status, System.currentTimeMillis(), u.uid, "Reatribuída para ${m.nome}"),
                ) else it
            })
        }
    }

    override suspend fun criarEntrega(nova: NovaEntrega): Result<Entrega> = runCatching {
        exigir(Perfil.SUPERVISOR, Perfil.GERENTE)
        val u = eu()
        var criada: Entrega? = null
        Banco.estado.update { d ->
            val m = d.usuario(nova.motoristaId) ?: throw ErroApp.Generico("Motorista não encontrado.")
            val numero = (d.entregas.maxOfOrNull { it.numero } ?: 1000) + 1
            val e = Entrega(
                "e$numero", numero, nova.cliente.trim(), nova.tipo, nova.descricao.trim(), nova.quantidade, nova.unidade,
                nova.origemNome, nova.origemLat, nova.origemLng, nova.armazemId, nova.motoristaId, m.veiculoId ?: "",
                nova.previsao, StatusEntrega.PENDENTE, false,
                listOf(EventoHistorico(StatusEntrega.PENDENTE, System.currentTimeMillis(), u.uid, "Lançada e atribuída a ${m.nome}")),
            )
            criada = e
            d.copy(entregas = d.entregas + e)
        }
        criada!!
    }

    override suspend fun redirecionar(entregaId: String, armazemId: String) = runCatching {
        exigir(Perfil.SUPERVISOR, Perfil.GERENTE)
        val u = eu()
        Banco.estado.update { d ->
            val a = d.armazem(armazemId) ?: throw ErroApp.Generico("Armazém não encontrado.")
            d.copy(entregas = d.entregas.map {
                if (it.id == entregaId) it.copy(
                    armazemId = armazemId,
                    historico = it.historico + EventoHistorico(it.status, System.currentTimeMillis(), u.uid, "Redirecionada para ${a.nome}"),
                ) else it
            })
        }
    }

    override suspend fun criarUsuario(nome: String, usuario: String, perfil: Perfil, senha: String, ativo: Boolean) = runCatching {
        exigir(Perfil.GERENTE)
        val login = usuario.trim().lowercase()
        if (Banco.estado.value.usuarios.any { it.usuario == login }) throw ErroApp.Regra("Já existe um usuário \"$login\".")
        val u = Usuario("u_" + login.replace(".", "_"), nome.trim(), login, perfil, ativo)
        Banco.senhas[login] = senha
        Banco.estado.update { it.copy(usuarios = it.usuarios + u) }
        u
    }

    override suspend fun editarUsuario(uid: String, nome: String, perfil: Perfil, ativo: Boolean) = runCatching {
        exigir(Perfil.GERENTE)
        if (uid == eu().uid && !ativo) throw ErroApp.Regra("Você não pode desativar a si mesmo.")
        Banco.estado.update { d -> d.copy(usuarios = d.usuarios.map { if (it.uid == uid) it.copy(nome = nome.trim(), perfil = perfil, ativo = ativo) else it }) }
    }

    override suspend fun definirAtivo(uid: String, ativo: Boolean) = runCatching {
        exigir(Perfil.GERENTE)
        if (uid == eu().uid) throw ErroApp.Regra("Você não pode desativar a si mesmo.")
        Banco.estado.update { d -> d.copy(usuarios = d.usuarios.map { if (it.uid == uid) it.copy(ativo = ativo) else it }) }
    }

    override suspend fun salvarArmazem(nome: String, cidade: String, capacidade: Double, unidade: Unidade) = runCatching {
        exigir(Perfil.GERENTE)
        val a = Armazem(proximoId("a_"), nome.trim(), cidade.trim(), -8.5, -48.4, capacidade, 0.0, unidade = unidade)
        Banco.estado.update { it.copy(armazens = it.armazens + a) }
    }

    override suspend fun salvarVeiculo(placa: String, capacidade: Double, unidade: Unidade, motoristaId: String?) = runCatching {
        exigir(Perfil.GERENTE)
        val v = Veiculo(proximoId("v_"), placa, capacidade, motoristaId, unidade)
        Banco.estado.update { d ->
            d.copy(veiculos = d.veiculos + v, usuarios = d.usuarios.map { if (it.uid == motoristaId) it.copy(veiculoId = v.id) else it })
        }
    }

    override suspend fun movimentarEstoque(armazemId: String, tipo: TipoMov, carga: TipoCarga, quantidade: Double, observacao: String): Result<Alerta?> = runCatching {
        if (!almoxarifado) throw ErroApp.Regra("Módulo de almoxarifado disponível no Log Rota Pro.")
        exigir(Perfil.SUPERVISOR)
        val u = eu()
        var alerta: Alerta? = null
        Banco.estado.update { d ->
            val a = d.armazem(armazemId) ?: throw ErroApp.Generico("Armazém não encontrado.")
            com.logrota.app.domain.EstoqueRules.validar(a, tipo, carga, quantidade)?.let { throw ErroApp.Regra(it) }
            val agora = System.currentTimeMillis()
            val novo = com.logrota.app.domain.EstoqueRules.aplicar(a, tipo, carga, quantidade)
            val nivel = OccupancyRules.nivel(novo.percentual, d.regras)
            if (AlertEngine.deveAlertar(a.nivelAtual, nivel)) alerta = Alerta(proximoId("al"), a.id, novo.percentual, agora)
            val mov = Movimentacao(proximoId("m"), a.id, tipo, carga, quantidade, a.unidade, observacao.trim().take(120), u.uid, agora)
            d.copy(
                armazens = d.armazens.map { if (it.id == a.id) novo.copy(nivelAtual = nivel) else it },
                movimentacoes = listOf(mov) + d.movimentacoes,
                alertas = listOfNotNull(alerta) + d.alertas,
            )
        }
        alerta?.let { Banco.alertasNovos.tryEmit(it) }
        alerta
    }

    override suspend fun salvarRegras(regras: RegrasAlerta) = runCatching {
        exigir(Perfil.GERENTE)
        Banco.estado.update { d ->
            d.copy(regras = regras, armazens = d.armazens.map { it.copy(nivelAtual = OccupancyRules.nivel(it.percentual, regras)) })
        }
    }

    override suspend fun popularDados(progresso: (String) -> Unit) = runCatching {
        progresso("Restaurando dados de demonstração…")
        Banco.estado.value = SeedData.montar(SeedData::uidDemo)
        Banco.senhas.clear()
        SeedData.usuarios.forEach { Banco.senhas[it.usuario] = SeedData.SENHA_PADRAO }
        progresso("Pronto.")
    }
}

internal fun <T> CoroutineScope.launchCollect(flow: kotlinx.coroutines.flow.Flow<T>, block: suspend (T) -> Unit) =
    launch { flow.collect { block(it) } }
