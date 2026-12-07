package com.logrota.app.ui.screens.motorista

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import kotlinx.coroutines.launch
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Warehouse
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logrota.app.data.Entrega
import com.logrota.app.data.Nivel
import com.logrota.app.data.StatusEntrega
import com.logrota.app.data.TipoOcorrencia
import com.logrota.app.ui.components.ComEstado
import com.logrota.app.ui.components.EmptyState
import com.logrota.app.ui.components.GradeDados
import com.logrota.app.ui.components.LevelChip
import com.logrota.app.ui.components.OccupancyBar
import com.logrota.app.ui.components.PrimaryButton
import com.logrota.app.ui.components.Rotulado
import com.logrota.app.ui.components.SecondaryButton
import com.logrota.app.ui.components.SectionTitle
import com.logrota.app.ui.components.SegmentedControl
import com.logrota.app.ui.components.SituacaoChip
import com.logrota.app.ui.components.StatusChip
import com.logrota.app.ui.components.TmCard
import com.logrota.app.ui.components.Variante
import com.logrota.app.ui.components.diaDaSemana
import com.logrota.app.ui.components.hora
import com.logrota.app.ui.components.previsaoTxt
import com.logrota.app.ui.components.quando
import com.logrota.app.ui.components.saudacao
import com.logrota.app.ui.navigation.TelaCtx
import com.logrota.app.ui.screens.ConteudoArmazem
import com.logrota.app.ui.screens.FaixaStatus
import com.logrota.app.ui.screens.StatusStepper
import com.logrota.app.ui.screens.Tela
import com.logrota.app.ui.screens.nivel
import com.logrota.app.ui.theme.Tm

/** Entregas do motorista em ordem: em rota primeiro, depois pendentes por previsão. */
private fun abertas(l: List<Entrega>) = l.filter { it.status != StatusEntrega.CONCLUIDA }
    .sortedWith(compareBy<Entrega> { if (it.status == StatusEntrega.EM_ROTA) 0 else 1 }.thenBy { it.previsao })

private fun entregaAtual(ctx: TelaCtx) = abertas(ctx.dados.entregas).firstOrNull()

// ---------------- T02 Minhas entregas ----------------
@Composable
fun MinhasEntregasScreen(ctx: TelaCtx) {
    val d = ctx.dados
    var aba by rememberSaveable { mutableIntStateOf(0) }
    val hoje = abertas(d.entregas)
    val concluidas = d.entregas.filter { it.status == StatusEntrega.CONCLUIDA }.sortedByDescending { it.momento(StatusEntrega.CONCLUIDA) }
    val pend = hoje.count { it.status == StatusEntrega.PENDENTE }
    val rota = hoje.count { it.status == StatusEntrega.EM_ROTA }

    Tela(ctx, "Minhas entregas", "Entregas", voltar = false) {
        Column {
            Text("${saudacao(ctx.agora)}, ${ctx.usuario?.primeiroNome ?: ""}", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            val resumo = listOfNotNull(
                rota.takeIf { it > 0 }?.let { "$it em rota" },
                pend.takeIf { it > 0 }?.let { "$it ${if (it == 1) "pendente" else "pendentes"}" },
                concluidas.size.takeIf { it > 0 }?.let { "$it ${if (it == 1) "concluída" else "concluídas"}" },
            ).ifEmpty { listOf("nenhuma entrega") }
            Text("${diaDaSemana(ctx.agora)} · ${resumo.joinToString(" · ")}", fontSize = 13.sp, color = Tm.Muted)
        }
        SegmentedControl(listOf("Hoje (${hoje.size})", "Concluídas (${concluidas.size})"), aba, { aba = it })
        ComEstado(d.carregando, d.erro, ctx.vm::tentarNovamente) {
            if (aba == 0) {
                if (hoje.isEmpty()) {
                    EmptyState(Icons.Outlined.Inventory2, "Nenhuma entrega para hoje", "Quando a base atribuir uma carga a você, ela aparece aqui.")
                } else {
                    CardProxima(ctx, hoje.first())
                    if (hoje.size > 1) {
                        SectionTitle("Demais entregas de hoje")
                        hoje.drop(1).forEach { ItemEntrega(ctx, it) }
                    }
                }
            } else {
                if (concluidas.isEmpty()) EmptyState(Icons.Outlined.CheckCircle, "Nenhuma entrega concluída", "As entregas concluídas hoje aparecem aqui.")
                else concluidas.forEach { ItemEntrega(ctx, it) }
            }
        }
    }
}

@Composable
private fun CardProxima(ctx: TelaCtx, e: Entrega) {
    val a = ctx.dados.armazem(e.armazemId)
    TmCard(borda = BorderStroke(2.dp, Tm.Brand), padding = PaddingValues(14.dp), onClick = { ctx.ir("mot/entrega/${e.id}") }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (e.status == StatusEntrega.EM_ROTA) "EM ANDAMENTO · #${e.numero}" else "PRÓXIMA ENTREGA · #${e.numero}",
                fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Tm.Brand, letterSpacing = 0.4.sp, modifier = Modifier.weight(1f))
            StatusChip(e.status)
        }
        Text("${e.descricao} · ${com.logrota.app.ui.components.qtd(e.quantidade, e.unidade)}", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(vertical = 4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Rotulado("Cliente", e.cliente, Modifier.weight(1f))
            Rotulado("Previsão", previsaoTxt(e.previsao), Modifier.weight(0.6f))
        }
        Spacer(Modifier.height(6.dp))
        Rotulado("Destino", a?.nome ?: "—")
        Spacer(Modifier.height(10.dp))
        if (e.status == StatusEntrega.PENDENTE) {
            PrimaryButton("Iniciar rota", { ctx.vm.iniciarRota(e.id); ctx.ir("mot/entrega/${e.id}") }, Modifier.fillMaxWidth(), Icons.Outlined.LocalShipping)
        } else {
            PrimaryButton("Abrir entrega", { ctx.ir("mot/entrega/${e.id}") }, Modifier.fillMaxWidth(), Icons.Outlined.ChevronRight)
        }
    }
}

