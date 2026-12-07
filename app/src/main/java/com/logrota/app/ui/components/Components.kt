package com.logrota.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.House
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Report
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Warehouse
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logrota.app.data.Nivel
import com.logrota.app.data.Perfil
import com.logrota.app.data.SituacaoOcorrencia
import com.logrota.app.data.StatusEntrega
import com.logrota.app.data.Usuario
import com.logrota.app.ui.theme.Tm
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** true em telas largas (tablet, ≥ 600 dp), calculado com WindowSizeClass na MainActivity. */
val LocalTelaLarga = compositionLocalOf { false }

// ---------------- Formatação ----------------
private val ptBR = Locale("pt", "BR")
fun hora(ms: Long?): String = if (ms == null || ms == 0L) "—" else SimpleDateFormat("HH:mm", ptBR).format(ms)
/** Previsão: só a hora se for hoje; "amanhã 09:30" ou "dd/MM 09:30" nos outros dias. */
fun previsaoTxt(ms: Long?): String {
    if (ms == null || ms == 0L) return "—"
    val c = Calendar.getInstance(); val hoje = c.get(Calendar.DAY_OF_YEAR); val ano = c.get(Calendar.YEAR)
    c.timeInMillis = ms
    return when {
        c.get(Calendar.YEAR) == ano && c.get(Calendar.DAY_OF_YEAR) == hoje -> hora(ms)
        c.get(Calendar.YEAR) == ano && c.get(Calendar.DAY_OF_YEAR) == hoje + 1 -> "amanhã ${hora(ms)}"
        else -> "${dataCurta(ms)} ${hora(ms)}"
    }
}
fun dataCurta(ms: Long): String = SimpleDateFormat("dd/MM", ptBR).format(ms)
fun quando(ms: Long): String {
    val c = Calendar.getInstance(); val hoje = c.get(Calendar.DAY_OF_YEAR); val ano = c.get(Calendar.YEAR)
    c.timeInMillis = ms
    val d = c.get(Calendar.DAY_OF_YEAR); val a = c.get(Calendar.YEAR)
    return when {
        a == ano && d == hoje -> "Hoje, ${hora(ms)}"
        a == ano && d == hoje - 1 -> "Ontem, ${hora(ms)}"
        else -> "${dataCurta(ms)}, ${hora(ms)}"
    }
}
fun diaDaSemana(ms: Long = System.currentTimeMillis()): String =
    SimpleDateFormat("EEEE, dd/MM", ptBR).format(ms).replaceFirstChar { it.uppercase() }
fun saudacao(ms: Long = System.currentTimeMillis()): String {
    val h = Calendar.getInstance().apply { timeInMillis = ms }.get(Calendar.HOUR_OF_DAY)
    return when (h) { in 5..11 -> "Bom dia"; in 12..17 -> "Boa tarde"; else -> "Boa noite" }
}
fun qtd(v: Double, u: com.logrota.app.data.Unidade) = com.logrota.app.data.formatQtd(v, u)

// ---------------- Cores por status/nível ----------------
data class Estilo(val fg: Color, val bg: Color, val fill: Color, val icon: ImageVector, val texto: String)

fun estilo(s: StatusEntrega) = when (s) {
    StatusEntrega.PENDENTE -> Estilo(Tm.PendFg, Tm.PendBg, Tm.PendFill, Icons.Outlined.Schedule, s.rotulo)
    StatusEntrega.EM_ROTA -> Estilo(Tm.RotaFg, Tm.RotaBg, Tm.RotaFill, Icons.Outlined.LocalShipping, s.rotulo)
    StatusEntrega.CONCLUIDA -> Estilo(Tm.OkFg, Tm.OkBg, Tm.OkFill, Icons.Outlined.CheckCircle, s.rotulo)
}

