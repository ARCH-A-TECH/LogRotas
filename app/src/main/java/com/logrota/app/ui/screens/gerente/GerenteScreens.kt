package com.logrota.app.ui.screens.gerente

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AssignmentInd
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Warehouse
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logrota.app.data.TipoCarga
import com.logrota.app.data.Unidade
import com.logrota.app.ui.screens.corTipo
import com.logrota.app.ui.screens.SeletorUnidade
import com.logrota.app.data.Perfil
import com.logrota.app.data.RegrasAlerta
import com.logrota.app.data.ReportData
import com.logrota.app.data.StatusEntrega
import com.logrota.app.data.Usuario
import com.logrota.app.domain.OccupancyRules
import com.logrota.app.domain.PlacaRules
import com.logrota.app.ui.components.Abas
import com.logrota.app.ui.components.AvisoInfo
import com.logrota.app.ui.components.ComEstado
import com.logrota.app.ui.components.EmptyState
import com.logrota.app.ui.components.Grade
import com.logrota.app.ui.components.LevelChip
import com.logrota.app.ui.components.PrimaryButton
import com.logrota.app.ui.components.SecondaryButton
import com.logrota.app.ui.components.SectionTitle
import com.logrota.app.ui.components.SegmentedControl
import com.logrota.app.ui.components.TmCard
import com.logrota.app.ui.components.Variante
import com.logrota.app.ui.components.corAvatar
import com.logrota.app.ui.components.estilo
import com.logrota.app.ui.components.qtd
import com.logrota.app.ui.navigation.TelaCtx
import com.logrota.app.ui.screens.Tela
import com.logrota.app.ui.screens.nivel
import com.logrota.app.ui.theme.Tm

// ---------------- Peças de gráfico ----------------
@Composable
private fun KpiGerente(icon: ImageVector, valor: String, unidade: String, rotulo: String, m: Modifier) {
    TmCard(m, padding = PaddingValues(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(Tm.BrandSoft), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = Tm.Brand, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(valor, fontSize = 22.sp, fontWeight = FontWeight.Bold, lineHeight = 24.sp)
                    if (unidade.isNotEmpty()) Text(unidade, fontSize = 13.sp, color = Tm.Muted, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 2.dp, bottom = 2.dp))
                }
                Text(rotulo, fontSize = 12.sp, color = Tm.Muted, lineHeight = 15.sp)
            }
        }
    }
}

@Composable
private fun BarraH(rotulo: String, valor: Float, max: Float, cor: Color, texto: String, corTexto: Color = Tm.Ink, icone: ImageVector? = null, marcas: List<Int> = emptyList()) {
    Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(rotulo, fontSize = 12.5.sp, color = Tm.Ink2, modifier = Modifier.width(86.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Canvas(Modifier.weight(1f).height(12.dp).semantics { contentDescription = "$rotulo: $texto" }) {
            val r = CornerRadius(4.dp.toPx())
            drawRoundRect(Tm.Track, cornerRadius = r)
            drawRoundRect(cor, size = Size(size.width * (valor / max).coerceIn(0f, 1f), size.height), cornerRadius = r)
            marcas.forEach { m -> val x = size.width * m / 100f; drawLine(Color(0x9994A3B8), Offset(x, 0f), Offset(x, size.height), 1.5.dp.toPx()) }
        }
        Row(Modifier.width(80.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            icone?.let { Icon(it, null, tint = corTexto, modifier = Modifier.size(13.dp)); Spacer(Modifier.width(3.dp)) }
            Text(texto, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = corTexto, maxLines = 1)
        }
    }
}

@Composable
private fun Conclusao(t: String) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp).clip(RoundedCornerShape(8.dp)).background(Tm.BrandSoft).padding(8.dp)) {
        Icon(Icons.Outlined.AutoAwesome, null, tint = Tm.Brand, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(6.dp))
        Text(t, fontSize = 12.5.sp, color = Tm.Ink2, lineHeight = 17.sp)
    }
}

