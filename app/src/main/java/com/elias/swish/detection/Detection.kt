package com.elias.swish.detection

/** O que o app sabe reconhecer. O modelo pronto do COCO só traz BALL; os outros vêm com o modelo próprio. */
enum class DetectedClass { BALL, HOOP, BACKBOARD }

data class Detection(val box: Box, val cls: DetectedClass, val score: Float)

/**
 * Resultado de um quadro da câmera.
 *
 * @param timestampMs hora do quadro no relógio do sensor, só serve para medir intervalos.
 * @param imageWidth largura da imagem em pé, em pixels (dá a proporção para desenhar na tela).
 * @param roi região que foi entregue ao modelo, ou null se foi a imagem inteira.
 * @param fps quadros analisados por segundo, média móvel.
 */
data class FrameResult(
    val timestampMs: Long,
    val imageWidth: Int,
    val imageHeight: Int,
    val detections: List<Detection>,
    val roi: Box? = null,
    val fps: Float = 0f,
) {
    fun best(cls: DetectedClass): Detection? =
        detections.filter { it.cls == cls }.maxByOrNull { it.score }
}

/**
 * Supressão de não-máximos: o modelo costuma achar o mesmo objeto várias vezes com caixas
 * quase iguais. Fica a de maior confiança e saem as que se sobrepõem a ela (da mesma classe).
 */
fun nonMaxSuppression(detections: List<Detection>, iouThreshold: Float, maxResults: Int = 20): List<Detection> {
    val kept = ArrayList<Detection>()
    for (d in detections.sortedByDescending { it.score }) {
        if (kept.none { it.cls == d.cls && it.box.iou(d.box) > iouThreshold }) kept += d
        if (kept.size == maxResults) break
    }
    return kept
}
