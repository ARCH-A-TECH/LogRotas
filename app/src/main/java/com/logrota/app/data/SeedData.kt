package com.logrota.app.data

import java.util.Calendar

/** Dados simulados da seção 3 do prompt. Horários são montados sobre o dia de hoje. */
object SeedData {

    data class UsuarioSeed(val nome: String, val usuario: String, val perfil: Perfil, val ativo: Boolean, val veiculoId: String?)

    val usuarios = listOf(
        UsuarioSeed("João Silva", "joao.silva", Perfil.MOTORISTA, true, "v_qwe4b21"),
        UsuarioSeed("Carlos Souza", "carlos.souza", Perfil.MOTORISTA, true, "v_rta2c45"),
        UsuarioSeed("Pedro Lima", "pedro.lima", Perfil.MOTORISTA, true, "v_toc7d19"),
        UsuarioSeed("Rafael Alves", "rafael.alves", Perfil.MOTORISTA, true, "v_arg3e88"),
        UsuarioSeed("Lucas Ferreira", "lucas.ferreira", Perfil.MOTORISTA, true, "v_plm5f02"),
        UsuarioSeed("Marcos Rocha", "marcos.rocha", Perfil.MOTORISTA, false, null),
        UsuarioSeed("Ana Costa", "ana.costa", Perfil.SUPERVISOR, true, null),
        UsuarioSeed("Roberto Mendes", "roberto.mendes", Perfil.GERENTE, true, null),
    )

    const val SENHA_PADRAO = "123456"

    /** uid usado no Modo demonstração. */
    fun uidDemo(usuario: String) = "u_" + usuario.substringBefore(".")

