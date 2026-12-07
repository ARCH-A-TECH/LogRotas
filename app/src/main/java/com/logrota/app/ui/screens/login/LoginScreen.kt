package com.logrota.app.ui.screens.login

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AssignmentInd
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logrota.app.BuildConfig
import com.logrota.app.data.SeedData
import com.logrota.app.ui.components.LogoMark
import com.logrota.app.ui.components.PrimaryButton
import com.logrota.app.ui.navigation.Rotas
import com.logrota.app.ui.navigation.TelaCtx
import com.logrota.app.ui.theme.Tm

@Composable
fun LoginScreen(ctx: TelaCtx) {
    val vm = ctx.vm
    val ocupado by vm.ocupado.collectAsStateWithLifecycle()
    val motivoSaida by vm.motivoSaida.collectAsStateWithLifecycle()
    var usuario by rememberSaveable { mutableStateOf("") }
    var senha by rememberSaveable { mutableStateOf("") }
    var verSenha by rememberSaveable { mutableStateOf(false) }
    var erro by rememberSaveable { mutableStateOf<String?>(null) }
    var demo by rememberSaveable { mutableStateOf(!vm.firebaseDisponivel) }
    var toquesLogo by rememberSaveable { mutableIntStateOf(0) }
    val foco = LocalFocusManager.current

    val erroVisivel = erro ?: motivoSaida
    fun entrar(u: String = usuario, s: String = senha) {
        foco.clearFocus()
        if (u.isBlank() || s.isBlank()) { erro = "Informe usuário e senha."; return }
        erro = null
        vm.entrar(u, s, demo) { erro = it }
    }

    Scaffold(containerColor = Tm.Background, snackbarHost = { SnackbarHost(ctx.snackbar) }) { pad ->
        Box(Modifier.fillMaxSize().padding(pad).statusBarsPadding().navigationBarsPadding().imePadding(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 480.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Logotipo (5 toques abrem "Popular dados" no build debug)
                Row(
                    Modifier.fillMaxWidth().padding(top = 16.dp).clickable(interactionSource = null, indication = null) {
                        if (BuildConfig.DEBUG && ++toquesLogo >= 5) { toquesLogo = 0; ctx.ir(Rotas.DEMO) }
                    },
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    LogoMark(48.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(buildAnnotatedString {
                        withStyle(SpanStyle(color = Tm.Brand)) { append("Log") }
                        withStyle(SpanStyle(color = Color(0xFF0284C7))) { append(" Rota") }
                    }, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp)
                    if (com.logrota.app.Recursos.almoxarifado) {
                        Spacer(Modifier.width(8.dp))
                        Text("PRO", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(Tm.LogoGradient).padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
                Text(if (com.logrota.app.Recursos.almoxarifado) "Gestão de entregas e estoque em tempo real" else "Gestão de entregas em tempo real", color = Tm.Muted, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 14.dp))

                Text("Usuário", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Tm.Ink2)
                Campo(usuario, { usuario = it; erro = null }, "Digite seu usuário", Icons.Outlined.Person, erroVisivel != null,
                    KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next))
                Spacer(Modifier.height(4.dp))
                Text("Senha", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Tm.Ink2)
                Campo(senha, { senha = it; erro = null }, "Digite sua senha", Icons.Outlined.Lock, erroVisivel != null,
                    KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    KeyboardActions(onDone = { entrar() }),
                    if (verSenha) VisualTransformation.None else PasswordVisualTransformation(),
                    trailing = {
                        IconButton(onClick = { verSenha = !verSenha }) {
                            Icon(if (verSenha) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                if (verSenha) "Ocultar senha" else "Mostrar senha", tint = Tm.Ink2)
                        }
                    })

                if (erroVisivel != null) {
                    val desativado = erroVisivel.startsWith("Usuário desativado")
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(12.dp)).background(Tm.CriticoBg).padding(10.dp)) {
                        Icon(if (desativado) Icons.Outlined.PersonOff else Icons.Outlined.ErrorOutline, null, tint = Tm.CriticoFg, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(erroVisivel, color = Tm.CriticoFg, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }

                Spacer(Modifier.height(10.dp))
                if (ocupado) {
                    Box(Modifier.fillMaxWidth().heightIn(min = 52.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Tm.Brand) }
                } else {
                    PrimaryButton("Entrar", { entrar() }, Modifier.fillMaxWidth(), Icons.AutoMirrored.Filled.ArrowForward)
                }

                // Modo demonstração
                Row(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(12.dp)).background(Color.White)
                    .border(1.dp, Tm.Line, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Modo demonstração (offline)", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(if (vm.firebaseDisponivel) "Usa dados locais, sem internet" else "Firebase não configurado neste APK",
                            fontSize = 12.sp, color = Tm.Muted)
                    }
                    Switch(demo, { demo = it }, enabled = vm.firebaseDisponivel,
                        colors = SwitchDefaults.colors(checkedTrackColor = Tm.Brand))
                }

                Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    HorizontalDivider(Modifier.weight(1f), color = Tm.Line)
                    Text("  Atalhos de demonstração  ", fontSize = 12.sp, color = Tm.Muted, fontWeight = FontWeight.SemiBold)
                    HorizontalDivider(Modifier.weight(1f), color = Tm.Line)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Atalho("Motorista", Icons.Outlined.LocalShipping, Tm.AvatarMotorista, Modifier.weight(1f)) { entrar("joao.silva", SeedData.SENHA_PADRAO) }
                    Atalho("Supervisor", Icons.Outlined.AssignmentInd, Tm.Brand, Modifier.weight(1f)) { entrar("ana.costa", SeedData.SENHA_PADRAO) }
                    Atalho("Gerente", Icons.Outlined.WorkOutline, Tm.AvatarGerente, Modifier.weight(1f)) { entrar("roberto.mendes", SeedData.SENHA_PADRAO) }
                }
            }
        }
    }
}

@Composable
private fun Campo(
    valor: String, onValor: (String) -> Unit, placeholder: String, icon: ImageVector, erro: Boolean,
    teclado: KeyboardOptions, acoes: KeyboardActions = KeyboardActions.Default,
    transf: VisualTransformation = VisualTransformation.None, trailing: (@Composable () -> Unit)? = null,
) {
    OutlinedTextField(
        valor, onValor, Modifier.fillMaxWidth(), singleLine = true,
        placeholder = { Text(placeholder, color = Tm.Subtle) },
        leadingIcon = { Icon(icon, null, tint = Tm.Muted) }, trailingIcon = trailing,
        isError = erro, keyboardOptions = teclado, keyboardActions = acoes, visualTransformation = transf,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = Tm.InputBorder, focusedBorderColor = Tm.Brand, unfocusedContainerColor = Color.White,
            focusedContainerColor = Color.White, errorContainerColor = Color.White,
        ),
    )
}

@Composable
private fun Atalho(perfil: String, icon: ImageVector, cor: Color, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.heightIn(min = 84.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).border(1.dp, Tm.Line, RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick).padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, null, tint = cor, modifier = Modifier.size(24.dp))
        Text("Entrar como", fontSize = 12.sp, color = Tm.Muted, textAlign = TextAlign.Center)
        Text(perfil, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}
