package com.logrota.app.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import java.util.Date

internal fun Long.ts() = Timestamp(Date(this))
internal fun DocumentSnapshot.millis(campo: String): Long? = getTimestamp(campo)?.toDate()?.time
internal fun DocumentSnapshot.dbl(campo: String): Double = (get(campo) as? Number)?.toDouble() ?: 0.0
internal inline fun <reified E : Enum<E>> enumOr(v: String?, padrao: E): E =
    runCatching { enumValueOf<E>(v ?: "") }.getOrDefault(padrao)

internal fun DocumentSnapshot.toUsuario() = Usuario(
    uid = id,
    nome = getString("nome") ?: "",
    usuario = getString("usuario") ?: "",
    perfil = enumOr(getString("perfil"), Perfil.MOTORISTA),
    ativo = getBoolean("ativo") ?: false,
    veiculoId = getString("veiculoId"),
)

internal fun Usuario.toMap() = mapOf(
    "nome" to nome, "usuario" to usuario, "perfil" to perfil.name, "ativo" to ativo, "veiculoId" to veiculoId,
)

internal fun Map<TipoCarga, Double>.toFs() = entries.associate { it.key.name to it.value }
internal fun tipoFs(t: TipoCarga) = t.name

internal fun DocumentSnapshot.toArmazem(): Armazem {
    @Suppress("UNCHECKED_CAST")
    val pt = (get("porTipo") as? Map<String, Any?>)?.mapNotNull { (k, v) ->
        val t = runCatching { TipoCarga.valueOf(k) }.getOrNull()
        val n = (v as? Number)?.toDouble()
        if (t != null && n != null) t to n else null
    }?.toMap() ?: emptyMap()
    return Armazem(id, getString("nome") ?: "", getString("cidade") ?: "", dbl("lat"), dbl("lng"),
        dbl("capacidade"), dbl("ocupado"), pt, enumOr(getString("nivelAtual"), Nivel.NORMAL), enumOr(getString("unidade"), Unidade.TONELADA))
}

internal fun Armazem.toMap() = mapOf(
    "nome" to nome, "cidade" to cidade, "lat" to lat, "lng" to lng, "capacidade" to capacidade,
    "ocupado" to ocupado, "porTipo" to porTipo.toFs(), "nivelAtual" to nivelAtual.name, "unidade" to unidade.name,
)

internal fun DocumentSnapshot.toVeiculo() = Veiculo(id, getString("placa") ?: "", dbl("capacidade"), getString("motoristaId"), enumOr(getString("unidade"), Unidade.TONELADA))
internal fun Veiculo.toMap() = mapOf("placa" to placa, "capacidade" to capacidade, "motoristaId" to motoristaId, "unidade" to unidade.name)

internal fun EventoHistorico.toMap() = mapOf("status" to status.name, "em" to em.ts(), "porUid" to porUid, "obs" to obs)

internal fun DocumentSnapshot.toEntrega(): Entrega {
    @Suppress("UNCHECKED_CAST")
    val hist = (get("historico") as? List<Map<String, Any?>>)?.map {
        EventoHistorico(
            enumOr(it["status"] as? String, StatusEntrega.PENDENTE),
            (it["em"] as? Timestamp)?.toDate()?.time ?: 0L,
            it["porUid"] as? String ?: "",
            it["obs"] as? String ?: "",
        )
    } ?: emptyList()
    return Entrega(
        id, (get("numero") as? Number)?.toInt() ?: 0, getString("cliente") ?: "",
        enumOr(getString("tipo"), TipoCarga.CARGA_GERAL), getString("descricao") ?: "", dbl("quantidade"),
        enumOr(getString("unidade"), Unidade.TONELADA), getString("origemNome") ?: "",
        dbl("origemLat"), dbl("origemLng"), getString("armazemId") ?: "", getString("motoristaId") ?: "",
        getString("veiculoId") ?: "", millis("previsao") ?: 0L, enumOr(getString("status"), StatusEntrega.PENDENTE),
        getBoolean("atrasada") ?: false, hist,
    )
}

internal fun Entrega.toMap() = mapOf(
    "numero" to numero, "cliente" to cliente, "tipo" to tipo.name, "descricao" to descricao, "quantidade" to quantidade, "unidade" to unidade.name, "origemNome" to origemNome,
    "origemLat" to origemLat, "origemLng" to origemLng, "armazemId" to armazemId, "motoristaId" to motoristaId,
    "veiculoId" to veiculoId, "previsao" to previsao.ts(), "status" to status.name, "atrasada" to atrasada,
    "historico" to historico.map { it.toMap() },
)

internal fun DocumentSnapshot.toOcorrencia() = Ocorrencia(
    id, enumOr(getString("tipo"), TipoOcorrencia.OUTRO), getString("observacao") ?: "", getString("entregaId") ?: "",
    getString("motoristaId") ?: "", millis("criadaEm") ?: 0L, enumOr(getString("situacao"), SituacaoOcorrencia.ABERTA),
    getString("tratadaPor"), millis("tratadaEm"), getBoolean("temFoto") ?: false,
)

internal fun Ocorrencia.toMap() = mapOf(
    "tipo" to tipo.name, "observacao" to observacao, "entregaId" to entregaId, "motoristaId" to motoristaId,
    "criadaEm" to criadaEm.ts(), "situacao" to situacao.name, "tratadaPor" to tratadaPor, "tratadaEm" to tratadaEm?.ts(), "temFoto" to temFoto,
)

@Suppress("UNCHECKED_CAST")
internal fun DocumentSnapshot.toAlerta() = Alerta(
    id, getString("armazemId") ?: "", (get("percentual") as? Number)?.toInt() ?: 0, millis("criadoEm") ?: 0L,
    (get("lidoPor") as? List<String>) ?: emptyList(),
)

internal fun Alerta.toMap() = mapOf("armazemId" to armazemId, "percentual" to percentual, "criadoEm" to criadoEm.ts(), "lidoPor" to lidoPor)

internal fun DocumentSnapshot.toRegras() = RegrasAlerta(
    (get("limiteAtencao") as? Number)?.toInt() ?: 70, (get("limiteCritico") as? Number)?.toInt() ?: 85,
    getBoolean("pushSupervisor") ?: true, getBoolean("pushGerente") ?: true,
    getBoolean("ocorrenciaSupervisor") ?: true, getBoolean("ocorrenciaGerente") ?: true,
)

internal fun RegrasAlerta.toMap() = mapOf(
    "limiteAtencao" to limiteAtencao, "limiteCritico" to limiteCritico, "pushSupervisor" to pushSupervisor, "pushGerente" to pushGerente,
    "ocorrenciaSupervisor" to ocorrenciaSupervisor, "ocorrenciaGerente" to ocorrenciaGerente,
)

internal fun DocumentSnapshot.toMovimentacao() = Movimentacao(
    id, getString("armazemId") ?: "", enumOr(getString("tipo"), TipoMov.ENTRADA), enumOr(getString("tipoCarga"), TipoCarga.CARGA_GERAL),
    dbl("quantidade"), enumOr(getString("unidade"), Unidade.TONELADA), getString("observacao") ?: "", getString("porUid") ?: "",
    millis("em") ?: 0L, enumOr(getString("origem"), OrigemMov.MANUAL), getString("entregaId"),
)

internal fun Movimentacao.toMap() = mapOf(
    "armazemId" to armazemId, "tipo" to tipo.name, "tipoCarga" to tipoCarga.name, "quantidade" to quantidade, "unidade" to unidade.name,
    "observacao" to observacao, "porUid" to porUid, "em" to em.ts(), "origem" to origem.name, "entregaId" to entregaId,
)
