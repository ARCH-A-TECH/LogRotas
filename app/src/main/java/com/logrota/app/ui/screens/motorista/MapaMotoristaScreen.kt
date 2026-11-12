package com.logrota.app.ui.screens.motorista

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logrota.app.data.Armazem
import com.logrota.app.data.Entrega
import com.logrota.app.data.StatusEntrega
import com.logrota.app.ui.components.EmptyState
import com.logrota.app.ui.components.LevelChip
import com.logrota.app.ui.components.PrimaryButton
import com.logrota.app.ui.components.SecondaryButton
import com.logrota.app.ui.components.StatusChip
import com.logrota.app.ui.components.TmCard
import com.logrota.app.ui.components.hora
import com.logrota.app.ui.components.previsaoTxt
import com.logrota.app.ui.navigation.TelaCtx
import com.logrota.app.ui.screens.Tela
import com.logrota.app.ui.screens.nivel
import com.logrota.app.ui.screens.supervisor.MapaBase
import com.logrota.app.ui.screens.supervisor.marcadorArmazem
import com.logrota.app.ui.screens.supervisor.marcadorCaminhao
import com.logrota.app.ui.screens.supervisor.marcadorOrigem
import com.logrota.app.ui.screens.supervisor.posicaoSimulada
import com.logrota.app.ui.screens.supervisor.rota
import com.logrota.app.ui.screens.supervisor.temInternet
import com.logrota.app.ui.theme.Tm
import org.osmdroid.util.GeoPoint
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Distância em linha reta (km) entre dois pontos. */
fun distanciaKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1); val dLng = Math.toRadians(lng2 - lng1)
    val a = sin(dLat / 2) * sin(dLat / 2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2) * sin(dLng / 2)
    return 2 * r * atan2(sqrt(a), sqrt(1 - a))
}

/**
 * Mapa do motorista: mostra a rota da entrega atual (origem → armazém de destino),
 * a posição simulada do caminhão quando a entrega está em rota e o resumo com distância e previsão.
 */
@Composable
fun MapaMotoristaScreen(ctx: TelaCtx, entregaId: String?) {
    val d = ctx.dados
    val abertas = d.entregas.filter { it.status != StatusEntrega.CONCLUIDA }
        .sortedWith(compareBy<Entrega> { if (it.status == StatusEntrega.EM_ROTA) 0 else 1 }.thenBy { it.previsao })
    val e = entregaId?.let { d.entrega(it) } ?: abertas.firstOrNull()
    val a = e?.let { d.armazem(it.armazemId) }
    val context = LocalContext.current
    val online = temInternet(context)

    Tela(ctx, if (e != null) "Rota da entrega #${e.numero}" else "Mapa da rota", "Mapa", voltar = entregaId != null, rolar = false, padding = 0.dp) {
        if (e == null || a == null) {
            Column(Modifier.padding(16.dp)) {
                EmptyState(Icons.Outlined.Map, "Nenhuma entrega em andamento", "Quando você tiver uma entrega do dia, a rota aparece aqui.")
            }
            return@Tela
        }
        val pos = if (e.status == StatusEntrega.EM_ROTA) posicaoSimulada(e, a, ctx.agora) else null
        // Mapa em cima e cartão embaixo (não sobreposto): a rota fica sempre visível, até em celular pequeno.
        Box(Modifier.fillMaxWidth().weight(1f)) {
            if (LocalInspectionMode.current) Box(Modifier.fillMaxSize().background(Color(0xFFEFF3EA)))
            else MapaBase(listOf(GeoPoint(e.origemLat, e.origemLng), GeoPoint(a.lat, a.lng))) { c, dens ->
                val cor = when (e.status) {
                    StatusEntrega.EM_ROTA -> Tm.RotaFill; StatusEntrega.PENDENTE -> Tm.Subtle; StatusEntrega.CONCLUIDA -> Tm.OkFill
                }.toArgb()
                overlays.add(rota(this, e, a, dens, cor, tracejada = e.status != StatusEntrega.CONCLUIDA))
                overlays.add(marcadorOrigem(this, c, "Origem", e.origemLat, e.origemLng))
                overlays.add(marcadorArmazem(this, c, a, d.nivel(a)))
                pos?.let { overlays.add(marcadorCaminhao(this, c, it, e.atrasada, destaque = true)) }
            }

            Row(Modifier.align(Alignment.TopStart).padding(10.dp).clip(RoundedCornerShape(6.dp)).background(Color.White.copy(alpha = 0.92f))
                .padding(horizontal = 7.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (online) Icons.Outlined.Info else Icons.Outlined.WifiOff, null, tint = Tm.Muted, modifier = Modifier.size(12.dp))
                Text(if (online) " Posição simulada · rota em linha reta" else " Mapa sem conexão · posição simulada", fontSize = 11.sp, color = Tm.Muted)
            }

        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp).padding(bottom = 10.dp)) {
                CardRota(ctx, e, a, pos) {
                    val uri = Uri.parse("google.navigation:q=${a.lat},${a.lng}")
                    val nav = Intent(Intent.ACTION_VIEW, uri)
                    val geo = Intent(Intent.ACTION_VIEW, Uri.parse("geo:${a.lat},${a.lng}?q=${a.lat},${a.lng}(${Uri.encode(a.nome)})"))
                    runCatching { context.startActivity(nav) }.onFailure {
                        runCatching { context.startActivity(geo) }.onFailure { ctx.vm.avisar("Nenhum app de navegação instalado.") }
                    }
                }
        }
    }
}