fun estilo(n: Nivel) = when (n) {
    Nivel.NORMAL -> Estilo(Tm.NormalFg, Tm.NormalBg, Tm.NormalFill, Icons.Outlined.CheckCircle, n.rotulo)
    Nivel.ATENCAO -> Estilo(Tm.AtencaoFg, Tm.AtencaoBg, Tm.AtencaoFill, Icons.Outlined.WarningAmber, n.rotulo)
    Nivel.CRITICO -> Estilo(Tm.CriticoFg, Tm.CriticoBg, Tm.CriticoFill, Icons.Outlined.Report, n.rotulo)
}

fun corAvatar(p: Perfil) = when (p) {
    Perfil.MOTORISTA -> Tm.AvatarMotorista; Perfil.SUPERVISOR -> Tm.AvatarSupervisor; Perfil.GERENTE -> Tm.AvatarGerente
}

// ---------------- Chips ----------------
@Composable
fun Chip(e: Estilo, small: Boolean = false, texto: String = e.texto) {
    Row(
        Modifier.clip(CircleShape).background(e.bg).padding(horizontal = if (small) 8.dp else 10.dp, vertical = if (small) 3.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(e.icon, null, tint = e.fg, modifier = Modifier.size(if (small) 14.dp else 16.dp))
        Text(texto, color = e.fg, fontSize = if (small) 12.sp else 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable fun StatusChip(s: StatusEntrega, small: Boolean = true) = Chip(estilo(s), small)
@Composable fun LevelChip(n: Nivel, small: Boolean = true, texto: String = n.rotulo) = Chip(estilo(n), small, texto)
@Composable fun SituacaoChip(s: SituacaoOcorrencia) =
    Chip(if (s == SituacaoOcorrencia.ABERTA) estilo(StatusEntrega.EM_ROTA).copy(icon = Icons.Outlined.Schedule, texto = "Aberta") else estilo(StatusEntrega.CONCLUIDA).copy(texto = "Tratada"), true)

// ---------------- Barra de ocupação ----------------
@Composable
fun OccupancyBar(pct: Int, nivel: Nivel, modifier: Modifier = Modifier, altura: Dp = 8.dp, marcas: List<Int> = listOf(70, 85)) {
    val fill = estilo(nivel).fill
    Canvas(modifier.fillMaxWidth().height(altura).semantics { contentDescription = "Ocupação $pct%, nível ${nivel.rotulo}" }) {
        val r = CornerRadius(size.height / 2)
        drawRoundRect(Tm.Track, cornerRadius = r)
        drawRoundRect(fill, size = Size(size.width * pct.coerceIn(0, 100) / 100f, size.height), cornerRadius = r)
        marcas.forEach { m -> val x = size.width * m / 100f; drawLine(Color.White, Offset(x, 0f), Offset(x, size.height), 2.dp.toPx()) }
    }
}

// ---------------- Botões ----------------
enum class Variante { GRADIENTE, VERDE, VERMELHO }

@Composable
fun PrimaryButton(
    texto: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null,
    enabled: Boolean = true, variante: Variante = Variante.GRADIENTE, compacto: Boolean = false,
) {
    val bg: Brush = when {
        !enabled -> SolidColor(Tm.Line)
        variante == Variante.VERDE -> SolidColor(Tm.OkFg)
        variante == Variante.VERMELHO -> SolidColor(Tm.CriticoFg)
        else -> Tm.ButtonGradient
    }
    Row(
        modifier.heightIn(min = if (compacto) 48.dp else 52.dp).clip(RoundedCornerShape(12.dp)).background(bg)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        val c = if (enabled) Color.White else Tm.Subtle
        if (icon != null) { Icon(icon, null, tint = c, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
        Text(texto, color = c, fontWeight = FontWeight.Bold, fontSize = if (compacto) 14.sp else 16.sp, textAlign = TextAlign.Center)
    }
}

@Composable
fun SecondaryButton(texto: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, compacto: Boolean = false, cor: Color = Tm.Brand) {
    Row(
        modifier.heightIn(min = if (compacto) 48.dp else 52.dp).clip(RoundedCornerShape(12.dp)).background(Color.White)
            .border(1.5.dp, cor, RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, null, tint = cor, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
        Text(texto, color = cor, fontWeight = FontWeight.Bold, fontSize = if (compacto) 14.sp else 15.sp, textAlign = TextAlign.Center)
    }
}

// ---------------- Cartões ----------------
@Composable
fun TmCard(
    modifier: Modifier = Modifier, borda: BorderStroke = BorderStroke(1.dp, Tm.Line), fundo: Color = Tm.Card,
    padding: PaddingValues = PaddingValues(12.dp), onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier.fillMaxWidth().clip(shape).background(fundo).border(borda, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(padding),
        content = content,
    )
}

@Composable
fun SectionTitle(texto: String, modifier: Modifier = Modifier, acao: String? = null, onAcao: () -> Unit = {}) {
    Row(modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(texto, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Tm.Ink2, modifier = Modifier.weight(1f))
        if (acao != null) Text(acao, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Tm.Brand,
            modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = onAcao).padding(6.dp))
    }
}

@Composable
fun KpiCard(valor: String, rotulo: String, e: Estilo, modifier: Modifier = Modifier, onClick: () -> Unit) {
    TmCard(modifier, padding = PaddingValues(10.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(e.bg), contentAlignment = Alignment.Center) {
                Icon(e.icon, null, tint = e.fg, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(10.dp))
            Text(valor, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Tm.Ink, lineHeight = 24.sp, modifier = Modifier.weight(1f))
            Icon(Icons.Outlined.ChevronRight, "Abrir $rotulo", tint = Tm.Subtle, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(rotulo, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = e.fg, lineHeight = 15.sp)
    }
}

/** Grade responsiva: 2 colunas no celular e [colunasLargas] no tablet. */
@Composable
fun Grade(itens: List<@Composable (Modifier) -> Unit>, colunasLargas: Int = 4, espaco: Dp = 8.dp) {
    val cols = if (LocalTelaLarga.current) colunasLargas else 2
    Column(verticalArrangement = Arrangement.spacedBy(espaco)) {
        itens.chunked(cols).forEach { linha ->
            Row(horizontalArrangement = Arrangement.spacedBy(espaco)) {
                linha.forEach { it(Modifier.weight(1f)) }
                repeat(cols - linha.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

// ---------------- Segmentos e abas ----------------
@Composable
fun SegmentedControl(opcoes: List<String>, selecionado: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, icones: List<ImageVector?>? = null) {
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Tm.SegBg).padding(3.dp)) {
        opcoes.forEachIndexed { i, t ->
            val on = i == selecionado
            Row(
                Modifier.weight(1f).heightIn(min = 40.dp).clip(RoundedCornerShape(10.dp))
                    .background(if (on) Color.White else Color.Transparent).clickable(role = Role.Tab) { onSelect(i) }.padding(4.dp),
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                icones?.getOrNull(i)?.let { Icon(it, null, tint = if (on) Tm.Brand else Tm.Muted, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)) }
                Text(t, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = if (on) Tm.Brand else Tm.Muted, textAlign = TextAlign.Center, maxLines = 2)
            }
        }
    }
}

@Composable
fun Abas(opcoes: List<String>, selecionado: Int, onSelect: (Int) -> Unit, badges: List<Int> = emptyList(), icones: List<ImageVector?> = emptyList()) {
    Column {
        Row(Modifier.fillMaxWidth()) {
            opcoes.forEachIndexed { i, t ->
                val on = i == selecionado
                Column(Modifier.weight(1f).clickable(role = Role.Tab) { onSelect(i) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.heightIn(min = 44.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        icones.getOrNull(i)?.let { Icon(it, null, tint = if (on) Tm.Brand else Tm.Muted, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)) }
                        Text(t, fontWeight = FontWeight.SemiBold, color = if (on) Tm.Brand else Tm.Muted, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val b = badges.getOrNull(i) ?: 0
                        if (b > 0) {
                            Spacer(Modifier.width(6.dp))
                            Text("$b", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.clip(CircleShape).background(Tm.CriticoFill).padding(horizontal = 7.dp, vertical = 1.dp))
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(3.dp).background(if (on) Tm.Brand else Color.Transparent))
                }
            }
        }
        HorizontalDivider(color = Tm.Line)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FiltroChips(opcoes: List<String>, selecionado: Int, onSelect: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        opcoes.forEachIndexed { i, t ->
            val on = i == selecionado
            Text(t, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (on) Color.White else Tm.Ink2,
                modifier = Modifier.heightIn(min = 36.dp).clip(CircleShape).background(if (on) Tm.Brand else Color.White)
                    .border(1.dp, if (on) Tm.Brand else Tm.InputBorder, CircleShape).clickable(role = Role.RadioButton) { onSelect(i) }
                    .padding(horizontal = 12.dp, vertical = 9.dp))
        }
    }
}

// ---------------- Cabeçalho e navegação ----------------
@Composable
fun Avatar(u: Usuario?, tamanho: Dp = 36.dp, onClick: (() -> Unit)? = null) {
    Box(
        Modifier.size(tamanho).clip(CircleShape).background(u?.let { corAvatar(it.perfil) } ?: Tm.Subtle)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) { Text(u?.iniciais ?: "?", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
}

@Composable
fun AppHeader(titulo: String, usuario: Usuario?, onVoltar: (() -> Unit)? = null, onSair: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Column(Modifier.background(Tm.Card).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(start = if (onVoltar != null) 4.dp else 16.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            if (onVoltar != null) {
                Box(Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onVoltar), contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = Tm.Ink)
                }
            }
            Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
                Text(titulo, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Tm.Ink, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 22.sp)
                if (usuario != null) Text("${usuario.nome} · ${usuario.perfil.rotulo}", fontSize = 12.sp, color = Tm.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box {
                Box(Modifier.size(48.dp).clip(CircleShape).clickable { menu = true }.semantics { contentDescription = "Menu do usuário" },
                    contentAlignment = Alignment.Center) { Avatar(usuario) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    if (usuario != null) DropdownMenuItem(text = { Text("${usuario.nome}\n${usuario.perfil.rotulo}", fontSize = 13.sp, color = Tm.Muted) }, onClick = {}, enabled = false)
                    DropdownMenuItem(text = { Text("Sair", fontWeight = FontWeight.SemiBold) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Logout, null) }, onClick = { menu = false; onSair() })
                }
            }
        }
        HorizontalDivider(color = Tm.Line)
    }
}

data class ItemNav(val rotulo: String, val icon: ImageVector, val rota: String)

fun itensNav(p: Perfil): List<ItemNav> = when (p) {
    Perfil.MOTORISTA -> listOf(
        ItemNav("Entregas", Icons.Outlined.Inventory2, "mot/entregas"),
        ItemNav("Mapa", Icons.Outlined.Map, "mot/mapa"),
        ItemNav("Ocorrência", Icons.Outlined.WarningAmber, "mot/ocorrencia"),
    )
    Perfil.SUPERVISOR -> listOf(
        ItemNav("Início", Icons.Outlined.House, "sup/inicio"),
        ItemNav("Entregas", Icons.Outlined.LocalShipping, "sup/entregas"),
        ItemNav("Mapa", Icons.Outlined.Map, "sup/mapa"),
    ) + (if (com.logrota.app.Recursos.almoxarifado) listOf(ItemNav("Almoxarifado", Icons.Outlined.Warehouse, "sup/estoque")) else emptyList())
    Perfil.GERENTE -> listOf(
        ItemNav("Painel", Icons.Outlined.Dashboard, "ger/painel"),
        ItemNav("Usuários", Icons.Outlined.People, "ger/usuarios"),
        ItemNav("Relatórios", Icons.Outlined.BarChart, "ger/relatorios"),
        ItemNav("Mais", Icons.Outlined.MoreHoriz, "ger/mais"),
    )
}

@Composable
fun BottomNavBar(perfil: Perfil, ativo: String?, onSelect: (String) -> Unit) {
    Column(Modifier.background(Tm.Card)) {
        HorizontalDivider(color = Tm.Line)
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp)) {
            itensNav(perfil).forEach { item ->
                val on = item.rotulo == ativo
                Column(
                    Modifier.weight(1f).heightIn(min = 64.dp).clickable(role = Role.Tab) { onSelect(item.rota) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.width(48.dp).height(3.dp).clip(RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp)).background(if (on) Tm.Brand else Color.Transparent))
                    Spacer(Modifier.height(8.dp))
                    Icon(item.icon, null, tint = if (on) Tm.Brand else Tm.Muted, modifier = Modifier.size(24.dp))
                    Text(item.rotulo, fontSize = if (item.rotulo.length > 10) 10.5.sp else 12.sp, letterSpacing = if (item.rotulo.length > 10) (-0.2).sp else 0.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                        color = if (on) Tm.Brand else Tm.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp, bottom = 6.dp, start = 2.dp, end = 2.dp))
                }
            }
        }
    }
}

/**
 * Estrutura padrão das telas: cabeçalho, conteúdo com rolagem (largura máx. 600 dp em tablets),
 * botão principal fixo no rodapé e barra inferior por perfil. Respeita barras do sistema e teclado.
 */
@Composable
fun TmScaffold(
    titulo: String,
    usuario: Usuario?,
    navAtivo: String?,
    onNav: (String) -> Unit,
    onSair: () -> Unit,
    snackbar: SnackbarHostState,
    onVoltar: (() -> Unit)? = null,
    rodape: (@Composable ColumnScope.() -> Unit)? = null,
    rolar: Boolean = true,
    paddingConteudo: Dp = 16.dp,
    topo: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(
        containerColor = Tm.Background,
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = { AppHeader(titulo, usuario, onVoltar, onSair) },
        bottomBar = {
            Column(Modifier.windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars)).background(Tm.Card)) {
                if (rodape != null) {
                    HorizontalDivider(color = Tm.Line)
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Column(Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), content = rodape)
                    }
                }
                if (usuario != null) BottomNavBar(usuario.perfil, navAtivo, onNav)
            }
        },
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.fillMaxSize()) {
                topo?.invoke()
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    val base = Modifier.widthIn(max = 600.dp).fillMaxWidth()
                    if (rolar) {
                        Column(base.verticalScroll(rememberScrollState()).padding(paddingConteudo),
                            verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
                    } else {
                        Column(base.fillMaxSize().padding(paddingConteudo), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
                    }
                }
            }
        }
    }
}

// ---------------- Estados ----------------
@Composable
fun LoadingState(texto: String = "Carregando…") {
    Column(Modifier.fillMaxWidth().padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator(color = Tm.Brand)
        Spacer(Modifier.height(12.dp)); Text(texto, color = Tm.Muted)
    }
}

@Composable
fun EmptyState(icon: ImageVector, titulo: String, texto: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 40.dp, horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = Tm.Subtle, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(10.dp))
        Text(titulo, fontWeight = FontWeight.Bold, fontSize = 17.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text(texto, color = Tm.Muted, textAlign = TextAlign.Center)
    }
}

@Composable
fun ErrorState(texto: String, onTentar: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 40.dp, horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Outlined.ErrorOutline, null, tint = Tm.CriticoFg, modifier = Modifier.size(44.dp))
        Spacer(Modifier.height(10.dp))
        Text(texto, textAlign = TextAlign.Center, color = Tm.Ink2)
        Spacer(Modifier.height(14.dp))
        SecondaryButton("Tentar novamente", onTentar, compacto = true)
    }
}

@Composable
fun OfflineAviso() {
    Row(Modifier.fillMaxWidth().background(Tm.AtencaoBg).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.CloudOff, null, tint = Tm.AtencaoFg, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text("Sem conexão – mostrando dados salvos", color = Tm.AtencaoFg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Mostra carregando / erro / conteúdo conforme o estado dos dados. */
@Composable
fun ColumnScope.ComEstado(carregando: Boolean, erro: String?, onTentar: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    when {
        carregando -> LoadingState()
        erro != null -> ErrorState(erro, onTentar)
        else -> content()
    }
}

// ---------------- Avisos ----------------
@Composable
fun AvisoInfo(texto: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Tm.InfoBg).padding(10.dp, 10.dp), verticalAlignment = Alignment.Top) {
        Icon(Icons.Outlined.Info, null, tint = Tm.InfoFg, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(texto, color = Tm.InfoFg, fontSize = 13.sp, fontWeight = FontWeight.Medium, lineHeight = 18.sp)
    }
}

@Composable
fun SimulatedPushBanner(titulo: String, texto: String, visivel: Boolean, onClick: () -> Unit, onFechar: () -> Unit) {
    AnimatedVisibility(visivel, enter = slideInVertically { -it }, exit = slideOutVertically { -it }) {
        Box(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 10.dp, vertical = 6.dp), contentAlignment = Alignment.TopCenter) {
            Row(
                Modifier.widthIn(max = 560.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White)
                    .border(1.dp, Tm.Line, RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(12.dp),
            ) {
                Box(Modifier.width(4.dp).height(56.dp).clip(RoundedCornerShape(2.dp)).background(Tm.CriticoFill))
                Spacer(Modifier.width(10.dp))
                LogoMark(24.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("${com.logrota.app.Recursos.nomeApp} · agora", fontSize = 11.sp, color = Tm.Muted)
                    Text(titulo, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(texto, fontSize = 13.sp, color = Tm.Ink2)
                }
                Text("✕", color = Tm.Muted, modifier = Modifier.clip(CircleShape).clickable(onClick = onFechar).padding(8.dp))
            }
        }
    }
}

/** Símbolo de rota do logotipo (desenhado, sem PNG). */
@Composable
fun LogoMark(tamanho: Dp) {
    Box(Modifier.size(tamanho).clip(RoundedCornerShape(tamanho * 0.29f)).background(Tm.LogoGradient), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(tamanho * 0.62f)) {
            val u = size.width / 24f
            val st = Stroke(width = 2.2f * u, cap = StrokeCap.Round)
            drawCircle(Color.White, 3f * u, Offset(6f * u, 19f * u), style = st)
            drawCircle(Color.White, 3f * u, Offset(18f * u, 5f * u), style = st)
            val p = androidx.compose.ui.graphics.Path().apply {
                moveTo(9f * u, 19f * u); lineTo(17.5f * u, 19f * u)
                cubicTo(22.2f * u, 19f * u, 22.2f * u, 12f * u, 17.5f * u, 12f * u)
                lineTo(6.5f * u, 12f * u)
                cubicTo(1.8f * u, 12f * u, 1.8f * u, 5f * u, 6.5f * u, 5f * u)
                lineTo(15f * u, 5f * u)
            }
            drawPath(p, Color.White, style = st)
        }
    }
}

@Composable
fun Rotulado(rotulo: String, valor: String, modifier: Modifier = Modifier, extra: (@Composable () -> Unit)? = null) {
    Column(modifier) {
        Text(rotulo, fontSize = 11.sp, color = Tm.Muted)
        Text(valor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Tm.Ink)
        extra?.let { Spacer(Modifier.height(3.dp)); it() }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GradeDados(pares: List<Triple<String, String, (@Composable () -> Unit)?>>) {
    TmCard(padding = PaddingValues(12.dp)) {
        BoxWithConstraints {
            val colunas = if (maxWidth > 260.dp) 2 else 1
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                pares.chunked(colunas).forEach { linha ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        linha.forEach { (k, v, x) -> Rotulado(k, v, Modifier.weight(1f), x) }
                        if (linha.size < colunas) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun LinhaRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) =
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, content = content)
