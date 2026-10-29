package com.elias.swish.detection

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy

/**
 * Recebe os quadros do CameraX (numa thread própria) e entrega um [FrameResult] por quadro.
 *
 * Sem modelo carregado, só informa o tamanho da imagem, que a tela usa para desenhar
 * e para marcar o aro. Com modelo, roda a detecção na região que [roi] devolver.
 */
class FrameAnalyzer(
    private val detector: () -> ObjectDetector?,
    private val roi: (imageWidth: Int, imageHeight: Int) -> Box?,
    private val onFrame: (FrameResult) -> Unit,
) : ImageAnalysis.Analyzer {

    override fun analyze(image: ImageProxy) {
        image.use {
            val rotation = it.imageInfo.rotationDegrees
            val width = if (rotation % 180 == 0) it.width else it.height
            val height = if (rotation % 180 == 0) it.height else it.width
            val det = detector()
            val region = if (det != null) roi(width, height) else null
            val detections = det?.detect(it.toBitmap(), rotation, region) ?: emptyList()
            onFrame(FrameResult(it.imageInfo.timestamp / 1_000_000, width, height, detections, region))
        }
    }
}