@Composable
private fun CardRota(ctx: TelaCtx, e: Entrega, a: Armazem, pos: GeoPoint?, navegar: () -> Unit) {
    val total = distanciaKm(e.origemLat, e.origemLng, a.lat, a.lng)
    val falta = pos?.let { distanciaKm(it.latitude, it.longitude, a.lat, a.lng) }
    TmCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("#${e.numero} · ${e.carga}", fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.width(6.dp)); StatusChip(e.status)
        }
        Spacer(Modifier.height(8.dp))
        // origem -> destino
        Row(verticalAlignment = Alignment.Top) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 4.dp)) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(Tm.Ink2))
                Box(Modifier.width(2.dp).height(22.dp).background(Tm.InputBorder))
                Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(com.logrota.app.ui.components.estilo(ctx.dados.nivel(a)).fill))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(e.origemNome, fontSize = 13.sp, color = Tm.Ink2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(a.nome, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.width(6.dp)); LevelChip(ctx.dados.nivel(a))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Info(Icons.Outlined.Schedule, "Previsão", previsaoTxt(e.previsao))
            Info(Icons.Outlined.Map, "Distância", "≈ ${total.roundToInt()} km")
            if (falta != null) Info(Icons.Outlined.LocalShipping, "Faltam", "≈ ${falta.roundToInt()} km")
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryButton("Navegar", navegar, Modifier.weight(1f), Icons.Outlined.Navigation, compacto = true)
            when (e.status) {
                StatusEntrega.PENDENTE -> PrimaryButton("Iniciar rota", { ctx.vm.iniciarRota(e.id) }, Modifier.weight(1f), Icons.Outlined.LocalShipping, compacto = true)
                else -> PrimaryButton("Abrir entrega", { ctx.ir("mot/entrega/${e.id}") }, Modifier.weight(1f), Icons.Outlined.ChevronRight, compacto = true)
            }
        }
    }
}

@Composable
private fun Info(ic: androidx.compose.ui.graphics.vector.ImageVector, rotulo: String, valor: String) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(ic, null, tint = Tm.Muted, modifier = Modifier.size(13.dp)); Text(" $rotulo", fontSize = 11.sp, color = Tm.Muted)
        }
        Text(valor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}