// ---------------- T12 Painel gerencial ----------------
@Composable
fun PainelScreen(ctx: TelaCtx) {
    val d = ctx.dados
    var periodo by rememberSaveable { mutableIntStateOf(1) }
    val p = ReportData.Periodo.entries[periodo]
    val r = ReportData.de(p)
    // "Hoje" usa os dados ao vivo; Semana e Mês usam o histórico simulado.
    val vivo = Triple(d.entregas.count { it.status == StatusEntrega.CONCLUIDA }, d.entregas.count { it.status == StatusEntrega.EM_ROTA }, d.entregas.count { it.status == StatusEntrega.PENDENTE })
    val (c, e, pe) = if (p == ReportData.Periodo.HOJE) vivo else r.porStatus
    val total = if (p == ReportData.Periodo.HOJE) d.entregas.size else r.total
    val ocupMedia = if (d.armazens.isEmpty()) r.ocupacaoMedia else d.armazens.map { it.percentual }.average().toInt()

    Tela(ctx, "Painel gerencial", "Painel", voltar = false) {
        Text("Olá, ${ctx.usuario?.primeiroNome ?: ""}", fontSize = 21.sp, fontWeight = FontWeight.Bold)
        SegmentedControl(ReportData.Periodo.entries.map { it.rotulo }, periodo, { periodo = it })
        ComEstado(d.carregando, d.erro, ctx.vm::tentarNovamente) {
            // Pro: ocupação média dos armazéns | Gratuito: ocorrências abertas
            val abertas = d.ocorrencias.count { it.situacao == com.logrota.app.data.SituacaoOcorrencia.ABERTA }
            val terceiroKpi: @Composable (Modifier) -> Unit = if (com.logrota.app.Recursos.almoxarifado)
                ({ m -> KpiGerente(Icons.Outlined.Warehouse, "$ocupMedia", "%", "Ocupação média", m) })
            else ({ m -> KpiGerente(Icons.Outlined.Feedback, "$abertas", "", "Ocorrências abertas", m) })
            Grade(listOf(
                { m -> KpiGerente(Icons.Outlined.Timer, "${r.noPrazoPct}", "%", "Entregas no prazo", m) },
                { m -> KpiGerente(Icons.Outlined.Schedule, "${r.esperaMin}", " min", "Tempo médio de espera", m) },
                terceiroKpi,
                { m -> KpiGerente(Icons.Outlined.Inventory2, "$total", "", "Total de entregas", m) },
            ))
            TmCard {
                Text("Entregas por status", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(8.dp))
                val soma = (c + e + pe).coerceAtLeast(1)
                Canvas(Modifier.fillMaxWidth().height(16.dp).semantics { contentDescription = "Concluídas $c, em rota $e, pendentes $pe" }) {
                    var x = 0f
                    listOf(c to Tm.OkFill, e to Tm.RotaFill, pe to Tm.PendFill).forEach { (v, cor) ->
                        val w = size.width * v / soma
                        if (w > 0) drawRoundRect(cor, Offset(x, 0f), Size((w - 2f).coerceAtLeast(1f), size.height), CornerRadius(4.dp.toPx()))
                        x += w
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf(StatusEntrega.CONCLUIDA to c, StatusEntrega.EM_ROTA to e, StatusEntrega.PENDENTE to pe).forEach { (s, v) ->
                        val est = estilo(s)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(est.icon, null, tint = est.fg, modifier = Modifier.size(13.dp))
                            Text(" ${when (s) { StatusEntrega.CONCLUIDA -> "Concluídas"; StatusEntrega.EM_ROTA -> "Em rota"; StatusEntrega.PENDENTE -> "Pendentes" }} ", fontSize = 12.sp, color = Tm.Ink2)
                            Text("$v", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            if (com.logrota.app.Recursos.almoxarifado) TmCard {
                Text("Ocupação por armazém (agora)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(6.dp))
                d.armazens.sortedByDescending { it.percentual }.forEach { a ->
                    val n = d.nivel(a); val est = estilo(n)
                    BarraH(a.nomeCurto.replace(" do Tocantins", ""), a.percentual.toFloat(), 100f, est.fill, "${a.percentual}%", est.fg, est.icon,
                        listOf(d.regras.limiteAtencao, d.regras.limiteCritico))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton("Usuários", { ctx.aba("ger/usuarios") }, Modifier.weight(1f), Icons.Outlined.People, compacto = true)
                SecondaryButton("Relatórios", { ctx.aba("ger/relatorios") }, Modifier.weight(1f), Icons.Outlined.BarChart, compacto = true)
            }
        }
    }
}

// ---------------- T13 Usuários ----------------
@Composable
fun UsuariosScreen(ctx: TelaCtx) {
    val d = ctx.dados
    var busca by rememberSaveable { mutableStateOf("") }
    var confirmar by rememberSaveable { mutableStateOf<String?>(null) }
    val lista = d.usuarios.filter { busca.isBlank() || it.nome.contains(busca, true) || it.usuario.contains(busca, true) }
        .sortedWith(compareBy<Usuario> { it.perfil.ordinal }.thenBy { !it.ativo }.thenBy { it.nome })

    Tela(ctx, "Usuários", "Usuários", voltar = false, rodape = {
        PrimaryButton("Novo usuário", { ctx.ir("ger/usuario") }, Modifier.fillMaxWidth(), Icons.Outlined.Add)
    }) {
        CampoTexto(busca, { busca = it }, "Buscar usuário", Icons.Outlined.Search)
        Text("${d.usuarios.size} usuários · ${d.usuarios.count { it.ativo }} ativos", fontSize = 12.sp, color = Tm.Muted)
        ComEstado(d.carregando, d.erro, ctx.vm::tentarNovamente) {
            if (lista.isEmpty()) EmptyState(Icons.Outlined.People, "Nenhum usuário encontrado", "")
            else TmCard(padding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) {
                lista.forEachIndexed { i, u ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(36.dp).clip(CircleShape).background(if (u.ativo) corAvatar(u.perfil).copy(alpha = 0.12f) else Tm.PendBg), contentAlignment = Alignment.Center) {
                            Text(u.iniciais, color = if (u.ativo) corAvatar(u.perfil) else Tm.Muted, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(u.nome, fontWeight = FontWeight.SemiBold, color = if (u.ativo) Tm.Ink else Tm.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${u.perfil.rotulo} · ", fontSize = 12.sp, color = Tm.Muted)
                                Icon(if (u.ativo) Icons.Outlined.CheckCircle else Icons.Outlined.PersonOff, null, tint = if (u.ativo) Tm.OkFg else Tm.PendFg, modifier = Modifier.size(12.dp))
                                Text(if (u.ativo) " Ativo" else " Desativado", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (u.ativo) Tm.OkFg else Tm.PendFg)
                            }
                        }
                        IconButton({ ctx.ir("ger/usuario?uid=${u.uid}") }) { Icon(Icons.Outlined.Edit, "Editar ${u.nome}", tint = Tm.Ink2) }
                        if (u.uid != ctx.usuario?.uid) {
                            IconButton({ confirmar = u.uid }) {
                                Icon(if (u.ativo) Icons.Outlined.PersonOff else Icons.Outlined.HowToReg, if (u.ativo) "Desativar ${u.nome}" else "Reativar ${u.nome}",
                                    tint = if (u.ativo) Tm.CriticoFg else Tm.OkFg)
                            }
                        } else Spacer(Modifier.width(48.dp))
                    }
                    if (i < lista.lastIndex) HorizontalDivider(color = Tm.Line)
                }
            }
        }
    }

    confirmar?.let { uid ->
        val u = d.usuario(uid) ?: return@let
        AlertDialog(
            onDismissRequest = { confirmar = null }, containerColor = Color.White,
            icon = { Icon(if (u.ativo) Icons.Outlined.PersonOff else Icons.Outlined.HowToReg, null, tint = if (u.ativo) Tm.CriticoFg else Tm.OkFg) },
            title = { Text(if (u.ativo) "Desativar ${u.nome}?" else "Reativar ${u.nome}?", textAlign = TextAlign.Center) },
            text = { Text(if (u.ativo) "${u.nome} perderá o acesso ao app imediatamente. Você pode reativar o usuário depois." else "${u.nome} voltará a ter acesso ao app.", textAlign = TextAlign.Center, color = Tm.Muted) },
            confirmButton = {
                PrimaryButton(if (u.ativo) "Desativar" else "Reativar", { ctx.vm.definirAtivo(u.uid, !u.ativo); confirmar = null },
                    variante = if (u.ativo) Variante.VERMELHO else Variante.VERDE, compacto = true)
            },
            dismissButton = { SecondaryButton("Cancelar", { confirmar = null }, compacto = true) },
        )
    }
}

@Composable
private fun CampoTexto(
    v: String, on: (String) -> Unit, ph: String, icone: ImageVector? = null, rotulo: String? = null, erro: String? = null,
    teclado: KeyboardOptions = KeyboardOptions.Default, transf: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null, ajuda: String? = null, habilitado: Boolean = true,
) {
    Column {
        if (rotulo != null) Text(rotulo, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Tm.Ink2, modifier = Modifier.padding(bottom = 4.dp))
        OutlinedTextField(v, on, Modifier.fillMaxWidth(), singleLine = true, enabled = habilitado,
            placeholder = { Text(ph, color = Tm.Subtle) }, leadingIcon = icone?.let { { Icon(it, null, tint = Tm.Muted) } }, trailingIcon = trailing,
            isError = erro != null, keyboardOptions = teclado, visualTransformation = transf, shape = RoundedCornerShape(12.dp),
            supportingText = (erro ?: ajuda)?.let { { Text(it, color = if (erro != null) Tm.CriticoFg else Tm.Muted) } },
            colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Tm.InputBorder, focusedBorderColor = Tm.Brand,
                unfocusedContainerColor = Color.White, focusedContainerColor = Color.White, errorContainerColor = Color.White))
    }
}

// ---------------- T13b Novo / editar usuário ----------------
@Composable
fun UsuarioFormScreen(ctx: TelaCtx, uid: String?) {
    val existente = uid?.let { ctx.dados.usuario(it) }
    var nome by rememberSaveable { mutableStateOf(existente?.nome ?: "") }
    var login by rememberSaveable { mutableStateOf(existente?.usuario ?: "") }
    var perfil by rememberSaveable { mutableIntStateOf(existente?.perfil?.ordinal ?: 0) }
    var senha by rememberSaveable { mutableStateOf("") }
    var ver by rememberSaveable { mutableStateOf(false) }
    var ativo by rememberSaveable { mutableStateOf(existente?.ativo ?: true) }
    var tentou by rememberSaveable { mutableStateOf(false) }
    val novo = existente == null
    val erroNome = if (tentou && nome.trim().length < 3) "Informe o nome completo." else null
    val erroLogin = if (tentou && novo && !Regex("^[a-z0-9._]{3,}$").matches(login.trim().lowercase())) "Use letras minúsculas, números e ponto (ex.: bruno.almeida)." else null
    val erroSenha = if (tentou && novo && senha.length < 6) "A senha precisa de pelo menos 6 caracteres." else null
    val eu = existente?.uid == ctx.usuario?.uid

    Tela(ctx, if (novo) "Novo usuário" else "Editar usuário", "Usuários", rodape = {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton("Cancelar", { ctx.voltar() }, Modifier.weight(1f))
            PrimaryButton(if (novo) "Criar usuário" else "Salvar", {
                tentou = true
                val ok = nome.trim().length >= 3 && (!novo || (Regex("^[a-z0-9._]{3,}$").matches(login.trim().lowercase()) && senha.length >= 6))
                if (ok) {
                    val p = Perfil.entries[perfil]
                    if (novo) ctx.vm.criarUsuario(nome, login, p, senha, ativo) { ctx.voltar() }
                    else ctx.vm.editarUsuario(existente!!.uid, nome, p, ativo) { ctx.voltar() }
                }
            }, Modifier.weight(1f), Icons.Outlined.Check)
        }
    }) {
        CampoTexto(nome, { nome = it }, "Ex.: Bruno Almeida", rotulo = "Nome completo", erro = erroNome,
            teclado = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
        CampoTexto(login, { login = it.lowercase().trim() }, "Ex.: bruno.almeida", rotulo = "Usuário de acesso", erro = erroLogin,
            teclado = KeyboardOptions(keyboardType = KeyboardType.Email), habilitado = novo,
            ajuda = if (novo) null else "O usuário de acesso não pode ser alterado.")
        Text("Perfil", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Tm.Ink2)
        SegmentedControl(Perfil.entries.map { it.rotulo }, perfil, { if (!eu) perfil = it },
            icones = listOf(Icons.Outlined.LocalShipping, Icons.Outlined.AssignmentInd, Icons.Outlined.WorkOutline))
        if (novo) {
            CampoTexto(senha, { senha = it }, "Mínimo de 6 caracteres", rotulo = "Senha inicial", erro = erroSenha,
                teclado = KeyboardOptions(keyboardType = KeyboardType.Password),
                transf = if (ver) VisualTransformation.None else PasswordVisualTransformation(),
                trailing = { IconButton({ ver = !ver }) { Icon(if (ver) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, if (ver) "Ocultar senha" else "Mostrar senha") } },
                ajuda = "O usuário pode trocar a senha depois.")
        }
        Text("Situação", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Tm.Ink2)
        TmCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (ativo) "Ativo" else "Desativado", fontWeight = FontWeight.Bold)
                    Text(if (ativo) "Pode entrar no sistema" else "Não consegue entrar no sistema", fontSize = 12.sp, color = Tm.Muted)
                }
                Switch(ativo, { if (!eu) ativo = it }, enabled = !eu, colors = SwitchDefaults.colors(checkedTrackColor = Tm.Brand))
            }
        }
        if (eu) AvisoInfo("Você não pode desativar nem mudar o perfil da sua própria conta.")
    }
}

// ---------------- T14 Relatórios ----------------
@Composable
fun RelatoriosScreen(ctx: TelaCtx) {
    var periodo by rememberSaveable { mutableIntStateOf(1) }
    val r = ReportData.de(ReportData.Periodo.entries[periodo])
    Tela(ctx, "Relatórios", "Relatórios", voltar = false, rodape = {
        PrimaryButton("Exportar relatório (simulado)", { ctx.vm.avisar("Relatório exportado (simulação)") }, Modifier.fillMaxWidth(), Icons.Outlined.Download)
    }) {
        SegmentedControl(ReportData.Periodo.entries.map { it.rotulo }, periodo, { periodo = it })
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.CalendarMonth, null, tint = Tm.Muted, modifier = Modifier.size(14.dp))
            Text(" ${r.intervalo} · ${r.total} entregas", fontSize = 12.sp, color = Tm.Muted)
        }
        // 1) No prazo x atrasadas
        TmCard {
            Text("Entregas no prazo × atrasadas", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            val max = r.serie.maxOf { it.second + it.third }.coerceAtLeast(1)
            Row(Modifier.fillMaxWidth().height(150.dp).padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                r.serie.forEach { (rot, ok, late) ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Canvas(Modifier.fillMaxWidth(0.7f).height(124.dp).semantics { contentDescription = "$rot: $ok no prazo, $late atrasadas" }) {
                            val hOk = size.height * ok / max; val hL = size.height * late / max
                            drawRoundRect(Tm.OkFill, Offset(0f, size.height - hOk), Size(size.width, hOk), CornerRadius(3.dp.toPx()))
                            if (hL > 0) drawRoundRect(Tm.CriticoFill, Offset(0f, size.height - hOk - hL - 2f), Size(size.width, hL), CornerRadius(3.dp.toPx()))
                        }
                        Text(rot, fontSize = 11.sp, color = Tm.Muted, maxLines = 1)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(top = 4.dp)) {
                Legenda(Tm.OkFill, "No prazo", r.serie.sumOf { it.second }); Legenda(Tm.CriticoFill, "Atrasadas", r.serie.sumOf { it.third })
            }
            Conclusao(r.conclusoes[0])
        }
        // 2) Espera por armazém
        TmCard {
            Text("Tempo médio de espera por armazém", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(Modifier.height(6.dp))
            val max = r.esperaPorArmazem.maxOf { it.second }.toFloat()
            r.esperaPorArmazem.forEach { (n, v) -> BarraH(n, v.toFloat(), max * 1.15f, Tm.Brand, "$v min") }
            Conclusao(r.conclusoes[1])
        }
        // 3) Por grão
        TmCard {
            Text("Entregas por tipo de carga", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(Modifier.height(6.dp))
            val tot = r.porTipo.sumOf { it.second }.coerceAtLeast(1)
            val max = r.porTipo.maxOf { it.second }.toFloat()
            r.porTipo.forEach { (g, v) -> BarraH(g.curto, v.toFloat(), max * 1.15f, corTipo(g), "$v · ${v * 100 / tot}%") }
            Conclusao(r.conclusoes[2])
        }
        // 4) Ocupação média (só Log Rota Pro)
        if (com.logrota.app.Recursos.almoxarifado) TmCard {
            Text("Ocupação média por armazém", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(Modifier.height(6.dp))
            r.ocupacaoPorArmazem.forEach { (n, v) ->
                val nv = OccupancyRules.nivel(v, ctx.dados.regras); val est = estilo(nv)
                BarraH(n, v.toFloat(), 100f, est.fill, "$v%", est.fg, est.icon, listOf(ctx.dados.regras.limiteAtencao, ctx.dados.regras.limiteCritico))
            }
            Conclusao(r.conclusoes[3])
        }
    }
}

@Composable
private fun Legenda(c: Color, t: String, v: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(c))
        Text(" $t ", fontSize = 12.sp, color = Tm.Ink2); Text("$v", fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

// ---------------- Mais ----------------
@Composable
fun MaisScreen(ctx: TelaCtx) {
    Tela(ctx, "Mais", "Mais", voltar = false) {
        SectionTitle("Operação")
        Link(Icons.Outlined.LocalShipping, "Entregas", "Todas as entregas, com filtros") { ctx.ir("sup/entregas") }
        Link(Icons.Outlined.Map, "Mapa de rotas", "Caminhões em rota (posições simuladas)") { ctx.ir("sup/mapa") }
        if (com.logrota.app.Recursos.almoxarifado) Link(Icons.Outlined.Warehouse, "Almoxarifado", "Lotação dos armazéns, entradas e saídas e alertas") { ctx.ir("sup/estoque") }
        Link(Icons.Outlined.Feedback, "Ocorrências", "Abertas e tratadas") { ctx.ir("sup/ocorrencias") }
        SectionTitle("Administração")
        Link(Icons.Outlined.Inventory2, "Cadastros", "Armazéns e veículos") { ctx.ir("ger/cadastros") }
        Link(Icons.Outlined.Tune, "Regras de alerta", if (com.logrota.app.Recursos.almoxarifado) "Limites de lotação e notificações" else "Notificações de ocorrências") { ctx.ir("ger/regras") }
        if (!com.logrota.app.Recursos.almoxarifado) {
            SectionTitle("Log Rota Pro")
            TmCard(fundo = Tm.BrandSoft, borda = BorderStroke(1.dp, Tm.Brand.copy(alpha = 0.3f))) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Color.White), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Lock, null, tint = Tm.Brand)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Módulo Almoxarifado", fontWeight = FontWeight.Bold)
                        Text("Lotação dos armazéns, entrada e saída de produtos e alertas de lotação. Disponível na versão Pro.", fontSize = 12.sp, color = Tm.Ink2)
                    }
                }
            }
        }
    }
}

