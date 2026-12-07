package com.logrota.app.domain

import com.logrota.app.data.Nivel
import com.logrota.app.data.RegrasAlerta
import com.logrota.app.data.StatusEntrega

/** RN05 – classificação da ocupação (limites configuráveis pelo gerente). */
object OccupancyRules {
    fun nivel(percentual: Int, regras: RegrasAlerta): Nivel = when {
        percentual > regras.limiteCritico -> Nivel.CRITICO
        percentual > regras.limiteAtencao -> Nivel.ATENCAO
        else -> Nivel.NORMAL
    }

    fun limitesValidos(atencao: Int, critico: Int): Boolean = atencao in 1..99 && critico in 2..100 && critico > atencao
}

/** RN01 e RN02 – o status só avança. */
object StatusRules {
    fun proximo(atual: StatusEntrega): StatusEntrega? = when (atual) {
        StatusEntrega.PENDENTE -> StatusEntrega.EM_ROTA
        StatusEntrega.EM_ROTA -> StatusEntrega.CONCLUIDA
        StatusEntrega.CONCLUIDA -> null
    }

    fun podeMudar(de: StatusEntrega, para: StatusEntrega): Boolean = proximo(de) == para

    fun podeConcluir(atual: StatusEntrega) = atual == StatusEntrega.EM_ROTA
}

/** RN06 – o alerta é gerado uma vez ao entrar no nível crítico. */
object AlertEngine {
    fun deveAlertar(nivelAnterior: Nivel, nivelNovo: Nivel): Boolean =
        nivelAnterior != Nivel.CRITICO && nivelNovo == Nivel.CRITICO
}

/** Validação de placa: padrão antigo (ABC-1234) e Mercosul (ABC-1D23). */
object PlacaRules {
    private val regex = Regex("^[A-Z]{3}-?[0-9][A-Z0-9][0-9]{2}$")
    fun valida(placa: String) = regex.matches(placa.trim().uppercase())
    fun normaliza(placa: String): String {
        val p = placa.trim().uppercase().replace("-", "")
        return if (p.length == 7) p.substring(0, 3) + "-" + p.substring(3) else placa.trim().uppercase()
    }
}

/** Validação do lançamento de entrega pelo supervisor (RN04: motorista, veículo e armazém de destino). */
object EntregaRules {
    data class Resultado(val erros: Map<String, String>, val avisos: List<String>) { val ok get() = erros.isEmpty() }

    fun validar(
        n: com.logrota.app.data.NovaEntrega,
        dados: com.logrota.app.data.Dados,
        agora: Long = System.currentTimeMillis(),
        /** Avisos de lotação só existem na versão Pro. */
        almoxarifado: Boolean = true,
    ): Resultado {
        val erros = mutableMapOf<String, String>()
        val avisos = mutableListOf<String>()
        if (n.cliente.trim().length < 2) erros["cliente"] = "Informe o cliente."
        if (n.descricao.trim().length < 2) erros["descricao"] = "Descreva a carga (ex.: Soja, Cimento, Bebidas)."
        if (n.quantidade <= 0) erros["quantidade"] = "Informe a quantidade."
        if (n.origemNome.isBlank()) erros["origem"] = "Escolha a cidade de origem."
        val a = dados.armazem(n.armazemId)
        if (a == null) erros["destino"] = "Escolha o armazém de destino."
        val m = dados.usuario(n.motoristaId)
        if (m == null || !m.ativo) erros["motorista"] = "Escolha um motorista ativo."
        if (n.previsao <= agora) erros["previsao"] = "A previsão de chegada precisa ser no futuro."

        val v = m?.let { dados.veiculo(it.veiculoId) }
        if (m != null && v == null) avisos += "${m.nome} não tem veículo vinculado (cadastre em Mais → Cadastros)."
        if (v != null && n.quantidade > 0) {
            val naUnidadeDoVeiculo = n.unidade.converter(n.quantidade, v.unidade)
            if (naUnidadeDoVeiculo != null && naUnidadeDoVeiculo > v.capacidade + 1e-9)
                erros["quantidade"] = "Acima da capacidade do veículo ${v.placa} (${com.logrota.app.data.formatQtd(v.capacidade, v.unidade)})."
        }
        if (a != null && almoxarifado) {
            if (OccupancyRules.nivel(a.percentual, dados.regras) == com.logrota.app.data.Nivel.CRITICO)
                avisos += "${a.nome} está em nível crítico (${a.percentual}%). Considere outro destino."
            if (n.quantidade > 0 && n.unidade.converter(n.quantidade, a.unidade) == null)
                avisos += "A carga em ${n.unidade.sigla} não entra no cálculo de ocupação de ${a.nome}, que é medido em ${a.unidade.sigla}."
        }
        return Resultado(erros, avisos)
    }
}

/** Entrada e baixa manual no estoque (somente supervisor). */
object EstoqueRules {
    /** Retorna a mensagem de erro, ou null se o movimento é válido. */
    fun validar(a: com.logrota.app.data.Armazem, tipo: com.logrota.app.data.TipoMov, carga: com.logrota.app.data.TipoCarga, quantidade: Double): String? {
        if (quantidade <= 0) return "Informe a quantidade."
        return when (tipo) {
            com.logrota.app.data.TipoMov.ENTRADA ->
                if (a.ocupado + quantidade > a.capacidade + 1e-9) "Excede a capacidade: há só ${com.logrota.app.data.formatQtd(a.livre, a.unidade)} livres." else null
            com.logrota.app.data.TipoMov.SAIDA -> {
                val disponivel = a.porTipo[carga] ?: 0.0
                if (quantidade > disponivel + 1e-9) "Só há ${com.logrota.app.data.formatQtd(disponivel, a.unidade)} de ${carga.rotulo.lowercase()} neste armazém." else null
            }
        }
    }

    /** Aplica o movimento ao armazém (não valida). */
    fun aplicar(a: com.logrota.app.data.Armazem, tipo: com.logrota.app.data.TipoMov, carga: com.logrota.app.data.TipoCarga, quantidade: Double): com.logrota.app.data.Armazem {
        val sinal = if (tipo == com.logrota.app.data.TipoMov.ENTRADA) 1 else -1
        val porTipo = a.porTipo.toMutableMap().apply { put(carga, ((get(carga) ?: 0.0) + sinal * quantidade).coerceAtLeast(0.0)) }
        return a.copy(ocupado = (a.ocupado + sinal * quantidade).coerceIn(0.0, a.capacidade.coerceAtLeast(a.ocupado)), porTipo = porTipo)
    }
}
