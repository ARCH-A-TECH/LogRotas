package com.logrota.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.logrota.app.data.Alerta
import com.logrota.app.data.Dados
import com.logrota.app.data.Ocorrencia
import com.logrota.app.data.Perfil
import com.logrota.app.data.RegrasAlerta
import com.logrota.app.data.TipoOcorrencia
import com.logrota.app.data.Usuario
import com.logrota.app.data.push.Notificacoes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val container = app.container
    val firebaseDisponivel = container.firebaseDisponivel
    val repo = container.repo

    val sessao: StateFlow<Usuario?> = repo.flatMapLatest { it.sessao }.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val dados: StateFlow<Dados> = repo.flatMapLatest { it.dados }.stateIn(viewModelScope, SharingStarted.Eagerly, Dados())
    val motivoSaida: StateFlow<String?> = repo.flatMapLatest { it.motivoSaida }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Relógio para posições simuladas do mapa e saudações. */
    private val _agora = MutableStateFlow(System.currentTimeMillis())
    val agora: StateFlow<Long> = _agora.asStateFlow()

    /** Banner de alerta no topo (app aberto). */
    data class AvisoBanner(val id: String, val titulo: String, val texto: String, val rota: String)
    private val _banner = MutableStateFlow<AvisoBanner?>(null)
    val banner: StateFlow<AvisoBanner?> = _banner.asStateFlow()

    /** Mensagens curtas (Snackbar). */
    private val _mensagem = MutableStateFlow<String?>(null)
    val mensagem: StateFlow<String?> = _mensagem.asStateFlow()

    private val _ocupado = MutableStateFlow(false)
    val ocupado: StateFlow<Boolean> = _ocupado.asStateFlow()

    /** Pedido de navegação vindo de uma notificação. */
    val abrirTela = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch { while (true) { delay(5_000); _agora.value = System.currentTimeMillis() } }
        // Alertas de lotação (só Log Rota Pro)
        if (Recursos.almoxarifado) viewModelScope.launch {
            repo.flatMapLatest { it.novosAlertas }.collect { al ->
                val nome = dados.value.armazem(al.armazemId)?.nome ?: "Armazém"
                val (t, x) = Notificacoes.textoAlerta(nome, al.percentual)
                if (repo.value.modoDemo) Notificacoes.mostrar(getApplication(), t, x)
                if (sessao.value?.perfil != Perfil.MOTORISTA) mostrarBanner(AvisoBanner(al.id, t, x, "sup/estoque?aba=1"))
            }
        }
        // Ocorrências novas dos motoristas (as duas versões), respeitando as Regras de alerta de cada perfil
        viewModelScope.launch {
            repo.flatMapLatest { it.novasOcorrencias }.collect { o ->
                val d = dados.value
                val e = d.entrega(o.entregaId)
                val (t, x) = Notificacoes.textoOcorrencia(o.tipo.rotulo, d.usuario(o.motoristaId)?.nome ?: "Motorista", "${e?.numero ?: ""}", o.observacao, o.temFoto)
                val regras = d.regras
                if (repo.value.modoDemo && (regras.ocorrenciaSupervisor || regras.ocorrenciaGerente))
                    Notificacoes.mostrar(getApplication(), t, x, Notificacoes.ABRIR_OCORRENCIAS)
                val quer = when (sessao.value?.perfil) {
                    Perfil.SUPERVISOR -> regras.ocorrenciaSupervisor
                    Perfil.GERENTE -> regras.ocorrenciaGerente
                    else -> false
                }
                if (quer) mostrarBanner(AvisoBanner(o.id, t, x, "sup/ocorrencias"))
            }
        }
    }

    private suspend fun mostrarBanner(b: AvisoBanner) {
        _banner.value = b
        delay(5_000)
        if (_banner.value?.id == b.id) _banner.value = null
    }

    fun fecharBanner() { _banner.value = null }
    fun mensagemVista() { _mensagem.value = null }
    fun avisar(msg: String) { _mensagem.value = msg }

    fun entrar(usuario: String, senha: String, demo: Boolean, onErro: (String) -> Unit) {
        container.usarModoDemo(demo)
        viewModelScope.launch {
            _ocupado.value = true
            repo.value.entrar(usuario, senha).onFailure { onErro(it.message ?: "Erro ao entrar.") }
            _ocupado.value = false
        }
    }

    fun sair() = viewModelScope.launch { repo.value.sair() }
    fun tentarNovamente() = repo.value.tentarNovamente()

    private fun <T> executar(sucesso: String? = null, onOk: (T) -> Unit = {}, bloco: suspend () -> Result<T>) {
        viewModelScope.launch {
            _ocupado.value = true
            bloco().onSuccess { sucesso?.let { m -> _mensagem.value = m }; onOk(it) }
                .onFailure { _mensagem.value = it.message ?: "Não foi possível concluir a ação." }
            _ocupado.value = false
        }
    }

    // Sem aviso de sucesso: a faixa de status e as etapas já mudam de cor na hora (HU02),
    // e um aviso aqui cobriria o conteúdo em celulares pequenos.
    fun iniciarRota(id: String) = executar<Unit> { repo.value.iniciarRota(id) }
    fun concluirEntrega(id: String, onOk: () -> Unit = {}) = executar<Alerta?>(null, { onOk() }) { repo.value.concluirEntrega(id) }
    fun reportarOcorrencia(entregaId: String, tipo: TipoOcorrencia, obs: String, foto: ByteArray?, onOk: (Ocorrencia) -> Unit) =
        executar(null, onOk) { repo.value.reportarOcorrencia(entregaId, tipo, obs, foto) }
    suspend fun fotoOcorrencia(id: String): ByteArray? = repo.value.fotoOcorrencia(id).getOrNull()
    fun tratarOcorrencia(id: String) = executar<Unit>("Ocorrência marcada como tratada.") { repo.value.tratarOcorrencia(id) }
    fun marcarAlertaLido(id: String) = executar<Unit> { repo.value.marcarAlertaLido(id) }
    fun criarEntrega(n: com.logrota.app.data.NovaEntrega, onOk: (com.logrota.app.data.Entrega) -> Unit) =
        executar("Entrega lançada e enviada ao motorista.", onOk) { repo.value.criarEntrega(n) }
    fun reatribuir(entregaId: String, motoristaId: String, onOk: () -> Unit) = executar<Unit>("Motorista reatribuído.", { onOk() }) { repo.value.reatribuir(entregaId, motoristaId) }
    fun redirecionar(entregaId: String, armazemId: String, onOk: () -> Unit) = executar<Unit>("Entrega redirecionada.", { onOk() }) { repo.value.redirecionar(entregaId, armazemId) }
    fun criarUsuario(nome: String, usuario: String, perfil: Perfil, senha: String, ativo: Boolean, onOk: () -> Unit) =
        executar<Usuario>("Usuário criado.", { onOk() }) { repo.value.criarUsuario(nome, usuario, perfil, senha, ativo) }
    fun editarUsuario(uid: String, nome: String, perfil: Perfil, ativo: Boolean, onOk: () -> Unit) =
        executar<Unit>("Usuário atualizado.", { onOk() }) { repo.value.editarUsuario(uid, nome, perfil, ativo) }
    fun definirAtivo(uid: String, ativo: Boolean) = executar<Unit>(if (ativo) "Usuário reativado." else "Usuário desativado.") { repo.value.definirAtivo(uid, ativo) }
    fun salvarArmazem(nome: String, cidade: String, cap: Double, unidade: com.logrota.app.data.Unidade, onOk: () -> Unit) =
        executar<Unit>("Armazém cadastrado.", { onOk() }) { repo.value.salvarArmazem(nome, cidade, cap, unidade) }
    fun salvarVeiculo(placa: String, cap: Double, unidade: com.logrota.app.data.Unidade, motoristaId: String?, onOk: () -> Unit) =
        executar<Unit>("Veículo cadastrado.", { onOk() }) { repo.value.salvarVeiculo(placa, cap, unidade, motoristaId) }
    fun movimentarEstoque(armazemId: String, tipo: com.logrota.app.data.TipoMov, carga: com.logrota.app.data.TipoCarga, qtd: Double, obs: String, onOk: () -> Unit) =
        executar<com.logrota.app.data.Alerta?>(if (tipo == com.logrota.app.data.TipoMov.ENTRADA) "Entrada registrada." else "Baixa registrada.", { onOk() }) {
            repo.value.movimentarEstoque(armazemId, tipo, carga, qtd, obs)
        }
    fun salvarRegras(r: RegrasAlerta) = executar<Unit>("Regras salvas.") { repo.value.salvarRegras(r) }

    fun popularDados(demo: Boolean, progresso: (String) -> Unit, fim: (Result<Unit>) -> Unit) {
        container.usarModoDemo(demo)
        viewModelScope.launch {
            _ocupado.value = true
            val r = repo.value.popularDados { msg -> viewModelScope.launch { progresso(msg) } }
            _ocupado.value = false
            fim(r)
        }
    }
}
