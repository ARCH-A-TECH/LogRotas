package com.logrota.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.logrota.app.MainViewModel
import com.logrota.app.data.Dados
import com.logrota.app.data.Perfil
import com.logrota.app.data.Usuario
import com.logrota.app.data.push.Notificacoes
import com.logrota.app.ui.components.SimulatedPushBanner
import com.logrota.app.ui.screens.demo.PopularDadosScreen
import com.logrota.app.ui.screens.gerente.CadastrosScreen
import com.logrota.app.ui.screens.gerente.MaisScreen
import com.logrota.app.ui.screens.gerente.NovoArmazemScreen
import com.logrota.app.ui.screens.gerente.NovoVeiculoScreen
import com.logrota.app.ui.screens.gerente.PainelScreen
import com.logrota.app.ui.screens.gerente.RegrasScreen
import com.logrota.app.ui.screens.gerente.RelatoriosScreen
import com.logrota.app.ui.screens.gerente.UsuarioFormScreen
import com.logrota.app.ui.screens.gerente.UsuariosScreen
import com.logrota.app.ui.screens.login.LoginScreen
import com.logrota.app.ui.screens.motorista.DetalheEntregaScreen
import com.logrota.app.ui.screens.motorista.EstoqueDestinoScreen
import com.logrota.app.ui.screens.motorista.MapaMotoristaScreen
import com.logrota.app.ui.screens.motorista.MinhasEntregasScreen
import com.logrota.app.ui.screens.motorista.OcorrenciaEnviadaScreen
import com.logrota.app.ui.screens.motorista.ReportarOcorrenciaScreen
import com.logrota.app.ui.screens.supervisor.ArmazemDetalheScreen
import com.logrota.app.ui.screens.supervisor.DetalheSupervisorScreen
import com.logrota.app.ui.screens.supervisor.EntregasScreen
import com.logrota.app.ui.screens.supervisor.EstoqueAlertasScreen
import com.logrota.app.ui.screens.supervisor.InicioScreen
import com.logrota.app.ui.screens.supervisor.MapaScreen
import com.logrota.app.ui.screens.supervisor.NovaEntregaScreen
import com.logrota.app.ui.screens.supervisor.OcorrenciasScreen
import com.logrota.app.ui.screens.supervisor.RedirecionarScreen

/** Contexto comum entregue a todas as telas. */
class TelaCtx(
    val vm: MainViewModel,
    val nav: NavHostController,
    val snackbar: SnackbarHostState,
    val usuario: Usuario?,
    val dados: Dados,
    val agora: Long,
) {
    val perfil: Perfil? get() = usuario?.perfil
    fun ir(rota: String) = nav.navigate(rota) { launchSingleTop = true }
    /** Toque na barra inferior: sempre abre a tela principal da aba (mesmo que ela já esteja ativa). */
    fun aba(rota: String) {
        val home = Rotas.home(perfil ?: Perfil.MOTORISTA)
        val voltouParaHome = nav.popBackStack(home, inclusive = false)
        if (rota != home || !voltouParaHome) nav.navigate(rota) { launchSingleTop = true }
    }
    fun voltar() { if (!nav.popBackStack()) usuario?.let { aba(Rotas.home(it.perfil)) } }
    fun sair() = vm.sair()
}

object Rotas {
    const val LOGIN = "login"
    const val DEMO = "demo"
    fun home(p: Perfil) = when (p) { Perfil.MOTORISTA -> "mot/entregas"; Perfil.SUPERVISOR -> "sup/inicio"; Perfil.GERENTE -> "ger/painel" }

    /** Guarda de rotas por perfil (matriz de permissões). */
    fun permitido(rota: String?, p: Perfil): Boolean = when {
        rota == null -> true
        rota.startsWith("mot/") -> p == Perfil.MOTORISTA
        rota.startsWith("sup/") -> p == Perfil.SUPERVISOR || p == Perfil.GERENTE
        rota.startsWith("ger/") -> p == Perfil.GERENTE
        else -> true
    }
}

