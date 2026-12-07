package com.logrota.app.data.push

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.logrota.app.BuildConfig
import com.logrota.app.MainActivity
import com.logrota.app.R
import com.logrota.app.data.Alerta
import com.logrota.app.data.Perfil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object Notificacoes {
    const val CANAL = "alertas_estoque"
    const val EXTRA_ABRIR = "abrir"
    const val ABRIR_ALERTAS = "alertas"
    const val ABRIR_OCORRENCIAS = "ocorrencias"

    fun criarCanal(ctx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(CANAL, ctx.getString(R.string.canal_alertas), NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Ocorrências reportadas pelos motoristas e alertas de lotação dos armazéns"
            }
            ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
        }
    }

    fun mostrar(ctx: Context, titulo: String, texto: String, abrir: String = ABRIR_ALERTAS) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val intent = Intent(ctx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_ABRIR, abrir)
        }
        val pi = PendingIntent.getActivity(ctx, if (abrir == ABRIR_OCORRENCIAS) 2 else 1, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(ctx, CANAL)
            .setSmallIcon(R.drawable.ic_stat_logrota)
            .setColor(0xFF6D28D9.toInt())
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        NotificationManagerCompat.from(ctx).notify((System.currentTimeMillis() % 100000).toInt(), n)
    }

    fun textoAlerta(armazemNome: String, pct: Int) =
        "$armazemNome em nível crítico" to "Ocupação $pct%. Redirecione as cargas."

    fun textoOcorrencia(tipo: String, motorista: String, numero: String, obs: String, temFoto: Boolean) =
        "Nova ocorrência: $tipo" to listOf("$motorista · Entrega #$numero", obs.takeIf { it.isNotBlank() }?.let { "“$it”" }, if (temFoto) "📷 com foto" else null)
            .filterNotNull().joinToString(" · ")
}

/** Supervisor e gerente assinam o tópico do próprio perfil; motorista não assina nada. */
object TopicManager {
    private fun topico(p: Perfil) = when (p) {
        Perfil.SUPERVISOR -> "alertas-supervisor"
        Perfil.GERENTE -> "alertas-gerente"
        Perfil.MOTORISTA -> null
    }

    fun assinar(p: Perfil) {
        val t = topico(p) ?: return
        runCatching { FirebaseMessaging.getInstance().subscribeToTopic(t) }
    }

    fun cancelar(p: Perfil) {
        val t = topico(p) ?: return
        runCatching { FirebaseMessaging.getInstance().unsubscribeFromTopic(t) }
    }

    suspend fun salvarToken(db: FirebaseFirestore, uid: String) {
        runCatching {
            val token = FirebaseMessaging.getInstance().token.await()
            db.collection("usuarios").document(uid).update("fcmToken", token).await()
        }
    }
}

/** Chama o relay no Cloudflare Workers, que envia o push pela FCM HTTP v1 API. */
object PushRelayClient {
    /** Ocorrência nova: o relay lê a ocorrência no Firestore e avisa supervisor e gerente (conforme as Regras de alerta). */
    suspend fun notificarOcorrencia(auth: FirebaseAuth, ocorrenciaId: String) = withContext(Dispatchers.IO) {
        post(auth, "/notify-ocorrencia", JSONObject().put("ocorrenciaId", ocorrenciaId).toString())
    }

    private suspend fun post(auth: FirebaseAuth, caminho: String, body: String) {
        val url = BuildConfig.PUSH_RELAY_URL
        if (url.isBlank()) { Log.w("LogRota", "PUSH_RELAY_URL vazio: push não enviado."); return }
        runCatching {
            val token = auth.currentUser?.getIdToken(false)?.await()?.token ?: return@runCatching
            val con = (URL(url.trimEnd('/') + caminho).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"; doOutput = true; connectTimeout = 8000; readTimeout = 8000
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Authorization", "Bearer $token")
            }
            con.outputStream.use { it.write(body.toByteArray()) }
            Log.i("LogRota", "Relay $caminho respondeu ${con.responseCode}")
            con.disconnect()
        }.onFailure { Log.w("LogRota", "Relay fora do ar; o registro continua no app.", it) }
    }

    suspend fun notificar(auth: FirebaseAuth, alerta: Alerta, armazemNome: String) = withContext(Dispatchers.IO) {
        val url = BuildConfig.PUSH_RELAY_URL
        if (url.isBlank()) { Log.w("LogRota", "PUSH_RELAY_URL vazio: push não enviado (o alerta ficou gravado)."); return@withContext }
        runCatching {
            val token = auth.currentUser?.getIdToken(false)?.await()?.token ?: return@runCatching
            val con = (URL(url.trimEnd('/') + "/notify").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"; doOutput = true; connectTimeout = 8000; readTimeout = 8000
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Authorization", "Bearer $token")
            }
            val body = JSONObject().put("armazemId", alerta.armazemId).put("armazemNome", armazemNome)
                .put("percentual", alerta.percentual).put("alertaId", alerta.id).toString()
            con.outputStream.use { it.write(body.toByteArray()) }
            Log.i("LogRota", "Relay respondeu ${con.responseCode}")
            con.disconnect()
        }.onFailure { Log.w("LogRota", "Relay fora do ar; o alerta continua na central.", it) }
    }
}

class LogRotaMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        FirebaseFirestore.getInstance().collection("usuarios").document(uid).update("fcmToken", token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val d = message.data
        if (d["tipo"] == "ocorrencia") {
            val (t, x) = Notificacoes.textoOcorrencia(d["tipoOcorrencia"] ?: "Ocorrência", d["motorista"] ?: "Motorista",
                d["numeroEntrega"] ?: "", d["observacao"] ?: "", d["temFoto"] == "true")
            Notificacoes.mostrar(this, t, x, Notificacoes.ABRIR_OCORRENCIAS)
            return
        }
        // Alerta de lotação: só existe no Log Rota Pro
        if (!com.logrota.app.Recursos.almoxarifado) return
        val nome = d["armazemNome"] ?: message.notification?.title ?: "Armazém"
        val pct = d["percentual"]?.toIntOrNull()
        val (titulo, texto) = if (pct != null) Notificacoes.textoAlerta(nome, pct)
        else (message.notification?.title ?: "Log Rota") to (message.notification?.body ?: "")
        Notificacoes.mostrar(this, titulo, texto)
    }
}
