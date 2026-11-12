package com.logrota.app

import android.app.Application
import android.content.Context
import com.google.firebase.FirebaseApp
import com.logrota.app.data.FakeRepository
import com.logrota.app.data.FirestoreRepository
import com.logrota.app.data.LogRotaRepository
import com.logrota.app.data.push.Notificacoes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.osmdroid.config.Configuration

class LogRotaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // Firebase só é inicializado se o google-services.json foi incluído no build.
        val firebaseOk = BuildConfig.FIREBASE_CONFIGURADO && runCatching { FirebaseApp.initializeApp(this) != null }.getOrDefault(false)
        Configuration.getInstance().apply {
            userAgentValue = BuildConfig.APPLICATION_ID
            load(this@LogRotaApp, getSharedPreferences("osmdroid", MODE_PRIVATE))
        }
        Notificacoes.criarCanal(this)
        container = AppContainer(this, firebaseOk)
    }
}

/** Injeção de dependência manual. Troca entre Firebase e Modo demonstração. */
class AppContainer(private val context: Context, val firebaseDisponivel: Boolean) {
    private val fake by lazy { FakeRepository() }
    private val firestore by lazy { FirestoreRepository(context) }

    private val _repo = MutableStateFlow<LogRotaRepository>(if (firebaseDisponivel) firestore else fake)
    val repo: StateFlow<LogRotaRepository> = _repo.asStateFlow()

    fun usarModoDemo(demo: Boolean) {
        _repo.value = if (demo || !firebaseDisponivel) fake else firestore
    }
}

val Context.container: AppContainer get() = (applicationContext as LogRotaApp).container
