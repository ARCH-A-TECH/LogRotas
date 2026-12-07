package com.logrota.app.ui.screens.supervisor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MoveToInbox
import androidx.compose.material.icons.outlined.Outbox
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Report
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Warehouse
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import com.logrota.app.data.Perfil
import com.logrota.app.data.SituacaoOcorrencia
import com.logrota.app.data.StatusEntrega
import com.logrota.app.ui.components.Abas
import com.logrota.app.ui.components.AvisoInfo
import com.logrota.app.ui.components.ComEstado
import com.logrota.app.ui.components.EmptyState
import com.logrota.app.ui.components.FiltroChips
import com.logrota.app.ui.components.Grade
import com.logrota.app.ui.components.GradeDados
import com.logrota.app.ui.components.KpiCard
import com.logrota.app.ui.components.LevelChip
import com.logrota.app.ui.components.OccupancyBar
import com.logrota.app.ui.components.PrimaryButton
import com.logrota.app.ui.components.SecondaryButton
import com.logrota.app.ui.components.SectionTitle
import com.logrota.app.ui.components.SegmentedControl
import com.logrota.app.ui.components.SituacaoChip
import com.logrota.app.ui.components.StatusChip
import com.logrota.app.ui.components.TmCard
import com.logrota.app.ui.components.diaDaSemana
import com.logrota.app.ui.components.estilo
import com.logrota.app.ui.components.hora
import com.logrota.app.ui.components.previsaoTxt
import com.logrota.app.ui.components.quando
import com.logrota.app.ui.components.saudacao
import com.logrota.app.ui.components.qtd
import com.logrota.app.ui.navigation.TelaCtx
import com.logrota.app.ui.screens.ConteudoArmazem
import com.logrota.app.ui.screens.FaixaStatus
import com.logrota.app.ui.screens.LinhaDoTempo
import com.logrota.app.ui.screens.StatusStepper
import com.logrota.app.ui.screens.Tela
import com.logrota.app.ui.screens.nivel
import com.logrota.app.ui.theme.Tm

/** Aba ativa na barra inferior: o gerente usa "Mais" para chegar às telas do supervisor. */
internal fun TelaCtx.abaSup(aba: String) = if (perfil == Perfil.GERENTE) "Mais" else aba
internal fun TelaCtx.voltarSup(raiz: Boolean) = !raiz || perfil == Perfil.GERENTE

