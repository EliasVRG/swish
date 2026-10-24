package com.elias.swish.ui.camera

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

/** Se o app já pode usar a câmera e como pedir a permissão. */
class CameraPermission(val granted: Boolean, val request: () -> Unit)

/**
 * Lê a permissão de câmera e prepara a janela do sistema que pede ao usuário.
 * Quando ele responde, [CameraPermission.granted] muda e a tela se redesenha.
 */
@Composable
fun rememberCameraPermission(): CameraPermission {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    return CameraPermission(granted) { launcher.launch(Manifest.permission.CAMERA) }
}
