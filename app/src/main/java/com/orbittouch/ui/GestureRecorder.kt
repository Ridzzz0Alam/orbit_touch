package com.orbittouch.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
            .background(Color(0xFF0A0C12))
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
            // Subtle precision dot grid for spatial reference
            val step = 32.dp.toPx()
            val dotRadius = 1.2.dp.toPx()
            var y = step
            while (y < size.height) {
                var x = step
                while (x < size.width) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.08f),
                        radius = dotRadius,
                        center = Offset(x, y),
                    )
                    x += step
                }
                y += step
            }

            if (localPoints.isEmpty()) return@Canvas
            val first = localPoints.first()
            if (localPoints.size > 1) {
                val path = Path().apply {
                    moveTo(first.x, first.y)
                    localPoints.drop(1).forEach { lineTo(it.x, it.y) }
                }
                // Soft outer orbital glow
                drawPath(
                    path,
                    color = Color(0xFF6EB6FF).copy(alpha = 0.28f),
                    style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                // Crisp inner stroke
                drawPath(
                    path,
                    color = Color.White,
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                drawCircle(
                    color = Color(0xFFFF7B7B).copy(alpha = 0.30f),
                    radius = 18.dp.toPx(),
                    center = localPoints.last(),
                )
                drawCircle(
                    color = Color(0xFFFF7B7B),
                    radius = 8.dp.toPx(),
                    center = localPoints.last(),
                )
            }
            drawCircle(
                color = Color(0xFF6EB6FF).copy(alpha = 0.28f),
                radius = 22.dp.toPx(),
                center = first,
            )
            drawCircle(
                color = Color(0xFF6EB6FF),
                radius = 11.dp.toPx(),
                center = first,
            )
        }

        // Top frosted status pill
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xCC171B25),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            val elapsed = screenPoints.lastOrNull()?.timeMs ?: 0L
            Text(
                when {
                    finished -> "Recorded $elapsed ms · replays at this exact spot"
                    localPoints.isNotEmpty() -> "Recording… $elapsed ms"
                    else -> "Draw a tap, swipe, or path anywhere on screen.\nLift your finger when done."
                },
                color = Color.White,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            )
        }

        // Bottom frosted control dock
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xDD171B25),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 24.dp, start = 20.dp, end = 20.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                ) {
                    Text("Cancel", color = Color.White)
                }

                AnimatedVisibility(
                    visible = finished,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut(),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                screenPoints = emptyList()
                                localPoints = emptyList()
                                finished = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                        ) {
                            Text("Redo", color = Color.White)
                        }
                        Button(
                            onClick = { naming = true },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF6EB6FF),
                                contentColor = Color(0xFF002345),
                            ),
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        }
    }

    if (naming) {
        var name by remember { mutableStateOf(defaultName) }
        AlertDialog(
            onDismissRequest = { naming = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Name this gesture") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    placeholder = { Text(defaultName) },
                )
            },
            confirmButton = {
                Button(
                    onClick = { onSave(name.trim().ifEmpty { defaultName }, screenPoints) },
                    shape = RoundedCornerShape(12.dp),
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { naming = false }) { Text("Back") }
            },
        )
    }
}
