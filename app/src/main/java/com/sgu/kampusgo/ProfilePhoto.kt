package com.sgu.kampusgo

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.io.File
@Composable
fun ProfilePhoto(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = context as LifecycleOwner
    var denied by remember { mutableStateOf(false) }
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var photo by remember { mutableStateOf<Bitmap?>(null) }
    var message by remember { mutableStateOf("") }
    val previewView = remember { PreviewView(context) }
    val imageCapture = remember { ImageCapture.Builder().build() }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        denied = !ok
    }
    LaunchedEffect(granted) {
        if (!granted) return@LaunchedEffect
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            val cameraProvider = future.get()
            val preview = Preview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
            }
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                imageCapture,
            )
        }, ContextCompat.getMainExecutor(context))
    }
    Column(modifier) {
        Text("Profile photo")
        if (denied && !granted) {
            Text(stringResource(R.string.camera_rationale))
            Button(onClick = { openAppSettings(context) }) { Text("Open settings") }
        }
        Button(onClick = {
            val ok = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA,
            ) == PackageManager.PERMISSION_GRANTED
            if (ok) {
                granted = true
                denied = false
            } else if (!denied) {
                launcher.launch(Manifest.permission.CAMERA)
            }
        }) { Text(if (granted) "Camera ready" else "Use camera") }
        if (granted) {
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxWidth().height(240.dp),
            )
            Button(onClick = {
                val file = File(context.cacheDir, "profile.jpg")
                val options = ImageCapture.OutputFileOptions.Builder(file).build()
                imageCapture.takePicture(
                    options,
                    ContextCompat.getMainExecutor(context),
                    object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                            photo = BitmapFactory.decodeFile(file.absolutePath)
                            message = ""
                        }
                        override fun onError(exception: ImageCaptureException) {
                            message = "The photo was not saved."
                        }
                    },
                )
            }) { Text("Take photo") }
            photo?.let {
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = "Profile photo",
                    modifier = Modifier.fillMaxWidth().height(180.dp),
                )
            }
        }
        if (message.isNotEmpty()) Text(message)
    }
}