package com.edgegesture.evilgodxu.ui.component

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.edgegesture.evilgodxu.R
import com.edgegesture.evilgodxu.appContainer
import com.edgegesture.evilgodxu.utils.localization.ProvideLocalizedContext
import com.edgegesture.evilgodxu.ui.theme.AppShape
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

// HSV 取色对话框：SV 面板、色相条、明度条与 HEX 输入，返回不带透明度的颜色。
// 弹窗挂在独立窗口上，组合根会重置 LocalContext，需重新提供本地化组合局部
@Composable
fun ColorPickerDialog(
    currentColor: Color,
    onDismiss: () -> Unit,
    onConfirm: (Color) -> Unit,
) {
    val localizationManager = LocalContext.current.appContainer.localizationManager
    Dialog(onDismissRequest = onDismiss) {
        ProvideLocalizedContext(localizationManager) {
            ColorPickerCard(currentColor, onConfirm)
        }
    }
}

@Composable
private fun ColorPickerCard(
    currentColor: Color,
    onConfirm: (Color) -> Unit,
) {
    val initialHsv = remember(currentColor) { rgbToHsv(currentColor) }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember { mutableFloatStateOf(initialHsv[1]) }
    var value by remember { mutableFloatStateOf(initialHsv[2]) }

    val selectedColor = remember(hue, saturation, value) { hsvToColor(hue, saturation, value) }
    val currentHex = remember(selectedColor) {
        String.format(Locale.ROOT, "%06X", selectedColor.toArgb() and 0xFFFFFF)
    }
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    Card(
        modifier = Modifier
            .fillMaxWidth(0.9f)
            .padding(16.dp)
            .then(if (isLandscape) Modifier.heightIn(max = 520.dp) else Modifier),
        shape = AppShape.Container,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.color_picker_title),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 16.dp),
            )

            // 饱和度（横轴）/ 明度（纵轴）面板：拖动与点击都取色
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            ) {
                val panelWidth = maxWidth
                val panelHeight = maxHeight
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color.White, hsvToColor(hue, 1f, 1f)),
                                    startX = 0f,
                                    endX = size.width,
                                )
                            )
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black),
                                    startY = 0f,
                                    endY = size.height,
                                )
                            )
                        }
                        .pointerInput(hue) {
                            detectTapGestures { offset ->
                                saturation = (offset.x / size.width).coerceIn(0f, 1f)
                                value = (1f - offset.y / size.height).coerceIn(0f, 1f)
                            }
                        }
                        .pointerInput(hue) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                saturation = (change.position.x / size.width).coerceIn(0f, 1f)
                                value = (1f - change.position.y / size.height).coerceIn(0f, 1f)
                            }
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (saturation * panelWidth.toPx() - 8.dp.toPx()).roundToInt(),
                                    ((1f - value) * panelHeight.toPx() - 8.dp.toPx()).roundToInt(),
                                )
                            }
                            .size(16.dp)
                            .border(2.dp, Color.White, RoundedCornerShape(50))
                            .border(4.dp, Color.Black.copy(alpha = 0.3f), RoundedCornerShape(50))
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 色相条
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
            ) {
                val trackWidth = maxWidth
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Red, Color.Yellow, Color.Green,
                                        Color.Cyan, Color.Blue, Color.Magenta, Color.Red,
                                    )
                                ),
                                size = Size(size.width, size.height),
                            )
                        }
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                hue = ((offset.x / size.width) * 360f).coerceIn(0f, 360f)
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                hue = ((change.position.x / size.width) * 360f).coerceIn(0f, 360f)
                            }
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (hue / 360f * trackWidth.toPx() - 12.dp.toPx()).roundToInt(),
                                    0,
                                )
                            }
                            .width(24.dp)
                            .fillMaxHeight()
                            .border(2.dp, Color.White, RoundedCornerShape(12.dp))
                            .border(4.dp, Color.Black.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 明度条
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
            ) {
                val trackWidth = maxWidth
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        hsvToColor(hue, saturation, 0f),
                                        hsvToColor(hue, saturation, 1f),
                                    )
                                ),
                                size = Size(size.width, size.height),
                            )
                        }
                        .pointerInput(hue, saturation) {
                            detectTapGestures { offset ->
                                value = (offset.x / size.width).coerceIn(0f, 1f)
                            }
                        }
                        .pointerInput(hue, saturation) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                value = (change.position.x / size.width).coerceIn(0f, 1f)
                            }
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (value * trackWidth.toPx() - 12.dp.toPx()).roundToInt(),
                                    0,
                                )
                            }
                            .width(24.dp)
                            .fillMaxHeight()
                            .border(2.dp, Color.White, RoundedCornerShape(12.dp))
                            .border(4.dp, Color.Black.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .background(selectedColor, RoundedCornerShape(8.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "#$currentHex",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isDark(selectedColor)) Color.White else Color.Black,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                IconButton(
                    onClick = { onConfirm(selectedColor) },
                    modifier = Modifier
                        .size(40.dp)
                        .background(selectedColor, RoundedCornerShape(8.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp)),
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = stringResource(R.string.color_picker_confirm),
                        tint = if (isDark(selectedColor)) Color.White else Color.Black,
                    )
                }
            }
        }
    }
}

// 以感知亮度判断前景色，保证输入号与对勾在任意底色上可读
private fun isDark(color: Color): Boolean =
    color.red * 0.299f + color.green * 0.587f + color.blue * 0.114f < 0.5f

private fun rgbToHsv(color: Color): FloatArray {
    val r = color.red
    val g = color.green
    val b = color.blue
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    val v = max
    val s = if (max == 0f) 0f else delta / max
    val h = when {
        delta == 0f -> 0f
        max == r -> ((g - b) / delta) % 6
        max == g -> ((b - r) / delta) + 2
        else -> ((r - g) / delta) + 4
    } * 60f
    return floatArrayOf(if (h < 0) h + 360 else h, s, v)
}

private fun hsvToColor(h: Float, s: Float, v: Float): Color {
    val c = v * s
    val x = c * (1 - abs((h / 60) % 2 - 1))
    val m = v - c
    val (r, g, b) = when {
        h < 60 -> Triple(c, x, 0f)
        h < 120 -> Triple(x, c, 0f)
        h < 180 -> Triple(0f, c, x)
        h < 240 -> Triple(0f, x, c)
        h < 300 -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(red = r + m, green = g + m, blue = b + m)
}