// ---------------- T06 Início ----------------
@Composable
fun InicioScreen(ctx: TelaCtx) {
    val d = ctx.dados
    val n = StatusEntrega.entries.associateWith { s -> d.entregas.count { it.status == s } }
    val criticos = d.armazens.filter { d.nivel(it) == Nivel.CRITICO }
    val abertas = d.ocorrencias.filter { it.situacao == SituacaoOcorrencia.ABERTA }

    Tela(ctx, "Início", ctx.abaSup("Início"), voltar = ctx.voltarSup(true)) {
        Column {
            Text("Olá, ${ctx.usuario?.primeiroNome ?: ""}", fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Text("Resumo de ${diaDaSemana(ctx.agora).lowercase()} · ${d.entregas.size} entregas", fontSize = 13.sp, color = Tm.Muted)
        }
        ComEstado(d.carregando, d.erro, ctx.vm::tentarNovamente) {
            // Pro: lotação crítica dos armazéns | Gratuito: ocorrências abertas
            val quarto: @Composable (Modifier) -> Unit = if (com.logrota.app.Recursos.almoxarifado) ({ m ->
                KpiCard("${criticos.size}", if (criticos.size == 1) "Armazém crítico" else "Armazéns críticos", estilo(Nivel.CRITICO), m) { ctx.ir("sup/estoque") }
            }) else ({ m ->
                KpiCard("${abertas.size}", if (abertas.size == 1) "Ocorrência aberta" else "Ocorrências abertas",
                    com.logrota.app.ui.components.Estilo(Tm.RotaFg, Tm.RotaBg, Tm.RotaFill, Icons.Outlined.Feedback, "Ocorrências"), m) { ctx.ir("sup/ocorrencias") }
            })
            Grade(listOf(
                { m -> KpiCard("${n[StatusEntrega.PENDENTE]}", "Pendentes", estilo(StatusEntrega.PENDENTE), m) { ctx.ir("sup/entregas?filtro=PENDENTE") } },
                { m -> KpiCard("${n[StatusEntrega.EM_ROTA]}", "Em rota", estilo(StatusEntrega.EM_ROTA), m) { ctx.ir("sup/entregas?filtro=EM_ROTA") } },
                { m -> KpiCard("${n[StatusEntrega.CONCLUIDA]}", "Concluídas", estilo(StatusEntrega.CONCLUIDA), m) { ctx.ir("sup/entregas?filtro=CONCLUIDA") } },
                quarto,
            ))
            PrimaryButton("Lançar nova entrega", { ctx.ir("sup/nova-entrega") }, Modifier.fillMaxWidth(), Icons.Outlined.Add, compacto = true)
            if (com.logrota.app.Recursos.almoxarifado) SectionTitle("Últimos alertas de lotação", acao = "Ver todos") { ctx.ir("sup/estoque?aba=1") }
            val ultimos = if (com.logrota.app.Recursos.almoxarifado) d.alertas.take(2) else emptyList()
            if (com.logrota.app.Recursos.almoxarifado && ultimos.isEmpty()) AvisoInfo("Nenhum alerta de lotação.")
            else if (ultimos.isNotEmpty()) TmCard(padding = PaddingValues(horizontal = 12.dp, vertical = 2.dp)) {
                ultimos.forEachIndexed { i, al ->
                    val a = d.armazem(al.armazemId)
                    Row(Modifier.fillMaxWidth().clickable { ctx.ir("sup/estoque?aba=1") }.padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Report, null, tint = Tm.CriticoFg, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${a?.nome ?: "Armazém"} · ${al.percentual}%", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("${quando(al.criadoEm)} · agora em ${a?.percentual ?: 0}%", fontSize = 11.sp, color = Tm.Muted)
                        }
                        a?.let { LevelChip(d.nivel(it)) }
                    }
                    if (i < ultimos.lastIndex) HorizontalDivider(color = Tm.Line)
                }
            }
            TmCard(onClick = { ctx.ir("sup/ocorrencias") }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Feedback, null, tint = Tm.RotaFg, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${abertas.size} ${if (abertas.size == 1) "ocorrência aberta" else "ocorrências abertas"}", fontWeight = FontWeight.Bold)
                        abertas.firstOrNull()?.let { Text("Última: ${it.tipo.rotulo} · ${hora(it.criadaEm)}", fontSize = 12.sp, color = Tm.Muted) }
                    }
                    Icon(Icons.Outlined.ChevronRight, "Abrir ocorrências", tint = Tm.Subtle)
                }
            }
            // Gratuito: 3 atalhos numa linha | Pro: 4 atalhos em 2 colunas (sem quebrar "Almoxarifado")
            val atalhos = buildList<@Composable (Modifier) -> Unit> {
                add { m -> Atalho("Mapa", Icons.Outlined.Map, m) { ctx.aba("sup/mapa") } }
                add { m -> Atalho("Entregas", Icons.Outlined.LocalShipping, m) { ctx.aba("sup/entregas") } }
                if (com.logrota.app.Recursos.almoxarifado) add { m -> Atalho("Almoxarifado", Icons.Outlined.Warehouse, m) { ctx.aba("sup/estoque") } }
                add { m -> Atalho("Ocorrências", Icons.Outlined.Feedback, m) { ctx.ir("sup/ocorrencias") } }
            }
            if (atalhos.size <= 3) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { atalhos.forEach { it(Modifier.weight(1f)) } }
            else Grade(atalhos, colunasLargas = 4)
        }
    }
}

