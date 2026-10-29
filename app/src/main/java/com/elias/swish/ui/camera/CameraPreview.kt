package com.elias.swish.ui.camera

import android.util.Log
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.UseCase
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.Recorder
import androidx.camera.video.VideoCapture
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.concurrent.Executors

private const val TAG = "CameraPreview"

/**
 * Imagem ao vivo da câmera traseira, com dois extras opcionais:
 * - [analyzer]: recebe os quadros para a detecção (numa thread própria);
 * - [videoCapture]: permite gravar o treino em vídeo.
 *
 * O CameraX ainda não tem um componente Compose estável, então o PreviewView (uma View
 * clássica do Android) entra na tela pelo AndroidView. A câmera liga quando este
 * composable aparece e desliga quando ele sai da tela. [onBound] avisa quando a câmera
 * ficou pronta (só a partir daí dá para começar a gravar o vídeo).
 */
@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    analyzer: ImageAnalysis.Analyzer? = null,
    videoCapture: VideoCapture<Recorder>? = null,
    onBound: () -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnBound by rememberUpdatedState(onBound)
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            // TextureView: se comporta melhor com os elementos do Compose desenhados por cima.
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    DisposableEffect(lifecycleOwner, analyzer, videoCapture) {
        // Prévia e análise na mesma proporção, para as caixas caírem no lugar certo da tela.
        val preview = Preview.Builder()
            .setResolutionSelector(resolution16x9(null))
            .build()
        preview.setSurfaceProvider(previewView.surfaceProvider)

        val executor = Executors.newSingleThreadExecutor()
        val analysis = analyzer?.let {
            ImageAnalysis.Builder()
                // 1280×720 basta: o modelo só enxerga 320×320 de um recorte em volta do aro.
                .setResolutionSelector(resolution16x9(Size(1280, 720)))
                // Se a análise atrasar, descarta quadros velhos em vez de acumular fila.
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .build()
                .also { a -> a.setAnalyzer(executor, it) }
        }
        val useCases = listOfNotNull(preview, analysis, videoCapture)

        // Abrir a câmera é assíncrono. Se a tela sair antes de terminar, não liga mais.
        var disposed = false
        var provider: ProcessCameraProvider? = null
        var bound: List<UseCase> = emptyList()
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            if (disposed) return@addListener
            val p = future.get()
            provider = p
            bound = bindWithFallback(p, lifecycleOwner, useCases)
            if (bound.isNotEmpty()) currentOnBound()
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            disposed = true
            provider?.unbind(*bound.toTypedArray())
            executor.shutdown()
        }
    }

    AndroidView(factory = { previewView }, modifier = modifier)
}

private fun resolution16x9(target: Size?): ResolutionSelector {
    val builder = ResolutionSelector.Builder()
        .setAspectRatioStrategy(AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY)
    if (target != null) {
        builder.setResolutionStrategy(
            ResolutionStrategy(target, ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER),
        )
    }
    return builder.build()
}

/**
 * Nem todo celular aceita prévia + análise + vídeo ao mesmo tempo.
 * Tenta tudo; se recusar, tira a análise; por último, só a prévia.
 */
private fun bindWithFallback(
    provider: ProcessCameraProvider,
    owner: LifecycleOwner,
    useCases: List<UseCase>,
): List<UseCase> {
    val attempts = listOf(
        useCases,
        useCases.filterNot { it is ImageAnalysis },
        useCases.filterIsInstance<Preview>(),
    ).distinct()
    for (set in attempts) {
        try {
            provider.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, *set.toTypedArray())
            return set
        } catch (e: IllegalArgumentException) {
            Log.w(TAG, "Combinação de câmera não suportada: $set", e)
        }
    }
    return emptyList()
}
