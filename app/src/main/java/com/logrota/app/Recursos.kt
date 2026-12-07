package com.logrota.app

/**
 * O que cada versão do app oferece.
 * Gratuito: entregas, mapa, ocorrências, usuários e relatórios de entregas.
 * Pro: tudo do gratuito + módulo de almoxarifado (lotação dos armazéns, entrada e saída de produtos,
 * alertas de lotação com push e regras de alerta).
 */
object Recursos {
    val almoxarifado: Boolean = BuildConfig.MODULO_ALMOXARIFADO
    val nomeApp: String get() = if (almoxarifado) "Log Rota Pro" else "Log Rota"
}