@Composable
private fun Atalho(t: String, ic: ImageVector, m: Modifier, onClick: () -> Unit) {
    Column(m.heightIn(min = 60.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).border(1.dp, Tm.Line, RoundedCornerShape(12.dp))
        .clickable(role = Role.Button, onClick = onClick).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(ic, null, tint = Tm.Brand, modifier = Modifier.size(22.dp))
        Text(t, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 2, lineHeight = 13.sp)
    }
}

// ---------------- T07 Entregas ----------------
@Composable
fun EntregasScreen(ctx: TelaCtx, filtroInicial: String?, armazemFiltro: String?) {
    val d = ctx.dados
    val filtros = listOf<StatusEntrega?>(null, StatusEntrega.PENDENTE, StatusEntrega.EM_ROTA, StatusEntrega.CONCLUIDA)
    var filtro by rememberSaveable { mutableIntStateOf(filtros.indexOfFirst { it?.name == filtroInicial }.coerceAtLeast(0)) }
    var busca by rememberSaveable { mutableStateOf("") }
    var motorista by rememberSaveable { mutableStateOf<String?>(null) }
    var armazem by rememberSaveable { mutableStateOf(armazemFiltro) }
    var menu by rememberSaveable { mutableStateOf(false) }
    val motoristas = d.usuarios.filter { it.perfil == Perfil.MOTORISTA }

    val base = d.entregas.filter { e ->
        (motorista == null || e.motoristaId == motorista) && (armazem == null || e.armazemId == armazem) &&
            (busca.isBlank() || listOf("#${e.numero}", "${e.numero}", e.cliente, d.armazem(e.armazemId)?.nome ?: "", d.usuario(e.motoristaId)?.nome ?: "")
                .any { it.contains(busca.trim(), ignoreCase = true) })
    }
    val lista = base.filter { filtros[filtro] == null || it.status == filtros[filtro] }
        .sortedWith(compareBy<Entrega> { it.status.ordinal.let { o -> if (o == 1) 0 else if (o == 0) 1 else 2 } }.thenBy { it.previsao })

    Tela(ctx, "Entregas", ctx.abaSup("Entregas"), voltar = ctx.voltarSup(armazemFiltro == null && filtroInicial == null), rodape = {
        PrimaryButton("Nova entrega", { ctx.ir("sup/nova-entrega") }, Modifier.fillMaxWidth(), Icons.Outlined.Add)
    }) {
        OutlinedTextField(busca, { busca = it }, Modifier.fillMaxWidth(), singleLine = true,
            placeholder = { Text("Buscar por número, cliente ou destino", color = Tm.Subtle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(Icons.Outlined.Search, null, tint = Tm.Muted) }, shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Tm.InputBorder, focusedBorderColor = Tm.Brand, unfocusedContainerColor = Color.White, focusedContainerColor = Color.White))
        FiltroChips(filtros.map { s -> (s?.let { if (it == StatusEntrega.EM_ROTA) "Em rota" else it.rotulo + "s" } ?: "Todas") + " (${base.count { e -> s == null || e.status == s }})" }, filtro, { filtro = it })
        Box {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp)).background(Color.White).border(1.dp, Tm.InputBorder, RoundedCornerShape(10.dp))
                .clickable { menu = true }.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Person, null, tint = Tm.Muted, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                Text("Motorista: ", fontSize = 13.sp); Text(d.usuario(motorista)?.nome ?: "Todos", fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Icon(Icons.Outlined.ExpandMore, "Escolher motorista", tint = Tm.Muted)
            }
            DropdownMenu(menu, { menu = false }) {
                DropdownMenuItem({ Text("Todos") }, { motorista = null; menu = false })
                motoristas.forEach { m -> DropdownMenuItem({ Text(m.nome + if (!m.ativo) " (desativado)" else "") }, { motorista = m.uid; menu = false }) }
            }
        }
        armazem?.let { id ->
            Row(Modifier.clip(CircleShape).background(Tm.BrandSoft).clickable { armazem = null }.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Warehouse, null, tint = Tm.Brand, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp))
                Text("Destino: ${d.armazem(id)?.nomeCurto ?: ""}  ✕", color = Tm.Brand, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
        }
        ComEstado(d.carregando, d.erro, ctx.vm::tentarNovamente) {
            if (lista.isEmpty()) EmptyState(Icons.Outlined.Inventory2, "Nenhuma entrega encontrada", "Ajuste a busca ou os filtros.")
            lista.forEach { e -> ItemEntregaSup(ctx, e) }
            Text("${lista.size} ${if (lista.size == 1) "entrega" else "entregas"}", fontSize = 12.sp, color = Tm.Subtle, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun ItemEntregaSup(ctx: TelaCtx, e: Entrega) {
    val d = ctx.dados
    TmCard(onClick = { ctx.ir("sup/entrega/${e.id}") }, padding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("#${e.numero} · ${e.cliente}", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(6.dp)); StatusChip(e.status)
        }
        Text("${e.carga} → ${d.armazem(e.armazemId)?.nome ?: "—"}", fontSize = 13.sp, color = Tm.Ink2, modifier = Modifier.padding(top = 2.dp))
        FlowRow(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Person, null, tint = Tm.Muted, modifier = Modifier.size(14.dp))
                Text(" ${d.usuario(e.motoristaId)?.nome ?: "—"}", fontSize = 12.sp, color = Tm.Muted)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Schedule, null, tint = Tm.Muted, modifier = Modifier.size(14.dp))
                Text(" Previsão ${previsaoTxt(e.previsao)}", fontSize = 12.sp, color = Tm.Muted)
            }
            if (e.atrasada && e.status != StatusEntrega.CONCLUIDA) Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.WarningAmber, null, tint = Tm.CriticoFg, modifier = Modifier.size(13.dp))
                Text(" Atrasada", fontSize = 12.sp, color = Tm.CriticoFg, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ---------------- T08 Detalhe com reatribuição ----------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetalheSupervisorScreen(ctx: TelaCtx, id: String) {
    val d = ctx.dados
    val e = d.entrega(id)
    var reatribuir by rememberSaveable { mutableStateOf(false) }
    if (e == null) { Tela(ctx, "Entrega", ctx.abaSup("Entregas")) { ComEstado(d.carregando, d.erro, ctx.vm::tentarNovamente) { EmptyState(Icons.Outlined.Inventory2, "Entrega não encontrada", "") } }; return }
    val a = d.armazem(e.armazemId)
    val aberta = e.status != StatusEntrega.CONCLUIDA
    Tela(ctx, "Entrega #${e.numero}", ctx.abaSup("Entregas")) {
        FaixaStatus(e)
        StatusStepper(e)
        GradeDados(listOf(
            Triple("Cliente", e.cliente, null), Triple("Carga", e.carga, null),
            Triple("Origem", e.origemNome, null), Triple("Destino", a?.nome ?: "—", if (com.logrota.app.Recursos.almoxarifado) a?.let { { LevelChip(d.nivel(it)) } } else null),
            Triple("Motorista", d.usuario(e.motoristaId)?.nome ?: "—", null),
            Triple("Veículo · Previsão", "${d.veiculo(e.veiculoId)?.placa ?: "—"} · ${previsaoTxt(e.previsao)}", null),
        ))
        if (aberta) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Acao("Reatribuir motorista", Icons.Outlined.HowToReg, Modifier.weight(1f)) { reatribuir = true }
                Acao("Redirecionar armazém", Icons.Outlined.Route, Modifier.weight(1f)) { ctx.ir("sup/redirecionar/${e.id}") }
            }
        }
        val ocs = d.ocorrencias.filter { it.entregaId == e.id }
        SectionTitle("Ocorrências desta entrega")
        if (ocs.isEmpty()) Text("Nenhuma ocorrência.", color = Tm.Muted, fontSize = 13.sp)
        ocs.forEach { o ->
            TmCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(o.tipo.rotulo, fontWeight = FontWeight.Bold)
                        Text("${d.usuario(o.motoristaId)?.nome ?: ""} · ${quando(o.criadaEm)}${if (o.observacao.isNotBlank()) " · “${o.observacao}”" else ""}", fontSize = 12.sp, color = Tm.Muted)
                    }
                    SituacaoChip(o.situacao)
                }
                if (o.temFoto) {
                    Spacer(Modifier.height(8.dp))
                    com.logrota.app.ui.screens.FotoOcorrencia(ctx, o.id, Modifier.fillMaxWidth().height(150.dp))
                }
                if (o.situacao == SituacaoOcorrencia.ABERTA) {
                    Spacer(Modifier.height(8.dp))
                    SecondaryButton("Marcar como tratada", { ctx.vm.tratarOcorrencia(o.id) }, Modifier.fillMaxWidth(), Icons.Outlined.Check, compacto = true)
                }
            }
        }
        SectionTitle("Linha do tempo")
        LinhaDoTempo(e, d)
    }

    if (reatribuir) {
        var escolhido by rememberSaveable { mutableStateOf(e.motoristaId) }
        ModalBottomSheet({ reatribuir = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Color.White) {
            Column(Modifier.navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Reatribuir motorista", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("Entrega #${e.numero} · ${e.carga}", color = Tm.Muted, fontSize = 13.sp)
                d.usuarios.filter { it.perfil == Perfil.MOTORISTA && it.ativo }.forEach { m ->
                    val on = escolhido == m.uid
                    val ativas = d.entregas.count { it.motoristaId == m.uid && it.status != StatusEntrega.CONCLUIDA }
                    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp)).background(if (on) Tm.BrandSoft else Color.White)
                        .border(if (on) 2.dp else 1.dp, if (on) Tm.Brand else Tm.Line, RoundedCornerShape(12.dp))
                        .clickable(role = Role.RadioButton) { escolhido = m.uid }.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Radio(on); Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(m.nome + if (m.uid == e.motoristaId) " (atual)" else "", fontWeight = FontWeight.SemiBold)
                            Text("${d.veiculo(m.veiculoId)?.placa ?: "sem veículo"} · $ativas ${if (ativas == 1) "entrega aberta" else "entregas abertas"}", fontSize = 12.sp, color = Tm.Muted)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 6.dp)) {
                    SecondaryButton("Cancelar", { reatribuir = false }, Modifier.weight(1f))
                    PrimaryButton("Confirmar", { ctx.vm.reatribuir(e.id, escolhido) { reatribuir = false } }, Modifier.weight(1f), Icons.Outlined.Check, enabled = escolhido != e.motoristaId)
                }
            }
        }
    }
}

