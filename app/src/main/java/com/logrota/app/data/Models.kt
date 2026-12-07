package com.logrota.app.data

enum class Perfil(val rotulo: String) {
    MOTORISTA("Motorista"), SUPERVISOR("Supervisor"), GERENTE("Gerente");
}

enum class StatusEntrega(val rotulo: String) {
    PENDENTE("Pendente"), EM_ROTA("Em rota"), CONCLUIDA("Concluída");
}

enum class Nivel(val rotulo: String) {
    NORMAL("Normal"), ATENCAO("Atenção"), CRITICO("Crítico");
}

enum class TipoOcorrencia(val rotulo: String) {
    ATRASO("Atraso"), ARMAZEM_LOTADO("Armazém lotado"), PROBLEMA_CAMINHAO("Problema no caminhão"), OUTRO("Outro");
}

enum class SituacaoOcorrencia(val rotulo: String) { ABERTA("Aberta"), TRATADA("Tratada") }

/** Categoria da carga (o Log Rota atende qualquer área de logística). */
enum class TipoCarga(val rotulo: String, val curto: String) {
    GRAOS("Grãos", "Grãos"), ALIMENTOS("Alimentos", "Alimentos"), BEBIDAS("Bebidas", "Bebidas"),
    CONSTRUCAO("Materiais de construção", "Construção"), ELETRONICOS("Eletrônicos", "Eletrônicos"),
    QUIMICOS("Químicos e combustíveis", "Químicos"), CARGA_GERAL("Carga geral", "Geral");
}

/** Como a carga é medida. Unidades da mesma dimensão são convertidas entre si. */
enum class Dimensao { MASSA, VOLUME, PALLETS, VOLUMES, CONTEINERES }

enum class Unidade(val sigla: String, val rotulo: String, val dimensao: Dimensao, val fator: Double) {
    TONELADA("t", "Toneladas (t)", Dimensao.MASSA, 1000.0),
    QUILO("kg", "Quilos (kg)", Dimensao.MASSA, 1.0),
    PALLET("pallets", "Pallets", Dimensao.PALLETS, 1.0),
    METRO_CUBICO("m³", "Metros cúbicos (m³)", Dimensao.VOLUME, 1000.0),
    LITRO("L", "Litros (L)", Dimensao.VOLUME, 1.0),
    VOLUME("volumes", "Volumes / caixas", Dimensao.VOLUMES, 1.0),
    CONTEINER("contêineres", "Contêineres", Dimensao.CONTEINERES, 1.0);

    /** Converte [v] desta unidade para [destino]; null se forem de dimensões diferentes (ex.: pallets x toneladas). */
    fun converter(v: Double, destino: Unidade): Double? = if (dimensao == destino.dimensao) v * fator / destino.fator else null
}

data class Usuario(
    val uid: String,
    val nome: String,
    val usuario: String,
    val perfil: Perfil,
    val ativo: Boolean = true,
    val veiculoId: String? = null,
) {
    val iniciais: String get() = nome.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
    val primeiroNome: String get() = nome.substringBefore(" ")
}

data class Armazem(
    val id: String,
    val nome: String,
    val cidade: String,
    val lat: Double,
    val lng: Double,
    val capacidade: Double,
    val ocupado: Double,
    val porTipo: Map<TipoCarga, Double> = emptyMap(),
    val nivelAtual: Nivel = Nivel.NORMAL,
    val unidade: Unidade = Unidade.TONELADA,
) {
    val percentual: Int get() = if (capacidade <= 0) 0 else Math.round(ocupado / capacidade * 100).toInt()
    val livre: Double get() = (capacidade - ocupado).coerceAtLeast(0.0)
    val nomeCurto: String get() = nome.removePrefix("Armazém ").trim()
}

data class Veiculo(val id: String, val placa: String, val capacidade: Double, val motoristaId: String?, val unidade: Unidade = Unidade.TONELADA)

data class EventoHistorico(val status: StatusEntrega, val em: Long, val porUid: String = "", val obs: String = "")

