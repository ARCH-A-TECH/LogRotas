package com.logrota.app.ui.screens.supervisor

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.MoveToInbox
import androidx.compose.material.icons.outlined.Outbox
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logrota.app.data.Armazem
import com.logrota.app.data.Movimentacao
import com.logrota.app.data.OrigemMov
import com.logrota.app.data.TipoCarga
import com.logrota.app.data.TipoMov
import com.logrota.app.domain.EstoqueRules
import com.logrota.app.domain.OccupancyRules
import com.logrota.app.ui.components.LevelChip
import com.logrota.app.ui.components.PrimaryButton
import com.logrota.app.ui.components.SecondaryButton
import com.logrota.app.ui.components.TmCard
import com.logrota.app.ui.components.Variante
import com.logrota.app.ui.components.qtd
import com.logrota.app.ui.components.quando
import com.logrota.app.ui.navigation.TelaCtx
import com.logrota.app.ui.theme.Tm

/**
 * Entrada ou baixa no estoque, em poucos toques: escolher o tipo de carga, digitar a quantidade
 * (na unidade do armazém) e confirmar. A ocupação é atualizada na hora em todas as telas.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MovimentarEstoqueSheet(ctx: TelaCtx, a: Armazem, tipo: TipoMov, fechar: () -> Unit) {
    val entrada = tipo == TipoMov.ENTRADA
    // Na baixa, só aparecem os tipos de carga que existem no armazém
    val opcoes = if (entrada) TipoCarga.entries else a.porTipo.filter { it.value > 0 }.keys.sortedByDescending { a.porTipo[it] }
    var carga by rememberSaveable { mutableStateOf(opcoes.firstOrNull()?.name) }
    var quantidade by rememberSaveable { mutableStateOf("") }
    var obs by rememberSaveable { mutableStateOf("") }
    var tentou by rememberSaveable { mutableStateOf(false) }

    val tc = carga?.let { TipoCarga.valueOf(it) }
    val q = quantidade.replace(".", "").replace(",", ".").toDoubleOrNull() ?: 0.0
    val erro = when {
        tc == null -> "Escolha o tipo de carga."
        else -> EstoqueRules.validar(a, tipo, tc, q)
    }
    val depois = if (tc != null && erro == null) EstoqueRules.aplicar(a, tipo, tc, q) else null
    val regras = ctx.dados.regras

    ModalBottomSheet(onDismissRequest = fechar, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Color.White) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(if (entrada) Tm.OkBg else Tm.CriticoBg), contentAlignment = Alignment.Center) {
                    Icon(if (entrada) Icons.Outlined.MoveToInbox else Icons.Outlined.Outbox, null, tint = if (entrada) Tm.OkFg else Tm.CriticoFg)
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(if (entrada) "Entrada de produtos" else "Saída de produtos", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("${a.nome} · ${a.percentual}% ocupado · ${qtd(a.livre, a.unidade)} livres", fontSize = 12.sp, color = Tm.Muted)
                }
            }

            Text("Tipo de carga", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Tm.Ink2)
            if (opcoes.isEmpty()) Text("Este armazém está vazio: não há o que dar saída.", color = Tm.Muted, fontSize = 13.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                opcoes.forEach { t ->
                    val on = carga == t.name
                    val rotulo = if (entrada) t.rotulo else "${t.rotulo} · ${qtd(a.porTipo[t] ?: 0.0, a.unidade)}"
                    Row(Modifier.heightIn(min = 40.dp).clip(RoundedCornerShape(10.dp)).background(if (on) Tm.BrandSoft else Color.White)
                        .border(if (on) 2.dp else 1.dp, if (on) Tm.Brand else Tm.InputBorder, RoundedCornerShape(10.dp))
                        .clickable(role = Role.RadioButton) { carga = t.name }.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        if (on) { Icon(Icons.Outlined.Check, null, tint = Tm.Brand, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)) }
                        Text(rotulo, fontSize = 13.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, color = if (on) Tm.Brand else Tm.Ink2)
                    }
                }
            }

            Text("Quantidade (${a.unidade.sigla})", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Tm.Ink2)
            OutlinedTextField(quantidade, { quantidade = it.filter { c -> c.isDigit() || c == ',' || c == '.' } }, Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text("Ex.: 100", color = Tm.Subtle) }, suffix = { Text(a.unidade.sigla, color = Tm.Muted) },
                isError = tentou && erro != null, supportingText = if (tentou && erro != null) ({ Text(erro, color = Tm.CriticoFg) }) else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Tm.InputBorder, focusedBorderColor = Tm.Brand, errorContainerColor = Color.White))

            Text("Observação (opcional)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Tm.Ink2)
            OutlinedTextField(obs, { if (it.length <= 120) obs = it }, Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text(if (entrada) "Ex.: Nota fiscal 4521, fornecedor" else "Ex.: Expedição para cliente, perda", color = Tm.Subtle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences), shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Tm.InputBorder, focusedBorderColor = Tm.Brand))

            // Prévia do resultado
            if (depois != null && q > 0) {
                val nAntes = OccupancyRules.nivel(a.percentual, regras); val nDepois = OccupancyRules.nivel(depois.percentual, regras)
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Tm.Background).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Ocupação: ", fontSize = 13.sp, color = Tm.Ink2)
                    Text("${a.percentual}% → ${depois.percentual}%", fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    LevelChip(nDepois)
                    if (nDepois != nAntes) Spacer(Modifier.width(2.dp))
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton("Cancelar", fechar, Modifier.weight(1f))
                PrimaryButton("Confirmar", {
                    tentou = true
                    if (erro == null && tc != null) ctx.vm.movimentarEstoque(a.id, tipo, tc, q, obs) { fechar() }
                }, Modifier.weight(1f), Icons.Outlined.Check, variante = if (entrada) Variante.VERDE else Variante.VERMELHO)
            }
        }
    }
}

/** Histórico das últimas entradas e baixas de um armazém. */
@Composable
fun HistoricoMovimentacoes(ctx: TelaCtx, movs: List<Movimentacao>) {
    if (movs.isEmpty()) { Text("Nenhuma movimentação registrada.", color = Tm.Muted, fontSize = 13.sp); return }
    TmCard(padding = PaddingValues(horizontal = 12.dp, vertical = 2.dp)) {
        movs.forEachIndexed { i, m ->
            val entrada = m.tipo == TipoMov.ENTRADA
            Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(32.dp).clip(CircleShape).background(if (entrada) Tm.OkBg else Tm.CriticoBg), contentAlignment = Alignment.Center) {
                    Icon(if (entrada) Icons.Outlined.MoveToInbox else Icons.Outlined.Outbox, if (entrada) "Entrada" else "Saída",
                        tint = if (entrada) Tm.OkFg else Tm.CriticoFg, modifier = Modifier.size(17.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("${if (entrada) "Entrada" else "Saída"} · ${m.tipoCarga.rotulo}", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    val quem = ctx.dados.usuario(m.porUid)?.nome ?: "—"
                    Text(listOf(m.observacao.ifBlank { null }, if (m.origem == OrigemMov.ENTREGA) "automática" else quem, quando(m.em)).filterNotNull().joinToString(" · "),
                        fontSize = 11.sp, color = Tm.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Text("${if (entrada) "+" else "−"}${qtd(m.quantidade, m.unidade)}", fontWeight = FontWeight.Bold, fontSize = 13.sp,
                    color = if (entrada) Tm.OkFg else Tm.CriticoFg)
            }
            if (i < movs.lastIndex) HorizontalDivider(color = Tm.Line)
        }
    }
}
