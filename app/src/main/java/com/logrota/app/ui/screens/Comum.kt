package com.logrota.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Warehouse
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logrota.app.data.Armazem
import com.logrota.app.data.Dados
import com.logrota.app.data.Entrega
import com.logrota.app.data.TipoCarga
import com.logrota.app.data.StatusEntrega
import com.logrota.app.domain.OccupancyRules
import com.logrota.app.ui.components.LevelChip
import com.logrota.app.ui.components.OccupancyBar
import com.logrota.app.ui.components.OfflineAviso
import com.logrota.app.ui.components.TmCard
import com.logrota.app.ui.components.TmScaffold
import com.logrota.app.ui.components.estilo
import com.logrota.app.ui.components.hora
import com.logrota.app.ui.components.qtd
import com.logrota.app.ui.navigation.TelaCtx
import com.logrota.app.ui.theme.Tm

/** Tela padrão: cabeçalho + conteúdo + rodapé + barra inferior do perfil logado. */
@Composable
fun Tela(
    ctx: TelaCtx,
    titulo: String,
    navAtivo: String?,
    voltar: Boolean = true,
    rodape: (@Composable ColumnScope.() -> Unit)? = null,
    rolar: Boolean = true,
    padding: androidx.compose.ui.unit.Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    TmScaffold(
        titulo = titulo, usuario = ctx.usuario, navAtivo = navAtivo, onNav = ctx::aba, onSair = ctx::sair,
        snackbar = ctx.snackbar, onVoltar = if (voltar) ({ ctx.voltar() }) else null, rodape = rodape, rolar = rolar,
        paddingConteudo = padding, topo = if (ctx.dados.semConexao) ({ OfflineAviso() }) else null, content = content,
    )
}

fun Dados.nivel(a: Armazem) = OccupancyRules.nivel(a.percentual, regras)

/** Indicador de etapas com horários (pendente → em rota → concluída). */
@Composable
fun StatusStepper(e: Entrega) {
    val etapas = StatusEntrega.entries
    val idx = etapas.indexOf(e.status)
    TmCard(padding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            etapas.forEachIndexed { i, s ->
                val est = estilo(s)
                val feito = i < idx || (i == idx && s == StatusEntrega.CONCLUIDA)
                val atual = i == idx && !feito
                val cor = when { feito -> Tm.OkFg; atual -> est.fg; else -> Tm.Subtle }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(34.dp).clip(CircleShape).background(if (feito) Tm.OkBg else if (atual) est.bg else Color.Transparent)
                        .border(2.dp, cor, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(if (feito) Icons.Outlined.Check else est.icon, null, tint = cor, modifier = Modifier.size(18.dp))
                    }
                    Text(s.rotulo, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = cor, textAlign = TextAlign.Center)
                    Text(hora(e.momento(s)), fontSize = 11.sp, color = Tm.Muted)
                }
                if (i < etapas.lastIndex) {
                    Box(Modifier.weight(0.6f).padding(top = 16.dp).height(2.dp).background(if (i < idx) Tm.OkFg else Tm.InputBorder))
                }
            }
        }
    }
}

/** Faixa colorida de status. */
@Composable
fun FaixaStatus(e: Entrega) {
    val est = estilo(e.status)
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(est.bg).padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(est.icon, null, tint = est.fg, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(est.texto, color = est.fg, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f))
        e.momento(e.status)?.let { Text("desde ${hora(it)}", color = est.fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
    }
}

/** Linha do tempo completa (inclui reatribuições e redirecionamentos). */
@Composable
fun LinhaDoTempo(e: Entrega, d: Dados) {
    TmCard(padding = PaddingValues(12.dp)) {
        e.historico.sortedBy { it.em }.forEach { ev ->
            Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                Box(Modifier.padding(top = 4.dp).size(10.dp).clip(CircleShape).background(estilo(ev.status).fill))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (ev.obs.isNotBlank()) ev.obs else ev.status.rotulo, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    d.usuario(ev.porUid)?.let { Text("por ${it.nome}", fontSize = 11.sp, color = Tm.Muted) }
                }
                Text(com.logrota.app.ui.components.quando(ev.em), fontSize = 12.sp, color = Tm.Muted)
            }
        }
    }
}

