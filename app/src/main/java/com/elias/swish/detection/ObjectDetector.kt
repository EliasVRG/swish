package com.elias.swish.detection

import android.graphics.Bitmap

/** Qualquer coisa que encontre objetos num quadro. Hoje só existe o YoloDetector. */
interface ObjectDetector : AutoCloseable {
    /**
     * @param frame quadro como veio do sensor (normalmente deitado).
     * @param rotationDegrees quanto girar o quadro para ficar em pé.
     * @param roi região a analisar, em coordenadas da imagem em pé; null = imagem inteira.
     * @return detecções em coordenadas normalizadas da imagem em pé inteira.
     */
    fun detect(frame: Bitmap, rotationDegrees: Int, roi: Box?): List<Detection>
}
