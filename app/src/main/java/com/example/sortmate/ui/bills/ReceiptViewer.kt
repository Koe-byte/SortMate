package com.example.sortmate.ui.bills

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.CancellationException

@Composable
internal fun ReceiptViewer(title: String, load: suspend () -> Bitmap?, onClose: () -> Unit) {
    var attempt by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var image by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(attempt) {
        loading = true
        image = try {
            load()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        loading = false
    }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding().padding(16.dp)) {
                Text("Receipt", style = MaterialTheme.typography.titleLarge)
                Text(title, style = MaterialTheme.typography.bodyMedium)
                var zoom by remember { mutableFloatStateOf(1f) }
                var offset by remember { mutableStateOf(Offset.Zero) }
                Box(
                    Modifier.weight(1f).fillMaxWidth().clipToBounds().pointerInput(image) {
                        detectTransformGestures { _, pan, factor, _ ->
                            zoom = (zoom * factor).coerceIn(1f, 6f)
                            val maxX = size.width * (zoom - 1) / 2
                            val maxY = size.height * (zoom - 1) / 2
                            offset = Offset((offset.x + pan.x).coerceIn(-maxX, maxX), (offset.y + pan.y).coerceIn(-maxY, maxY))
                        }
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    val bitmap = image
                    when {
                        loading -> CircularProgressIndicator()
                        bitmap != null -> Image(
                            bitmap.asImageBitmap(), "Receipt for $title", contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().graphicsLayer {
                                scaleX = zoom; scaleY = zoom
                                translationX = offset.x; translationY = offset.y
                            },
                        )
                        else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Couldn't open the receipt on this phone.")
                            TextButton(onClick = { attempt++ }) { Text("Try again") }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    if (image != null) {
                        TextButton(onClick = {
                            zoom = if (zoom > 1f) 1f else 3f
                            offset = Offset.Zero
                        }) { Text(if (zoom > 1f) "Fit to screen" else "Zoom in") }
                    }
                    TextButton(onClick = onClose) { Text("Close") }
                }
            }
        }
    }
}