/** Conteúdo de estoque de um armazém (T04 e detalhe do supervisor). */
@Composable
fun ConteudoArmazem(a: Armazem, d: Dados, subtitulo: String?, onReportar: (() -> Unit)?) {
    val nivel = d.nivel(a)
    val est = estilo(nivel)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.Warehouse, null, tint = Tm.Brand, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(a.nome, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(listOfNotNull(a.cidade, subtitulo).joinToString(" · "), fontSize = 12.sp, color = Tm.Muted)
        }
    }
    TmCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${a.percentual}%", fontSize = 38.sp, fontWeight = FontWeight.ExtraBold, color = est.fg, modifier = Modifier.weight(1f), lineHeight = 40.sp)
            LevelChip(nivel, small = false)
        }
        Spacer(Modifier.height(8.dp))
        OccupancyBar(a.percentual, nivel, altura = 12.dp, marcas = listOf(d.regras.limiteAtencao, d.regras.limiteCritico))
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            Text("0%", fontSize = 10.sp, color = Tm.Subtle, modifier = Modifier.weight(1f))
            Text("Atenção ${d.regras.limiteAtencao}% · Crítico ${d.regras.limiteCritico}%", fontSize = 10.sp, color = Tm.Subtle)
            Text("100%", fontSize = 10.sp, color = Tm.Subtle, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
        }
    }
    if (nivel == com.logrota.app.data.Nivel.CRITICO) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Tm.CriticoBg)
            .border(1.5.dp, Tm.CriticoFg, RoundedCornerShape(12.dp)).padding(12.dp)) {
            Icon(est.icon, null, tint = Tm.CriticoFg, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Armazém em nível crítico", fontWeight = FontWeight.Bold, color = Tm.CriticoFg)
                Text("Possível espera na descarga.", color = Color(0xFF7F1D1D), fontSize = 13.sp)
                if (onReportar != null) Text("Reportar ocorrência ›", color = Tm.CriticoFg, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                    modifier = Modifier.padding(top = 4.dp).clip(RoundedCornerShape(6.dp)).clickable(onClick = onReportar).padding(vertical = 6.dp))
            }
        }
    }
    TmCard(padding = PaddingValues(vertical = 10.dp, horizontal = 4.dp)) {
        Row {
            listOf("Capacidade" to a.capacidade, "Ocupado" to a.ocupado, "Disponível" to a.livre).forEachIndexed { i, (k, v) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(k, fontSize = 11.sp, color = Tm.Muted)
                    Text(qtd(v, a.unidade), fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                }
            }
        }
    }
    TmCard(borda = BorderStroke(1.dp, Tm.Line)) {
        Text("Divisão por tipo de carga", fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        a.porTipo.entries.filter { it.value > 0 }.sortedByDescending { it.value }.forEach { (g, v) ->
            Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(g.rotulo, fontSize = 13.sp, modifier = Modifier.width(96.dp), maxLines = 2, lineHeight = 15.sp)
                Box(Modifier.weight(1f).height(8.dp).clip(CircleShape).background(Tm.Track)) {
                    Box(Modifier.fillMaxWidth(if (a.ocupado > 0) (v / a.ocupado).toFloat().coerceIn(0f, 1f) else 0f).height(8.dp).clip(CircleShape).background(corTipo(g)))
                }
                Text(qtd(v, a.unidade), fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.width(92.dp))
            }
        }
    }
}

