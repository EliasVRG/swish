package com.elias.swish.detection

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.util.Log
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Roda um modelo YOLO exportado para LiteRT (.tflite) num quadro da câmera.
 *
 * Passos: gira o quadro para ficar em pé, recorta a região pedida, encaixa num quadrado
 * do tamanho de entrada do modelo (letterbox: escala sem distorcer e completa com cinza),
 * roda o modelo e converte as caixas de volta para coordenadas da imagem inteira.
 *
 * Aceita modelo float32 ou quantizado (int8/uint8), e a saída em [1, 4+classes, caixas]
 * (padrão do Ultralytics) ou transposta. Não é thread-safe: use sempre da mesma thread.
 */
class YoloDetector private constructor(
    private val interpreter: Interpreter,
    private val config: DetectorConfig,
) : ObjectDetector {

    private val inputTensor = interpreter.getInputTensor(0)
    private val outputTensor = interpreter.getOutputTensor(0)
    private val size = inputTensor.shape()[1] // entrada [1, altura, largura, 3], quadrada
    private val inputType = inputTensor.dataType()
    private val outputType = outputTensor.dataType()
    private val inputScale = inputTensor.quantizationParams().scale
    private val inputZero = inputTensor.quantizationParams().zeroPoint
    private val outputScale = outputTensor.quantizationParams().scale
    private val outputZero = outputTensor.quantizationParams().zeroPoint

    private val outShape = outputTensor.shape()
    private val channelsFirst = outShape[1] < outShape[2]
    private val channels = if (channelsFirst) outShape[1] else outShape[2]
    private val boxes = if (channelsFirst) outShape[2] else outShape[1]

    private val classIndices = config.classes.keys.toIntArray()
    private val classValues = config.classes.values.toTypedArray()

    // Buffers reaproveitados entre quadros para não gerar lixo de memória a cada análise.
    private val inputBuffer = ByteBuffer.allocateDirect(size * size * 3 * inputType.byteSize()).order(ByteOrder.nativeOrder())
    private val outputBuffer = ByteBuffer.allocateDirect(channels * boxes * outputType.byteSize()).order(ByteOrder.nativeOrder())
    private val output = FloatArray(channels * boxes)
    private val pixels = IntArray(size * size)
    private val letterbox = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    private val canvas = Canvas(letterbox)
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val matrix = Matrix()

    override fun detect(frame: Bitmap, rotationDegrees: Int, roi: Box?): List<Detection> {
        val sideways = rotationDegrees % 180 != 0
        val imageW = if (sideways) frame.height else frame.width
        val imageH = if (sideways) frame.width else frame.height
        val region = roi ?: Box(0f, 0f, 1f, 1f)
        val rx = region.left * imageW
        val ry = region.top * imageH
        val rw = region.width * imageW
        val rh = region.height * imageH
        val scale = min(size / rw, size / rh)
        val offX = (size - rw * scale) / 2f
        val offY = (size - rh * scale) / 2f

        // Uma matriz só faz: girar para ficar em pé → recortar a região → escalar → centralizar.
        matrix.reset()
        matrix.postRotate(rotationDegrees.toFloat())
        when (rotationDegrees) {
            90 -> matrix.postTranslate(frame.height.toFloat(), 0f)
            180 -> matrix.postTranslate(frame.width.toFloat(), frame.height.toFloat())
            270 -> matrix.postTranslate(0f, frame.width.toFloat())
        }
        matrix.postTranslate(-rx, -ry)
        matrix.postScale(scale, scale)
        matrix.postTranslate(offX, offY)

        canvas.drawColor(PAD_COLOR)
        canvas.save()
        canvas.clipRect(offX, offY, offX + rw * scale, offY + rh * scale)
        canvas.drawBitmap(frame, matrix, paint)
        canvas.restore()

        fillInput()
        outputBuffer.rewind()
        interpreter.run(inputBuffer, outputBuffer)
        readOutput()

        val found = ArrayList<Detection>()
        for (i in 0 until boxes) {
            var bestScore = config.minScore
            var bestClass: DetectedClass? = null
            for (k in classIndices.indices) {
                val s = value(4 + classIndices[k], i)
                if (s > bestScore) {
                    bestScore = s
                    bestClass = classValues[k]
                }
            }
            if (bestClass == null) continue

            var cx = value(0, i)
            var cy = value(1, i)
            var w = value(2, i)
            var h = value(3, i)
            // O export TFLite do Ultralytics devolve as caixas em 0..1; outros, em pixels da entrada.
            if (cx <= 1.5f && cy <= 1.5f && w <= 1.5f && h <= 1.5f) {
                cx *= size; cy *= size; w *= size; h *= size
            }
            // Entrada do modelo → imagem em pé inteira, normalizada.
            fun toX(x: Float) = ((x - offX) / scale + rx) / imageW
            fun toY(y: Float) = ((y - offY) / scale + ry) / imageH
            val box = Box(toX(cx - w / 2), toY(cy - h / 2), toX(cx + w / 2), toY(cy + h / 2))
            found += Detection(box, bestClass, bestScore)
        }
        return nonMaxSuppression(found, config.iouThreshold)
    }

    private fun fillInput() {
        letterbox.getPixels(pixels, 0, size, 0, 0, size, size)
        inputBuffer.rewind()
        for (p in pixels) {
            putChannel(p shr 16 and 0xFF) // R
            putChannel(p shr 8 and 0xFF) // G
            putChannel(p and 0xFF) // B
        }
        inputBuffer.rewind()
    }

    private fun putChannel(v: Int) {
        val f = v / 255f
        when (inputType) {
            DataType.FLOAT32 -> inputBuffer.putFloat(f)
            DataType.UINT8 -> inputBuffer.put(quantize(f, v).coerceIn(0, 255).toByte())
            DataType.INT8 -> inputBuffer.put(quantize(f, v).coerceIn(-128, 127).toByte())
            else -> error("Tipo de entrada não suportado: $inputType")
        }
    }

    private fun quantize(f: Float, raw: Int): Int =
        if (inputScale == 0f) raw else (f / inputScale + inputZero).roundToInt()

    private fun readOutput() {
        outputBuffer.rewind()
        when (outputType) {
            DataType.FLOAT32 -> outputBuffer.asFloatBuffer().get(output)
            DataType.INT8 -> for (i in output.indices) output[i] = (outputBuffer.get(i) - outputZero) * outputScale
            DataType.UINT8 -> for (i in output.indices) output[i] = ((outputBuffer.get(i).toInt() and 0xFF) - outputZero) * outputScale
            else -> error("Tipo de saída não suportado: $outputType")
        }
    }

    private fun value(channel: Int, box: Int): Float =
        if (channelsFirst) output[channel * boxes + box] else output[box * channels + channel]

    override fun close() = interpreter.close()

    companion object {
        private const val TAG = "YoloDetector"
        private val PAD_COLOR = Color.rgb(114, 114, 114) // cinza usado no treino do YOLO

        /** Carrega o modelo dos assets. Devolve null se o arquivo não existir. */
        fun create(context: Context, config: DetectorConfig): YoloDetector? = try {
            val options = Interpreter.Options().setNumThreads(4)
            YoloDetector(Interpreter(loadModel(context, config.assetName), options), config)
        } catch (e: IOException) {
            Log.w(TAG, "Modelo ${config.assetName} não encontrado em assets", e)
            null
        }

        private fun loadModel(context: Context, name: String): MappedByteBuffer =
            context.assets.openFd(name).use { fd ->
                FileInputStream(fd.fileDescriptor).channel.use {
                    it.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
                }
            }
    }
}