    fun hoje(h: Int, m: Int, diasAtras: Int = 0): Long = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, -diasAtras)
        set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, m); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    /** Monta o conjunto completo. [uid] traduz "joao.silva" -> uid real (Auth) ou de demonstração. */
    fun montar(uid: (String) -> String, agora: Long = System.currentTimeMillis()): Dados {
        val users = usuarios.map { Usuario(uid(it.usuario), it.nome, it.usuario, it.perfil, it.ativo, it.veiculoId) }
        val joao = uid("joao.silva"); val carlos = uid("carlos.souza"); val pedro = uid("pedro.lima")
        val rafael = uid("rafael.alves"); val lucas = uid("lucas.ferreira"); val ana = uid("ana.costa")

        // Unidades variadas: o Log Rota atende qualquer tipo de carga.
        val armazens = listOf(
            Armazem("a_araguaina", "Armazém Araguaína", "Araguaína – TO", -7.1911, -48.2072, 50000.0, 46000.0,
                mapOf(TipoCarga.GRAOS to 34000.0, TipoCarga.CONSTRUCAO to 8000.0, TipoCarga.ALIMENTOS to 4000.0), Nivel.CRITICO, Unidade.TONELADA),
            Armazem("a_colinas", "Armazém Colinas do Tocantins", "Colinas do Tocantins – TO", -8.0592, -48.4750, 4000.0, 3120.0,
                mapOf(TipoCarga.ALIMENTOS to 1500.0, TipoCarga.BEBIDAS to 900.0, TipoCarga.ELETRONICOS to 520.0, TipoCarga.CARGA_GERAL to 200.0), Nivel.ATENCAO, Unidade.PALLET),
            Armazem("a_guarai", "Armazém Guaraí", "Guaraí – TO", -8.8342, -48.5114, 30000.0, 18300.0,
                mapOf(TipoCarga.CONSTRUCAO to 11000.0, TipoCarga.GRAOS to 5300.0, TipoCarga.CARGA_GERAL to 2000.0), Nivel.NORMAL, Unidade.TONELADA),
            Armazem("a_palmas", "Armazém Palmas", "Palmas – TO", -10.1840, -48.3336, 60000.0, 27000.0,
                mapOf(TipoCarga.QUIMICOS to 21000.0, TipoCarga.BEBIDAS to 4000.0, TipoCarga.CARGA_GERAL to 2000.0), Nivel.NORMAL, Unidade.METRO_CUBICO),
        )

        val veiculos = listOf(
            Veiculo("v_qwe4b21", "QWE-4B21", 35.0, joao, Unidade.TONELADA),
            Veiculo("v_rta2c45", "RTA-2C45", 30.0, carlos, Unidade.TONELADA),
            Veiculo("v_toc7d19", "TOC-7D19", 35.0, pedro, Unidade.METRO_CUBICO),
            Veiculo("v_arg3e88", "ARG-3E88", 28.0, rafael, Unidade.PALLET),
            Veiculo("v_plm5f02", "PLM-5F02", 30.0, lucas, Unidade.TONELADA),
        )

        fun emRota(desdeMin: Int) = (agora - desdeMin * 60_000L)
        fun hist(vararg ev: Pair<StatusEntrega, Long>) = ev.map { EventoHistorico(it.first, it.second, ana) }

        val criada = hoje(7, 10)
        val entregas = listOf(
            Entrega("e1024", 1024, "Grãos Norte Ltda", TipoCarga.GRAOS, "Soja", 32.0, Unidade.TONELADA, "Fazenda em Babaçulândia", -7.2050, -47.7600,
                "a_araguaina", joao, "v_qwe4b21", hoje(11, 45), StatusEntrega.PENDENTE, false,
                hist(StatusEntrega.PENDENTE to criada)),
            Entrega("e1025", 1025, "Atacadão Vale do Araguaia", TipoCarga.ALIMENTOS, "Arroz e feijão", 24.0, Unidade.PALLET, "CD em Wanderlândia", -6.8500, -47.9600,
                "a_colinas", joao, "v_qwe4b21", hoje(14, 30), StatusEntrega.PENDENTE, false,
                hist(StatusEntrega.PENDENTE to criada)),
            Entrega("e1026", 1026, "Construmais Tocantins", TipoCarga.CONSTRUCAO, "Cimento", 20.0, Unidade.TONELADA, "Fábrica em Filadélfia", -7.3350, -47.4950,
                "a_guarai", joao, "v_qwe4b21", hoje(8, 20), StatusEntrega.CONCLUIDA, false,
                hist(StatusEntrega.PENDENTE to hoje(5, 30), StatusEntrega.EM_ROTA to hoje(6, 0), StatusEntrega.CONCLUIDA to hoje(8, 14))),
            Entrega("e1027", 1027, "Posto Rota Norte", TipoCarga.QUIMICOS, "Diesel S10", 30.0, Unidade.METRO_CUBICO, "Base em Xambioá", -6.4110, -48.5360,
                "a_palmas", pedro, "v_toc7d19", hoje(16, 10), StatusEntrega.EM_ROTA, false,
                hist(StatusEntrega.PENDENTE to criada, StatusEntrega.EM_ROTA to emRota(150))),
            Entrega("e1028", 1028, "Fazenda Santa Luzia", TipoCarga.GRAOS, "Milho", 25.0, Unidade.TONELADA, "Fazenda em Aragominas", -7.1600, -48.5300,
                "a_araguaina", carlos, "v_rta2c45", hoje(10, 50), StatusEntrega.EM_ROTA, true,
                hist(StatusEntrega.PENDENTE to criada, StatusEntrega.EM_ROTA to emRota(80))),
            Entrega("e1029", 1029, "Laticínios Cerrado Norte", TipoCarga.ALIMENTOS, "Laticínios", 26.0, Unidade.PALLET, "Indústria em Nova Olinda", -7.6330, -48.4250,
                "a_colinas", rafael, "v_arg3e88", hoje(12, 20), StatusEntrega.EM_ROTA, false,
                hist(StatusEntrega.PENDENTE to criada, StatusEntrega.EM_ROTA to emRota(45))),
            Entrega("e1030", 1030, "Cerâmica Boa Vista", TipoCarga.CONSTRUCAO, "Tijolos", 18.0, Unidade.TONELADA, "Olaria em Darcinópolis", -6.7150, -47.7590,
                "a_guarai", lucas, "v_plm5f02", hoje(15, 0), StatusEntrega.PENDENTE, false,
                hist(StatusEntrega.PENDENTE to criada)),
            Entrega("e1031", 1031, "Eletro Norte Magazine", TipoCarga.ELETRONICOS, "Eletrodomésticos", 18.0, Unidade.PALLET, "CD em Santa Fé do Araguaia", -7.1580, -48.7160,
                "a_colinas", carlos, "v_rta2c45", hoje(17, 40), StatusEntrega.PENDENTE, false,
                hist(StatusEntrega.PENDENTE to criada)),
            Entrega("e1032", 1032, "Grãos Norte Ltda", TipoCarga.GRAOS, "Soja", 31.0, Unidade.TONELADA, "Fazenda em Muricilândia", -7.1470, -48.6090,
                "a_araguaina", pedro, "v_toc7d19", hoje(8, 40), StatusEntrega.CONCLUIDA, false,
                hist(StatusEntrega.PENDENTE to hoje(5, 50), StatusEntrega.EM_ROTA to hoje(6, 30), StatusEntrega.CONCLUIDA to hoje(8, 35))),
            Entrega("e1033", 1033, "Distribuidora Rio Lontra", TipoCarga.BEBIDAS, "Bebidas", 30.0, Unidade.PALLET, "CD em Carmolândia", -7.0330, -48.3970,
                "a_colinas", rafael, "v_arg3e88", hoje(9, 0), StatusEntrega.CONCLUIDA, false,
                hist(StatusEntrega.PENDENTE to hoje(6, 0), StatusEntrega.EM_ROTA to hoje(6, 40), StatusEntrega.CONCLUIDA to hoje(8, 55))),
        )

        val ocorrencias = listOf(
            Ocorrencia("o1", TipoOcorrencia.ATRASO, "Trânsito parado na BR-153 por obra", "e1028", carlos, hoje(8, 45), temFoto = true),
            Ocorrencia("o2", TipoOcorrencia.PROBLEMA_CAMINHAO, "Pneu furado na TO-222", "e1032", pedro, hoje(16, 20, 1),
                SituacaoOcorrencia.TRATADA, ana, hoje(17, 5, 1)),
            Ocorrencia("o3", TipoOcorrencia.ATRASO, "Chuva forte na estrada de terra", "e1033", rafael, hoje(10, 15, 2),
                SituacaoOcorrencia.TRATADA, ana, hoje(10, 40, 2)),
            Ocorrencia("o4", TipoOcorrencia.ARMAZEM_LOTADO, "Fila na balança do armazém", "e1032", pedro, hoje(14, 0, 3),
                SituacaoOcorrencia.TRATADA, ana, hoje(14, 30, 3)),
            Ocorrencia("o5", TipoOcorrencia.OUTRO, "Documento da carga com erro", "e1026", joao, hoje(9, 20, 4),
                SituacaoOcorrencia.TRATADA, ana, hoje(9, 50, 4)),
            Ocorrencia("o6", TipoOcorrencia.PROBLEMA_CAMINHAO, "Luz de freio queimada", "e1030", lucas, hoje(7, 40, 5),
                SituacaoOcorrencia.TRATADA, ana, hoje(8, 10, 5)),
        )

        val alertas = listOf(
            Alerta("al1", "a_araguaina", 92, hoje(9, 12)),
            Alerta("al2", "a_colinas", 87, hoje(15, 5, 1), listOf(ana, uid("roberto.mendes"))),
            Alerta("al3", "a_araguaina", 86, hoje(11, 30, 2), listOf(ana, uid("roberto.mendes"))),
        )

        val movimentacoes = listOf(
            Movimentacao("m8", "a_palmas", TipoMov.SAIDA, TipoCarga.QUIMICOS, 900.0, Unidade.METRO_CUBICO, "Abastecimento de postos da região", ana, hoje(9, 5)),
            Movimentacao("m7", "a_colinas", TipoMov.ENTRADA, TipoCarga.BEBIDAS, 30.0, Unidade.PALLET, "Entrega #1033", rafael, hoje(8, 55), OrigemMov.ENTREGA, "e1033"),
            Movimentacao("m6", "a_araguaina", TipoMov.ENTRADA, TipoCarga.GRAOS, 31.0, Unidade.TONELADA, "Entrega #1032", pedro, hoje(8, 35), OrigemMov.ENTREGA, "e1032"),
            Movimentacao("m4", "a_colinas", TipoMov.SAIDA, TipoCarga.BEBIDAS, 60.0, Unidade.PALLET, "Pedido Distribuidora Rio Lontra", ana, hoje(8, 30)),
            Movimentacao("m5", "a_guarai", TipoMov.ENTRADA, TipoCarga.CONSTRUCAO, 20.0, Unidade.TONELADA, "Entrega #1026", joao, hoje(8, 14), OrigemMov.ENTREGA, "e1026"),
            Movimentacao("m3", "a_colinas", TipoMov.ENTRADA, TipoCarga.ALIMENTOS, 120.0, Unidade.PALLET, "Recebimento do CD Norte", ana, hoje(7, 40)),
            Movimentacao("m2", "a_araguaina", TipoMov.SAIDA, TipoCarga.GRAOS, 800.0, Unidade.TONELADA, "Expedição para o porto", ana, hoje(17, 10, 1)),
            Movimentacao("m1", "a_araguaina", TipoMov.ENTRADA, TipoCarga.GRAOS, 1200.0, Unidade.TONELADA, "Recebimento de safra – NF 4521", ana, hoje(14, 20, 1)),
        )

        return Dados(users, armazens, veiculos, entregas, ocorrencias, alertas, RegrasAlerta(), movimentacoes = movimentacoes, carregando = false)
    }
}

