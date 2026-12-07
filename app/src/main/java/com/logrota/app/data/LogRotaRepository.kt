package com.logrota.app.data

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

sealed class ErroApp(msg: String) : Exception(msg) {
    class Credenciais : ErroApp("Usuário ou senha incorretos. Verifique e tente novamente.")
    class Desativado : ErroApp("Usuário desativado. Procure o gerente para reativar seu acesso.")
    class SemConexao : ErroApp("Sem conexão com a internet. Tente novamente ou use o Modo demonstração.")
    class SemPermissao : ErroApp("Seu perfil não tem permissão para esta ação.")
    class Regra(msg: String) : ErroApp(msg)
    class Generico(msg: String) : ErroApp(msg)
}

/**
 * Fonte única de dados do app. As telas nunca falam com o Firebase diretamente.
 * Implementações: [FirestoreRepository] (padrão) e [FakeRepository] (Modo demonstração).
 */
interface LogRotaRepository {
    val modoDemo: Boolean

    /** Usuário logado (null = deslogado). Fica null sozinho se o usuário for desativado. */
    val sessao: StateFlow<Usuario?>

    /** Mensagem exibida no login quando a sessão é encerrada à força (ex.: usuário desativado). */
    val motivoSaida: StateFlow<String?>

    /** Tudo o que a sessão atual pode ver, atualizado em tempo real. */
    val dados: StateFlow<Dados>

    /** Alertas novos gerados após o login (para o banner no topo). */
    val novosAlertas: SharedFlow<Alerta>

    /** Ocorrências novas reportadas por motoristas após o login (banner para supervisor e gerente). */
    val novasOcorrencias: SharedFlow<Ocorrencia>

    suspend fun entrar(usuario: String, senha: String): Result<Usuario>
    suspend fun sair()
    fun tentarNovamente()

    suspend fun iniciarRota(entregaId: String): Result<Unit>
    suspend fun concluirEntrega(entregaId: String): Result<Alerta?>
    /** [foto]: JPEG já comprimido (opcional). */
    suspend fun reportarOcorrencia(entregaId: String, tipo: TipoOcorrencia, observacao: String, foto: ByteArray? = null): Result<Ocorrencia>
    /** Carrega a foto de uma ocorrência sob demanda (não vem junto com a lista). */
    suspend fun fotoOcorrencia(ocorrenciaId: String): Result<ByteArray?>
    suspend fun tratarOcorrencia(id: String): Result<Unit>
    suspend fun marcarAlertaLido(id: String): Result<Unit>
    suspend fun reatribuir(entregaId: String, motoristaId: String): Result<Unit>
    /** Supervisor/gerente lança uma entrega nova, já atribuída a um motorista (status inicial: pendente). */
    suspend fun criarEntrega(nova: NovaEntrega): Result<Entrega>
    suspend fun redirecionar(entregaId: String, armazemId: String): Result<Unit>

    suspend fun criarUsuario(nome: String, usuario: String, perfil: Perfil, senha: String, ativo: Boolean): Result<Usuario>
    suspend fun editarUsuario(uid: String, nome: String, perfil: Perfil, ativo: Boolean): Result<Unit>
    suspend fun definirAtivo(uid: String, ativo: Boolean): Result<Unit>
    suspend fun salvarArmazem(nome: String, cidade: String, capacidade: Double, unidade: Unidade): Result<Unit>
    suspend fun salvarVeiculo(placa: String, capacidade: Double, unidade: Unidade, motoristaId: String?): Result<Unit>
    suspend fun salvarRegras(regras: RegrasAlerta): Result<Unit>

    /** Entrada ou baixa manual no estoque. Somente o supervisor. Retorna o alerta gerado, se o armazém ficar crítico. */
    suspend fun movimentarEstoque(armazemId: String, tipo: TipoMov, carga: TipoCarga, quantidade: Double, observacao: String): Result<Alerta?>

    /** Cria (ou restaura) todos os dados de demonstração da seção 3. */
    suspend fun popularDados(progresso: (String) -> Unit = {}): Result<Unit>
}

fun emailDe(usuario: String) = "${usuario.trim().lowercase()}@logrota.app"