@Composable
private fun Acao(t: String, ic: ImageVector, m: Modifier, onClick: () -> Unit) {
    Row(m.heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).border(1.5.dp, Tm.Brand, RoundedCornerShape(12.dp))
        .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(ic, null, tint = Tm.Brand, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(6.dp))
        Text(t, color = Tm.Brand, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f), lineHeight = 16.sp)
        Icon(Icons.Outlined.ChevronRight, null, tint = Tm.Subtle, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun Radio(on: Boolean) {
    Box(Modifier.size(20.dp).clip(CircleShape).border(if (on) 6.dp else 2.dp, if (on) Tm.Brand else Tm.Subtle, CircleShape))
}

// ---------------- T08b Redirecionar ----------------
@Composable
fun RedirecionarScreen(ctx: TelaCtx, id: String) {
    val d = ctx.dados
    val e = d.entrega(id) ?: return
    var escolhido by rememberSaveable { mutableStateOf<String?>(null) }
    val opcoes = if (com.logrota.app.Recursos.almoxarifado) d.armazens.sortedBy { it.percentual } else d.armazens.sortedBy { it.nome }
    Tela(ctx, "Redirecionar #${e.numero}", ctx.abaSup("Entregas"), rodape = {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton("Cancelar", { ctx.voltar() }, Modifier.weight(1f))
            PrimaryButton("Confirmar", { escolhido?.let { a -> ctx.vm.redirecionar(e.id, a) { ctx.voltar() } } }, Modifier.weight(1f), Icons.Outlined.Check, enabled = escolhido != null)
        }
    }) {
        Text(if (com.logrota.app.Recursos.almoxarifado) "Novo destino para ${e.carga} (ocupação atual):" else "Novo destino para ${e.carga}:", fontSize = 13.sp, color = Tm.Muted)
        opcoes.forEach { a ->
            val atual = a.id == e.armazemId
            val on = escolhido == a.id
            val n = d.nivel(a)
            TmCard(
                borda = BorderStroke(if (on) 2.dp else 1.dp, if (on) Tm.Brand else Tm.Line), fundo = if (on) Color(0xFFFAF7FF) else Color.White,
                onClick = if (atual) null else ({ escolhido = a.id }), padding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier.then(if (atual) Modifier.background(Color.Transparent) else Modifier),
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    if (atual) Icon(Icons.Outlined.Warehouse, null, tint = Tm.Subtle, modifier = Modifier.size(20.dp)) else Radio(on)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(a.nome, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = if (atual) Tm.Muted else Tm.Ink, modifier = Modifier.weight(1f))
                            if (com.logrota.app.Recursos.almoxarifado) LevelChip(n)
                        }
                        Row {
                            Text(if (com.logrota.app.Recursos.almoxarifado) "${a.percentual}% ocupado · ${qtd(a.livre, a.unidade)} livres" else a.cidade, fontSize = 12.sp, color = Tm.Muted, modifier = Modifier.weight(1f))
                            if (atual) Text("Destino atual", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Tm.Muted)
                        }
                        if (com.logrota.app.Recursos.almoxarifado) {
                            Spacer(Modifier.height(5.dp))
                            OccupancyBar(a.percentual, n, altura = 6.dp, marcas = listOf(d.regras.limiteAtencao, d.regras.limiteCritico))
                        }
                    }
                }
            }
        }
        AvisoInfo("${d.usuario(e.motoristaId)?.nome ?: "O motorista"} vê o novo destino na hora. A mudança fica registrada na linha do tempo.")
    }
}