@Composable
private fun ItemEntrega(ctx: TelaCtx, e: Entrega) {
    val a = ctx.dados.armazem(e.armazemId)
    TmCard(onClick = { ctx.ir("mot/entrega/${e.id}") }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("#${e.numero} · ${e.carga}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("${a?.nome ?: "—"} · ${if (e.status == StatusEntrega.CONCLUIDA) "concluída ${hora(e.momento(StatusEntrega.CONCLUIDA))}" else previsaoTxt(e.previsao)}",
                    fontSize = 12.sp, color = Tm.Muted)
            }
            Spacer(Modifier.width(8.dp))
            StatusChip(e.status)
        }
    }
}

// ---------------- T03 Detalhe da entrega ----------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetalheEntregaScreen(ctx: TelaCtx, id: String) {
    val d = ctx.dados
    val e = d.entrega(id)
    var confirmar by rememberSaveable { mutableStateOf(false) }
    if (e == null) {
        Tela(ctx, "Entrega", "Entregas") { ComEstado(d.carregando, d.erro, ctx.vm::tentarNovamente) { EmptyState(Icons.Outlined.Inventory2, "Entrega não encontrada", "Ela pode ter sido reatribuída a outro motorista.") } }
        return
    }
    val a = d.armazem(e.armazemId)
    Tela(ctx, "Entrega #${e.numero}", "Entregas", rodape = {
        when (e.status) {
            StatusEntrega.PENDENTE -> PrimaryButton("Iniciar rota", { ctx.vm.iniciarRota(e.id) }, Modifier.fillMaxWidth(), Icons.Outlined.LocalShipping)
            StatusEntrega.EM_ROTA -> PrimaryButton("Concluir entrega", { confirmar = true }, Modifier.fillMaxWidth(), Icons.Outlined.CheckCircle, variante = Variante.VERDE)
            StatusEntrega.CONCLUIDA -> Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.CheckCircle, null, tint = Tm.OkFg); Spacer(Modifier.width(8.dp))
                Text("Entrega concluída às ${hora(e.momento(StatusEntrega.CONCLUIDA))}", color = Tm.OkFg, fontWeight = FontWeight.Bold)
            }
        }
    }) {
        FaixaStatus(e)
        StatusStepper(e)
        GradeDados(listOf(
            Triple("Cliente", e.cliente, null), Triple("Carga", "${e.descricao} · ${com.logrota.app.ui.components.qtd(e.quantidade, e.unidade)}", null),
            Triple("Origem", e.origemNome, null), Triple("Destino", a?.nome ?: "—", null),
            Triple("Previsão de chegada", previsaoTxt(e.previsao), null), Triple("Veículo", d.veiculo(e.veiculoId)?.placa ?: "—", null),
        ))
        if (e.status != StatusEntrega.CONCLUIDA) {
            SecondaryButton("Ver rota no mapa", { ctx.ir("mot/mapa?entrega=${e.id}") }, Modifier.fillMaxWidth(), Icons.Outlined.Map, compacto = true)
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button) { ctx.ir("mot/ocorrencia?entrega=${e.id}") },
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.WarningAmber, null, tint = Tm.Brand, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                Text("Reportar ocorrência", color = Tm.Brand, fontWeight = FontWeight.Bold)
            }
        }
        val minhas = d.ocorrencias.filter { it.entregaId == e.id }
        if (minhas.isNotEmpty()) {
            SectionTitle("Ocorrências desta entrega")
            minhas.forEach { o ->
                TmCard { Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(o.tipo.rotulo, fontWeight = FontWeight.Bold, fontSize = 14.sp); Text(quando(o.criadaEm), fontSize = 12.sp, color = Tm.Muted) }
                    SituacaoChip(o.situacao)
                } }
            }
        }
    }

    if (confirmar) {
        ModalBottomSheet(onDismissRequest = { confirmar = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Color.White) {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.CheckCircle, null, tint = Tm.OkFg, modifier = Modifier.size(44.dp))
                Text("Concluir entrega #${e.numero}?", fontSize = 19.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text("Confirme que a carga (${e.descricao.lowercase()}, ${com.logrota.app.ui.components.qtd(e.quantidade, e.unidade)}) foi descarregada no ${a?.nome ?: "armazém"}. Depois de concluída, a entrega não volta ao status anterior.",
                    color = Tm.Muted, textAlign = TextAlign.Center, fontSize = 14.sp)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryButton("Cancelar", { confirmar = false }, Modifier.weight(1f))
                    PrimaryButton("Confirmar", { confirmar = false; ctx.vm.concluirEntrega(e.id) }, Modifier.weight(1f), Icons.Outlined.Check, variante = Variante.VERDE)
                }
            }
        }
    }
}

