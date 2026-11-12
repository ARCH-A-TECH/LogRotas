package com.logrota.app.data

/**
 * Cidades disponíveis como origem da coleta (coordenadas aproximadas, usadas só para desenhar a rota simulada no mapa).
 * Para atender outras regiões, basta acrescentar cidades aqui.
 */
data class Cidade(val nome: String, val uf: String, val lat: Double, val lng: Double) {
    val rotulo: String get() = "$nome – $uf"
}

object Locais {
    val cidades = listOf(
        Cidade("Araguaína", "TO", -7.1911, -48.2072),
        Cidade("Aragominas", "TO", -7.1600, -48.5300),
        Cidade("Augustinópolis", "TO", -5.4680, -47.8860),
        Cidade("Babaçulândia", "TO", -7.2050, -47.7600),
        Cidade("Carmolândia", "TO", -7.0330, -48.3970),
        Cidade("Colinas do Tocantins", "TO", -8.0592, -48.4750),
        Cidade("Darcinópolis", "TO", -6.7150, -47.7590),
        Cidade("Filadélfia", "TO", -7.3350, -47.4950),
        Cidade("Guaraí", "TO", -8.8342, -48.5114),
        Cidade("Gurupi", "TO", -11.7290, -49.0680),
        Cidade("Miracema do Tocantins", "TO", -9.5640, -48.3930),
        Cidade("Muricilândia", "TO", -7.1470, -48.6090),
        Cidade("Nova Olinda", "TO", -7.6330, -48.4250),
        Cidade("Palmas", "TO", -10.1840, -48.3336),
        Cidade("Paraíso do Tocantins", "TO", -10.1750, -48.8820),
        Cidade("Porto Nacional", "TO", -10.7080, -48.4170),
        Cidade("Santa Fé do Araguaia", "TO", -7.1580, -48.7160),
        Cidade("Tocantinópolis", "TO", -6.3240, -47.4220),
        Cidade("Wanderlândia", "TO", -6.8500, -47.9600),
        Cidade("Xambioá", "TO", -6.4110, -48.5360),
        Cidade("Imperatriz", "MA", -5.5260, -47.4910),
        Cidade("Marabá", "PA", -5.3690, -49.1170),
    )
}
