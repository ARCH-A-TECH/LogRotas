package com.logrota.app.ui.screens.supervisor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.Warehouse
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.logrota.app.data.Armazem
import com.logrota.app.data.Dados
import com.logrota.app.data.Entrega
import com.logrota.app.data.Nivel
import com.logrota.app.data.StatusEntrega
import com.logrota.app.ui.components.FiltroChips
import com.logrota.app.ui.components.PrimaryButton
import com.logrota.app.ui.components.StatusChip
import com.logrota.app.ui.components.TmCard
import com.logrota.app.ui.components.estilo
import com.logrota.app.ui.components.hora
import com.logrota.app.ui.components.previsaoTxt
import com.logrota.app.ui.navigation.TelaCtx
import com.logrota.app.ui.screens.Tela
import com.logrota.app.ui.screens.nivel
import com.logrota.app.ui.theme.Tm
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

/**
 * Posição simulada e determinística: interpolação linear entre a origem e o armazém,
 * pela fração do tempo decorrido desde que a entrega entrou em rota até a previsão.
 * Todos os aparelhos calculam o mesmo ponto, sem gravar nada no banco.
 */
fun posicaoSimulada(e: Entrega, a: Armazem, agora: Long): GeoPoint {
    val inicio = e.momento(StatusEntrega.EM_ROTA) ?: agora
    val total = (e.previsao - inicio).coerceAtLeast(60_000L)
    val f = ((agora - inicio).toDouble() / total).coerceIn(0.05, 0.95)
    return GeoPoint(e.origemLat + (a.lat - e.origemLat) * f, e.origemLng + (a.lng - e.origemLng) * f)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MapaScreen(ctx: TelaCtx) {
    val d = ctx.dados
    var filtro by rememberSaveable { mutableIntStateOf(0) }
    var selecionada by rememberSaveable { mutableStateOf<String?>(null) }
    val emRota = d.entregas.filter { it.status == StatusEntrega.EM_ROTA }
    val visiveis = when (filtro) { 1 -> emRota.filter { !it.atrasada }; 2 -> emRota.filter { it.atrasada }; else -> emRota }
    val online = temInternet(LocalContext.current)

    Tela(ctx, "Mapa de rotas", ctx.abaSup("Mapa"), voltar = ctx.voltarSup(true), rolar = false, padding = 0.dp) {
        Box(Modifier.fillMaxSize()) {
            if (LocalInspectionMode.current) Box(Modifier.fillMaxSize().background(Color(0xFFEFF3EA)))
            else MapaOsm(d, visiveis, ctx.agora, selecionada) { selecionada = it }

            Column(Modifier.align(Alignment.TopStart).padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FiltroChips(listOf("Todos (${emRota.size})", "Em rota (${emRota.count { !it.atrasada }})", "Atrasados (${emRota.count { it.atrasada }})"), filtro, { filtro = it; selecionada = null })
                Row(Modifier.clip(RoundedCornerShape(6.dp)).background(Color.White.copy(alpha = 0.92f)).padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (online) Icons.Outlined.Info else Icons.Outlined.WifiOff, null, tint = Tm.Muted, modifier = Modifier.size(12.dp))
                    Text(if (online) " Posições simuladas" else " Mapa sem conexão · posições simuladas", fontSize = 11.sp, color = Tm.Muted)
                }
            }

            Column(Modifier.align(Alignment.BottomCenter).widthIn(max = 600.dp).fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Legenda()
                val e = visiveis.firstOrNull { it.id == selecionada }
                if (e != null) CardCaminhao(ctx, e) { selecionada = null }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Legenda() {
    FlowRow(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.95f)).border(1.dp, Tm.Line, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Item(Icons.Outlined.LocalShipping, Tm.RotaFg, "Em rota")
        Item(Icons.Outlined.WarningAmber, Tm.CriticoFg, "Atrasado")
        if (com.logrota.app.Recursos.almoxarifado) Nivel.entries.forEach { n -> val e = estilo(n); Item(e.icon, e.fg, "Armazém ${n.rotulo.lowercase()}") }
        else Item(Icons.Outlined.Warehouse, Tm.Brand, "Armazém (destino)")
    }
}

@Composable
private fun Item(ic: androidx.compose.ui.graphics.vector.ImageVector, c: Color, t: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(ic, null, tint = c, modifier = Modifier.size(13.dp)); Text(" $t", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Tm.Ink2)
    }
}

@Composable
private fun CardCaminhao(ctx: TelaCtx, e: Entrega, fechar: () -> Unit) {
    val d = ctx.dados
    TmCard {
        Row(verticalAlignment = Alignment.Top) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Tm.RotaBg), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.LocalShipping, null, tint = Tm.RotaFg)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(d.usuario(e.motoristaId)?.nome ?: "—", fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f, fill = false))
                    Spacer(Modifier.width(6.dp)); StatusChip(e.status)
                }
                Text("${e.carga} → ${d.armazem(e.armazemId)?.nome ?: "—"}", fontSize = 13.sp, color = Tm.Ink2)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Schedule, null, tint = Tm.Muted, modifier = Modifier.size(13.dp))
                    Text(" Previsão ${previsaoTxt(e.previsao)} · #${e.numero}", fontSize = 12.sp, color = Tm.Muted)
                    if (e.atrasada) Text("  Atrasada", fontSize = 12.sp, color = Tm.CriticoFg, fontWeight = FontWeight.Bold)
                }
            }
            IconButton(onClick = fechar) { Icon(Icons.Outlined.Close, "Fechar", tint = Tm.Muted) }
        }
        Spacer(Modifier.size(8.dp))
        PrimaryButton("Ver entrega", { ctx.ir("sup/entrega/${e.id}") }, Modifier.fillMaxWidth(), Icons.Outlined.ChevronRight, compacto = true)
    }
}