// ---------------- T10 Estoque e alertas ----------------
@Composable
fun EstoqueAlertasScreen(ctx: TelaCtx, abaInicial: Int) {
    val d = ctx.dados
    val uid = ctx.usuario?.uid ?: ""
    var aba by rememberSaveable { mutableIntStateOf(abaInicial) }
    val naoLidos = d.alertas.count { uid !in it.lidoPor }
    Tela(ctx, "Almoxarifado", ctx.abaSup("Almoxarifado"), voltar = ctx.voltarSup(abaInicial == 0)) {
        Abas(listOf("Armazéns", "Alertas"), aba, { aba = it }, badges = listOf(0, naoLidos))
        ComEstado(d.carregando, d.erro, ctx.vm::tentarNovamente) {
            if (aba == 0) {
                Text(if (ctx.perfil == Perfil.SUPERVISOR) "Lotação dos armazéns, da mais crítica à menor · toque para ver o detalhe e dar entrada ou saída"
                    else "Ordenados por criticidade · toque para ver o detalhe", fontSize = 12.sp, color = Tm.Muted)
                d.armazens.sortedByDescending { it.percentual }.forEach { a ->
                    val n = d.nivel(a)
                    TmCard(onClick = { ctx.ir("sup/armazem/${a.id}") }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(a.nomeCurto, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f))
                            Text("${a.percentual}%", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = estilo(n).fg)
                        }
                        Spacer(Modifier.height(6.dp))
                        OccupancyBar(a.percentual, n, marcas = listOf(d.regras.limiteAtencao, d.regras.limiteCritico))
                        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${qtd(a.ocupado, a.unidade)} de ${qtd(a.capacidade, a.unidade)}", fontSize = 12.sp, color = Tm.Muted, modifier = Modifier.weight(1f))
                            LevelChip(n)
                        }
                    }
                }
            } else {
                if (d.alertas.isEmpty()) EmptyState(Icons.Outlined.Notifications, "Nenhum alerta", "Os alertas aparecem quando um armazém passa para o nível crítico.")
                d.alertas.forEach { al ->
                    val a = d.armazem(al.armazemId)
                    val lido = uid in al.lidoPor
                    val destinadas = d.entregas.count { it.armazemId == al.armazemId && it.status != StatusEntrega.CONCLUIDA }
                    TmCard(borda = BorderStroke(if (lido) 1.dp else 1.5.dp, if (lido) Tm.Line else Tm.CriticoFill)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Notifications, null, tint = Tm.Muted, modifier = Modifier.size(15.dp))
                            Text(" ${quando(al.criadoEm)} · ", fontSize = 12.sp, color = Tm.Muted)
                            Text(if (lido) "Lido" else "Não lido", fontSize = 12.sp, color = if (lido) Tm.Muted else Tm.CriticoFg, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            LevelChip(Nivel.CRITICO)
                        }
                        Text("${a?.nome ?: "Armazém"} atingiu ${al.percentual}%", fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.padding(top = 4.dp))
                        Text("Agora em ${a?.percentual ?: 0}% · $destinadas ${if (destinadas == 1) "entrega a caminho" else "entregas a caminho"}", fontSize = 12.sp, color = Tm.Muted)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryButton("Ver entregas ($destinadas)", { ctx.ir("sup/entregas?armazem=${al.armazemId}") }, Modifier.weight(1f), Icons.Outlined.LocalShipping, compacto = true)
                            if (!lido) SecondaryButton("Marcar como lido", { ctx.vm.marcarAlertaLido(al.id) }, Modifier.weight(1f), Icons.Outlined.Check, compacto = true)
                        }
                    }
                }
                Text("Um alerta é gerado quando o armazém passa para o nível crítico (acima de ${d.regras.limiteCritico}%).", fontSize = 12.sp, color = Tm.Subtle)
            }
        }
    }
}

