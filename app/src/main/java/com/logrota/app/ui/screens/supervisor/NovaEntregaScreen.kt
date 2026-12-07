package com.logrota.app.ui.screens.supervisor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logrota.app.data.Locais
import com.logrota.app.data.NovaEntrega
import com.logrota.app.data.Perfil
import com.logrota.app.data.StatusEntrega
import com.logrota.app.data.TipoCarga
import com.logrota.app.data.Unidade
import com.logrota.app.data.formatQtd
import com.logrota.app.domain.EntregaRules
import com.logrota.app.ui.components.LevelChip
import com.logrota.app.ui.components.OccupancyBar
import com.logrota.app.ui.components.PrimaryButton
import com.logrota.app.ui.components.SecondaryButton
import com.logrota.app.ui.components.SectionTitle
import com.logrota.app.ui.components.SegmentedControl
import com.logrota.app.ui.components.TmCard
import com.logrota.app.ui.components.qtd
import com.logrota.app.ui.navigation.TelaCtx
import com.logrota.app.ui.screens.SeletorUnidade
import com.logrota.app.ui.screens.Tela
import com.logrota.app.ui.screens.nivel
import com.logrota.app.ui.theme.Tm
import java.util.Calendar

/**
 * T07b – Nova entrega (supervisor e gerente): lança a entrega e já atribui motorista, veículo e armazém de destino (RN04).
 * Ela nasce "pendente" e aparece na hora na lista do motorista.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NovaEntregaScreen(ctx: TelaCtx) {
    val d = ctx.dados
    var cliente by rememberSaveable { mutableStateOf("") }
    var tipo by rememberSaveable { mutableIntStateOf(TipoCarga.CARGA_GERAL.ordinal) }
    var descricao by rememberSaveable { mutableStateOf("") }
    var unidade by rememberSaveable { mutableIntStateOf(Unidade.TONELADA.ordinal) }
    var quantidade by rememberSaveable { mutableStateOf("") }
    var cidade by rememberSaveable { mutableIntStateOf(-1) }
    var local by rememberSaveable { mutableStateOf("") }
    var menuCidade by rememberSaveable { mutableStateOf(false) }
    var destino by rememberSaveable { mutableStateOf<String?>(null) }
    var motorista by rememberSaveable { mutableStateOf<String?>(null) }
    var dia by rememberSaveable { mutableIntStateOf(0) }
    var horario by rememberSaveable { mutableStateOf("") }
    var tentou by rememberSaveable { mutableStateOf(false) }

    val u = Unidade.entries[unidade]
    val c = Locais.cidades.getOrNull(cidade)
    val qtdNum = quantidade.replace(".", "").replace(",", ".").toDoubleOrNull() ?: 0.0
    val previsao = previsaoDe(dia, horario)
    val nova = NovaEntrega(
        cliente, TipoCarga.entries[tipo], descricao, qtdNum, u,
        c?.let { if (local.isBlank()) "Coleta em ${it.nome}" else "${local.trim()} em ${it.nome}" } ?: "",
        c?.lat ?: 0.0, c?.lng ?: 0.0, destino ?: "", motorista ?: "", previsao ?: 0L,
    )
    val v = EntregaRules.validar(nova, d, ctx.agora, almoxarifado = com.logrota.app.Recursos.almoxarifado)
    val erros = if (tentou) v.erros + (if (previsao == null && horario.isNotBlank()) mapOf("previsao" to "Use o formato HH:MM (ex.: 15:30).") else emptyMap()) else emptyMap()

    Tela(ctx, "Nova entrega", ctx.abaSup("Entregas"), rodape = {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton("Cancelar", { ctx.voltar() }, Modifier.weight(1f))
            PrimaryButton("Lançar", {
                tentou = true
                if (v.ok && previsao != null) ctx.vm.criarEntrega(nova) { e ->
                    ctx.nav.popBackStack()
                    ctx.ir("sup/entrega/${e.id}")
                }
            }, Modifier.weight(1f), Icons.Outlined.Check)
        }
    }) {
        if (tentou && erros.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Tm.CriticoBg).padding(10.dp)) {
                Icon(Icons.Outlined.WarningAmber, null, tint = Tm.CriticoFg, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                Text("Revise ${erros.size} ${if (erros.size == 1) "campo" else "campos"} destacados.", color = Tm.CriticoFg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // ---------- Cliente e carga ----------
        SectionTitle("Cliente e carga")
        Campo(cliente, { cliente = it }, "Cliente", "Ex.: Atacadão Vale do Araguaia", erros["cliente"], KeyboardCapitalization.Words)
        Text("Tipo de carga", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Tm.Ink2)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            TipoCarga.entries.forEachIndexed { i, t -> Opcao(t.rotulo, i == tipo) { tipo = i } }
        }
        Campo(descricao, { descricao = it }, "Descrição da carga", "Ex.: Cimento, Soja, Bebidas", erros["descricao"], KeyboardCapitalization.Sentences)
        SeletorUnidade(unidade, { unidade = it }, "Como a carga é medida")
        Campo(quantidade, { quantidade = it.filter { ch -> ch.isDigit() || ch == ',' || ch == '.' } }, "Quantidade (${u.sigla})",
            "Ex.: ${com.logrota.app.ui.screens.gerente.exemplo(u, armazem = false)}", erros["quantidade"], teclado = KeyboardType.Number)

        // ---------- Coleta ----------
        SectionTitle("Coleta (origem)")
        Text("Cidade de origem", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Tm.Ink2)
        Box {
            Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp)).background(Color.White)
                .border(if (erros["origem"] != null) 1.5.dp else 1.dp, if (erros["origem"] != null) Tm.CriticoFg else Tm.InputBorder, RoundedCornerShape(12.dp))
                .clickable(role = Role.DropdownList) { menuCidade = true }.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.LocationOn, null, tint = Tm.Muted); Spacer(Modifier.width(8.dp))
                Text(c?.rotulo ?: "Selecione a cidade", color = if (c == null) Tm.Subtle else Tm.Ink, modifier = Modifier.weight(1f))
                Icon(Icons.Outlined.ExpandMore, "Escolher cidade", tint = Tm.Muted)
            }
            DropdownMenu(menuCidade, { menuCidade = false }) {
                Locais.cidades.forEachIndexed { i, ci -> DropdownMenuItem({ Text(ci.rotulo) }, { cidade = i; menuCidade = false }) }
            }
        }
        erros["origem"]?.let { Text(it, color = Tm.CriticoFg, fontSize = 12.sp) }
        Campo(local, { local = it }, "Local de coleta (opcional)", "Ex.: Fazenda Santa Rita, CD Norte", null, KeyboardCapitalization.Words)

        // ---------- Destino ----------
        SectionTitle("Armazém de destino")
        erros["destino"]?.let { Text(it, color = Tm.CriticoFg, fontSize = 12.sp) }
        (if (com.logrota.app.Recursos.almoxarifado) d.armazens.sortedBy { it.percentual } else d.armazens.sortedBy { it.nome }).forEach { a ->
            val n = d.nivel(a); val on = destino == a.id
            TmCard(borda = BorderStroke(if (on) 2.dp else 1.dp, if (on) Tm.Brand else Tm.Line), fundo = if (on) Color(0xFFFAF7FF) else Color.White,
                onClick = { destino = a.id }, padding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Radio(on); Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(a.nome, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f)); if (com.logrota.app.Recursos.almoxarifado) LevelChip(n)
                        }
                        if (com.logrota.app.Recursos.almoxarifado) {
                            Text("${a.percentual}% ocupado · ${qtd(a.livre, a.unidade)} livres", fontSize = 12.sp, color = Tm.Muted)
                            Spacer(Modifier.height(5.dp))
                            OccupancyBar(a.percentual, n, altura = 6.dp, marcas = listOf(d.regras.limiteAtencao, d.regras.limiteCritico))
                        } else Text(a.cidade, fontSize = 12.sp, color = Tm.Muted)
                    }
                }
            }
        }

        // ---------- Motorista ----------
        SectionTitle("Motorista")
        erros["motorista"]?.let { Text(it, color = Tm.CriticoFg, fontSize = 12.sp) }
        d.usuarios.filter { it.perfil == Perfil.MOTORISTA && it.ativo }.sortedBy { it.nome }.forEach { m ->
            val on = motorista == m.uid
            val veic = d.veiculo(m.veiculoId)
            val abertas = d.entregas.count { it.motoristaId == m.uid && it.status != StatusEntrega.CONCLUIDA }
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(12.dp)).background(if (on) Tm.BrandSoft else Color.White)
                .border(if (on) 2.dp else 1.dp, if (on) Tm.Brand else Tm.Line, RoundedCornerShape(12.dp))
                .clickable(role = Role.RadioButton) { motorista = m.uid }.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Radio(on); Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(m.nome, fontWeight = FontWeight.SemiBold)
                    Text("${veic?.let { "${it.placa} · até ${formatQtd(it.capacidade, it.unidade)}" } ?: "sem veículo"} · $abertas ${if (abertas == 1) "entrega aberta" else "entregas abertas"}",
                        fontSize = 12.sp, color = Tm.Muted)
                }
            }
        }

        // ---------- Previsão ----------
        SectionTitle("Previsão de chegada")
        SegmentedControl(listOf("Hoje", "Amanhã"), dia, { dia = it })
        Campo(horario, { horario = mascaraHora(it) }, "Horário", "Ex.: 15:30", erros["previsao"], teclado = KeyboardType.Number, icone = Icons.Outlined.Schedule)

        // ---------- Avisos (não bloqueiam) ----------
        if (v.avisos.isNotEmpty()) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Tm.AtencaoBg).padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                v.avisos.forEach { a ->
                    Row { Icon(Icons.Outlined.WarningAmber, null, tint = Tm.AtencaoFg, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp))
                        Text(a, color = Tm.AtencaoFg, fontSize = 13.sp, fontWeight = FontWeight.Medium) }
                }
            }
        }
    }
}

/** "1530" -> "15:30" enquanto o usuário digita. */
internal fun mascaraHora(t: String): String {
    val dig = t.filter { it.isDigit() }.take(4)
    return if (dig.length <= 2) dig else dig.substring(0, 2) + ":" + dig.substring(2)
}

