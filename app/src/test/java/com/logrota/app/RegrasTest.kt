package com.logrota.app

import com.logrota.app.data.FakeRepository
import com.logrota.app.data.Nivel
import com.logrota.app.data.RegrasAlerta
import com.logrota.app.data.StatusEntrega
import com.logrota.app.data.Unidade
import com.logrota.app.data.NovaEntrega
import com.logrota.app.data.TipoCarga
import com.logrota.app.data.TipoMov
import com.logrota.app.data.formatQtd
import com.logrota.app.data.ErroApp
import com.logrota.app.domain.AlertEngine
import com.logrota.app.domain.OccupancyRules
import com.logrota.app.domain.PlacaRules
import com.logrota.app.domain.StatusRules
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.logrota.app.data.TipoOcorrencia
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import com.logrota.app.data.Dados
import com.logrota.app.data.LogRotaRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RegrasTest {

    /** O estado é publicado de forma assíncrona (como no app); o teste espera a atualização. */
    private suspend fun LogRotaRepository.esperar(cond: (Dados) -> Boolean): Dados =
        withTimeout(3000) { dados.first { cond(it) } }


    @Test fun `status so avanca`() {
        assertTrue(StatusRules.podeMudar(StatusEntrega.PENDENTE, StatusEntrega.EM_ROTA))
        assertTrue(StatusRules.podeMudar(StatusEntrega.EM_ROTA, StatusEntrega.CONCLUIDA))
        assertFalse(StatusRules.podeMudar(StatusEntrega.EM_ROTA, StatusEntrega.PENDENTE))
        assertFalse(StatusRules.podeMudar(StatusEntrega.CONCLUIDA, StatusEntrega.EM_ROTA))
        assertFalse(StatusRules.podeMudar(StatusEntrega.PENDENTE, StatusEntrega.CONCLUIDA))
    }

    @Test fun `so conclui entrega em rota`() {
        assertTrue(StatusRules.podeConcluir(StatusEntrega.EM_ROTA))
        assertFalse(StatusRules.podeConcluir(StatusEntrega.PENDENTE))
        assertFalse(StatusRules.podeConcluir(StatusEntrega.CONCLUIDA))
    }

    @Test fun `classificacao 70 e 85`() {
        val r = RegrasAlerta()
        assertEquals(Nivel.NORMAL, OccupancyRules.nivel(45, r))
        assertEquals(Nivel.NORMAL, OccupancyRules.nivel(70, r))
        assertEquals(Nivel.ATENCAO, OccupancyRules.nivel(71, r))
        assertEquals(Nivel.ATENCAO, OccupancyRules.nivel(85, r))
        assertEquals(Nivel.CRITICO, OccupancyRules.nivel(86, r))
        assertEquals(Nivel.CRITICO, OccupancyRules.nivel(92, r))
        // limites configuráveis (80/90): Colinas 78% vira Normal
        assertEquals(Nivel.NORMAL, OccupancyRules.nivel(78, RegrasAlerta(80, 90)))
    }

    @Test fun `alerta gerado uma vez`() {
        assertTrue(AlertEngine.deveAlertar(Nivel.ATENCAO, Nivel.CRITICO))
        assertTrue(AlertEngine.deveAlertar(Nivel.NORMAL, Nivel.CRITICO))
        assertFalse(AlertEngine.deveAlertar(Nivel.CRITICO, Nivel.CRITICO))
        assertFalse(AlertEngine.deveAlertar(Nivel.NORMAL, Nivel.ATENCAO))
    }

    @Test fun `conversao de unidades`() {
        assertEquals(32.0, Unidade.QUILO.converter(32000.0, Unidade.TONELADA)!!, 0.001)
        assertEquals(2000.0, Unidade.METRO_CUBICO.converter(2.0, Unidade.LITRO)!!, 0.001)
        assertNull(Unidade.PALLET.converter(10.0, Unidade.TONELADA))          // dimensões diferentes não somam
        assertEquals("1.250 pallets", formatQtd(1250.0, Unidade.PALLET))
    }

    @Test fun `carga em pallets soma no armazem medido em pallets`() = runBlocking {
        val repo = FakeRepository(almoxarifado = true)
        repo.popularDados()
        repo.entrar("joao.silva", "123456").getOrThrow()
        repo.esperar { it.entregas.isNotEmpty() }
        // #1025: 24 pallets para Colinas (medido em pallets) -> soma 24
        repo.iniciarRota("e1025").getOrThrow(); repo.concluirEntrega("e1025").getOrThrow()
        assertEquals(3144.0, repo.esperar { it.armazem("a_colinas")?.ocupado == 3144.0 }.armazem("a_colinas")!!.ocupado, 0.01)
        repo.sair()
    }

    @Test fun `supervisor lanca entrega e motorista recebe`() = runBlocking {
        val repo = FakeRepository(almoxarifado = true)
        repo.popularDados()
        // motorista não pode lançar
        repo.entrar("joao.silva", "123456").getOrThrow()
        val base = repo.esperar { it.entregas.isNotEmpty() }
        val nova = NovaEntrega("Atacadão Teste", TipoCarga.ALIMENTOS, "Arroz", 20.0, Unidade.PALLET, "CD em Gurupi", -11.7, -49.0,
            "a_guarai", base.usuarios.first().uid, System.currentTimeMillis() + 3_600_000)
        assertTrue(repo.criarEntrega(nova).exceptionOrNull() is ErroApp.SemPermissao)
        repo.sair()
        // supervisor lança para o João
        repo.entrar("ana.costa", "123456").getOrThrow()
        val d = repo.esperar { it.usuarios.size > 1 }
        val joao = d.usuarios.first { it.usuario == "joao.silva" }.uid
        val e = repo.criarEntrega(nova.copy(motoristaId = joao)).getOrThrow()
        assertEquals(1034, e.numero)
        assertEquals(StatusEntrega.PENDENTE, e.status)
        assertEquals("v_qwe4b21", e.veiculoId)                     // veículo vem do motorista
        repo.sair()
        // e ela aparece para o João
        repo.entrar("joao.silva", "123456").getOrThrow()
        assertNotNull(repo.esperar { it.entrega(e.id) != null }.entrega(e.id))
        repo.sair()
    }

    @Test fun `validacao da nova entrega`() {
        val d = com.logrota.app.data.SeedData.montar(com.logrota.app.data.SeedData::uidDemo)
        val ok = NovaEntrega("Cliente", TipoCarga.GRAOS, "Soja", 30.0, Unidade.TONELADA, "Fazenda em Gurupi", -11.7, -49.0,
            "a_guarai", "u_joao", System.currentTimeMillis() + 3_600_000)
        assertTrue(com.logrota.app.domain.EntregaRules.validar(ok, d).ok)
        // 40 t > 35 t do caminhão do João
        assertTrue("quantidade" in com.logrota.app.domain.EntregaRules.validar(ok.copy(quantidade = 40.0), d).erros)
        // 30.000 kg = 30 t cabe
        assertTrue(com.logrota.app.domain.EntregaRules.validar(ok.copy(quantidade = 30000.0, unidade = Unidade.QUILO), d).ok)
        // motorista desativado e previsão no passado
        val r = com.logrota.app.domain.EntregaRules.validar(ok.copy(motoristaId = "u_marcos", previsao = 1L), d)
        assertTrue("motorista" in r.erros && "previsao" in r.erros)
        // destino crítico gera aviso (não bloqueia)
        assertTrue(com.logrota.app.domain.EntregaRules.validar(ok.copy(armazemId = "a_araguaina"), d).avisos.any { it.contains("crítico") })
    }

    @Test fun `entrada e baixa no estoque so pelo supervisor`() = runBlocking {
        val repo = FakeRepository(almoxarifado = true)
        repo.popularDados()
        // gerente e motorista não movimentam
        repo.entrar("roberto.mendes", "123456").getOrThrow()
        assertTrue(repo.movimentarEstoque("a_guarai", TipoMov.ENTRADA, TipoCarga.GRAOS, 10.0, "").exceptionOrNull() is ErroApp.SemPermissao)
        repo.sair()
        repo.entrar("ana.costa", "123456").getOrThrow()
        repo.esperar { it.armazens.size == 4 }
        // entrada: Guaraí 18.300 + 1.200 = 19.500 t
        assertNull(repo.movimentarEstoque("a_guarai", TipoMov.ENTRADA, TipoCarga.CONSTRUCAO, 1200.0, "NF 1").getOrThrow())
        val g = repo.esperar { it.armazem("a_guarai")?.ocupado == 19500.0 }
        assertEquals(12200.0, g.armazem("a_guarai")!!.porTipo[TipoCarga.CONSTRUCAO]!!, 0.01)
        assertEquals("NF 1", g.movimentacoes.first().observacao)
        // baixa maior que o disponível daquele tipo é bloqueada
        assertTrue(repo.movimentarEstoque("a_guarai", TipoMov.SAIDA, TipoCarga.GRAOS, 6000.0, "").isFailure)   // só há 5.300 t
        // baixa válida
        repo.movimentarEstoque("a_guarai", TipoMov.SAIDA, TipoCarga.GRAOS, 300.0, "Expedição").getOrThrow()
        assertEquals(19200.0, repo.esperar { it.armazem("a_guarai")?.ocupado == 19200.0 }.armazem("a_guarai")!!.ocupado, 0.01)
        // entrada acima da capacidade é bloqueada
        assertTrue(repo.movimentarEstoque("a_guarai", TipoMov.ENTRADA, TipoCarga.GRAOS, 20000.0, "").isFailure)
        // entrada que leva Colinas (78%) ao crítico gera alerta
        val al = repo.movimentarEstoque("a_colinas", TipoMov.ENTRADA, TipoCarga.ALIMENTOS, 300.0, "").getOrThrow()
        assertNotNull(al); assertEquals("a_colinas", al!!.armazemId)
        repo.sair()
    }

    @Test fun `concluir entrega registra entrada automatica`() = runBlocking {
        val repo = FakeRepository(almoxarifado = true)
        repo.popularDados()
        repo.entrar("joao.silva", "123456").getOrThrow()
        repo.esperar { it.entregas.isNotEmpty() }
        assertTrue(repo.dados.value.movimentacoes.isEmpty())        // motorista não vê movimentações
        repo.iniciarRota("e1024").getOrThrow(); repo.concluirEntrega("e1024").getOrThrow()
        repo.sair()
        repo.entrar("ana.costa", "123456").getOrThrow()
        val m = repo.esperar { d -> d.movimentacoes.any { it.entregaId == "e1024" } }.movimentacoes.first { it.entregaId == "e1024" }
        assertEquals(TipoMov.ENTRADA, m.tipo); assertEquals(32.0, m.quantidade, 0.01)
        repo.sair()
    }

    @Test fun `versao gratuita nao mexe em estoque`() = runBlocking {
        val repo = FakeRepository(almoxarifado = false)
        repo.popularDados()
        repo.entrar("joao.silva", "123456").getOrThrow()
        repo.esperar { it.entregas.isNotEmpty() }
        repo.iniciarRota("e1024").getOrThrow()
        assertNull(repo.concluirEntrega("e1024").getOrThrow())                 // sem alerta de lotação
        val d = repo.esperar { it.entrega("e1024")?.status == StatusEntrega.CONCLUIDA }
        assertEquals(46000.0, d.armazem("a_araguaina")!!.ocupado, 0.01)       // lotação não muda
        repo.sair()
        repo.entrar("ana.costa", "123456").getOrThrow()
        assertTrue(repo.movimentarEstoque("a_guarai", TipoMov.ENTRADA, TipoCarga.GRAOS, 10.0, "").exceptionOrNull()?.message?.contains("Pro") == true)
        repo.sair()
    }

    @Test fun `ocorrencia com foto avisa supervisor e gerente`() = runBlocking {
        val repo = FakeRepository(almoxarifado = false)
        repo.popularDados()
        val avisos = mutableListOf<com.logrota.app.data.Ocorrencia>()
        val coleta = launch(kotlinx.coroutines.Dispatchers.Default) { repo.novasOcorrencias.collect { avisos += it } }
        kotlinx.coroutines.delay(100)
        repo.entrar("carlos.souza", "123456").getOrThrow()
        repo.esperar { it.entregas.isNotEmpty() }
        val foto = ByteArray(2048) { (it % 251).toByte() }
        val o = repo.reportarOcorrencia("e1028", TipoOcorrencia.PROBLEMA_CAMINHAO, "Pneu furado", foto).getOrThrow()
        assertTrue(o.temFoto)
        assertTrue(repo.fotoOcorrencia(o.id).getOrThrow()!!.contentEquals(foto))
        // foto grande demais é recusada
        assertTrue(repo.reportarOcorrencia("e1028", TipoOcorrencia.OUTRO, "", ByteArray(com.logrota.app.data.FOTO_MAX_BYTES + 1)).isFailure)
        withTimeout(2000) { while (avisos.none { it.id == o.id }) kotlinx.coroutines.delay(20) }
        coleta.cancel()
        repo.sair()
    }

    @Test fun `placas antiga e mercosul`() {
        assertTrue(PlacaRules.valida("ABC-1234")); assertTrue(PlacaRules.valida("ABC1234"))
        assertTrue(PlacaRules.valida("TOC-8G31")); assertTrue(PlacaRules.valida("toc8g31"))
        assertFalse(PlacaRules.valida("AB-12345")); assertFalse(PlacaRules.valida("ABCD123"))
        assertEquals("TOC-8G31", PlacaRules.normaliza("toc8g31"))
    }

    @Test fun `fluxo do motorista no modo demonstracao`() = runBlocking {
        val repo = FakeRepository(almoxarifado = true)
        repo.popularDados()
        assertTrue(repo.entrar("joao.silva", "errada").exceptionOrNull() is ErroApp.Credenciais)
        assertTrue(repo.entrar("marcos.rocha", "123456").exceptionOrNull() is ErroApp.Desativado)
        val joao = repo.entrar("joao.silva", "123456").getOrThrow()
        // motorista só vê as próprias entregas
        val d0 = repo.esperar { it.entregas.isNotEmpty() && it.usuarios.any { u -> u.uid == joao.uid } }
        assertTrue(d0.entregas.all { it.motoristaId == joao.uid })
        // concluir antes de iniciar é bloqueado
        assertTrue(repo.concluirEntrega("e1024").isFailure)
        repo.iniciarRota("e1024").getOrThrow()
        // Araguaína já está crítico: concluir não gera alerta novo (RN06)
        assertNull(repo.concluirEntrega("e1024").getOrThrow())
        val e = repo.esperar { it.entrega("e1024")?.status == StatusEntrega.CONCLUIDA }.entrega("e1024")!!
        assertEquals(StatusEntrega.CONCLUIDA, e.status)
        assertNotNull(e.momento(StatusEntrega.EM_ROTA)); assertNotNull(e.momento(StatusEntrega.CONCLUIDA))
        assertEquals(46032.0, repo.esperar { it.armazem("a_araguaina")?.ocupado == 46032.0 }.armazem("a_araguaina")!!.ocupado, 0.01)
        repo.sair()
    }

    @Test fun `alerta ao entrar no nivel critico`() = runBlocking {
        val repo = FakeRepository(almoxarifado = true)
        repo.popularDados()
        repo.entrar("roberto.mendes", "123456").getOrThrow()
        repo.salvarRegras(RegrasAlerta(60, 79)).getOrThrow()
        repo.sair()
        repo.entrar("rafael.alves", "123456").getOrThrow()
        // #1029 (26 pallets) vai para Colinas: 3.120 + 26 = 3.146 pallets -> 79% (não passa de 79%)
        assertNull(repo.concluirEntrega("e1029").getOrThrow())
        repo.sair()
        repo.entrar("roberto.mendes", "123456").getOrThrow()
        repo.salvarRegras(RegrasAlerta(60, 77)).getOrThrow() // agora Colinas já é crítico pelo recálculo
        assertEquals(Nivel.CRITICO, repo.esperar { it.armazem("a_colinas")?.nivelAtual == Nivel.CRITICO }.armazem("a_colinas")!!.nivelAtual)
        // desativar usuário derruba a sessão dele
        repo.definirAtivo(repo.esperar { it.usuarios.size > 1 }.usuarios.first { it.usuario == "carlos.souza" }.uid, false).getOrThrow()
        repo.sair()
        assertTrue(repo.entrar("carlos.souza", "123456").exceptionOrNull() is ErroApp.Desativado)
    }
}