// ---------------- T05 Reportar ocorrência ----------------
@Composable
fun ReportarOcorrenciaScreen(ctx: TelaCtx, entregaId: String?) {
    val d = ctx.dados
    val e = entregaId?.let { d.entrega(it) } ?: entregaAtual(ctx)
    var tipo by rememberSaveable { mutableStateOf<TipoOcorrencia?>(null) }
    var obs by rememberSaveable { mutableStateOf("") }
    var foto by rememberSaveable { mutableStateOf<ByteArray?>(null) }
    var processando by rememberSaveable { mutableStateOf(false) }
    var uriCamera by rememberSaveable { mutableStateOf<String?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val escopo = androidx.compose.runtime.rememberCoroutineScope()
    fun usarFoto(uri: android.net.Uri) {
        processando = true
        escopo.launch {
            val b = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { com.logrota.app.data.FotoUtil.comprimir(context, uri) }
            processando = false
            if (b != null) foto = b else ctx.vm.avisar("Não foi possível usar esta foto. Tente outra.")
        }
    }
    val camera = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.TakePicture()) { ok ->
        if (ok) uriCamera?.let { usarFoto(android.net.Uri.parse(it)) }
    }
    val galeria = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { usarFoto(it) }
    }
    val tipos: List<Pair<TipoOcorrencia, ImageVector>> = listOf(
        TipoOcorrencia.ATRASO to Icons.Outlined.Schedule, TipoOcorrencia.ARMAZEM_LOTADO to Icons.Outlined.Warehouse,
        TipoOcorrencia.PROBLEMA_CAMINHAO to Icons.Outlined.LocalShipping, TipoOcorrencia.OUTRO to Icons.Outlined.MoreHoriz,
    )
    Tela(ctx, "Reportar ocorrência", "Ocorrência", voltar = entregaId != null,
        rodape = if (e != null) ({
            PrimaryButton("Enviar ocorrência", {
                tipo?.let { t -> ctx.vm.reportarOcorrencia(e.id, t, obs, foto) { o -> ctx.nav.navigate("mot/ocorrencia/enviada/${o.id}") { launchSingleTop = true } } }
            }, Modifier.fillMaxWidth(), Icons.AutoMirrored.Outlined.Send, enabled = tipo != null)
        }) else null) {
        ComEstado(d.carregando, d.erro, ctx.vm::tentarNovamente) {
            if (e == null) { EmptyState(Icons.Outlined.Inventory2, "Nenhuma entrega aberta", "A ocorrência é ligada a uma entrega do dia."); return@ComEstado }
            val a = d.armazem(e.armazemId)
            TmCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Inventory2, null, tint = Tm.Brand); Spacer(Modifier.width(10.dp))
                    Column { Text("Entrega associada (automática)", fontSize = 11.sp, color = Tm.Muted)
                        Text("#${e.numero} · ${e.carga} → ${a?.nome ?: ""}", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                }
            }
            SectionTitle("Qual é o problema?")
            tipos.chunked(2).forEach { linha ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    linha.forEach { (t, ic) ->
                        val on = tipo == t
                        Box(Modifier.weight(1f).heightIn(min = 88.dp).clip(RoundedCornerShape(14.dp)).background(if (on) Tm.BrandSoft else Color.White)
                            .border(if (on) 2.dp else 1.5.dp, if (on) Tm.Brand else Tm.Line, RoundedCornerShape(14.dp))
                            .clickable(role = Role.RadioButton) { tipo = t }.padding(8.dp)) {
                            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(ic, null, tint = if (on) Tm.Brand else Tm.Ink2, modifier = Modifier.size(30.dp))
                                Spacer(Modifier.height(6.dp))
                                Text(t.rotulo, fontWeight = FontWeight.Bold, fontSize = 14.sp, textAlign = TextAlign.Center, color = if (on) Tm.Brand else Tm.Ink)
                            }
                            if (on) Box(Modifier.align(Alignment.TopEnd).size(22.dp).clip(CircleShape).background(Tm.Brand), contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Check, "Selecionado", tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
            Row { Text("Observação ", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Tm.Ink2); Text("(opcional)", fontSize = 13.sp, color = Tm.Muted) }
            OutlinedTextField(obs, { if (it.length <= 200) obs = it }, Modifier.fillMaxWidth().heightIn(min = 96.dp),
                placeholder = { Text("Descreva o que aconteceu", color = Tm.Subtle) },
                supportingText = { Text("${obs.length}/200", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End) },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Tm.InputBorder, focusedBorderColor = Tm.Brand,
                    unfocusedContainerColor = Color.White, focusedContainerColor = Color.White))

            // Foto do ocorrido (opcional): câmera ou galeria
            Row { Text("Foto do ocorrido ", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Tm.Ink2); Text("(opcional)", fontSize = 13.sp, color = Tm.Muted) }
            val f = foto
            when {
                processando -> Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.CircularProgressIndicator(Modifier.size(20.dp), color = Tm.Brand, strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp)); Text("Preparando a foto…", color = Tm.Muted)
                }
                f != null -> {
                    com.logrota.app.ui.screens.FotoBytes(f, Modifier.fillMaxWidth().height(180.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SecondaryButton("Trocar foto", { galeria.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            Modifier.weight(1f), Icons.Outlined.PhotoLibrary, compacto = true)
                        SecondaryButton("Remover", { foto = null }, Modifier.weight(1f), Icons.Outlined.Delete, compacto = true, cor = Tm.CriticoFg)
                    }
                }
                else -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryButton("Tirar foto", {
                        runCatching {
                            val u = com.logrota.app.data.FotoUtil.novoArquivoCamera(context)
                            uriCamera = u.toString(); camera.launch(u)
                        }.onFailure { ctx.vm.avisar("Câmera indisponível. Escolha uma foto da galeria.") }
                    }, Modifier.weight(1f), Icons.Outlined.PhotoCamera, compacto = true)
                    SecondaryButton("Galeria", { galeria.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        Modifier.weight(1f), Icons.Outlined.PhotoLibrary, compacto = true)
                }
            }
        }
    }
}

