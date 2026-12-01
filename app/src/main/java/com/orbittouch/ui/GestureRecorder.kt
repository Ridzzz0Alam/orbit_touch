package com.orbittouch.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.orbittouch.util.GesturePoint

/**
 * Full-screen canvas: the user draws one stroke (or taps) and it is saved in screen
 * coordinates, so it replays at the same spot over any app.
 */
@Composable
fun GestureRecorderScreen(
    defaultName: String,
    onSave: (name: String, points: List<GesturePoint>) -> Unit,
    onCancel: () -> Unit,
) {
    var origin by remember { mutableStateOf(Offset.Zero) } // this box's top-left on screen
    var screenPoints by remember { mutableStateOf<List<GesturePoint>>(emptyList()) }
    var localPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var finished by remember { mutableStateOf(false) }
    var naming by remember { mutableStateOf(false) }

    BackHandler(onBack = onCancel)

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF101012))
            .onGloballyPositioned { coords -> origin = coords.positionOnScreen() }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    if (finished) return@awaitEachGesture
                    val start = down.uptimeMillis
                    val screen = mutableListOf(
                        GesturePoint(down.position.x + origin.x, down.position.y + origin.y, 0)
                    )
                    val local = mutableListOf(down.position)
                    screenPoints = screen.toList()
                    localPoints = local.toList()
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        screen += GesturePoint(
                            change.position.x + origin.x,
                            change.position.y + origin.y,
                            change.uptimeMillis - start,
                        )
                        local += change.position
                        change.consume()
                        screenPoints = screen.toList()
                        localPoints = local.toList()
                        if (!change.pressed) break
                    }
                    finished = true
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            if (localPoints.isEmpty()) return@Canvas
            val first = localPoints.first()
            drawCircle(Color(0xFF64B5F6), radius = 14.dp.toPx(), center = first)
            if (localPoints.size > 1) {
                val path = Path().apply {
                    moveTo(first.x, first.y)
                    localPoints.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(
                    path,
                    color = Color.White,
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                drawCircle(Color(0xFFE57373), radius = 10.dp.toPx(), center = localPoints.last())
            }
        }

        Text(
            if (!finished) "Draw the gesture anywhere on this screen.\n" +
                "A swipe, a tap, or a path. Lift your finger to finish."
            else "Recorded ${screenPoints.lastOrNull()?.timeMs ?: 0} ms. " +
                "It will replay at this exact spot on the screen.",
            color = Color.White,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(24.dp),
        )

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onCancel) { Text("Cancel", color = Color.White) }
                if (finished) {
                    OutlinedButton(onClick = {
                        screenPoints = emptyList()
                        localPoints = emptyList()
                        finished = false
                    }) { Text("Redo", color = Color.White) }
                    Button(onClick = { naming = true }) { Text("Save") }
                }
            }
        }
    }

    if (naming) {
        var name by remember { mutableStateOf(defaultName) }
        AlertDialog(
            onDismissRequest = { naming = false },
            title = { Text("Name this gesture") },
            text = {
                OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true)
            },
            confirmButton = {
                TextButton(
                    onClick = { onSave(name.trim().ifEmpty { defaultName }, screenPoints) },
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { naming = false }) { Text("Back") } },
        )
    }
}