@Composable
fun ArmazemDetalheScreen(ctx: TelaCtx, id: String) {
    val d = ctx.dados
    val a = d.armazem(id)
    val supervisor = ctx.perfil == Perfil.SUPERVISOR
    var movimento by rememberSaveable { mutableStateOf<com.logrota.app.data.TipoMov?>(null) }
    Tela(ctx, a?.nomeCurto ?: "Armazém", ctx.abaSup("Almoxarifado"), rodape = if (a != null && supervisor) ({
        // Somente o supervisor dá entrada e baixa no estoque
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton("Saída", { movimento = com.logrota.app.data.TipoMov.SAIDA }, Modifier.weight(1f), Icons.Outlined.Outbox, cor = Tm.CriticoFg)
            PrimaryButton("Entrada", { movimento = com.logrota.app.data.TipoMov.ENTRADA }, Modifier.weight(1f), Icons.Outlined.MoveToInbox, variante = com.logrota.app.ui.components.Variante.VERDE)
        }
    }) else null) {
        if (a == null) { EmptyState(Icons.Outlined.Warehouse, "Armazém não encontrado", ""); return@Tela }
        ConteudoArmazem(a, d, null, null)
        SectionTitle("Movimentações")
        if (!supervisor) AvisoInfo("Entradas e saídas de produtos são registradas pelo supervisor.")
        HistoricoMovimentacoes(ctx, d.movimentacoes.filter { it.armazemId == id }.sortedByDescending { it.em }.take(10))
        val previstas = d.entregas.filter { it.armazemId == id && it.status != StatusEntrega.CONCLUIDA }.sortedBy { it.previsao }
        SectionTitle("Entregas previstas (${previstas.size})")
        if (previstas.isEmpty()) Text("Nenhuma entrega a caminho.", color = Tm.Muted, fontSize = 13.sp)
        previstas.forEach { ItemEntregaSup(ctx, it) }
    }
    val mv = movimento
    if (a != null && mv != null) MovimentarEstoqueSheet(ctx, a, mv) { movimento = null }
}