@Composable
fun OcorrenciaEnviadaScreen(ctx: TelaCtx, id: String) {
    val d = ctx.dados
    val o = d.ocorrencias.firstOrNull { it.id == id }
    val e = o?.let { d.entrega(it.entregaId) }
    Tela(ctx, "Reportar ocorrência", "Ocorrência", voltar = false, rodape = {
        PrimaryButton("Voltar à entrega", { e?.let { ctx.ir("mot/entrega/${it.id}") } ?: ctx.aba("mot/entregas") }, Modifier.fillMaxWidth(), Icons.AutoMirrored.Filled.ArrowBack)
    }) {
        Column(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Outlined.CheckCircle, null, tint = Tm.OkFg, modifier = Modifier.size(64.dp))
            Text("Ocorrência enviada", fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
            Text("A supervisão foi avisada às ${hora(o?.criadaEm)}.", color = Tm.Muted)
        }
        if (o != null) {
            TmCard {
                Rotulado("Tipo", o.tipo.rotulo); Spacer(Modifier.height(8.dp))
                Rotulado("Entrega", "#${e?.numero ?: ""} · ${e?.let { d.armazem(it.armazemId)?.nome } ?: ""}"); Spacer(Modifier.height(8.dp))
                if (o.observacao.isNotBlank()) { Rotulado("Observação", o.observacao); Spacer(Modifier.height(8.dp)) }
                if (o.temFoto) { Text("Foto", fontSize = 11.sp, color = Tm.Muted); Spacer(Modifier.height(3.dp))
                    com.logrota.app.ui.screens.FotoOcorrencia(ctx, o.id, Modifier.fillMaxWidth().height(160.dp)); Spacer(Modifier.height(8.dp)) }
                Text("Situação", fontSize = 11.sp, color = Tm.Muted); Spacer(Modifier.height(3.dp)); SituacaoChip(o.situacao)
            }
        }
    }
}

@Suppress("unused") private val usaNivel = Nivel.NORMAL