/** Cor fixa por tipo de carga (gráficos e barras). */
fun corTipo(t: TipoCarga): androidx.compose.ui.graphics.Color = when (t) {
    TipoCarga.GRAOS -> Tm.Brand
    TipoCarga.ALIMENTOS -> Tm.LogoEnd
    TipoCarga.BEBIDAS -> androidx.compose.ui.graphics.Color(0xFF0D9488)
    TipoCarga.CONSTRUCAO -> androidx.compose.ui.graphics.Color(0xFF92400E)
    TipoCarga.ELETRONICOS -> androidx.compose.ui.graphics.Color(0xFF4F46E5)
    TipoCarga.QUIMICOS -> androidx.compose.ui.graphics.Color(0xFFBE185D)
    TipoCarga.CARGA_GERAL -> Tm.Subtle
}

/** Escolha da unidade de medida da carga (toneladas, pallets, m³ etc.). */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun SeletorUnidade(selecionada: Int, onSelect: (Int) -> Unit, titulo: String) {
    Text(titulo, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Tm.Ink2)
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        com.logrota.app.data.Unidade.entries.forEachIndexed { i, u ->
            val on = i == selecionada
            Row(
                Modifier.heightIn(min = 40.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp)).background(if (on) Tm.BrandSoft else Color.White)
                    .border(if (on) 2.dp else 1.dp, if (on) Tm.Brand else Tm.InputBorder, androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                    .clickable(role = androidx.compose.ui.semantics.Role.RadioButton) { onSelect(i) }.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (on) { Icon(androidx.compose.material.icons.Icons.Outlined.Check, null, tint = Tm.Brand, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)) }
                Text(u.rotulo, fontSize = 13.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, color = if (on) Tm.Brand else Tm.Ink2)
            }
        }
    }
}


/** Converte o JPEG em imagem para o Compose (fora da thread principal). */
private suspend fun decodificar(bytes: ByteArray): androidx.compose.ui.graphics.ImageBitmap? =
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
        runCatching { android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()
    }

/** Miniatura da foto (a partir dos bytes); toque abre em tela cheia. */
@Composable
fun FotoBytes(bytes: ByteArray, modifier: Modifier = Modifier, descricao: String = "Foto da ocorrência") {
    val img by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, bytes) { value = decodificar(bytes) }
    var cheia by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    Box(modifier.clip(RoundedCornerShape(10.dp)).background(Tm.Track).clickable { cheia = true }, contentAlignment = Alignment.Center) {
        img?.let { androidx.compose.foundation.Image(it, descricao, Modifier.fillMaxWidth(), contentScale = androidx.compose.ui.layout.ContentScale.Crop) }
            ?: androidx.compose.material3.CircularProgressIndicator(Modifier.size(24.dp), color = Tm.Brand, strokeWidth = 2.dp)
    }
    if (cheia && img != null) {
        androidx.compose.ui.window.Dialog({ cheia = false }, androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
            Box(Modifier.fillMaxSize().background(Color.Black).clickable { cheia = false }, contentAlignment = Alignment.Center) {
                androidx.compose.foundation.Image(img!!, descricao, Modifier.fillMaxWidth(), contentScale = androidx.compose.ui.layout.ContentScale.Fit)
                Text("Toque para fechar", color = Color.White, fontSize = 12.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(24.dp))
            }
        }
    }
}

/** Foto de uma ocorrência já registrada: carregada sob demanda do repositório. */
@Composable
fun FotoOcorrencia(ctx: TelaCtx, ocorrenciaId: String, modifier: Modifier = Modifier) {
    val bytes by androidx.compose.runtime.produceState<ByteArray?>(null, ocorrenciaId) { value = ctx.vm.fotoOcorrencia(ocorrenciaId) }
    val b = bytes
    if (b != null) FotoBytes(b, modifier)
    else Box(modifier.clip(RoundedCornerShape(10.dp)).background(Tm.Track), contentAlignment = Alignment.Center) {
        androidx.compose.material3.CircularProgressIndicator(Modifier.size(24.dp), color = Tm.Brand, strokeWidth = 2.dp)
    }
}