data class Entrega(
    val id: String,
    val numero: Int,
    val cliente: String,
    val tipo: TipoCarga,
    val descricao: String,
    val quantidade: Double,
    val unidade: Unidade,
    val origemNome: String,
    val origemLat: Double,
    val origemLng: Double,
    val armazemId: String,
    val motoristaId: String,
    val veiculoId: String,
    val previsao: Long,
    val status: StatusEntrega,
    val atrasada: Boolean = false,
    val historico: List<EventoHistorico> = emptyList(),
) {
    fun momento(s: StatusEntrega): Long? = historico.lastOrNull { it.status == s }?.em
    val carga: String get() = "$descricao ${formatQtd(quantidade, unidade)}"
}

data class Ocorrencia(
    val id: String,
    val tipo: TipoOcorrencia,
    val observacao: String,
    val entregaId: String,
    val motoristaId: String,
    val criadaEm: Long,
    val situacao: SituacaoOcorrencia = SituacaoOcorrencia.ABERTA,
    val tratadaPor: String? = null,
    val tratadaEm: Long? = null,
    val temFoto: Boolean = false,
)

data class Alerta(
    val id: String,
    val armazemId: String,
    val percentual: Int,
    val criadoEm: Long,
    val lidoPor: List<String> = emptyList(),
)

data class RegrasAlerta(
    val limiteAtencao: Int = 70,
    val limiteCritico: Int = 85,
    /** Push de lotação crítica (só Log Rota Pro). */
    val pushSupervisor: Boolean = true,
    val pushGerente: Boolean = true,
    /** Push de nova ocorrência reportada pelo motorista (as duas versões). */
    val ocorrenciaSupervisor: Boolean = true,
    val ocorrenciaGerente: Boolean = true,
)

enum class TipoMov(val rotulo: String) { ENTRADA("Entrada"), SAIDA("Saída") }

/** Origem do movimento: lançado à mão pelo supervisor ou gerado ao concluir uma entrega. */
enum class OrigemMov { MANUAL, ENTREGA }

/** Entrada ou baixa no estoque de um armazém. A quantidade está sempre na unidade do armazém. */
data class Movimentacao(
    val id: String,
    val armazemId: String,
    val tipo: TipoMov,
    val tipoCarga: TipoCarga,
    val quantidade: Double,
    val unidade: Unidade,
    val observacao: String,
    val porUid: String,
    val em: Long,
    val origem: OrigemMov = OrigemMov.MANUAL,
    val entregaId: String? = null,
)

/** Snapshot completo do que a sessão atual pode ver. */
data class Dados(
    val usuarios: List<Usuario> = emptyList(),
    val armazens: List<Armazem> = emptyList(),
    val veiculos: List<Veiculo> = emptyList(),
    val entregas: List<Entrega> = emptyList(),
    val ocorrencias: List<Ocorrencia> = emptyList(),
    val alertas: List<Alerta> = emptyList(),
    val regras: RegrasAlerta = RegrasAlerta(),
    val movimentacoes: List<Movimentacao> = emptyList(),
    val carregando: Boolean = true,
    val semConexao: Boolean = false,
    val erro: String? = null,
) {
    fun usuario(uid: String?) = usuarios.firstOrNull { it.uid == uid }
    fun armazem(id: String?) = armazens.firstOrNull { it.id == id }
    fun entrega(id: String?) = entregas.firstOrNull { it.id == id }
    fun veiculo(id: String?) = veiculos.firstOrNull { it.id == id }
}

fun formatQtd(v: Double, u: Unidade): String {
    val n = if (v % 1.0 == 0.0) "%,.0f".format(java.util.Locale("pt", "BR"), v) else "%,.1f".format(java.util.Locale("pt", "BR"), v)
    return "$n ${u.sigla}"
}

/** Limite da foto da ocorrência já comprimida (o documento do Firestore aceita até 1 MiB, e o Base64 cresce ~33%). */
const val FOTO_MAX_BYTES = 600_000

/** Dados preenchidos pelo supervisor ao lançar uma entrega. O número é gerado automaticamente. */
data class NovaEntrega(
    val cliente: String,
    val tipo: TipoCarga,
    val descricao: String,
    val quantidade: Double,
    val unidade: Unidade,
    val origemNome: String,
    val origemLat: Double,
    val origemLng: Double,
    val armazemId: String,
    val motoristaId: String,
    val previsao: Long,
)
