package com.elias.swish.training

/**
 * Parâmetros da regra de contagem. As medidas são em "larguras de aro", então valem
 * para qualquer distância da câmera. Os valores são um ponto de partida: vão ser
 * ajustados com o vídeo de referência.
 */
data class TrackerConfig(
    /** Zona de arremesso: até quantas larguras de aro para cada lado do centro do aro. */
    val zoneHalfWidth: Float = 3f,
    /** Zona de arremesso: até quantas larguras de aro acima do aro. */
    val zoneHeight: Float = 6f,
    /**
     * Bola mais larga que isso (em larguras de aro) está perto da câmera, não da cesta.
     * Uma bola (24 cm) na altura da cesta tem uns 0,53 aro (45 cm).
     */
    val maxBallToRim: Float = 0.9f,
    /** Folga em cada lateral do aro ao decidir se a bola passou por dentro. */
    val rimMargin: Float = 0.1f,
    /** Bola some acima do aro por esse tempo: decide o arremesso com o que viu por último. */
    val lostTimeoutMs: Long = 1_200,
    /** Depois de contar, ignora a bola por esse tempo (rebote, bola quicando embaixo da cesta). */
    val cooldownMs: Long = 1_000,
)