@Composable
private fun Link(ic: ImageVector, t: String, sub: String, onClick: () -> Unit) {
    TmCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Tm.BrandSoft), contentAlignment = Alignment.Center) { Icon(ic, null, tint = Tm.Brand) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) { Text(t, fontWeight = FontWeight.Bold); Text(sub, fontSize = 12.sp, color = Tm.Muted) }
            Icon(Icons.Outlined.ChevronRight, null, tint = Tm.Subtle)
        }
    }
}

// ---------------- T15 Cadastros ----------------
@Composable
fun CadastrosScreen(ctx: TelaCtx, abaInicial: Int) {
    val d = ctx.dados
    var aba by rememberSaveable { mutableIntStateOf(abaInicial) }
    Tela(ctx, "Cadastros", "Mais", rodape = {
        if (aba == 0) PrimaryButton("Adicionar armazém", { ctx.ir("ger/armazem/novo") }, Modifier.fillMaxWidth(), Icons.Outlined.Add)
        else PrimaryButton("Adicionar veículo", { ctx.ir("ger/veiculo/novo") }, Modifier.fillMaxWidth(), Icons.Outlined.Add)
    }) {
        Abas(listOf("Armazéns (${d.armazens.size})", "Veículos (${d.veiculos.size})"), aba, { aba = it },
            icones = listOf(Icons.Outlined.Warehouse, Icons.Outlined.LocalShipping))
        ComEstado(d.carregando, d.erro, ctx.vm::tentarNovamente) {
            if (aba == 0) d.armazens.forEach { a ->
                TmCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Warehouse, null, tint = Tm.Brand); Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) { Text(a.nome, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(if (com.logrota.app.Recursos.almoxarifado) "${a.cidade} · ${qtd(a.capacidade, a.unidade)}" else a.cidade, fontSize = 12.sp, color = Tm.Muted) }
                        if (com.logrota.app.Recursos.almoxarifado) LevelChip(d.nivel(a), texto = "${a.percentual}%")
                    }
                }
            } else {
                if (d.veiculos.isEmpty()) EmptyState(Icons.Outlined.LocalShipping, "Nenhum veículo", "Toque em Adicionar veículo.")
                d.veiculos.sortedBy { it.placa }.forEach { v ->
                    TmCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.LocalShipping, null, tint = Tm.AvatarMotorista); Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) { Text(v.placa, fontWeight = FontWeight.Bold, fontSize = 14.sp); Text("${qtd(v.capacidade, v.unidade)} · ${d.usuario(v.motoristaId)?.nome ?: "sem motorista"}", fontSize = 12.sp, color = Tm.Muted) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NovoArmazemScreen(ctx: TelaCtx) {
    var nome by rememberSaveable { mutableStateOf("") }
    var cidade by rememberSaveable { mutableStateOf("") }
    var cap by rememberSaveable { mutableStateOf("") }
    var unidade by rememberSaveable { mutableIntStateOf(Unidade.TONELADA.ordinal) }
    var tentou by rememberSaveable { mutableStateOf(false) }
    val u = Unidade.entries[unidade]
    val capNum = cap.replace(".", "").replace(",", ".").toDoubleOrNull()
    Tela(ctx, "Novo armazém", "Mais", rodape = {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton("Cancelar", { ctx.voltar() }, Modifier.weight(1f))
            PrimaryButton("Salvar", {
                tentou = true
                // Gratuito: o armazém é só um destino (sem capacidade/lotação)
                if (nome.isNotBlank() && cidade.isNotBlank() && (!com.logrota.app.Recursos.almoxarifado || (capNum ?: 0.0) > 0))
                    ctx.vm.salvarArmazem(nome, cidade, if (com.logrota.app.Recursos.almoxarifado) capNum!! else 0.0, u) { ctx.voltar() }
            }, Modifier.weight(1f), Icons.Outlined.Check)
        }
    }) {
        CampoTexto(nome, { nome = it }, "Ex.: Armazém Gurupi", rotulo = "Nome", erro = if (tentou && nome.isBlank()) "Informe o nome." else null,
            teclado = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
        CampoTexto(cidade, { cidade = it }, "Ex.: Gurupi – TO", rotulo = "Cidade", erro = if (tentou && cidade.isBlank()) "Informe a cidade." else null,
            teclado = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
        if (com.logrota.app.Recursos.almoxarifado) {
            SeletorUnidade(unidade, { unidade = it }, "Como a capacidade é medida")
            CampoTexto(cap, { cap = it.filter { c -> c.isDigit() || c == '.' || c == ',' } }, "Ex.: ${exemplo(u, armazem = true)}", rotulo = "Capacidade (${u.sigla})",
                erro = if (tentou && (capNum ?: 0.0) <= 0) "Informe a capacidade em ${u.rotulo.substringBefore(" (").lowercase()}." else null, teclado = KeyboardOptions(keyboardType = KeyboardType.Number))
        }
    }
}

@Composable
fun NovoVeiculoScreen(ctx: TelaCtx) {
    val d = ctx.dados
    var placa by rememberSaveable { mutableStateOf("") }
    var cap by rememberSaveable { mutableStateOf("") }
    var unidade by rememberSaveable { mutableIntStateOf(Unidade.TONELADA.ordinal) }
    val u = Unidade.entries[unidade]
    var motorista by rememberSaveable { mutableStateOf<String?>(null) }
    var menu by rememberSaveable { mutableStateOf(false) }
    var tentou by rememberSaveable { mutableStateOf(false) }
    val capNum = cap.replace(",", ".").toDoubleOrNull()
    val placaOk = PlacaRules.valida(placa)
    Tela(ctx, "Novo veículo", "Mais", rodape = {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton("Cancelar", { ctx.voltar() }, Modifier.weight(1f))
            PrimaryButton("Salvar", {
                tentou = true
                if (placaOk && (capNum ?: 0.0) > 0) ctx.vm.salvarVeiculo(PlacaRules.normaliza(placa), capNum!!, u, motorista) { ctx.voltar() }
            }, Modifier.weight(1f), Icons.Outlined.Check)
        }
    }) {
        CampoTexto(placa, { placa = it.uppercase().take(8) }, "Ex.: TOC-8G31", rotulo = "Placa",
            erro = if (tentou && !placaOk) "Placa inválida. Use ABC-1234 ou ABC-1D23." else null,
            ajuda = "Formato Mercosul (ABC-1D23) ou antigo (ABC-1234).", teclado = KeyboardOptions(capitalization = KeyboardCapitalization.Characters))
        SeletorUnidade(unidade, { unidade = it }, "Como a carga é medida")
        CampoTexto(cap, { cap = it.filter { c -> c.isDigit() || c == ',' || c == '.' } }, "Ex.: ${exemplo(u, armazem = false)}", rotulo = "Capacidade de carga (${u.sigla})",
            erro = if (tentou && (capNum ?: 0.0) <= 0) "Informe a capacidade em ${u.rotulo.substringBefore(" (").lowercase()}." else null, teclado = KeyboardOptions(keyboardType = KeyboardType.Number))
        Text("Motorista vinculado", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Tm.Ink2)
        Box {
            Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).border(1.dp, Tm.InputBorder, RoundedCornerShape(12.dp))
                .clickable(role = Role.DropdownList) { menu = true }.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(d.usuario(motorista)?.nome ?: "Selecione o motorista (opcional)", color = if (motorista == null) Tm.Subtle else Tm.Ink, modifier = Modifier.weight(1f))
                Icon(Icons.Outlined.ExpandMore, "Escolher motorista", tint = Tm.Muted)
            }
            DropdownMenu(menu, { menu = false }) {
                DropdownMenuItem({ Text("Nenhum") }, { motorista = null; menu = false })
                d.usuarios.filter { it.perfil == Perfil.MOTORISTA && it.ativo }.forEach { m ->
                    DropdownMenuItem({ Text(m.nome + (d.veiculo(m.veiculoId)?.let { " · ${it.placa}" } ?: "")) }, { motorista = m.uid; menu = false })
                }
            }
        }
        AvisoInfo("Cada entrega usa um motorista, um veículo e um armazém de destino.")
    }
}

// ---------------- T16 Regras de alerta ----------------
@Composable
fun RegrasScreen(ctx: TelaCtx) {
    val atual = ctx.dados.regras
    var atencao by rememberSaveable(atual) { mutableFloatStateOf(atual.limiteAtencao.toFloat()) }
    var critico by rememberSaveable(atual) { mutableFloatStateOf(atual.limiteCritico.toFloat()) }
    var pushSup by rememberSaveable(atual) { mutableStateOf(atual.pushSupervisor) }
    var pushGer by rememberSaveable(atual) { mutableStateOf(atual.pushGerente) }
    var ocSup by rememberSaveable(atual) { mutableStateOf(atual.ocorrenciaSupervisor) }
    var ocGer by rememberSaveable(atual) { mutableStateOf(atual.ocorrenciaGerente) }
    val a = atencao.toInt(); val c = critico.toInt()
    val pro = com.logrota.app.Recursos.almoxarifado
    val valido = !pro || OccupancyRules.limitesValidos(a, c)
    val novo = RegrasAlerta(a, c, pushSup, pushGer, ocSup, ocGer)

    Tela(ctx, "Regras de alerta", "Mais", rodape = {
        PrimaryButton("Salvar alterações", { ctx.vm.salvarRegras(novo) }, Modifier.fillMaxWidth(), Icons.Outlined.Check, enabled = valido && novo != atual)
    }) {
        // Notificações de ocorrência (as duas versões)
        SectionTitle("Ocorrências reportadas pelos motoristas")
        Text("Quem recebe uma notificação no celular quando um motorista reporta uma ocorrência (atraso, problema no caminhão etc.).",
            fontSize = 12.sp, color = Tm.Muted)
        TmCard(padding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
            Chave(Icons.Outlined.AssignmentInd, "Supervisor", ocSup, "Recebe cada nova ocorrência") { ocSup = it }
            HorizontalDivider(color = Tm.Line)
            Chave(Icons.Outlined.WorkOutline, "Gerente", ocGer, "Recebe cada nova ocorrência") { ocGer = it }
        }
        if (pro) {
        SectionTitle("Lotação dos armazéns (Almoxarifado)")
        TmCard {
            Limite("Limite de atenção", a, com.logrota.app.data.Nivel.ATENCAO, atencao) { atencao = it }
            Spacer(Modifier.height(8.dp))
            Limite("Limite crítico", c, com.logrota.app.data.Nivel.CRITICO, critico) { critico = it }
            if (!valido) Text("O limite crítico precisa ser maior que o de atenção.", color = Tm.CriticoFg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        TmCard {
            Text("Como os armazéns serão classificados", fontSize = 12.sp, color = Tm.Muted, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(8.dp))) {
                listOf(
                    Triple(com.logrota.app.data.Nivel.NORMAL, a.coerceAtLeast(1), "até $a%"),
                    Triple(com.logrota.app.data.Nivel.ATENCAO, (c - a).coerceAtLeast(1), "$a–$c%"),
                    Triple(com.logrota.app.data.Nivel.CRITICO, (100 - c).coerceAtLeast(1), ">$c%"),
                ).forEach { (n, peso, t) ->
                    val e = estilo(n)
                    Column(Modifier.weight(peso.toFloat()).fillMaxWidth().height(44.dp).background(e.bg).padding(2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Icon(e.icon, n.rotulo, tint = e.fg, modifier = Modifier.size(13.dp))
                        Text(t, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = e.fg, maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            val prev = ctx.dados.armazens.map { it.nomeCurto.replace(" do Tocantins", "") to OccupancyRules.nivel(it.percentual, novo) }
            Text(prev.joinToString(" · ") { "${it.first}: ${it.second.rotulo}" }, fontSize = 12.sp, color = Tm.Ink2)
        }
        Text("Quem recebe a notificação quando um armazém passa para o nível crítico:", fontSize = 12.sp, color = Tm.Muted)
        TmCard(padding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
            Chave(Icons.Outlined.AssignmentInd, "Supervisor", pushSup, "Recebe alerta de lotação crítica") { pushSup = it }
            HorizontalDivider(color = Tm.Line)
            Chave(Icons.Outlined.WorkOutline, "Gerente", pushGer, "Recebe alerta de lotação crítica") { pushGer = it }
        }
        }
        Row(verticalAlignment = Alignment.Top) {
            Icon(Icons.Outlined.NotificationsActive, null, tint = Tm.Subtle, modifier = Modifier.size(14.dp))
            Text(" Motoristas não recebem essas notificações.", fontSize = 12.sp, color = Tm.Muted)
        }
    }
}

@Composable
private fun Limite(t: String, v: Int, n: com.logrota.app.data.Nivel, valor: Float, on: (Float) -> Unit) {
    val e = estilo(n)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(t, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        LevelChip(n, texto = "a partir de $v%")
    }
    Slider(valor, { on(it.toInt().toFloat()) }, valueRange = 5f..99f, steps = 0,
        colors = SliderDefaults.colors(thumbColor = e.fill, activeTrackColor = e.fill, inactiveTrackColor = Tm.Track),
        modifier = Modifier.semantics { contentDescription = "$t: $v por cento" })
}

@Composable
private fun Chave(ic: ImageVector, t: String, v: Boolean, ligado: String, on: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(ic, null, tint = Tm.Brand); Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) { Text(t, fontWeight = FontWeight.Bold); Text(if (v) ligado else "Não recebe", fontSize = 12.sp, color = Tm.Muted) }
        Switch(v, on, colors = SwitchDefaults.colors(checkedTrackColor = Tm.Brand))
    }
}

internal fun exemplo(u: Unidade, armazem: Boolean): String = when (u) {
    Unidade.TONELADA -> if (armazem) "40000" else "35"
    Unidade.QUILO -> if (armazem) "500000" else "12000"
    Unidade.PALLET -> if (armazem) "4000" else "28"
    Unidade.METRO_CUBICO -> if (armazem) "60000" else "35"
    Unidade.LITRO -> if (armazem) "1000000" else "30000"
    Unidade.VOLUME -> if (armazem) "20000" else "600"
    Unidade.CONTEINER -> if (armazem) "200" else "2"
}