@Composable
private fun MapaOsm(d: Dados, entregas: List<Entrega>, agora: Long, selecionada: String?, onSelecionar: (String?) -> Unit) {
    val enquadrar = d.armazens.map { GeoPoint(it.lat, it.lng) } + entregas.map { GeoPoint(it.origemLat, it.origemLng) }
    MapaBase(enquadrar) { context, densidade ->
        // Rotas tracejadas origem -> destino
        entregas.forEach { e ->
            val a = d.armazem(e.armazemId) ?: return@forEach
            overlays.add(rota(this, e, a, densidade, Tm.RotaFill.toArgb()).apply { setOnClickListener { _, _, _ -> onSelecionar(e.id); true } })
        }
        // Pro: armazém colorido pela lotação | Gratuito: destino neutro, sem ocupação
        d.armazens.forEach { a -> overlays.add(if (com.logrota.app.Recursos.almoxarifado) marcadorArmazem(this, context, a, d.nivel(a)) else marcadorDestino(this, context, a.nomeCurto, a.lat, a.lng)) }
        // Caminhões em rota
        entregas.forEach { e ->
            val a = d.armazem(e.armazemId) ?: return@forEach
            overlays.add(Marker(this).apply {
                position = posicaoSimulada(e, a, agora)
                icon = BitmapDrawable(context.resources, pinCaminhao(context, e.atrasada, e.id == selecionada))
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                setOnMarkerClickListener { _, _ -> onSelecionar(e.id); true }
            })
        }
    }
}

/**
 * Mapa osmdroid reutilizável (supervisor e motorista): trata ciclo de vida, enquadra os pontos na
 * primeira exibição e redesenha os marcadores a cada recomposição.
 */
@Composable
fun MapaBase(enquadrar: List<GeoPoint>, modifier: Modifier = Modifier.fillMaxSize(), desenhar: MapView.(Context, Float) -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val densidade = context.resources.displayMetrics.density
    val mapa = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(org.osmdroid.views.CustomZoomButtonsController.Visibility.SHOW_AND_FADEOUT)
            isTilesScaledToDpi = true
            controller.setZoom(7.3)
            controller.setCenter(enquadrar.firstOrNull() ?: GeoPoint(-8.4, -48.3))
            minZoomLevel = 5.0; maxZoomLevel = 17.0
            addOnFirstLayoutListener { v, _, _, _, _ ->
                if (enquadrar.size >= 2) runCatching {
                    (v as MapView).zoomToBoundingBox(org.osmdroid.util.BoundingBox.fromGeoPoints(enquadrar).increaseByScale(1.3f), false, (56 * densidade).toInt())
                }
            }
        }
    }
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, ev ->
            when (ev) { Lifecycle.Event.ON_RESUME -> mapa.onResume(); Lifecycle.Event.ON_PAUSE -> mapa.onPause(); else -> {} }
        }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs); mapa.onDetach() }
    }
    AndroidView({ mapa }, modifier) { m ->
        m.overlays.clear()
        m.overlays.add(CopyrightOverlay(context))
        m.desenhar(context, densidade)
        m.invalidate()
    }
}

