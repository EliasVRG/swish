package com.elias.swish.detection

/**
 * Qual modelo usar e como ler as classes dele.
 *
 * @param assetName arquivo .tflite em app/src/main/assets.
 * @param classes índice da classe na saída do modelo → o que ela significa para o app.
 *   Classes fora do mapa são ignoradas.
 * @param minScore confiança mínima para aceitar uma detecção.
 */
data class DetectorConfig(
    val assetName: String,
    val classes: Map<Int, DetectedClass>,
    val minScore: Float = 0.3f,
    val iouThreshold: Float = 0.5f,
) {
    companion object {
        /**
         * YOLO11n pré-treinado no COCO, exportado com tools/export_model.py.
         * Das 80 classes do COCO, só interessa a 32, "sports ball". Ele não conhece
         * aro nem tabela: o aro é marcado à mão na tela de preparo.
         */
        val COCO_PRETRAINED = DetectorConfig(
            assetName = "detector.tflite",
            classes = mapOf(32 to DetectedClass.BALL),
            minScore = 0.25f,
        )

        // Quando o modelo próprio (bola, aro, tabela) estiver treinado, entra algo como:
        // val SWISH = DetectorConfig("swish.tflite", mapOf(0 to BALL, 1 to HOOP, 2 to BACKBOARD))
    }
}
