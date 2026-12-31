package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ConnectionStatus
import com.example.data.model.MediaAction
import com.example.data.model.MouseButton
import com.example.ui.components.ConnectionStatusPill
import com.example.ui.components.LicenseStatusBanner
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.SignalIndigo
import kotlin.math.abs

@Composable
fun TouchpadScreen(
    connectionStatus: ConnectionStatus,
    hasActiveLicense: Boolean,
    isAdmin: Boolean,
    priceBdt: Int,
    onMove: (Float, Float) -> Unit,
    onClick: (MouseButton) -> Unit,
    onScroll: (Int) -> Unit,
    onMedia: (MediaAction) -> Unit,
    onBuyClick: () -> Unit
) {
    var activeTouch by remember { mutableStateOf<Offset?>(null) }
    var gestureHint by remember { mutableStateOf("১ আঙুলে মুভ • ট্যাপ = ক্লিক • ২ আঙুলে স্ক্রল") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Status Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ConnectionStatusPill(status = connectionStatus)
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "TRACKPAD",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                }
            }
        }

        if (!hasActiveLicense) {
            LicenseStatusBanner(
                hasLicense = false,
                isAdmin = isAdmin,
                priceBdt = priceBdt,
                onBuyClick = onBuyClick
            )
        }

        // Precision Trackpad Surface + Right Scroll Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Main Trackpad
            val dotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var prevPositions = mapOf(down.id to down.position)
                            var totalMove = 0f
                            var maxPointers = 1
                            val startTime = System.currentTimeMillis()
                            activeTouch = down.position
                            var scrollAccum = 0f

                            while (true) {
                                val event = awaitPointerEvent()
                                val pressedChanges = event.changes.filter { it.pressed }
                                if (pressedChanges.isEmpty()) break

                                maxPointers = maxOf(maxPointers, pressedChanges.size)
                                val first = pressedChanges.first()
                                activeTouch = first.position

                                if (pressedChanges.size >= 2) {
                                    val prev = prevPositions[first.id]
                                    if (prev != null) {
                                        val dy = first.position.y - prev.y
                                        totalMove += abs(dy)
                                        scrollAccum += dy
                                        if (abs(scrollAccum) >= 18f) {
                                            val ticks = (scrollAccum / 18f).toInt()
                                            onScroll(-ticks)
                                            scrollAccum -= ticks * 18f
                                            gestureHint = "স্ক্রলিং…"
                                        }
                                    }
                                } else {
                                    val prev = prevPositions[first.id]
                                    if (prev != null) {
                                        val dx = first.position.x - prev.x
                                        val dy = first.position.y - prev.y
                                        totalMove += abs(dx) + abs(dy)
                                        if (abs(dx) > 0.4f || abs(dy) > 0.4f) {
                                            onMove(dx, dy)
                                        }
                                    }
                                }

                                prevPositions = pressedChanges.associate { it.id to it.position }
                                event.changes.forEach { it.consume() }
                            }

                            activeTouch = null
                            val elapsed = System.currentTimeMillis() - startTime
                            if (elapsed < 260 && totalMove < 14f) {
                                if (maxPointers >= 2) {
                                    onClick(MouseButton.RIGHT)
                                    gestureHint = "Right Click পাঠানো হয়েছে"
                                } else {
                                    onClick(MouseButton.LEFT)
                                    gestureHint = "Left Click পাঠানো হয়েছে"
                                }
                            } else {
                                gestureHint = "১ আঙুলে মুভ • ট্যাপ = ক্লিক • ২ আঙুলে স্ক্রল"
                            }
                        }
                    }
                    .testTag("precision_touchpad_surface")
            ) {
                // Precision dot grid + active cyan touch halo
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val spacing = 28.dp.toPx()
                    var y = spacing / 2f
                    while (y < size.height) {
                        var x = spacing / 2f
                        while (x < size.width) {
                            drawCircle(
                                color = dotColor,
                                radius = 1.6.dp.toPx(),
                                center = Offset(x, y)
                            )
                            x += spacing
                        }
                        y += spacing
                    }

                    activeTouch?.let { touch ->
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    ElectricCyan.copy(alpha = 0.35f),
                                    ElectricCyan.copy(alpha = 0.08f),
                                    Color.Transparent
                                ),
                                center = touch,
                                radius = 78.dp.toPx()
                            ),
                            radius = 78.dp.toPx(),
                            center = touch
                        )
                        drawCircle(
                            color = ElectricCyan,
                            radius = 8.dp.toPx(),
                            center = touch
                        )
                    }
                }

                // Inner subtle hairline border
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(24.dp),
                    color = Color.Transparent,
                    border = BorderStroke(
                        1.5.dp,
                        if (activeTouch != null) ElectricCyan.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline
                    )
                ) {}

                // Centered hint label
                Text(
                    text = gestureHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                )
            }

            // Dedicated Right Scroll Strip
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, SignalIndigo.copy(alpha = 0.45f)),
                modifier = Modifier
                    .width(52.dp)
                    .fillMaxHeight()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var lastY = down.position.y
                            var accum = 0f
                            while (true) {
                                val event = awaitPointerEvent()
                                val current = event.changes.firstOrNull { it.pressed } ?: break
                                val dy = current.position.y - lastY
                                lastY = current.position.y
                                accum += dy
                                if (abs(accum) >= 16f) {
                                    val ticks = (accum / 16f).toInt()
                                    onScroll(-ticks)
                                    accum -= ticks * 16f
                                }
                                current.consume()
                            }
                        }
                    }
                    .testTag("scroll_strip")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapVert,
                        contentDescription = "স্ক্রল বার",
                        tint = SignalIndigo,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "S\nC\nR\nO\nL\nL",
                        style = MaterialTheme.typography.labelSmall,
                        color = SignalIndigo.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }

        // Physical Left / Middle / Right Mouse Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MouseButtonCard(
                label = "Left Click",
                accent = ElectricCyan,
                onClick = { onClick(MouseButton.LEFT) },
                modifier = Modifier
                    .weight(1.4f)
                    .testTag("mouse_left_button")
            )
            MouseButtonCard(
                label = "Mid",
                accent = SignalIndigo,
                onClick = { onClick(MouseButton.MIDDLE) },
                modifier = Modifier
                    .weight(0.75f)
                    .testTag("mouse_middle_button")
            )
            MouseButtonCard(
                label = "Right Click",
                accent = ElectricCyan,
                onClick = { onClick(MouseButton.RIGHT) },
                modifier = Modifier
                    .weight(1.4f)
                    .testTag("mouse_right_button")
            )
        }

        // Media Control Deck
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                MediaDeckButton(Icons.AutoMirrored.Rounded.VolumeDown, "Vol-") {
                    onMedia(MediaAction.VOL_DOWN)
                }
                MediaDeckButton(Icons.AutoMirrored.Rounded.VolumeOff, "Mute") {
                    onMedia(MediaAction.MUTE)
                }
                MediaDeckButton(Icons.AutoMirrored.Rounded.VolumeUp, "Vol+") {
                    onMedia(MediaAction.VOL_UP)
                }
                MediaDeckButton(Icons.Rounded.SkipPrevious, "Prev") {
                    onMedia(MediaAction.PREV)
                }
                MediaDeckButton(Icons.Rounded.PlayArrow, "Play") {
                    onMedia(MediaAction.PLAY_PAUSE)
                }
                MediaDeckButton(Icons.Rounded.SkipNext, "Next") {
                    onMedia(MediaAction.NEXT)
                }
            }
        }
    }
}

@Composable
private fun MouseButtonCard(
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun MediaDeckButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .size(width = 48.dp, height = 50.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