internal fun rota(m: MapView, e: Entrega, a: Armazem, densidade: Float, cor: Int, tracejada: Boolean = true) = Polyline(m).apply {
    setPoints(listOf(GeoPoint(e.origemLat, e.origemLng), GeoPoint(a.lat, a.lng)))
    outlinePaint.color = cor
    outlinePaint.strokeWidth = 4f * densidade
    outlinePaint.strokeCap = Paint.Cap.ROUND
    if (tracejada) outlinePaint.pathEffect = DashPathEffect(floatArrayOf(10f * densidade, 8f * densidade), 0f)
}

internal fun marcadorArmazem(m: MapView, context: Context, a: Armazem, n: Nivel) = Marker(m).apply {
    position = GeoPoint(a.lat, a.lng)
    val bmp = pinArmazem(context, n, "${a.nomeCurto} ${a.percentual}%")
    icon = BitmapDrawable(context.resources, bmp)
    setAnchor((bmp.height / 2f) / bmp.width, 0.5f)
    title = "${a.nome} · ${a.percentual}% (${n.rotulo})"
    setOnMarkerClickListener { _, _ -> true }
}

internal fun marcadorOrigem(m: MapView, context: Context, rotulo: String, lat: Double, lng: Double) = Marker(m).apply {
    position = GeoPoint(lat, lng)
    val bmp = pinOrigem(context, rotulo)
    icon = BitmapDrawable(context.resources, bmp)
    setAnchor((bmp.height / 2f) / bmp.width, 0.5f)
    setOnMarkerClickListener { _, _ -> true }
}

/** Destino neutro (sem ocupação) para o mapa do motorista. */
internal fun marcadorDestino(m: MapView, context: Context, rotulo: String, lat: Double, lng: Double) = Marker(m).apply {
    position = GeoPoint(lat, lng)
    val bmp = pinDestino(context, rotulo)
    icon = BitmapDrawable(context.resources, bmp)
    setAnchor((bmp.height / 2f) / bmp.width, 0.5f)
    setOnMarkerClickListener { _, _ -> true }
}

internal fun pinDestino(ctx: Context, rotulo: String): Bitmap {
    val s = dp(ctx, 26f)
    val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = dp(ctx, 11f); typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); color = Tm.Ink2.toArgb() }
    val tw = txt.measureText(rotulo) + dp(ctx, 12f)
    val w = (s + dp(ctx, 4f) + tw).toInt(); val h = s.toInt() + 2
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp); val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.color = android.graphics.Color.argb(235, 255, 255, 255)
    c.drawRoundRect(RectF(s - dp(ctx, 2f), dp(ctx, 4f), w.toFloat(), h - dp(ctx, 4f)), dp(ctx, 6f), dp(ctx, 6f), p)
    c.drawText(rotulo, s + dp(ctx, 6f), h / 2f + txt.textSize / 3f, txt)
    p.color = android.graphics.Color.WHITE; c.drawRoundRect(RectF(0f, 0f, s, s), dp(ctx, 8f), dp(ctx, 8f), p)
    p.color = Tm.Brand.toArgb(); val b = dp(ctx, 2f); c.drawRoundRect(RectF(b, b, s - b, s - b), dp(ctx, 7f), dp(ctx, 7f), p)
    // bandeira de chegada desenhada (mastro + flâmula)
    p.color = android.graphics.Color.WHITE
    c.drawRect(RectF(s * 0.36f, s * 0.24f, s * 0.36f + dp(ctx, 2f), s * 0.78f), p)
    val flamula = android.graphics.Path().apply { moveTo(s * 0.36f, s * 0.24f); lineTo(s * 0.72f, s * 0.36f); lineTo(s * 0.36f, s * 0.50f); close() }
    c.drawPath(flamula, p)
    return bmp
}

internal fun marcadorCaminhao(m: MapView, context: Context, p: GeoPoint, atrasado: Boolean, destaque: Boolean) = Marker(m).apply {
    position = p
    icon = BitmapDrawable(context.resources, pinCaminhao(context, atrasado, destaque))
    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
    setOnMarkerClickListener { _, _ -> true }
}

// ---------------- Ícones dos marcadores (desenhados, sem PNG) ----------------
private fun dp(ctx: Context, v: Float) = v * ctx.resources.displayMetrics.density

