package com.logrota.app

import android.os.Looper
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.logrota.app.data.FakeRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.concurrent.TimeUnit

/**
 * Percorre os fluxos dos 3 perfis no Modo demonstração e salva uma captura de cada tela
 * em app/build/outputs/telas/<configuração>/. Rode com:  ./gradlew :app:testDebugUnitTest -Ptelas=true
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@OptIn(ExperimentalRoborazziApi::class)
class TelasScreenshotTest {

    @get:Rule val rule = createEmptyComposeRule()
    private var pasta = ""

    @Before fun antes() {
        assumeTrue("Capturas desligadas (use -Ptelas=true)", System.getProperty("telas") == "true")
        runBlocking { FakeRepository().popularDados() }
    }

    // ---------------- utilitários ----------------
    private fun ocioso(ms: Long = 150) {
        repeat(3) { shadowOf(Looper.getMainLooper()).idleFor(ms / 3, TimeUnit.MILLISECONDS); Thread.sleep(ms / 3) }
        rule.waitForIdle()
    }

    private fun no(texto: String, sub: Boolean = false): SemanticsNodeInteraction {
        repeat(60) {
            if (rule.onAllNodes(hasText(texto, substring = sub)).fetchSemanticsNodes().isNotEmpty()) return rule.onAllNodes(hasText(texto, substring = sub)).onFirst()
            ocioso()
        }
        captureScreenRoboImage("build/outputs/telas/$versao/$pasta/ERRO_${texto.take(20)}.png")
        throw AssertionError("Texto não encontrado: $texto")
    }

    private fun desc(d: String): SemanticsNodeInteraction {
        repeat(40) {
            if (rule.onAllNodes(hasContentDescription(d)).fetchSemanticsNodes().isNotEmpty()) return rule.onAllNodes(hasContentDescription(d)).onFirst()
            ocioso()
        }
        throw AssertionError("Descrição não encontrada: $d")
    }

    private fun clicar(texto: String, sub: Boolean = false, rolar: Boolean = false) {
        val n = no(texto, sub); runCatching { n.performScrollTo() }; ocioso(100); n.performClick(); ocioso(400)
    }

    private val PRO = BuildConfig.MODULO_ALMOXARIFADO
    private val versao = if (PRO) "pro" else "gratuito"
    private fun foto(nome: String) { ocioso(600); captureScreenRoboImage("build/outputs/telas/$versao/$pasta/$nome.png") }
    private fun ausente(texto: String) = assert(rule.onAllNodes(hasText(texto)).fetchSemanticsNodes().isEmpty()) { "Não deveria aparecer: $texto" }

    private fun sair() { desc("Menu do usuário").performClick(); ocioso(); clicar("Sair"); no("Atalhos de demonstração", sub = true) }

    private fun abrir(cfg: String, fonte: Float = 1f, bloco: () -> Unit) {
        pasta = cfg
        ActivityScenario.launch(MainActivity::class.java).use {
            ocioso(800)
            // garante que o fluxo comece no login
            if (rule.onAllNodes(hasContentDescription("Menu do usuário")).fetchSemanticsNodes().isNotEmpty()) sair()
            bloco()
        }
    }

    // ---------------- fluxos ----------------
    private fun fluxoCompleto() {
        foto("T01_Login")
        clicar("Entrar"); foto("T01b_Login_campos_vazios")
        no("Digite seu usuário").performTextInput("marcos.rocha"); no("Digite sua senha").performTextInput("123456")
        clicar("Entrar"); no("Usuário desativado", sub = true); foto("T01c_Login_usuario_desativado")

        // Motorista
        clicar("Motorista"); no("PRÓXIMA ENTREGA", sub = true); foto("T02_Minhas_entregas")
        clicar("Mapa"); no("Rota da entrega", sub = true); foto("T02c_Mapa_motorista_pendente"); clicar("Entregas")
        clicar("Iniciar rota"); no("Concluir entrega"); foto("T03_Detalhe_da_entrega")
        clicar("Ver rota no mapa"); no("Faltam", sub = true); foto("T03c_Mapa_motorista_em_rota"); desc("Voltar").performClick(); ocioso()
        clicar("Concluir entrega"); no("Concluir entrega #1024?"); foto("T03b_Confirmar_conclusao"); clicar("Cancelar")
        clicar("Reportar ocorrência"); no("Qual é o problema?"); clicar("Armazém lotado")
        no("Descreva o que aconteceu").performTextInput("Fila de 6 caminhões na descarga"); no("Tirar foto"); no("Galeria"); foto("T05_Reportar_ocorrencia")
        clicar("Enviar ocorrência"); no("Ocorrência enviada"); foto("T05b_Ocorrencia_enviada")
        sair()

        // Supervisor
        clicar("Supervisor"); no("Lançar nova entrega"); foto("T06_Inicio_supervisor")
        if (!PRO) { ausente("Almoxarifado"); ausente("Armazém crítico") }
        clicar("Entregas", rolar = false); no("Motorista: ", sub = true); foto("T07_Entregas_supervisor")
        clicar("#1024 · Grãos Norte Ltda"); no("Reatribuir motorista"); foto("T08_Detalhe_reatribuicao")
        clicar("Reatribuir motorista"); no("Confirmar"); foto("T08c_Reatribuir_motorista"); clicar("Cancelar")
        clicar("Redirecionar armazém"); no("Destino atual"); clicar("Armazém Guaraí"); foto("T08b_Redirecionar_armazem")
        clicar("Confirmar"); ocioso(500)
        clicar("Mapa"); no("simuladas", sub = true); foto("T09_Mapa_de_rotas")
        if (PRO) {
            // Módulo Almoxarifado (só Log Rota Pro)
            clicar("Almoxarifado"); no("Lotação dos armazéns", sub = true); foto("T10_Almoxarifado")
            clicar("Alertas"); no("Ver entregas", sub = true); foto("T10b_Central_de_alertas")
            clicar("Armazéns"); clicar("Araguaína"); no("Entregas previstas", sub = true); foto("T10c_Detalhe_armazem")
            clicar("Entrada"); no("Entrada de produtos"); clicar("Alimentos"); no("Ex.: 100").performTextInput("500")
            no("Ex.: Nota fiscal 4521, fornecedor").performTextInput("NF 7781 – Atacadão"); foto("T10d_Entrada_produtos")
            clicar("Confirmar"); no("NF 7781 – Atacadão", sub = true); foto("T10e_Almoxarifado_atualizado")
            clicar("Saída"); no("Saída de produtos"); clicar("Grãos · ", sub = true); no("Ex.: 100").performTextInput("99999")
            clicar("Confirmar"); no("Só há", sub = true); foto("T10f_Saida_acima_do_estoque"); clicar("Cancelar")
        } else ausente("Almoxarifado")
        clicar("Início"); clicar("ocorrências abertas", sub = true, rolar = true); no("Abertas (", sub = true); desc("Foto da ocorrência"); foto("T11_Ocorrencias_com_foto")
        desc("Foto da ocorrência").performClick(); ocioso(500); no("Toque para fechar"); foto("T11b_Foto_tela_cheia"); clicar("Toque para fechar")

        // Supervisor lança uma entrega nova para o João
        clicar("Início"); clicar("Lançar nova entrega"); no("Cliente e carga"); foto("T07b_Nova_entrega")
        clicar("Lançar"); no("destacados", sub = true); foto("T07c_Nova_entrega_erros")
        no("Ex.: Atacadão Vale do Araguaia").performTextInput("Supermercado Bom Preço")
        clicar("Alimentos"); no("Ex.: Cimento, Soja, Bebidas").performTextInput("Arroz e óleo")
        clicar("Pallets"); no("Ex.: 28").performTextInput("20")
        clicar("Selecione a cidade"); clicar("Gurupi – TO")
        clicar("Armazém Guaraí"); clicar("João Silva"); clicar("Amanhã")
        no("Ex.: 15:30").performTextInput("0930"); foto("T07d_Nova_entrega_preenchida")
        clicar("Lançar"); no("Lançada e atribuída a João Silva"); foto("T07e_Entrega_lancada")
        sair()
        clicar("Motorista"); no("Demais entregas", sub = true); clicar("#1034 · Arroz e óleo 20 pallets"); no("Supermercado Bom Preço"); foto("T02d_Motorista_recebe_entrega_nova")
        sair()

        // Gerente
        clicar("Gerente"); no("Entregas por status"); foto("T12_Painel_gerencial")
        clicar("Usuários"); no("Novo usuário"); foto("T13_Gestao_de_usuarios")
        desc("Desativar Pedro Lima").performClick(); ocioso(); no("Desativar Pedro Lima?"); foto("T13c_Desativar_usuario"); clicar("Cancelar")
        clicar("Novo usuário"); no("Senha inicial"); foto("T13b_Novo_usuario"); desc("Voltar").performClick(); ocioso()
        clicar("Relatórios"); no("Entregas por tipo de carga"); foto("T14_Relatorios_visuais")
        clicar("Mais"); no("Administração"); foto("T15a_Mais")
        if (!PRO) { no("Módulo Almoxarifado"); ausente("Almoxarifado") }
        clicar("Cadastros"); no("Adicionar armazém"); foto("T15_Cadastros")
        clicar("Adicionar armazém")
        if (PRO) { no("Como a capacidade é medida"); clicar("Metros cúbicos (m³)") } else { no("Cidade"); ausente("Como a capacidade é medida") }
        foto("T15c_Novo_armazem"); desc("Voltar").performClick(); ocioso()
        clicar("Veículos (", sub = true); foto("T15d_Cadastros_veiculos"); clicar("Adicionar veículo"); no("Motorista vinculado"); foto("T15b_Novo_veiculo")
        clicar("Pallets"); no("Capacidade de carga (pallets)"); foto("T15e_Novo_veiculo_pallets")
        desc("Voltar").performClick(); ocioso(); desc("Voltar").performClick(); ocioso()
        clicar("Regras de alerta"); no("Ocorrências reportadas pelos motoristas")
        if (PRO) no("Como os armazéns serão classificados") else ausente("Como os armazéns serão classificados")
        foto("T16_Regras_de_alerta")
    }

    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi")
    fun celularPadrao360() = abrir("360x800") { fluxoCompleto() }

    @Test @Config(qualifiers = "w320dp-h640dp-xhdpi")
    fun celularPequeno320() = abrir("320x640") { fluxoCompleto() }

    @Test @Config(qualifiers = "w411dp-h891dp-xxhdpi", fontScale = 1.3f)
    fun celularGrandeFonte130() = abrir("411x891_fonte130") { fluxoCompleto() }

    @Test @Config(qualifiers = "w360dp-h640dp-xxhdpi", fontScale = 1.15f)
    fun celularBaixoFonte115() = abrir("360x640_fonte115") { fluxoCompleto() }

    @Test @Config(qualifiers = "w800dp-h1280dp-xhdpi")
    fun tablet800() = abrir("tablet800") { fluxoCompleto() }
}