@Composable
fun LogRotaNavHost(vm: MainViewModel, snackbar: SnackbarHostState) {
    val nav = rememberNavController()
    val usuario by vm.sessao.collectAsStateWithLifecycle()
    val dados by vm.dados.collectAsStateWithLifecycle()
    val agora by vm.agora.collectAsStateWithLifecycle()
    val banner by vm.banner.collectAsStateWithLifecycle()
    val abrirAlertas by vm.abrirAlertas.collectAsStateWithLifecycle()
    val mensagem by vm.mensagem.collectAsStateWithLifecycle()

    val ctx = TelaCtx(vm, nav, snackbar, usuario, dados, agora)

    // Login/logout e sessão derrubada (usuário desativado)
    LaunchedEffect(usuario?.uid, usuario?.perfil) {
        val u = usuario
        val atual = nav.currentDestination?.route
        if (u == null) {
            if (atual != Rotas.LOGIN && atual != Rotas.DEMO) nav.navigate(Rotas.LOGIN) { popUpTo(0) { inclusive = true } }
        } else if (atual == Rotas.LOGIN || atual == Rotas.DEMO || !Rotas.permitido(atual, u.perfil)) {
            nav.navigate(Rotas.home(u.perfil)) { popUpTo(0) { inclusive = true } }
        }
    }

    // Toque na notificação -> central de alertas
    LaunchedEffect(abrirAlertas, usuario?.uid) {
        if (abrirAlertas && usuario != null) {
            vm.abrirAlertas.value = false
            if (usuario?.perfil != Perfil.MOTORISTA) ctx.ir("sup/estoque?aba=1")
        }
    }

    // Avisos não "vazam" de uma tela para outra
    LaunchedEffect(nav) {
        nav.currentBackStackEntryFlow.collect { snackbar.currentSnackbarData?.dismiss() }
    }

    LaunchedEffect(mensagem) {
        mensagem?.let { snackbar.showSnackbar(it); vm.mensagemVista() }
    }

    CompositionLocalProvider(LocalCtx provides ctx) {
    Box(Modifier.fillMaxSize()) {
        NavHost(nav, startDestination = Rotas.LOGIN) {
            composable(Rotas.LOGIN) { LoginScreen(LocalCtx.current) }
            composable(Rotas.DEMO) { PopularDadosScreen(LocalCtx.current) }

            // Motorista
            guarded("mot/entregas") { MinhasEntregasScreen(LocalCtx.current) }
            guarded("mot/entrega/{id}", args = listOf("id")) { MotivoArg(it, "id")?.let { id -> DetalheEntregaScreen(LocalCtx.current, id) } }
            guarded("mot/mapa?entrega={entrega}", opcionais = listOf("entrega")) { MapaMotoristaScreen(LocalCtx.current, MotivoArg(it, "entrega")) }
            guarded("mot/estoque?entrega={entrega}", opcionais = listOf("entrega")) { EstoqueDestinoScreen(LocalCtx.current, MotivoArg(it, "entrega")) }
            guarded("mot/ocorrencia?entrega={entrega}", opcionais = listOf("entrega")) { ReportarOcorrenciaScreen(LocalCtx.current, MotivoArg(it, "entrega")) }
            guarded("mot/ocorrencia/enviada/{id}", args = listOf("id")) { OcorrenciaEnviadaScreen(LocalCtx.current, MotivoArg(it, "id") ?: "") }

            // Supervisor (o gerente também acessa)
            guarded("sup/inicio") { InicioScreen(LocalCtx.current) }
            guarded("sup/entregas?filtro={filtro}&armazem={armazem}", opcionais = listOf("filtro", "armazem")) {
                EntregasScreen(LocalCtx.current, MotivoArg(it, "filtro"), MotivoArg(it, "armazem"))
            }
            guarded("sup/nova-entrega") { NovaEntregaScreen(LocalCtx.current) }
            guarded("sup/entrega/{id}", args = listOf("id")) { MotivoArg(it, "id")?.let { id -> DetalheSupervisorScreen(LocalCtx.current, id) } }
            guarded("sup/redirecionar/{id}", args = listOf("id")) { MotivoArg(it, "id")?.let { id -> RedirecionarScreen(LocalCtx.current, id) } }
            guarded("sup/mapa") { MapaScreen(LocalCtx.current) }
            guarded("sup/estoque?aba={aba}", opcionais = listOf("aba")) { EstoqueAlertasScreen(LocalCtx.current, MotivoArg(it, "aba")?.toIntOrNull() ?: 0) }
            guarded("sup/armazem/{id}", args = listOf("id")) { MotivoArg(it, "id")?.let { id -> ArmazemDetalheScreen(LocalCtx.current, id) } }
            guarded("sup/ocorrencias") { OcorrenciasScreen(LocalCtx.current) }

            // Gerente
            guarded("ger/painel") { PainelScreen(LocalCtx.current) }
            guarded("ger/usuarios") { UsuariosScreen(LocalCtx.current) }
            guarded("ger/usuario?uid={uid}", opcionais = listOf("uid")) { UsuarioFormScreen(LocalCtx.current, MotivoArg(it, "uid")) }
            guarded("ger/relatorios") { RelatoriosScreen(LocalCtx.current) }
            guarded("ger/mais") { MaisScreen(LocalCtx.current) }
            guarded("ger/cadastros?aba={aba}", opcionais = listOf("aba")) { CadastrosScreen(LocalCtx.current, MotivoArg(it, "aba")?.toIntOrNull() ?: 0) }
            guarded("ger/armazem/novo") { NovoArmazemScreen(LocalCtx.current) }
            guarded("ger/veiculo/novo") { NovoVeiculoScreen(LocalCtx.current) }
            guarded("ger/regras") { RegrasScreen(LocalCtx.current) }
        }

        val b = banner
        if (b != null) {
            val (t, x) = Notificacoes.textoAlerta(b.second, b.first.percentual)
            Box(Modifier.align(Alignment.TopCenter)) {
                SimulatedPushBanner(t, x, visivel = true, onClick = { vm.fecharBanner(); ctx.ir("sup/estoque?aba=1") }, onFechar = vm::fecharBanner)
            }
        }
    }
    }
}

val LocalCtx = compositionLocalOf<TelaCtx> { error("TelaCtx não fornecido") }

@Suppress("FunctionName")
private fun MotivoArg(e: NavBackStackEntry, nome: String): String? = e.arguments?.getString(nome)?.takeIf { it.isNotBlank() && it != "null" }

private fun androidx.navigation.NavGraphBuilder.guarded(
    rota: String,
    args: List<String> = emptyList(),
    opcionais: List<String> = emptyList(),
    content: @Composable (NavBackStackEntry) -> Unit,
) {
    val navArgs = args.map { navArgument(it) { type = NavType.StringType } } +
        opcionais.map { navArgument(it) { type = NavType.StringType; nullable = true; defaultValue = null } }
    composable(rota, arguments = navArgs) { entry ->
        val u = LocalCtx.current.usuario
        if (u != null && Rotas.permitido(rota, u.perfil)) content(entry)
        else remember { Unit } // a navegação de guarda redireciona (LaunchedEffect acima)
    }
}