// ---------------- T11 Ocorrências ----------------
@Composable
fun OcorrenciasScreen(ctx: TelaCtx) {
    val d = ctx.dados
    var aba by rememberSaveable { mutableIntStateOf(0) }
    val abertas = d.ocorrencias.filter { it.situacao == SituacaoOcorrencia.ABERTA }
    val tratadas = d.ocorrencias.filter { it.situacao == SituacaoOcorrencia.TRATADA }
    Tela(ctx, "Ocorrências", ctx.abaSup("Início")) {
        SegmentedControl(listOf("Abertas (${abertas.size})", "Tratadas (${tratadas.size})"), aba, { aba = it })
        ComEstado(d.carregando, d.erro, ctx.vm::tentarNovamente) {
            val lista = if (aba == 0) abertas else tratadas
            if (lista.isEmpty()) EmptyState(Icons.Outlined.Feedback, if (aba == 0) "Nenhuma ocorrência aberta" else "Nenhuma ocorrência tratada", "")
            lista.forEach { o ->
                val e = d.entrega(o.entregaId)
                val icone = when (o.tipo) {
                    com.logrota.app.data.TipoOcorrencia.ATRASO -> Icons.Outlined.Schedule
                    com.logrota.app.data.TipoOcorrencia.ARMAZEM_LOTADO -> Icons.Outlined.Warehouse
                    com.logrota.app.data.TipoOcorrencia.PROBLEMA_CAMINHAO -> Icons.Outlined.LocalShipping
                    else -> Icons.Outlined.Feedback
                }
                TmCard(onClick = e?.let { { ctx.ir("sup/entrega/${it.id}") } }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(icone, null, tint = if (o.situacao == SituacaoOcorrencia.ABERTA) Tm.RotaFg else Tm.OkFg, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(o.tipo.rotulo, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        SituacaoChip(o.situacao)
                    }
                    Text("${d.usuario(o.motoristaId)?.nome ?: "—"} · Entrega #${e?.numero ?: "—"} · ${quando(o.criadaEm)}", fontSize = 12.sp, color = Tm.Muted, modifier = Modifier.padding(top = 4.dp))
                    if (o.observacao.isNotBlank()) {
                        Column(Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(Color(0xFFF8FAFC)).padding(10.dp)) {
                            Text("Observação do motorista", fontSize = 11.sp, color = Tm.Muted)
                            Text("“${o.observacao}”", fontSize = 14.sp)
                        }
                    }
                    if (o.temFoto) {
                        Spacer(Modifier.height(8.dp))
                        com.logrota.app.ui.screens.FotoOcorrencia(ctx, o.id, Modifier.fillMaxWidth().height(170.dp))
                    }
                    if (o.situacao == SituacaoOcorrencia.ABERTA) {
                        Spacer(Modifier.height(8.dp))
                        PrimaryButton("Marcar como tratada", { ctx.vm.tratarOcorrencia(o.id) }, Modifier.fillMaxWidth(), Icons.Outlined.Check, compacto = true)
                    } else o.tratadaEm?.let {
                        Text("Tratada por ${d.usuario(o.tratadaPor)?.nome ?: "—"} · ${quando(it)}", fontSize = 12.sp, color = Tm.OkFg, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
        }
    }
}