internal fun pinArmazem(ctx: Context, n: Nivel, rotulo: String): Bitmap {
    val e = estilo(n)
    val s = dp(ctx, 26f)
    val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = dp(ctx, 11f); typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); color = Tm.Ink2.toArgb() }
    val tw = txt.measureText(rotulo) + dp(ctx, 12f)
    val w = (s + dp(ctx, 4f) + tw).toInt(); val h = s.toInt() + 2
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    // etiqueta
    p.color = android.graphics.Color.argb(235, 255, 255, 255)
    c.drawRoundRect(RectF(s - dp(ctx, 2f), dp(ctx, 4f), w.toFloat(), h - dp(ctx, 4f)), dp(ctx, 6f), dp(ctx, 6f), p)
    c.drawText(rotulo, s + dp(ctx, 6f), h / 2f + txt.textSize / 3f, txt)
    // quadrado na cor do nível com borda branca
    p.color = android.graphics.Color.WHITE
    c.drawRoundRect(RectF(0f, 0f, s, s), dp(ctx, 8f), dp(ctx, 8f), p)
    p.color = e.fill.toArgb()
    val b = dp(ctx, 2f)
    c.drawRoundRect(RectF(b, b, s - b, s - b), dp(ctx, 7f), dp(ctx, 7f), p)
    // símbolo: ✓, ! ou !! conforme o nível (cor + ícone + texto)
    val sym = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE; textSize = dp(ctx, 14f); typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }
    c.drawText(when (n) { Nivel.NORMAL -> "✓"; Nivel.ATENCAO -> "!"; Nivel.CRITICO -> "!!" }, s / 2f, s / 2f + sym.textSize / 3f, sym)
    return bmp
}

/** Pino da origem: círculo azul-escuro com ponto branco e etiqueta. */
internal fun pinOrigem(ctx: Context, rotulo: String): Bitmap {
    val s = dp(ctx, 22f)
    val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = dp(ctx, 11f); typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); color = Tm.Ink2.toArgb() }
    val tw = txt.measureText(rotulo) + dp(ctx, 12f)
    val w = (s + dp(ctx, 4f) + tw).toInt(); val h = s.toInt() + 2
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.color = android.graphics.Color.argb(235, 255, 255, 255)
    c.drawRoundRect(RectF(s - dp(ctx, 2f), dp(ctx, 3f), w.toFloat(), h - dp(ctx, 3f)), dp(ctx, 6f), dp(ctx, 6f), p)
    c.drawText(rotulo, s + dp(ctx, 6f), h / 2f + txt.textSize / 3f, txt)
    p.color = android.graphics.Color.WHITE; c.drawCircle(s / 2f, s / 2f, s / 2f, p)
    p.color = Tm.Ink2.toArgb(); c.drawCircle(s / 2f, s / 2f, s / 2f - dp(ctx, 2f), p)
    p.color = android.graphics.Color.WHITE; c.drawCircle(s / 2f, s / 2f, dp(ctx, 4f), p)
    return bmp
}

internal fun pinCaminhao(ctx: Context, atrasado: Boolean, selecionado: Boolean): Bitmap {
    val r = dp(ctx, if (selecionado) 19f else 15f)
    val halo = dp(ctx, if (selecionado) 7f else if (atrasado) 4f else 2f)
    val size = ((r + halo) * 2 + dp(ctx, 8f)).toInt()
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp); val cx = size / 2f; val cy = size / 2f
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    if (selecionado) { p.color = android.graphics.Color.argb(80, 249, 115, 22); c.drawCircle(cx, cy, r + halo, p) }
    if (atrasado) { p.color = Tm.CriticoFill.toArgb(); c.drawCircle(cx, cy, r + dp(ctx, 4f), p) }
    p.color = android.graphics.Color.WHITE; c.drawCircle(cx, cy, r + dp(ctx, 2f), p)
    p.color = Tm.RotaFill.toArgb(); c.drawCircle(cx, cy, r, p)
    // caminhão simplificado
    val u = r / 10f
    p.color = android.graphics.Color.WHITE
    c.drawRoundRect(RectF(cx - 6 * u, cy - 4 * u, cx + 1.5f * u, cy + 2.5f * u), u, u, p)
    c.drawRoundRect(RectF(cx + 1.8f * u, cy - 1.5f * u, cx + 6 * u, cy + 2.5f * u), u, u, p)
    c.drawCircle(cx - 3.5f * u, cy + 3.8f * u, 1.6f * u, p)
    c.drawCircle(cx + 3.5f * u, cy + 3.8f * u, 1.6f * u, p)
    if (atrasado) {
        val bx = cx + r * 0.75f; val by = cy - r * 0.75f
        p.color = android.graphics.Color.WHITE; c.drawCircle(bx, by, dp(ctx, 8f), p)
        p.color = Tm.CriticoFill.toArgb(); c.drawCircle(bx, by, dp(ctx, 6.5f), p)
        val t = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE; textSize = dp(ctx, 10f); typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }
        c.drawText("!", bx, by + t.textSize / 3f, t)
    }
    return bmp
}

internal fun temInternet(ctx: Context): Boolean {
    val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
    val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}
