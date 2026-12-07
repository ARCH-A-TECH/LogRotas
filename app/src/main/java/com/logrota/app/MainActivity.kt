package com.logrota.app

import android.Manifest
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.logrota.app.data.push.Notificacoes
import com.logrota.app.ui.components.LocalTelaLarga
import com.logrota.app.ui.navigation.LogRotaNavHost
import com.logrota.app.ui.theme.LogRotaTheme

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels()
    private val pedirNotificacao = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Retrato travado em celulares; tablets (≥ 600 dp) podem girar.
        if (resources.configuration.smallestScreenWidthDp < 600) requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT

        if (Build.VERSION.SDK_INT >= 33) pedirNotificacao.launch(Manifest.permission.POST_NOTIFICATIONS)
        tratarIntent(intent)

        setContent {
            val tamanho = calculateWindowSizeClass(this)
            val snackbar = remember { SnackbarHostState() }
            LogRotaTheme {
                CompositionLocalProvider(LocalTelaLarga provides (tamanho.widthSizeClass != WindowWidthSizeClass.Compact)) {
                    LogRotaNavHost(vm, snackbar)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        tratarIntent(intent)
    }

    private fun tratarIntent(i: Intent?) {
        when (i?.getStringExtra(Notificacoes.EXTRA_ABRIR)) {
            Notificacoes.ABRIR_ALERTAS -> if (Recursos.almoxarifado) vm.abrirTela.value = "sup/estoque?aba=1"
            Notificacoes.ABRIR_OCORRENCIAS -> vm.abrirTela.value = "sup/ocorrencias"
        }
    }
}
