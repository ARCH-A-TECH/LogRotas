package com.logrota.app.ui.screens.demo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logrota.app.ui.components.AvisoInfo
import com.logrota.app.ui.components.PrimaryButton
import com.logrota.app.ui.components.SecondaryButton
import com.logrota.app.ui.components.TmCard
import com.logrota.app.ui.navigation.TelaCtx
import com.logrota.app.ui.theme.Tm

/** Tela escondida (5 toques no logotipo, só em debug) para popular/restaurar os dados de demonstração. */
@Composable
fun PopularDadosScreen(ctx: TelaCtx) {
    val ocupado by ctx.vm.ocupado.collectAsStateWithLifecycle()
    val log = remember { mutableStateListOf<String>() }
    var resultado by remember { mutableStateOf<String?>(null) }

    fun rodar(demo: Boolean) {
        log.clear(); resultado = null
        ctx.vm.popularDados(demo, { log += it }) { r ->
            resultado = r.fold({ "Dados prontos. Volte e entre com qualquer usuário (senha 123456)." }, { "Erro: ${it.message}" })
        }
    }

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Popular dados de demonstração", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("Cria no Firebase (Auth + Firestore) os 8 usuários, 4 armazéns, 5 veículos, 10 entregas, ocorrências, alertas e regras da demonstração. Se os dados já existirem, eles são apagados e recriados.",
            color = Tm.Muted)
        if (!ctx.vm.firebaseDisponivel) AvisoInfo("Este APK foi gerado sem o google-services.json. Só é possível restaurar o Modo demonstração.")
        PrimaryButton("Popular / restaurar no Firebase", { rodar(false) }, Modifier.fillMaxWidth(), Icons.Outlined.CloudUpload,
            enabled = ctx.vm.firebaseDisponivel && !ocupado)
        SecondaryButton("Restaurar Modo demonstração", { rodar(true) }, Modifier.fillMaxWidth(), Icons.Outlined.Restore)
        if (ocupado) CircularProgressIndicator(color = Tm.Brand)
        if (log.isNotEmpty()) TmCard { log.forEach { Text("• $it", fontSize = 13.sp, color = Tm.Ink2) } }
        resultado?.let { AvisoInfo(it) }
        SecondaryButton("Voltar ao login", { ctx.voltar() }, Modifier.fillMaxWidth(), Icons.AutoMirrored.Filled.ArrowBack, cor = Tm.Ink2)
    }
}