/** Monta a previsão (hoje ou amanhã, HH:MM). Retorna null se o horário for inválido. */
internal fun previsaoDe(dia: Int, horario: String): Long? {
    val m = Regex("^([01]?\\d|2[0-3]):([0-5]\\d)$").find(horario.trim()) ?: return null
    return Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, dia)
        set(Calendar.HOUR_OF_DAY, m.groupValues[1].toInt()); set(Calendar.MINUTE, m.groupValues[2].toInt())
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

@Composable
private fun Campo(
    v: String, on: (String) -> Unit, rotulo: String, ph: String, erro: String?,
    cap: KeyboardCapitalization = KeyboardCapitalization.None, teclado: KeyboardType = KeyboardType.Text,
    icone: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    Column {
        Text(rotulo, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Tm.Ink2, modifier = Modifier.padding(bottom = 4.dp))
        OutlinedTextField(v, on, Modifier.fillMaxWidth(), singleLine = true, isError = erro != null,
            placeholder = { Text(ph, color = Tm.Subtle) }, leadingIcon = icone?.let { { Icon(it, null, tint = Tm.Muted) } },
            supportingText = erro?.let { { Text(it, color = Tm.CriticoFg) } },
            keyboardOptions = KeyboardOptions(capitalization = cap, keyboardType = teclado), shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Tm.InputBorder, focusedBorderColor = Tm.Brand,
                unfocusedContainerColor = Color.White, focusedContainerColor = Color.White, errorContainerColor = Color.White))
    }
}

@Composable
private fun Opcao(t: String, on: Boolean, onClick: () -> Unit) {
    Row(Modifier.heightIn(min = 40.dp).clip(RoundedCornerShape(10.dp)).background(if (on) Tm.BrandSoft else Color.White)
        .border(if (on) 2.dp else 1.dp, if (on) Tm.Brand else Tm.InputBorder, RoundedCornerShape(10.dp))
        .clickable(role = Role.RadioButton, onClick = onClick).padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (on) { Icon(Icons.Outlined.Check, null, tint = Tm.Brand, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)) }
        Text(t, fontSize = 13.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, color = if (on) Tm.Brand else Tm.Ink2)
    }
}

@Composable
private fun Radio(on: Boolean) {
    Box(Modifier.size(20.dp).clip(CircleShape).border(if (on) 6.dp else 2.dp, if (on) Tm.Brand else Tm.Subtle, CircleShape))
}