/** Indicadores do painel gerencial e dos relatórios (simulados, por período). */
object ReportData {
    enum class Periodo(val rotulo: String) { HOJE("Hoje"), SEMANA("Semana"), MES("Mês") }

    data class Relatorio(
        val intervalo: String,
        val total: Int,
        val noPrazoPct: Int,
        val esperaMin: Int,
        val ocupacaoMedia: Int,
        val porStatus: Triple<Int, Int, Int>, // concluídas, em rota, pendentes
        val serie: List<Triple<String, Int, Int>>, // rótulo, no prazo, atrasadas
        val esperaPorArmazem: List<Pair<String, Int>>,
        val porTipo: List<Pair<TipoCarga, Int>>,
        val ocupacaoPorArmazem: List<Pair<String, Int>>,
        val conclusoes: List<String>,
    )

    fun de(p: Periodo): Relatorio = when (p) {
        Periodo.HOJE -> Relatorio(
            "Hoje", 10, 90, 34, 69, Triple(3, 4, 3),
            listOf(Triple("06h", 1, 0), Triple("08h", 2, 0), Triple("10h", 3, 1), Triple("12h", 2, 0), Triple("14h", 1, 0), Triple("16h", 0, 0)),
            listOf("Araguaína" to 49, "Colinas" to 31, "Guaraí" to 20, "Palmas" to 15),
            listOf(TipoCarga.GRAOS to 4, TipoCarga.ALIMENTOS to 3, TipoCarga.CONSTRUCAO to 2, TipoCarga.QUIMICOS to 1, TipoCarga.ELETRONICOS to 1),
            listOf("Araguaína" to 92, "Colinas" to 78, "Guaraí" to 61, "Palmas" to 45),
            listOf(
                "9 de 10 entregas no prazo até agora; o atraso é na #1028.",
                "Araguaína segue com a maior espera do dia.",
                "Grãos e alimentos somam a maior parte das cargas de hoje.",
                "Araguaína está acima do limite crítico.",
            ),
        )
        Periodo.SEMANA -> Relatorio(
            "04/11 a 10/11", 142, 87, 38, 69, Triple(135, 4, 3),
            listOf(Triple("Qua", 18, 2), Triple("Qui", 20, 3), Triple("Sex", 22, 3), Triple("Sáb", 15, 2), Triple("Dom", 8, 1), Triple("Seg", 21, 4), Triple("Ter", 19, 4)),
            listOf("Araguaína" to 52, "Colinas" to 35, "Guaraí" to 22, "Palmas" to 18),
            listOf(TipoCarga.GRAOS to 52, TipoCarga.ALIMENTOS to 34, TipoCarga.CONSTRUCAO to 22, TipoCarga.BEBIDAS to 20, TipoCarga.QUIMICOS to 14),
            listOf("Araguaína" to 88, "Colinas" to 80, "Guaraí" to 63, "Palmas" to 47),
            listOf(
                "87% no prazo; os atrasos se concentraram na segunda e na terça.",
                "Araguaína tem a maior espera: 52 min, quase o triplo de Palmas.",
                "Grãos lideram (37%), seguidos de alimentos (24%).",
                "Araguaína ficou em nível crítico na média da semana.",
            ),
        )
        Periodo.MES -> Relatorio(
            "11/10 a 10/11", 586, 85, 41, 67, Triple(579, 4, 3),
            listOf(Triple("Sem 1", 131, 22), Triple("Sem 2", 140, 25), Triple("Sem 3", 126, 23), Triple("Sem 4", 123, 19)),
            listOf("Araguaína" to 55, "Colinas" to 37, "Guaraí" to 24, "Palmas" to 19),
            listOf(TipoCarga.GRAOS to 205, TipoCarga.ALIMENTOS to 146, TipoCarga.CONSTRUCAO to 94, TipoCarga.BEBIDAS to 82, TipoCarga.QUIMICOS to 59),
            listOf("Araguaína" to 84, "Colinas" to 77, "Guaraí" to 62, "Palmas" to 46),
            listOf(
                "85% no prazo; a semana 2 teve mais atrasos.",
                "A espera em Araguaína cresceu ao longo do mês.",
                "Grãos lideraram o mês com 35% das entregas.",
                "Araguaína ficou no nível de atenção, perto do crítico.",
            ),
        )
    }
}
