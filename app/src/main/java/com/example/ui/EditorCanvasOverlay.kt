package com.example.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatStrikethrough
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import org.json.JSONObject
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AnnotationEntity
import com.example.data.AnnotationType
import com.example.engine.CommentBubbleStyle
import com.example.engine.PdfCoreEngine
import com.example.engine.PdfFontManager
import com.example.engine.PdfTextStyleMeta
import com.example.engine.WordBoundingBox
import com.example.viewmodel.EditorToolMode
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

val EditorPaletteColors: List<Pair<String, Long>> = listOf(
    "Yellow" to 0xCCFFCA00L,
    "Green" to 0xCC22C55EL,
    "Blue" to 0xCC38BDF8L,
    "Pink" to 0xCCF472B6L,
    "Orange" to 0xCCFB923CL,
    "Crimson" to 0xFFE61919L,
    "Navy" to 0xFF1B2A4AL,
    "Forest" to 0xFF008A45L,
    "Ink" to 0xFF18181BL
)

private val TextInkSwatches: List<Pair<String, Long>> = listOf(
    "Black" to 0xFF18181BL,
    "Navy" to 0xFF1B2A4AL,
    "Blue" to 0xFF1D4ED8L,
    "Red" to 0xFFB91C1CL,
    "Green" to 0xFF15803DL,
    "Gray" to 0xFF475569L
)

private fun parseStrokeWidth(extra: String, fallback: Float = 5.5f): Float {
    if (!extra.startsWith("sw:")) return fallback
    return extra.removePrefix("sw:").toFloatOrNull()?.coerceIn(2f, 24f) ?: fallback
}

/**
 * Translucent, comic-book style speech bubble that auto-sizes cleanly to its text content
 * while allowing PDF ink underneath to remain readable.
 */
@Composable
internal fun ComicSpeechBubble(
    text: String,
    style: CommentBubbleStyle,
    isCallout: Boolean,
    isDarkPaper: Boolean,
    isSelected: Boolean,
    isPreview: Boolean,
    pageWidthDp: Dp,
    tailOnRight: Boolean = false,
    modifier: Modifier = Modifier
) {
    val scale = style.scale.coerceIn(0.65f, 2.1f)
    val maxWidthNorm = style.maxWidthNorm.coerceIn(0.22f, 0.88f)
    val safePageWidth = pageWidthDp.coerceAtLeast(140.dp)
    val maxBubbleWidth = (safePageWidth * maxWidthNorm).coerceIn(88.dp, (safePageWidth - 14.dp).coerceAtLeast(88.dp))
    val minBubbleWidth = (54.dp * scale).coerceIn(44.dp, maxBubbleWidth)
    val tailHeightDp = (9.dp * scale).coerceIn(6.dp, 16.dp)
    val padH = (9.dp * scale).coerceIn(6.dp, 18.dp)
    val padV = (6.dp * scale).coerceIn(4.dp, 13.dp)
    val fontSizeSp = (11.5f * scale).coerceIn(8f, 24f)
    val lineHeightSp = (15.2f * scale).coerceIn(11f, 30f)

    val fillColor = when {
        isDarkPaper && isCallout -> Color(0x9E142236)
        isDarkPaper -> Color(0x9E262318)
        isCallout -> Color(0xA4EBF5FF)
        else -> Color(0xA6FFFDF0)
    }
    val strokeColor = when {
        isSelected || isPreview -> Color(0xFF2563EB)
        isDarkPaper && isCallout -> Color(0xD67DD3FC)
        isDarkPaper -> Color(0xD6FDE047)
        isCallout -> Color(0xD61B2A4A)
        else -> Color(0xD6262626)
    }
    val textColor = when {
        isDarkPaper && isCallout -> Color(0xFFEAF3FF)
        isDarkPaper -> Color(0xFFFAF6E8)
        isCallout -> Color(0xFF121826)
        else -> Color(0xFF141414)
    }

    Box(
        modifier = modifier
            .widthIn(min = minBubbleWidth, max = maxBubbleWidth)
            .wrapContentSize()
            .drawBehind {
                val w = size.width
                val h = size.height
                if (w < 8f || h < 8f) return@drawBehind
                val tailH = tailHeightDp.toPx().coerceAtMost(h * 0.36f)
                val bodyH = (h - tailH).coerceAtLeast(12f)
                val r = (11.dp * scale).toPx().coerceAtMost(min(w / 3f, bodyH / 3f)).coerceAtLeast(4f)
                val tailBaseW = (11.dp * scale).toPx().coerceAtMost((w - r * 2f).coerceAtLeast(6f) * 0.5f)
                val tailOffset = (8.dp * scale).toPx()
                val tailSkew = (4.dp * scale).toPx()

                fun buildBubblePath(dx: Float, dy: Float): Path = Path().apply {
                    moveTo(r + dx, dy)
                    lineTo(w - r + dx, dy)
                    quadraticTo(w + dx, dy, w + dx, r + dy)
                    lineTo(w + dx, bodyH - r + dy)
                    quadraticTo(w + dx, bodyH + dy, w - r + dx, bodyH + dy)

                    if (tailOnRight) {
                        val rightBase = (w - r - tailOffset).coerceAtLeast(r + tailBaseW + 1f).coerceAtMost(w - r)
                        val leftBase = (rightBase - tailBaseW).coerceAtLeast(r)
                        val tipX = (rightBase + tailSkew).coerceAtMost(w - r * 0.35f)
                        lineTo(rightBase + dx, bodyH + dy)
                        lineTo(tipX + dx, h + dy)
                        lineTo(leftBase + dx, bodyH + dy)
                    } else {
                        val leftBase = (r + tailOffset).coerceAtMost((w - r - tailBaseW).coerceAtLeast(r))
                        val rightBase = (leftBase + tailBaseW).coerceAtMost(w - r)
                        val tipX = (leftBase - tailSkew).coerceAtLeast(r * 0.35f)
                        lineTo(rightBase + dx, bodyH + dy)
                        lineTo(tipX + dx, h + dy)
                        lineTo(leftBase + dx, bodyH + dy)
                    }

                    lineTo(r + dx, bodyH + dy)
                    quadraticTo(dx, bodyH + dy, dx, bodyH - r + dy)
                    lineTo(dx, r + dy)
                    quadraticTo(dx, dy, r + dx, dy)
                    close()
                }

                // Subtle comic ink shadow
                val shadowOffset = (1.6.dp * scale).toPx().coerceAtMost(3.dp.toPx())
                drawPath(
                    path = buildBubblePath(shadowOffset, shadowOffset),
                    color = Color.Black.copy(alpha = if (isDarkPaper) 0.28f else 0.14f)
                )

                val mainPath = buildBubblePath(0f, 0f)
                drawPath(path = mainPath, color = fillColor)
                drawPath(
                    path = mainPath,
                    color = strokeColor,
                    style = Stroke(
                        width = (if (isSelected || isPreview) 1.9.dp else 1.4.dp).toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = if (isPreview) PathEffect.dashPathEffect(floatArrayOf(9f, 5f), 0f) else null
                    )
                )
            }
            .padding(
                start = padH,
                end = padH,
                top = padV,
                bottom = padV + tailHeightDp
            )
    ) {
        Text(
            text = text.ifBlank { "Comment…" },
            color = if (isPreview && text.isBlank()) textColor.copy(alpha = 0.55f) else textColor,
            fontSize = fontSizeSp.sp,
            lineHeight = lineHeightSp.sp,
            fontWeight = if (isCallout) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
fun InteractiveAnnotationCanvasOverlay(
    annotations: List<AnnotationEntity>,
    activeTool: EditorToolMode,
    activeColorArgb: Long,
    activeStrokeWidth: Float = 5.5f,
    snapToShapeEnabled: Boolean = false,
    isEditModeOpen: Boolean,
    isDarkPaperFilter: Boolean = false,
    pageWordBoxes: List<WordBoundingBox> = emptyList(),
    downloadedFontIds: Set<String> = emptySet(),
    selectedAnnotationId: Long? = null,
    onSelectAnnotationId: (Long?) -> Unit = {},
    onAddAnnotation: (
        type: AnnotationType,
        xNorm: Float,
        yNorm: Float,
        wNorm: Float,
        hNorm: Float,
        strokeJson: String,
        text: String,
        extra: String
    ) -> Unit,
    onAddTextMarkup: (
        type: AnnotationType,
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        isSingleTap: Boolean
    ) -> Unit = { _, _, _, _, _, _ -> },
    onUpdateAnnotation: (AnnotationEntity) -> Unit,
    onDeleteAnnotation: (Long) -> Unit,
    onEraseNear: (Float, Float) -> Unit,
    onRequestEditText: (Float, Float) -> Unit,
    onRequestTextInput: (AnnotationType, Float, Float) -> Unit,
    onRequestSignaturePad: (Float, Float) -> Unit,
    onRequestStampPicker: (Float, Float) -> Unit,
    onRequestFormFill: (Float, Float) -> Unit,
    onRequestInsertImageAt: (Float, Float) -> Unit,
    onEditExistingAnnotation: (AnnotationEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragCurrent by remember { mutableStateOf<Offset?>(null) }
    val liveStrokePoints = remember { mutableStateListOf<Offset>() }

    val latestAddAnnotation by rememberUpdatedState(onAddAnnotation)
    val latestAddTextMarkup by rememberUpdatedState(onAddTextMarkup)
    val latestEraseNear by rememberUpdatedState(onEraseNear)
    val latestRequestEditText by rememberUpdatedState(onRequestEditText)
    val latestRequestTextInput by rememberUpdatedState(onRequestTextInput)
    val latestRequestSignaturePad by rememberUpdatedState(onRequestSignaturePad)
    val latestRequestStampPicker by rememberUpdatedState(onRequestStampPicker)
    val latestRequestFormFill by rememberUpdatedState(onRequestFormFill)
    val latestRequestInsertImageAt by rememberUpdatedState(onRequestInsertImageAt)
    val latestSelectAnn by rememberUpdatedState(onSelectAnnotationId)
    val latestStrokeWidth by rememberUpdatedState(activeStrokeWidth)
    val latestSnapToShape by rememberUpdatedState(snapToShapeEnabled)
    val latestWordBoxes by rememberUpdatedState(pageWordBoxes)

    LaunchedEffect(isEditModeOpen, annotations, selectedAnnotationId) {
        val currentId = selectedAnnotationId ?: return@LaunchedEffect
        val selectedAnn = annotations.firstOrNull { it.id == currentId }
        if (selectedAnn == null) {
            latestSelectAnn(null)
        } else if (!isEditModeOpen) {
            val selType = AnnotationType.entries.firstOrNull { it.name == selectedAnn.type }
            val isComicComment = selType == AnnotationType.STICKY_NOTE || selType == AnnotationType.SHAPE_CALLOUT
            if (!isComicComment) {
                latestSelectAnn(null)
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val heightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val pageWidthDp = maxWidth
        val pageHeightDp = maxHeight

        val pointerMod = when (activeTool) {
            EditorToolMode.NONE, EditorToolMode.VOICE_NOTE -> Modifier

            EditorToolMode.ERASER,
            EditorToolMode.EDIT_TEXT,
            EditorToolMode.IMAGE,
            EditorToolMode.STICKY_NOTE,
            EditorToolMode.TEXT_BOX,
            EditorToolMode.SHAPE_CALLOUT,
            EditorToolMode.SIGNATURE,
            EditorToolMode.STAMP,
            EditorToolMode.FORM_FIELD,
            EditorToolMode.FORM_CROSS,
            EditorToolMode.FORM_CHECK,
            EditorToolMode.FORM_DOT,
            EditorToolMode.FORM_OVAL_MARK,
            EditorToolMode.FORM_CIRCLE_MARK,
            EditorToolMode.FORM_LINE_MARK,
            EditorToolMode.FORM_DATE -> Modifier.pointerInput(activeTool) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    var lastPos = down.position
                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                        if (change != null) {
                            lastPos = change.position
                            change.consume()
                        }
                    } while (event.changes.any { it.pressed })

                    latestSelectAnn(null)
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val xNorm = (lastPos.x / w).coerceIn(0f, 1f)
                    val yNorm = (lastPos.y / h).coerceIn(0f, 1f)
                    val markFontSp = (11f + latestStrokeWidth * 1.15f).coerceIn(12f, 24f)
                    val markStrokeTag = "sw:${latestStrokeWidth.coerceIn(2.5f, 11f)}"
                    when (activeTool) {
                        EditorToolMode.ERASER -> latestEraseNear(xNorm, yNorm)
                        EditorToolMode.EDIT_TEXT -> latestRequestEditText(xNorm, yNorm)
                        EditorToolMode.IMAGE -> latestRequestInsertImageAt(xNorm, yNorm)
                        EditorToolMode.STICKY_NOTE -> latestRequestTextInput(AnnotationType.STICKY_NOTE, xNorm, yNorm)
                        EditorToolMode.SHAPE_CALLOUT -> latestRequestTextInput(AnnotationType.SHAPE_CALLOUT, xNorm, yNorm)
                        EditorToolMode.TEXT_BOX -> latestRequestTextInput(AnnotationType.TEXT_BOX, xNorm, yNorm)
                        EditorToolMode.SIGNATURE -> latestRequestSignaturePad(xNorm, yNorm)
                        EditorToolMode.STAMP -> latestRequestStampPicker(xNorm, yNorm)
                        EditorToolMode.FORM_FIELD -> latestRequestFormFill(xNorm, yNorm)
                        EditorToolMode.FORM_CROSS -> latestAddAnnotation(
                            AnnotationType.FORM_FIELD,
                            (xNorm - 0.03f).coerceIn(0.01f, 0.92f),
                            (yNorm - 0.02f).coerceIn(0.01f, 0.94f),
                            0.07f, 0.04f, "", "✗",
                            PdfTextStyleMeta(fontFamily = "SANS", fontSizeSp = markFontSp, isBold = true).toJson()
                        )
                        EditorToolMode.FORM_CHECK -> latestAddAnnotation(
                            AnnotationType.FORM_FIELD,
                            (xNorm - 0.03f).coerceIn(0.01f, 0.92f),
                            (yNorm - 0.02f).coerceIn(0.01f, 0.94f),
                            0.07f, 0.04f, "", "✓",
                            PdfTextStyleMeta(fontFamily = "SANS", fontSizeSp = markFontSp + 1f, isBold = true).toJson()
                        )
                        EditorToolMode.FORM_DOT -> latestAddAnnotation(
                            AnnotationType.FORM_FIELD,
                            (xNorm - 0.025f).coerceIn(0.01f, 0.93f),
                            (yNorm - 0.02f).coerceIn(0.01f, 0.94f),
                            0.06f, 0.036f, "", "●",
                            PdfTextStyleMeta(fontFamily = "SANS", fontSizeSp = markFontSp - 1f, isBold = true).toJson()
                        )
                        EditorToolMode.FORM_OVAL_MARK -> latestAddAnnotation(
                            AnnotationType.SHAPE_CIRCLE,
                            (xNorm - 0.04f).coerceIn(0.01f, 0.88f),
                            (yNorm - 0.026f).coerceIn(0.01f, 0.92f),
                            0.08f, 0.052f, "", "", markStrokeTag
                        )
                        EditorToolMode.FORM_CIRCLE_MARK -> latestAddAnnotation(
                            AnnotationType.SHAPE_BOX,
                            (xNorm - 0.045f).coerceIn(0.01f, 0.88f),
                            (yNorm - 0.024f).coerceIn(0.01f, 0.92f),
                            0.09f, 0.048f, "", "", markStrokeTag
                        )
                        EditorToolMode.FORM_LINE_MARK -> latestAddAnnotation(
                            AnnotationType.UNDERLINE,
                            (xNorm - 0.14f).coerceIn(0.01f, 0.70f),
                            (yNorm - 0.01f).coerceIn(0.01f, 0.95f),
                            0.28f, 0.022f, "", "", markStrokeTag
                        )
                        EditorToolMode.FORM_DATE -> {
                            val todayStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
                            latestAddAnnotation(
                                AnnotationType.FORM_FIELD,
                                (xNorm - 0.10f).coerceIn(0.01f, 0.72f),
                                (yNorm - 0.018f).coerceIn(0.01f, 0.94f),
                                0.24f, 0.038f, "", todayStr,
                                PdfTextStyleMeta(
                                    fontFamily = "SANS",
                                    fontSizeSp = (9f + latestStrokeWidth * 0.9f).coerceIn(11f, 18f),
                                    isBold = false
                                ).toJson()
                            )
                        }
                        else -> Unit
                    }
                }
            }

            EditorToolMode.FREEHAND -> Modifier.pointerInput(activeTool, activeColorArgb) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    latestSelectAnn(null)
                    liveStrokePoints.clear()
                    liveStrokePoints.add(down.position)
                    try {
                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                            if (change != null) {
                                change.consume()
                                if (change.position != liveStrokePoints.lastOrNull()) {
                                    liveStrokePoints.add(change.position)
                                }
                            }
                        } while (event.changes.any { it.pressed })
                    } finally {
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        if (liveStrokePoints.size == 1) {
                            val p = liveStrokePoints[0]
                            liveStrokePoints.add(Offset((p.x + 5f).coerceAtMost(w), (p.y + 2f).coerceAtMost(h)))
                        }
                        if (liveStrokePoints.size >= 2) {
                            val norm = liveStrokePoints.map {
                                (it.x / w).coerceIn(0f, 1f) to (it.y / h).coerceIn(0f, 1f)
                            }
                            val minX = norm.minOf { it.first }
                            val minY = norm.minOf { it.second }
                            val maxX = norm.maxOf { it.first }
                            val maxY = norm.maxOf { it.second }
                            val bw = (maxX - minX).coerceAtLeast(0.025f)
                            val bh = (maxY - minY).coerceAtLeast(0.025f)
                            val swMeta = "sw:${latestStrokeWidth}"

                            var snapped = false
                            if (latestSnapToShape && norm.size >= 5) {
                                val first = norm.first()
                                val last = norm.last()
                                val chord = hypot((last.first - first.first).toDouble(), (last.second - first.second).toDouble()).toFloat()
                                var pathLen = 0f
                                for (i in 1 until norm.size) {
                                    pathLen += hypot(
                                        (norm[i].first - norm[i - 1].first).toDouble(),
                                        (norm[i].second - norm[i - 1].second).toDouble()
                                    ).toFloat()
                                }
                                if (chord > 0.04f && pathLen / chord < 1.18f) {
                                    latestAddAnnotation(
                                        AnnotationType.FREEHAND,
                                        minX, minY, bw, bh,
                                        PdfCoreEngine.serializeNormalizedPoints(listOf(first, last)),
                                        "", swMeta
                                    )
                                    snapped = true
                                } else if (bw > 0.04f && bh > 0.04f && chord < max(bw, bh) * 0.48f) {
                                    val cx = (minX + maxX) / 2f
                                    val cy = (minY + maxY) / 2f
                                    val rx = (bw / 2f).coerceAtLeast(0.01f)
                                    val ry = (bh / 2f).coerceAtLeast(0.01f)
                                    val avgRadialErr = norm.map { (px, py) ->
                                        val dx = (px - cx) / rx
                                        val dy = (py - cy) / ry
                                        abs(hypot(dx.toDouble(), dy.toDouble()).toFloat() - 1f)
                                    }.average().toFloat()
                                    val shapeType = if (avgRadialErr < 0.24f) AnnotationType.SHAPE_CIRCLE else AnnotationType.SHAPE_BOX
                                    latestAddAnnotation(shapeType, minX, minY, bw, bh, "", "", swMeta)
                                    snapped = true
                                }
                            }
                            if (!snapped) {
                                latestAddAnnotation(
                                    AnnotationType.FREEHAND,
                                    minX, minY, bw, bh,
                                    PdfCoreEngine.serializeNormalizedPoints(norm),
                                    "",
                                    swMeta
                                )
                            }
                        }
                        liveStrokePoints.clear()
                    }
                }
            }

            else -> Modifier.pointerInput(activeTool, activeColorArgb) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    latestSelectAnn(null)
                    dragStart = down.position
                    dragCurrent = down.position
                    try {
                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                            if (change != null) {
                                change.consume()
                                dragCurrent = change.position
                            }
                        } while (event.changes.any { it.pressed })
                    } finally {
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val s = dragStart
                        val e = dragCurrent
                        if (s != null && e != null) {
                            val distPx = hypot((e.x - s.x).toDouble(), (e.y - s.y).toDouble()).toFloat()
                            val isSingleTap = distPx < 16f
                            val type = when (activeTool) {
                                EditorToolMode.HIGHLIGHT -> AnnotationType.HIGHLIGHT
                                EditorToolMode.UNDERLINE -> AnnotationType.UNDERLINE
                                EditorToolMode.STRIKETHROUGH -> AnnotationType.STRIKETHROUGH
                                EditorToolMode.SHAPE_ARROW -> AnnotationType.SHAPE_ARROW
                                EditorToolMode.SHAPE_BOX -> AnnotationType.SHAPE_BOX
                                EditorToolMode.SHAPE_CIRCLE -> AnnotationType.SHAPE_CIRCLE
                                EditorToolMode.REDACTION -> AnnotationType.REDACTION
                                else -> AnnotationType.HIGHLIGHT
                            }
                            if (type in setOf(
                                    AnnotationType.HIGHLIGHT,
                                    AnnotationType.UNDERLINE,
                                    AnnotationType.STRIKETHROUGH
                                )
                            ) {
                                // Auto-OCR exact text snapping (works on BOTH digital PDFs AND non-OCR scanned PDFs!)
                                latestAddTextMarkup(
                                    type,
                                    (s.x / w).coerceIn(0f, 1f),
                                    (s.y / h).coerceIn(0f, 1f),
                                    (e.x / w).coerceIn(0f, 1f),
                                    (e.y / h).coerceIn(0f, 1f),
                                    isSingleTap
                                )
                            } else if (isSingleTap && type == AnnotationType.REDACTION) {
                                val stripW = 0.28f
                                val stripH = 0.026f
                                val x1 = ((s.x / w) - stripW / 2f).coerceIn(0.02f, 1f - stripW)
                                val y1 = ((s.y / h) - stripH / 2f).coerceIn(0.01f, 1f - stripH)
                                latestAddAnnotation(type, x1, y1, stripW, stripH, "", "", "")
                            } else {
                                val x1 = (min(s.x, e.x) / w).coerceIn(0f, 0.94f)
                                val y1 = (min(s.y, e.y) / h).coerceIn(0f, 0.96f)
                                val maxW = (1f - x1).coerceAtLeast(0.06f)
                                val maxH = (1f - y1).coerceAtLeast(0.024f)
                                val wNorm = (abs(e.x - s.x) / w).coerceIn(0.06f, maxW)
                                val hNorm = (abs(e.y - s.y) / h).coerceIn(0.024f, maxH)
                                latestAddAnnotation(type, x1, y1, wNorm, hNorm, "", "", "")
                            }
                        }
                        dragStart = null
                        dragCurrent = null
                    }
                }
            }
        }

        // Vector Canvas Layer — draws directly into parent PdfPageCanvasItem offscreen layer so BlendMode.Multiply keeps black PDF ink razor sharp!
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(pointerMod)
        ) {
            val w = size.width
            val h = size.height
            annotations.forEach { ann ->
                val type = AnnotationType.entries.firstOrNull { it.name == ann.type } ?: return@forEach
                val left = ann.xNorm * w
                val top = ann.yNorm * h
                val rw = ann.widthNorm * w
                val rh = ann.heightNorm * h
                val color = Color(ann.colorArgb.toInt())
                val solidColor = Color((ann.colorArgb.toInt()) or 0xFF000000.toInt())
                val colorAlpha = (((ann.colorArgb ushr 24) and 0xFFL).toFloat() / 255f).coerceIn(0.25f, 1.0f)
                val annStrokeWidth = parseStrokeWidth(ann.extraPathOrLabel, 5.5f)

                when (type) {
                    AnnotationType.HIGHLIGHT -> {
                        val rgb = (ann.colorArgb.toInt()) and 0x00FFFFFF
                        val r = (rgb ushr 16) and 0xFF
                        val g = (rgb ushr 8) and 0xFF
                        val b = rgb and 0xFF
                        val isYellow = r >= 225 && g >= 185 && b <= 115
                        if (isYellow) {
                            val effAlpha = if (isDarkPaperFilter) 0.72f else colorAlpha.coerceIn(0.85f, 1.0f)
                            drawRect(
                                color = Color(0xFFFFD600).copy(alpha = effAlpha),
                                topLeft = Offset(left, top),
                                size = Size(rw, rh),
                                blendMode = if (isDarkPaperFilter) BlendMode.SrcOver else BlendMode.Multiply
                            )
                        } else if (isDarkPaperFilter) {
                            drawRect(
                                color = solidColor.copy(alpha = (colorAlpha * 0.45f).coerceIn(0.22f, 0.48f)),
                                topLeft = Offset(left, top),
                                size = Size(rw, rh)
                            )
                        } else {
                            // Multiply directly against the PDF bitmap in the parent offscreen layer: white turns vivid highlighter color, black text stays 100% pure crisp black!
                            drawRect(
                                color = solidColor.copy(alpha = colorAlpha),
                                topLeft = Offset(left, top),
                                size = Size(rw, rh),
                                blendMode = BlendMode.Multiply
                            )
                        }
                    }
                    AnnotationType.UNDERLINE -> {
                        val lineW = parseStrokeWidth(ann.extraPathOrLabel, 2.6f)
                        val underY = (top + rh + 1.2f).coerceAtMost(h - 1f)
                        drawLine(
                            color = solidColor,
                            start = Offset(left, underY),
                            end = Offset(left + rw, underY),
                            strokeWidth = lineW,
                            cap = StrokeCap.Round
                        )
                    }
                    AnnotationType.STRIKETHROUGH -> {
                        val lineW = parseStrokeWidth(ann.extraPathOrLabel, 2.6f)
                        val midY = top + rh * 0.54f
                        drawLine(
                            color = solidColor,
                            start = Offset(left, midY),
                            end = Offset(left + rw, midY),
                            strokeWidth = lineW,
                            cap = StrokeCap.Round
                        )
                    }
                    AnnotationType.REDACTION -> drawRect(color = Color.Black, topLeft = Offset(left, top), size = Size(rw, rh))
                    AnnotationType.SHAPE_BOX -> drawRect(
                        color = color,
                        topLeft = Offset(left, top),
                        size = Size(rw, rh),
                        style = Stroke(width = annStrokeWidth)
                    )
                    AnnotationType.SHAPE_CIRCLE -> drawOval(
                        color = color,
                        topLeft = Offset(left, top),
                        size = Size(rw, rh),
                        style = Stroke(width = annStrokeWidth)
                    )
                    AnnotationType.SHAPE_ARROW -> {
                        val end = Offset(left + rw, top + rh)
                        drawLine(color, Offset(left, top), end, strokeWidth = annStrokeWidth, cap = StrokeCap.Round)
                        val angle = atan2(rh.toDouble(), rw.toDouble())
                        val head = 22.0
                        drawLine(
                            color,
                            end,
                            Offset((end.x - head * cos(angle - 0.5)).toFloat(), (end.y - head * sin(angle - 0.5)).toFloat()),
                            strokeWidth = annStrokeWidth
                        )
                        drawLine(
                            color,
                            end,
                            Offset((end.x - head * cos(angle + 0.5)).toFloat(), (end.y - head * sin(angle + 0.5)).toFloat()),
                            strokeWidth = annStrokeWidth
                        )
                    }
                    AnnotationType.FREEHAND -> {
                        val pts = PdfCoreEngine.parseNormalizedPoints(ann.strokePointsJson)
                        if (pts.size >= 2) {
                            val path = Path().apply {
                                moveTo(pts[0].first * w, pts[0].second * h)
                                for (i in 1 until pts.size) lineTo(pts[i].first * w, pts[i].second * h)
                            }
                            drawPath(
                                path = path,
                                color = color,
                                style = Stroke(width = annStrokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                    }
                    AnnotationType.SIGNATURE -> {
                        val isImageSig = ann.extraPathOrLabel.isNotBlank() && !ann.extraPathOrLabel.startsWith("sw:")
                        if (!isImageSig) {
                            val sigStrokeW = if (ann.extraPathOrLabel.startsWith("sw:")) {
                                ann.extraPathOrLabel.removePrefix("sw:").toFloatOrNull()?.coerceIn(2.5f, 12f) ?: 5.5f
                            } else 5.5f
                            val allStrokes = PdfCoreEngine.parseNormalizedStrokes(ann.strokePointsJson)
                            allStrokes.forEach { pts ->
                                if (pts.size >= 2) {
                                    val path = Path().apply {
                                        moveTo(pts[0].first * w, pts[0].second * h)
                                        for (i in 1 until pts.size) lineTo(pts[i].first * w, pts[i].second * h)
                                    }
                                    drawPath(
                                        path = path,
                                        color = solidColor,
                                        style = Stroke(width = sigStrokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                    )
                                }
                            }
                        }
                    }
                    else -> Unit
                }
            }

            // Live freehand preview
            if (liveStrokePoints.size >= 2) {
                val path = Path().apply {
                    moveTo(liveStrokePoints[0].x, liveStrokePoints[0].y)
                    for (i in 1 until liveStrokePoints.size) lineTo(liveStrokePoints[i].x, liveStrokePoints[i].y)
                }
                drawPath(
                    path = path,
                    color = Color(activeColorArgb.toInt()),
                    style = Stroke(width = activeStrokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // Live text-snapping preview for Highlight / Underline / Strikethrough (or shape box for others)
            val s = dragStart
            val e = dragCurrent
            if (s != null && e != null) {
                if (activeTool in setOf(
                        EditorToolMode.HIGHLIGHT,
                        EditorToolMode.UNDERLINE,
                        EditorToolMode.STRIKETHROUGH
                    )
                ) {
                    val distPx = hypot((e.x - s.x).toDouble(), (e.y - s.y).toDouble()).toFloat()
                    val previewLines = PdfCoreEngine.resolveTextMarkupLineRects(
                        words = latestWordBoxes,
                        startX = (s.x / w).coerceIn(0f, 1f),
                        startY = (s.y / h).coerceIn(0f, 1f),
                        endX = (e.x / w).coerceIn(0f, 1f),
                        endY = (e.y / h).coerceIn(0f, 1f),
                        isSingleTap = distPx < 16f
                    )
                    val solidCol = Color((activeColorArgb.toInt()) or 0xFF000000.toInt())
                    val colAlpha = (((activeColorArgb ushr 24) and 0xFFL).toFloat() / 255f).coerceIn(0.25f, 1.0f)
                    previewLines.forEach { box ->
                        val bl = box.leftNorm * w
                        val bt = box.topNorm * h
                        val bw = (box.rightNorm - box.leftNorm) * w
                        val bh = (box.bottomNorm - box.topNorm) * h
                        when (activeTool) {
                            EditorToolMode.HIGHLIGHT -> {
                                val rgb = (activeColorArgb.toInt()) and 0x00FFFFFF
                                val r = (rgb ushr 16) and 0xFF
                                val g = (rgb ushr 8) and 0xFF
                                val b = rgb and 0xFF
                                val isYellow = r >= 225 && g >= 185 && b <= 115
                                if (isYellow) {
                                    val effAlpha = if (isDarkPaperFilter) 0.72f else colAlpha.coerceIn(0.85f, 1.0f)
                                    drawRect(
                                        color = Color(0xFFFFD600).copy(alpha = effAlpha),
                                        topLeft = Offset(bl, bt),
                                        size = Size(bw, bh),
                                        blendMode = if (isDarkPaperFilter) BlendMode.SrcOver else BlendMode.Multiply
                                    )
                                } else if (isDarkPaperFilter) {
                                    drawRect(
                                        color = solidCol.copy(alpha = (colAlpha * 0.45f).coerceIn(0.22f, 0.48f)),
                                        topLeft = Offset(bl, bt),
                                        size = Size(bw, bh)
                                    )
                                } else {
                                    drawRect(
                                        color = solidCol.copy(alpha = colAlpha),
                                        topLeft = Offset(bl, bt),
                                        size = Size(bw, bh),
                                        blendMode = BlendMode.Multiply
                                    )
                                }
                            }
                            EditorToolMode.UNDERLINE -> {
                                val underY = (bt + bh + 1.2f).coerceAtMost(h - 1f)
                                drawLine(
                                    color = solidCol,
                                    start = Offset(bl, underY),
                                    end = Offset(bl + bw, underY),
                                    strokeWidth = 2.6f,
                                    cap = StrokeCap.Round
                                )
                            }
                            EditorToolMode.STRIKETHROUGH -> {
                                val midY = bt + bh * 0.54f
                                drawLine(
                                    color = solidCol,
                                    start = Offset(bl, midY),
                                    end = Offset(bl + bw, midY),
                                    strokeWidth = 2.6f,
                                    cap = StrokeCap.Round
                                )
                            }
                            else -> Unit
                        }
                    }
                } else {
                    val previewColor = if (activeTool == EditorToolMode.REDACTION) Color.Black.copy(alpha = 0.72f)
                    else Color(activeColorArgb.toInt())
                    drawRect(
                        color = previewColor,
                        topLeft = Offset(min(s.x, e.x), min(s.y, e.y)),
                        size = Size(max(12f, abs(e.x - s.x)), max(12f, abs(e.y - s.y)))
                    )
                }
            }
        }

        // Interactive Direct In-Place Object Layer (Inline PDF Text Edit, Form Fill, Text Box, Sticky Note, Stamp, Image, Signature)
        val density = LocalDensity.current
        annotations.forEach { ann ->
            val type = AnnotationType.entries.firstOrNull { it.name == ann.type } ?: return@forEach
            val isComicComment = type == AnnotationType.STICKY_NOTE || type == AnnotationType.SHAPE_CALLOUT
            val isImageSignature = type == AnnotationType.SIGNATURE &&
                ann.extraPathOrLabel.isNotBlank() && !ann.extraPathOrLabel.startsWith("sw:")
            val isVectorSignature = type == AnnotationType.SIGNATURE && !isImageSignature
            val isObjectLayer = type in setOf(
                AnnotationType.EDIT_TEXT,
                AnnotationType.FORM_FIELD,
                AnnotationType.TEXT_BOX,
                AnnotationType.STICKY_NOTE,
                AnnotationType.SHAPE_CALLOUT,
                AnnotationType.STAMP,
                AnnotationType.IMAGE
            ) || isImageSignature || (isVectorSignature && isEditModeOpen)

            if (!isObjectLayer) return@forEach

            key(ann.id) {
            val isSelected = selectedAnnotationId == ann.id && (isEditModeOpen || isComicComment)
            var liveDx by remember(ann.id, ann.xNorm) { mutableFloatStateOf(0f) }
            var liveDy by remember(ann.id, ann.yNorm) { mutableFloatStateOf(0f) }

            val offsetX = (ann.xNorm * widthPx + liveDx).roundToInt()
            val offsetY = (ann.yNorm * heightPx + liveDy).roundToInt()
            val boxWidthDp = (pageWidthDp * ann.widthNorm).coerceAtLeast(36.dp)
            val boxHeightDp = (pageHeightDp * ann.heightNorm).coerceAtLeast(18.dp)

            if (isComicComment) {
                val baseStyle = remember(ann.extraPathOrLabel) {
                    CommentBubbleStyle.fromJson(ann.extraPathOrLabel)
                }
                var liveResizeScale by remember(ann.id, ann.extraPathOrLabel) { mutableFloatStateOf(baseStyle.scale) }
                var liveResizeWidthNorm by remember(ann.id, ann.extraPathOrLabel) { mutableFloatStateOf(baseStyle.maxWidthNorm) }
                var bubbleSizePx by remember(ann.id) { mutableStateOf(IntSize.Zero) }
                val latestAnn by rememberUpdatedState(ann)
                val latestSelectedId by rememberUpdatedState(selectedAnnotationId)

                val effectiveStyle = CommentBubbleStyle(
                    scale = liveResizeScale,
                    maxWidthNorm = liveResizeWidthNorm
                )
                val tailOnRight = ann.xNorm > 0.58f
                val tailAnchorInsetPx = with(density) { (16.dp * effectiveStyle.scale).toPx() }
                val edgePadPx = with(density) { 6.dp.toPx() }
                val bubbleW = bubbleSizePx.width.toFloat()
                val bubbleH = bubbleSizePx.height.toFloat()

                val anchorX = ann.xNorm * widthPx + liveDx
                val anchorY = ann.yNorm * heightPx + liveDy
                val rawBubbleX = if (tailOnRight && bubbleW > 0f) {
                    anchorX - bubbleW + tailAnchorInsetPx
                } else {
                    anchorX - tailAnchorInsetPx
                }
                val rawBubbleY = if (bubbleH > 0f) anchorY - bubbleH else anchorY - with(density) { 36.dp.toPx() }
                val maxAllowedX = (widthPx - bubbleW - edgePadPx).coerceAtLeast(edgePadPx)
                val maxAllowedY = (heightPx - bubbleH - edgePadPx).coerceAtLeast(edgePadPx)
                val clampedX = rawBubbleX.coerceIn(edgePadPx, maxAllowedX).roundToInt()
                val clampedY = rawBubbleY.coerceIn(edgePadPx, maxAllowedY).roundToInt()

                val pillHeightPx = with(density) { 42.dp.toPx() }
                val showPillBelow = clampedY < pillHeightPx
                val tailHeightDp = (9.dp * effectiveStyle.scale).coerceIn(6.dp, 16.dp)

                Box(
                    modifier = Modifier
                        .offset { IntOffset(clampedX, clampedY) }
                ) {
                    Box(
                        modifier = Modifier
                            .onSizeChanged { bubbleSizePx = it }
                            .pointerInput(ann.id, widthPx, heightPx) {
                                detectTapGestures {
                                    if (latestSelectedId == ann.id) {
                                        onEditExistingAnnotation(latestAnn)
                                    } else {
                                        latestSelectAnn(ann.id)
                                    }
                                }
                            }
                            .pointerInput(ann.id, ann.xNorm, ann.yNorm, widthPx, heightPx, isSelected, isEditModeOpen) {
                                if (isSelected || isEditModeOpen) {
                                    detectDragGestures(
                                        onDragStart = { latestSelectAnn(ann.id) },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            liveDx += dragAmount.x
                                            liveDy += dragAmount.y
                                        },
                                        onDragEnd = {
                                            val dxNorm = liveDx / widthPx
                                            val dyNorm = liveDy / heightPx
                                            liveDx = 0f
                                            liveDy = 0f
                                            if (abs(dxNorm) > 0.002f || abs(dyNorm) > 0.002f) {
                                                val cur = latestAnn
                                                onUpdateAnnotation(
                                                    cur.copy(
                                                        xNorm = (cur.xNorm + dxNorm).coerceIn(0.03f, 0.97f),
                                                        yNorm = (cur.yNorm + dyNorm).coerceIn(0.04f, 0.97f)
                                                    )
                                                )
                                            }
                                        },
                                        onDragCancel = {
                                            liveDx = 0f
                                            liveDy = 0f
                                        }
                                    )
                                }
                            }
                            .testTag("comic_comment_bubble_${ann.id}")
                    ) {
                        ComicSpeechBubble(
                            text = ann.textContent.ifBlank {
                                if (type == AnnotationType.SHAPE_CALLOUT && !ann.extraPathOrLabel.trimStart().startsWith("{")) {
                                    ann.extraPathOrLabel
                                } else ""
                            },
                            style = effectiveStyle,
                            isCallout = type == AnnotationType.SHAPE_CALLOUT,
                            isDarkPaper = isDarkPaperFilter,
                            isSelected = isSelected,
                            isPreview = false,
                            pageWidthDp = pageWidthDp,
                            tailOnRight = tailOnRight
                        )

                        // Bottom-right corner drag-resize handle (adjusts width + scale smoothly)
                        if (isSelected) {
                            val scaleDragUnitPx = with(density) { 170.dp.toPx().coerceAtLeast(120f) }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .offset(x = 11.dp, y = -(tailHeightDp - 11.dp))
                                    .size(36.dp)
                                    .pointerInput(ann.id, widthPx, heightPx, baseStyle) {
                                        var accDx = 0f
                                        var accDy = 0f
                                        detectDragGestures(
                                            onDragStart = {
                                                accDx = 0f
                                                accDy = 0f
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                accDx += dragAmount.x
                                                accDy += dragAmount.y
                                                liveResizeWidthNorm = (baseStyle.maxWidthNorm + accDx / widthPx)
                                                    .coerceIn(0.22f, 0.88f)
                                                liveResizeScale = (baseStyle.scale + accDy / scaleDragUnitPx)
                                                    .coerceIn(0.65f, 2.1f)
                                            },
                                            onDragEnd = {
                                                val committed = CommentBubbleStyle(
                                                    scale = liveResizeScale,
                                                    maxWidthNorm = liveResizeWidthNorm
                                                )
                                                onUpdateAnnotation(
                                                    latestAnn.copy(extraPathOrLabel = committed.toJson())
                                                )
                                            },
                                            onDragCancel = {
                                                liveResizeScale = baseStyle.scale
                                                liveResizeWidthNorm = baseStyle.maxWidthNorm
                                            }
                                        )
                                    }
                                    .testTag("comment_resize_handle_${ann.id}")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF2563EB),
                                    contentColor = Color.White,
                                    border = BorderStroke(1.5.dp, Color.White),
                                    shadowElevation = 4.dp,
                                    modifier = Modifier.size(22.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.OpenInFull,
                                            contentDescription = "Resize comment",
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Floating Comment Controls Pill (Smaller −, Larger +, Edit, Delete)
                    if (isSelected) {
                        val pillOffsetY = if (showPillBelow) {
                            (bubbleSizePx.height + with(density) { 4.dp.toPx() }).roundToInt()
                        } else {
                            (-with(density) { 40.dp.toPx() }).roundToInt()
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            tonalElevation = 0.dp,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .offset { IntOffset(0, pillOffsetY) }
                                .testTag("comment_controls_pill_${ann.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        val next = CommentBubbleStyle(
                                            scale = (effectiveStyle.scale - 0.15f).coerceAtLeast(0.65f),
                                            maxWidthNorm = (effectiveStyle.maxWidthNorm - 0.05f).coerceAtLeast(0.24f)
                                        )
                                        liveResizeScale = next.scale
                                        liveResizeWidthNorm = next.maxWidthNorm
                                        onUpdateAnnotation(latestAnn.copy(extraPathOrLabel = next.toJson()))
                                    },
                                    modifier = Modifier.size(32.dp).testTag("comment_smaller_${ann.id}")
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Smaller comment", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = {
                                        val next = CommentBubbleStyle(
                                            scale = (effectiveStyle.scale + 0.15f).coerceAtMost(2.1f),
                                            maxWidthNorm = (effectiveStyle.maxWidthNorm + 0.05f).coerceAtMost(0.88f)
                                        )
                                        liveResizeScale = next.scale
                                        liveResizeWidthNorm = next.maxWidthNorm
                                        onUpdateAnnotation(latestAnn.copy(extraPathOrLabel = next.toJson()))
                                    },
                                    modifier = Modifier.size(32.dp).testTag("comment_larger_${ann.id}")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Larger comment", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = { onEditExistingAnnotation(latestAnn) },
                                    modifier = Modifier.size(32.dp).testTag("comment_edit_${ann.id}")
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit comment", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = {
                                        latestSelectAnn(null)
                                        onDeleteAnnotation(ann.id)
                                    },
                                    modifier = Modifier.size(32.dp).testTag("comment_delete_${ann.id}")
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete comment", tint = Color(0xFFF87171), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            } else {

            val interactiveMod = if (isEditModeOpen) {
                Modifier
                    .pointerInput(ann.id, widthPx, heightPx) {
                        detectTapGestures {
                            latestSelectAnn(if (selectedAnnotationId == ann.id) null else ann.id)
                        }
                    }
                    .pointerInput(ann.id, ann.xNorm, ann.yNorm, widthPx, heightPx) {
                        detectDragGestures(
                            onDragStart = { latestSelectAnn(ann.id) },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                liveDx += dragAmount.x
                                liveDy += dragAmount.y
                            },
                            onDragEnd = {
                                val dxNorm = liveDx / widthPx
                                val dyNorm = liveDy / heightPx
                                liveDx = 0f
                                liveDy = 0f
                                if (abs(dxNorm) > 0.002f || abs(dyNorm) > 0.002f) {
                                    val movedStroke = if (isVectorSignature && ann.strokePointsJson.isNotBlank()) {
                                        val shifted = PdfCoreEngine.parseNormalizedStrokes(ann.strokePointsJson).map { stroke ->
                                            stroke.map { (px, py) ->
                                                (px + dxNorm).coerceIn(0f, 1f) to (py + dyNorm).coerceIn(0f, 1f)
                                            }
                                        }
                                        PdfCoreEngine.serializeNormalizedStrokes(shifted)
                                    } else {
                                        ann.strokePointsJson
                                    }
                                    onUpdateAnnotation(
                                        ann.copy(
                                            xNorm = (ann.xNorm + dxNorm).coerceIn(0f, 0.94f),
                                            yNorm = (ann.yNorm + dyNorm).coerceIn(0f, 0.94f),
                                            strokePointsJson = movedStroke
                                        )
                                    )
                                }
                            }
                        )
                    }
            } else Modifier

            Box(
                modifier = Modifier
                    .offset { IntOffset(offsetX, offsetY) }
            ) {
                val selectionBorder = if (isSelected) {
                    Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(3.dp))
                } else Modifier

                when {
                    type == AnnotationType.EDIT_TEXT || type == AnnotationType.FORM_FIELD || type == AnnotationType.TEXT_BOX -> {
                        val meta = remember(ann.extraPathOrLabel) { PdfTextStyleMeta.fromJson(ann.extraPathOrLabel) }
                        val resolvedFont = remember(meta.fontFamily, downloadedFontIds) {
                            PdfFontManager.resolveComposeFontFamily(context, meta.fontFamily)
                        }
                        val coverBg = type == AnnotationType.EDIT_TEXT || meta.coverBackground
                        val bgColor = if (coverBg) Color(meta.bgColorArgb or 0xFF000000.toInt()) else Color.Transparent
                        val inkColor = Color((ann.colorArgb.toInt()) or 0xFF000000.toInt())
                        // Exact visual match to PDF pt size on screen (zero size jump!)
                        val scaledSp = (meta.fontSizeSp * (pageWidthDp.value / 595f)).coerceIn(7f, 34f)
                        val textAlign = when (meta.alignment.uppercase()) {
                            "CENTER" -> TextAlign.Center
                            "RIGHT" -> TextAlign.End
                            "JUSTIFY" -> TextAlign.Justify
                            else -> TextAlign.Start
                        }
                        val textStyle = TextStyle(
                            color = inkColor,
                            fontFamily = resolvedFont,
                            fontWeight = if (meta.isBold) FontWeight.Bold else FontWeight.Normal,
                            fontStyle = if (meta.isItalic) FontStyle.Italic else FontStyle.Normal,
                            textDecoration = if (meta.isUnderlined) TextDecoration.Underline else TextDecoration.None,
                            textAlign = textAlign,
                            fontSize = scaledSp.sp,
                            lineHeight = (scaledSp * 1.12f).sp
                        )

                        if (isSelected) {
                            // DIRECT INLINE EDITING ON THE PDF — no dialog, no doc conversion, exact same layout & font!
                            var localText by remember(ann.id) { mutableStateOf(ann.textContent) }
                            val focusRequester = remember(ann.id) { FocusRequester() }
                            LaunchedEffect(ann.textContent) {
                                if (ann.textContent != localText) {
                                    localText = ann.textContent
                                }
                            }
                            LaunchedEffect(ann.id, isSelected) {
                                if (isSelected) {
                                    try {
                                        focusRequester.requestFocus()
                                    } catch (_: Exception) {
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .widthIn(min = boxWidthDp, max = (pageWidthDp * (1f - ann.xNorm)).coerceAtLeast(boxWidthDp))
                                    .heightIn(min = boxHeightDp)
                                    .background(
                                        if (coverBg) bgColor else Color.White.copy(alpha = 0.88f),
                                        RoundedCornerShape(2.dp)
                                    )
                                    .then(selectionBorder)
                                    .then(interactiveMod)
                                    .padding(horizontal = 2.dp, vertical = 1.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                BasicTextField(
                                    value = localText,
                                    onValueChange = { next ->
                                        localText = next
                                        onUpdateAnnotation(ann.copy(textContent = next))
                                    },
                                    textStyle = textStyle,
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(focusRequester)
                                        .testTag("inline_pdf_text_field_${ann.id}"),
                                    decorationBox = { inner ->
                                        if (localText.isEmpty()) {
                                            Text(
                                                text = if (type == AnnotationType.FORM_FIELD) "Type form text…" else "Type text…",
                                                style = textStyle.copy(color = inkColor.copy(alpha = 0.42f))
                                            )
                                        }
                                        inner()
                                    }
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .widthIn(min = boxWidthDp, max = (pageWidthDp * (1f - ann.xNorm)).coerceAtLeast(boxWidthDp))
                                    .heightIn(min = boxHeightDp)
                                    .background(bgColor, RoundedCornerShape(2.dp))
                                    .then(interactiveMod)
                                    .padding(horizontal = 2.dp, vertical = 1.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = ann.textContent.ifBlank { meta.label },
                                    style = textStyle,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    type == AnnotationType.STAMP -> {
                        val stampColor = Color((ann.colorArgb.toInt()) or 0xFF000000.toInt())
                        Surface(
                            modifier = Modifier
                                .then(selectionBorder)
                                .then(interactiveMod),
                            color = Color.Transparent,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(2.dp, stampColor)
                        ) {
                            Text(
                                text = ann.textContent.ifBlank { "APPROVED" },
                                color = stampColor,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    type == AnnotationType.IMAGE || isImageSignature -> {
                        val imgBmp = remember(ann.extraPathOrLabel) {
                            val f = File(ann.extraPathOrLabel)
                            if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
                        }
                        if (imgBmp != null) {
                            Image(
                                bitmap = imgBmp.asImageBitmap(),
                                contentDescription = if (isImageSignature) "Signature image" else "Inserted photo",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(width = boxWidthDp, height = boxHeightDp)
                                    .then(selectionBorder)
                                    .then(interactiveMod)
                            )
                        }
                    }

                    isVectorSignature -> {
                        Box(
                            modifier = Modifier
                                .size(width = boxWidthDp, height = boxHeightDp)
                                .then(selectionBorder)
                                .then(interactiveMod)
                        )
                    }
                }

                // Floating Object Controls Pill (Solid theme color matching screenshots!)
                if (isSelected) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        tonalElevation = 0.dp,
                        shadowElevation = 6.dp,
                        modifier = Modifier.offset(y = (-38).dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    if (type in setOf(AnnotationType.EDIT_TEXT, AnnotationType.FORM_FIELD, AnnotationType.TEXT_BOX)) {
                                        val m = PdfTextStyleMeta.fromJson(ann.extraPathOrLabel)
                                        val nextMeta = m.copy(fontSizeSp = (m.fontSizeSp - 1.5f).coerceAtLeast(7f))
                                        onUpdateAnnotation(
                                            ann.copy(
                                                widthNorm = (ann.widthNorm * 0.92f).coerceAtLeast(0.08f),
                                                heightNorm = (ann.heightNorm * 0.92f).coerceAtLeast(0.018f),
                                                extraPathOrLabel = nextMeta.toJson()
                                            )
                                        )
                                    } else {
                                        onUpdateAnnotation(
                                            ann.copy(
                                                widthNorm = (ann.widthNorm * 0.85f).coerceAtLeast(0.08f),
                                                heightNorm = (ann.heightNorm * 0.85f).coerceAtLeast(0.04f)
                                            )
                                        )
                                    }
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Smaller", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = {
                                    if (type in setOf(AnnotationType.EDIT_TEXT, AnnotationType.FORM_FIELD, AnnotationType.TEXT_BOX)) {
                                        val m = PdfTextStyleMeta.fromJson(ann.extraPathOrLabel)
                                        val nextMeta = m.copy(fontSizeSp = (m.fontSizeSp + 1.5f).coerceAtMost(36f))
                                        onUpdateAnnotation(
                                            ann.copy(
                                                widthNorm = (ann.widthNorm * 1.10f).coerceAtMost(0.95f),
                                                heightNorm = (ann.heightNorm * 1.10f).coerceAtMost(0.6f),
                                                extraPathOrLabel = nextMeta.toJson()
                                            )
                                        )
                                    } else {
                                        onUpdateAnnotation(
                                            ann.copy(
                                                widthNorm = (ann.widthNorm * 1.15f).coerceAtMost(0.92f),
                                                heightNorm = (ann.heightNorm * 1.15f).coerceAtMost(0.8f)
                                            )
                                        )
                                    }
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Larger", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                            }
                            if (type in setOf(AnnotationType.STICKY_NOTE, AnnotationType.SHAPE_CALLOUT)) {
                                IconButton(
                                    onClick = { onEditExistingAnnotation(ann) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit comment", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                }
                            }
                            IconButton(
                                onClick = {
                                    latestSelectAnn(null)
                                    onDeleteAnnotation(ann.id)
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete item", tint = Color(0xFFF87171), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
            } // end else (non-comic object)
            } // end key(ann.id)
        }
    }
}

@Composable
fun EditorToolsBottomDock(
    activeTool: EditorToolMode,
    activeColorArgb: Long,
    isRecordingVoice: Boolean,
    onSelectTool: (EditorToolMode) -> Unit,
    onSelectColor: (Long) -> Unit,
    onInsertImageClick: () -> Unit,
    onSmartRedactClick: () -> Unit,
    onToggleVoiceRecord: () -> Unit
) {
    Surface(
        tonalElevation = 0.dp,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp)) {
            if (activeTool !in setOf(EditorToolMode.NONE, EditorToolMode.ERASER, EditorToolMode.REDACTION, EditorToolMode.IMAGE, EditorToolMode.VOICE_NOTE)) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    items(EditorPaletteColors) { (_, argb) ->
                        val selected = activeColorArgb == argb
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color(argb.toInt() or 0xFF000000.toInt()))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.White,
                                    shape = CircleShape
                                )
                                .clickable { onSelectColor(argb) }
                        )
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val tools = listOf(
                    Triple(EditorToolMode.NONE, Icons.Default.PanTool, Color(0xFF64748B)),
                    Triple(EditorToolMode.EDIT_TEXT, Icons.Default.Title, Color(0xFFEC4899)),
                    Triple(EditorToolMode.FORM_FIELD, Icons.Default.EditNote, Color(0xFF0EA5E9)),
                    Triple(EditorToolMode.SIGNATURE, Icons.Default.Draw, Color(0xFF6366F1)),
                    Triple(EditorToolMode.IMAGE, Icons.Default.Image, Color(0xFF10B981)),
                    Triple(EditorToolMode.HIGHLIGHT, Icons.Default.Highlight, Color(0xFFF59E0B)),
                    Triple(EditorToolMode.FREEHAND, Icons.Default.Brush, Color(0xFFEF4444)),
                    Triple(EditorToolMode.STICKY_NOTE, Icons.Default.StickyNote2, Color(0xFFEAB308)),
                    Triple(EditorToolMode.UNDERLINE, Icons.Default.FormatUnderlined, Color(0xFF3B82F6)),
                    Triple(EditorToolMode.STRIKETHROUGH, Icons.Default.FormatStrikethrough, Color(0xFFF97316)),
                    Triple(EditorToolMode.TEXT_BOX, Icons.Default.TextFields, Color(0xFF14B8A6)),
                    Triple(EditorToolMode.STAMP, Icons.Default.Verified, Color(0xFFDC2626)),
                    Triple(EditorToolMode.SHAPE_BOX, Icons.Default.CropSquare, Color(0xFF8B5CF6)),
                    Triple(EditorToolMode.SHAPE_ARROW, Icons.Default.NorthEast, Color(0xFF06B6D4)),
                    Triple(EditorToolMode.SHAPE_CIRCLE, Icons.Default.RadioButtonUnchecked, Color(0xFF22C55E)),
                    Triple(EditorToolMode.SHAPE_CALLOUT, Icons.Default.ChatBubble, Color(0xFF38BDF8)),
                    Triple(EditorToolMode.REDACTION, Icons.Default.VisibilityOff, Color(0xFF475569)),
                    Triple(EditorToolMode.ERASER, Icons.Default.Delete, Color(0xFFF43F5E)),
                    Triple(EditorToolMode.VOICE_NOTE, if (isRecordingVoice) Icons.Default.Stop else Icons.Default.Mic, Color(0xFFA855F7))
                )
                items(tools) { (tool, icon, accent) ->
                    val isSelected = activeTool == tool || (tool == EditorToolMode.VOICE_NOTE && isRecordingVoice)
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            when (tool) {
                                EditorToolMode.IMAGE -> {
                                    if (activeTool == EditorToolMode.IMAGE) {
                                        onInsertImageClick()
                                    } else {
                                        onSelectTool(EditorToolMode.IMAGE)
                                    }
                                }
                                EditorToolMode.VOICE_NOTE -> onToggleVoiceRecord()
                                else -> onSelectTool(tool)
                            }
                        },
                        label = { Text(if (tool == EditorToolMode.VOICE_NOTE && isRecordingVoice) "Stop Rec" else tool.label) },
                        leadingIcon = {
                            Icon(
                                icon,
                                contentDescription = tool.label,
                                tint = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else accent,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.22f)
                        ),
                        modifier = Modifier.testTag("editor_tool_${tool.name.lowercase()}")
                    )
                }
                item {
                    AssistChip(
                        onClick = onSmartRedactClick,
                        label = { Text("Smart Redact") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.AutoFixHigh,
                                contentDescription = "Smart Redact",
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("editor_tool_smart_redact")
                    )
                }
            }
        }
    }
}

@Composable
fun FoxitTextEditDialog(
    title: String,
    initialText: String,
    initialStyle: PdfTextStyleMeta,
    initialInkColorArgb: Long,
    isFormMode: Boolean,
    downloadedFontIds: Set<String> = emptySet(),
    downloadingFontId: String? = null,
    onDownloadFont: (String) -> Unit = {},
    onDismiss: () -> Unit,
    onConfirm: (text: String, style: PdfTextStyleMeta, inkColorArgb: Long) -> Unit
) {
    val context = LocalContext.current
    var text by remember { mutableStateOf(initialText) }
    var fontFamily by remember { mutableStateOf(initialStyle.fontFamily) }
    var fontSizeSp by remember { mutableFloatStateOf(initialStyle.fontSizeSp.coerceIn(8f, 32f)) }
    var isBold by remember { mutableStateOf(initialStyle.isBold) }
    var isItalic by remember { mutableStateOf(initialStyle.isItalic) }
    var coverBackground by remember { mutableStateOf(initialStyle.coverBackground) }
    var inkColorArgb by remember { mutableLongStateOf(initialInkColorArgb or 0xFF000000L) }
    val todayFormatted = remember {
        SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
    }
    val selectedSpec = remember(fontFamily) { PdfFontManager.findSpec(fontFamily) }
    val isSelectedFontLocal = selectedSpec.isBuiltIn || selectedSpec.id in downloadedFontIds
    val isDownloading = downloadingFontId == selectedSpec.id

    FolioAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(if (isFormMode) "Form Entry" else "PDF Text") },
                    minLines = 2,
                    maxLines = 5,
                    shape = FolioDialogInputShape,
                    colors = folioDialogTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (isFormMode) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        AssistChip(onClick = { text = "✓" }, label = { Text("✓ Check") })
                        AssistChip(onClick = { text = "✗" }, label = { Text("✗ Cross") })
                        AssistChip(onClick = { text = todayFormatted }, label = { Text(todayFormatted) })
                    }
                }

                // Font Type Picker with Auto-Recognized PDF Font & Download option
                Text(
                    text = if (initialStyle.detectedFontName.isNotBlank()) {
                        "Font Type (Detected: ${initialStyle.detectedFontName})"
                    } else "Font Type",
                    style = MaterialTheme.typography.labelMedium
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    items(PdfFontManager.catalog, key = { it.id }) { spec ->
                        val previewFf = remember(spec.id, downloadedFontIds) {
                            PdfFontManager.resolveComposeFontFamily(context, spec.id)
                        }
                        FilterChip(
                            selected = selectedSpec.id == spec.id,
                            onClick = { fontFamily = spec.id },
                            label = {
                                Text(
                                    spec.displayName.substringBefore(" ("),
                                    fontFamily = previewFf,
                                    fontSize = 12.sp
                                )
                            }
                        )
                    }
                }
                if (!isSelectedFontLocal) {
                    OutlinedButton(
                        onClick = { if (!isDownloading) onDownloadFont(selectedSpec.id) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isDownloading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(if (isDownloading) "Downloading ${selectedSpec.displayName}…" else "Download ${selectedSpec.displayName}")
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Size: ${fontSizeSp.roundToInt()}pt", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                    FilterChip(
                        selected = isBold,
                        onClick = { isBold = !isBold },
                        label = { Icon(Icons.Default.FormatBold, contentDescription = "Bold", modifier = Modifier.size(16.dp)) }
                    )
                    Spacer(Modifier.width(6.dp))
                    FilterChip(
                        selected = isItalic,
                        onClick = { isItalic = !isItalic },
                        label = { Icon(Icons.Default.FormatItalic, contentDescription = "Italic", modifier = Modifier.size(16.dp)) }
                    )
                }
                Slider(
                    value = fontSizeSp,
                    onValueChange = { fontSizeSp = it },
                    valueRange = 8f..30f
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Ink:", style = MaterialTheme.typography.labelMedium)
                    TextInkSwatches.forEach { (_, argb) ->
                        val sel = (inkColorArgb or 0xFF000000L) == argb
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(argb.toInt()))
                                .border(
                                    width = if (sel) 2.5.dp else 1.dp,
                                    color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                )
                                .clickable { inkColorArgb = argb }
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Cover Original PDF Text", style = MaterialTheme.typography.labelMedium)
                        Text(
                            if (coverBackground) "Masks old text with sampled PDF paper color" else "Transparent background (ideal for forms)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = coverBackground, onCheckedChange = { coverBackground = it })
                }
            }
        },
        confirmButton = {
            FolioDialogConfirmButton(
                text = "Apply",
                enabled = text.isNotBlank(),
                onClick = {
                    onConfirm(
                        text.trim(),
                        initialStyle.copy(
                            fontFamily = fontFamily,
                            fontSizeSp = fontSizeSp,
                            isBold = isBold,
                            isItalic = isItalic,
                            coverBackground = coverBackground
                        ),
                        inkColorArgb
                    )
                }
            )
        },
        dismissButton = { FolioDialogCancelButton(onClick = onDismiss) }
    )
}

@Composable
fun SignaturePadDialog(
    tapX: Float,
    tapY: Float,
    isInitials: Boolean = false,
    initialColorArgb: Long = 0xFF1B2A4AL,
    onDismiss: () -> Unit,
    onPickSignatureImage: () -> Unit,
    onPlaceVectorSignature: (
        strokeJson: String,
        localPresetJson: String?,
        boxX: Float,
        boxY: Float,
        boxW: Float,
        boxH: Float,
        colorArgb: Long,
        strokeWidthTag: String
    ) -> Unit,
    onPlaceTypedSignature: (
        typedText: String,
        styleMetaJson: String,
        localPresetJson: String?,
        boxX: Float,
        boxY: Float,
        boxW: Float,
        boxH: Float,
        colorArgb: Long
    ) -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Draw, 1 = Type, 2 = Photo
    val completedStrokes = remember { mutableStateListOf<List<Offset>>() }
    val activeStroke = remember { mutableStateListOf<Offset>() }
    var sigColor by remember { mutableLongStateOf(initialColorArgb or 0xFF000000L) }
    var penThickness by remember { mutableFloatStateOf(6f) } // 4f Fine, 6f Medium, 9f Bold
    var typedText by remember { mutableStateOf("") }
    var typedStyleIndex by remember { mutableIntStateOf(0) } // 0 Calligraphy, 1 Classic, 2 Clean
    var saveForReuse by remember { mutableStateOf(true) }

    val hasVectorDrawing = completedStrokes.any { it.size >= 2 }
    val canPlace = when (activeTab) {
        0 -> hasVectorDrawing
        1 -> typedText.trim().isNotEmpty()
        else -> false
    }
    val accent = MaterialTheme.colorScheme.primary
    val titleText = if (isInitials) "Add Initials" else "Add Signature"

    FolioAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(titleText) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                // Mode Tabs: Draw | Type | Photo
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf("Draw", "Type", "Photo").forEachIndexed { idx, label ->
                        val selected = activeTab == idx
                        Surface(
                            onClick = { activeTab = idx },
                            shape = FolioDialogInputShape,
                            color = if (selected) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) accent else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sig_tab_${label.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                Text(
                                    label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) accent else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // 8-color Ink Selector (for Draw & Type)
                if (activeTab != 2) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FILL_SIGN_INK_COLORS.forEach { (name, argb) ->
                            val selected = (sigColor or 0xFF000000L) == argb
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape
                                    )
                                    .padding(2.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb.toInt()))
                                    .clickable { sigColor = argb }
                                    .testTag("sig_color_${name.lowercase().replace(' ', '_')}")
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = name,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                when (activeTab) {
                    0 -> {
                        // Pen thickness chips
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Pen:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            listOf("Fine" to 3.8f, "Medium" to 6f, "Bold" to 9f).forEach { (lbl, w) ->
                                val selected = abs(penThickness - w) < 0.8f
                                FilterChip(
                                    selected = selected,
                                    onClick = { penThickness = w },
                                    label = { Text(lbl, fontSize = 11.sp) }
                                )
                            }
                        }

                        // Multi-stroke drawing pad
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(164.dp)
                                .clip(FolioDialogInputShape)
                                .background(Color.White)
                                .border(1.dp, MaterialTheme.colorScheme.outline, FolioDialogInputShape)
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(Unit) {
                                        detectDragGestures(
                                            onDragStart = { start ->
                                                activeStroke.clear()
                                                activeStroke.add(start)
                                            },
                                            onDrag = { change, _ ->
                                                change.consume()
                                                activeStroke.add(change.position)
                                            },
                                            onDragEnd = {
                                                if (activeStroke.size >= 2) {
                                                    completedStrokes.add(activeStroke.toList())
                                                }
                                                activeStroke.clear()
                                            },
                                            onDragCancel = {
                                                activeStroke.clear()
                                            }
                                        )
                                    }
                            ) {
                                // Subtle signature baseline guide
                                val baselineY = size.height * 0.78f
                                drawLine(
                                    color = Color(0xFFE2E8F0),
                                    start = Offset(20f, baselineY),
                                    end = Offset(size.width - 20f, baselineY),
                                    strokeWidth = 2f
                                )
                                val drawList: List<List<Offset>> = completedStrokes + listOf(activeStroke.toList())
                                drawList.forEach { pts ->
                                    if (pts.size >= 2) {
                                        val p = Path().apply {
                                            moveTo(pts[0].x, pts[0].y)
                                            for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                                        }
                                        drawPath(
                                            path = p,
                                            color = Color(sigColor.toInt()),
                                            style = Stroke(width = penThickness, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                        )
                                    }
                                }
                            }
                            if (!hasVectorDrawing && activeStroke.isEmpty()) {
                                Text(
                                    text = if (isInitials) "Draw initials here" else "Sign here (multi-stroke supported)",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 12.sp,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TextButton(
                                onClick = {
                                    if (completedStrokes.isNotEmpty()) {
                                        completedStrokes.removeAt(completedStrokes.lastIndex)
                                    }
                                },
                                enabled = completedStrokes.isNotEmpty()
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Undo")
                            }
                            TextButton(
                                onClick = {
                                    completedStrokes.clear()
                                    activeStroke.clear()
                                },
                                enabled = hasVectorDrawing
                            ) {
                                Text("Clear")
                            }
                        }
                    }

                    1 -> {
                        OutlinedTextField(
                            value = typedText,
                            onValueChange = { typedText = it },
                            label = { Text(if (isInitials) "Type initials" else "Type full name") },
                            placeholder = {
                                Text(
                                    if (isInitials) "e.g. M.K." else "e.g. Manish Kumar",
                                    fontStyle = FontStyle.Italic
                                )
                            },
                            singleLine = true,
                            shape = FolioDialogInputShape,
                            colors = folioDialogTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sig_type_input")
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf("Calligraphy", "Classic", "Clean").forEachIndexed { idx, lbl ->
                                FilterChip(
                                    selected = typedStyleIndex == idx,
                                    onClick = { typedStyleIndex = idx },
                                    label = { Text(lbl, fontSize = 11.sp) }
                                )
                            }
                        }
                        val previewFf = when (typedStyleIndex) {
                            0 -> FontFamily.Serif
                            1 -> FontFamily.Monospace
                            else -> FontFamily.SansSerif
                        }
                        val previewItalic = typedStyleIndex != 2
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp)
                                .clip(FolioDialogInputShape)
                                .background(Color.White)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FolioDialogInputShape)
                                .padding(horizontal = 12.dp)
                        ) {
                            Text(
                                text = typedText.ifBlank { if (isInitials) "M.K." else "Your Signature" },
                                color = if (typedText.isBlank()) Color(0xFF94A3B8) else Color(sigColor.toInt()),
                                fontFamily = previewFf,
                                fontStyle = if (previewItalic) FontStyle.Italic else FontStyle.Normal,
                                fontWeight = if (typedStyleIndex == 0) FontWeight.SemiBold else FontWeight.Medium,
                                fontSize = if (isInitials) 26.sp else 24.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    else -> {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Pick a photo of your handwritten signature on white paper. FolioPDF removes the background automatically so only clean ink is placed on the PDF.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = onPickSignatureImage,
                                shape = FolioDialogInputShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("import_signature_image_button")
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Choose Signature Photo")
                            }
                        }
                    }
                }

                if (activeTab != 2) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (isInitials) "Save initials for 1-tap reuse" else "Save signature for 1-tap reuse",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = saveForReuse,
                            onCheckedChange = { saveForReuse = it }
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (activeTab != 2) {
                FolioDialogConfirmButton(
                    text = "Place",
                    enabled = canPlace,
                    onClick = {
                        val boxW = if (isInitials) 0.16f else 0.34f
                        val boxH = if (isInitials) 0.075f else 0.12f
                        val startX = (tapX - boxW / 2f).coerceIn(0.03f, 1f - boxW - 0.02f)
                        val startY = (tapY - boxH / 2f).coerceIn(0.03f, 1f - boxH - 0.02f)

                        if (activeTab == 0) {
                            val validStrokes = completedStrokes.filter { it.size >= 2 }
                            val allPts = validStrokes.flatten()
                            val minX = allPts.minOf { it.x }
                            val minY = allPts.minOf { it.y }
                            val spanX = (allPts.maxOf { it.x } - minX).coerceAtLeast(36f)
                            val spanY = (allPts.maxOf { it.y } - minY).coerceAtLeast(24f)

                            val pageStrokes = validStrokes.map { stroke ->
                                stroke.map { pt ->
                                    (startX + ((pt.x - minX) / spanX) * boxW) to (startY + ((pt.y - minY) / spanY) * boxH)
                                }
                            }
                            val localStrokes = validStrokes.map { stroke ->
                                stroke.map { pt ->
                                    ((pt.x - minX) / spanX).coerceIn(0f, 1f) to ((pt.y - minY) / spanY).coerceIn(0f, 1f)
                                }
                            }
                            val presetJson = if (saveForReuse) {
                                JSONObject().apply {
                                    put("kind", "vector")
                                    put("strokes", PdfCoreEngine.serializeNormalizedStrokes(localStrokes))
                                    put("sw", penThickness.toDouble())
                                }.toString()
                            } else null

                            onPlaceVectorSignature(
                                PdfCoreEngine.serializeNormalizedStrokes(pageStrokes),
                                presetJson,
                                startX,
                                startY,
                                boxW,
                                boxH,
                                sigColor,
                                "sw:$penThickness"
                            )
                        } else {
                            val cleanText = typedText.trim()
                            val fontKey = when (typedStyleIndex) {
                                0 -> "SERIF"
                                1 -> "MONO"
                                else -> "SANS"
                            }
                            val isItalic = typedStyleIndex != 2
                            val isBold = typedStyleIndex == 0
                            val styleJson = PdfTextStyleMeta(
                                fontFamily = fontKey,
                                fontSizeSp = if (isInitials) 18f else 20f,
                                isBold = isBold,
                                isItalic = isItalic,
                                coverBackground = false
                            ).toJson()
                            val presetJson = if (saveForReuse) {
                                JSONObject().apply {
                                    put("kind", "typed")
                                    put("text", cleanText)
                                    put("font", fontKey)
                                    put("italic", isItalic)
                                    put("bold", isBold)
                                }.toString()
                            } else null

                            onPlaceTypedSignature(
                                cleanText,
                                styleJson,
                                presetJson,
                                startX,
                                startY,
                                if (isInitials) 0.18f else 0.36f,
                                0.055f,
                                sigColor
                            )
                        }
                    }
                )
            }
        },
        dismissButton = { FolioDialogCancelButton(onClick = onDismiss) }
    )
}

@Composable
fun SmartRedactDialog(
    onDismiss: () -> Unit,
    onRunSmartRedact: (String) -> Unit
) {
    var keyword by remember { mutableStateOf("") }
    FolioAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Smart Redact") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Automatically detects and blacks out sensitive emails, phone numbers, ID / Aadhaar / SSN numbers, plus any custom word on this page.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = keyword,
                    onValueChange = { keyword = it },
                    label = { Text("Optional keyword or name to redact") },
                    singleLine = true,
                    shape = FolioDialogInputShape,
                    colors = folioDialogTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            FolioDialogConfirmButton(
                text = "Redact",
                onClick = { onRunSmartRedact(keyword) }
            )
        },
        dismissButton = { FolioDialogCancelButton(onClick = onDismiss) }
    )
}

@Composable
fun QuickStampPickerDialog(
    initialColorArgb: Long = 0xFFDC2626L,
    onDismiss: () -> Unit,
    onPickStamp: (stampText: String, colorArgb: Long) -> Unit
) {
    val stamps = listOf("APPROVED", "CONFIDENTIAL", "REVIEWED", "DRAFT", "FINAL", "PAID", "VERIFIED", "SIGNED")
    val stampColors = listOf(
        "Crimson" to 0xFFDC2626L,
        "Green" to 0xFF15803DL,
        "Blue" to 0xFF1D4ED8L,
        "Navy" to 0xFF1B2A4AL,
        "Purple" to 0xFF6D28D9L,
        "Black" to 0xFF18181BL
    )
    var selectedColor by remember { mutableLongStateOf(initialColorArgb or 0xFF000000L) }
    var includeDate by remember { mutableStateOf(false) }
    var customStamp by remember { mutableStateOf("") }
    val todayShort = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date()) }
    val accent = MaterialTheme.colorScheme.primary

    fun formatStamp(base: String): String =
        if (includeDate) "${base.trim().uppercase()} · $todayShort" else base.trim().uppercase()

    FolioAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Stamps") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Color:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        stampColors.forEach { (name, argb) ->
                            val sel = (selectedColor or 0xFF000000L) == argb
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = if (sel) 2.5.dp else 1.dp,
                                        color = if (sel) accent else MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape
                                    )
                                    .padding(2.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb.toInt()))
                                    .clickable { selectedColor = argb }
                                    .testTag("stamp_color_${name.lowercase()}")
                            ) {
                                if (sel) {
                                    Icon(Icons.Default.Check, contentDescription = name, tint = Color.White, modifier = Modifier.size(13.dp))
                                }
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Include today's date ($todayShort)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = includeDate, onCheckedChange = { includeDate = it })
                }

                val tintColor = Color(selectedColor.toInt())
                stamps.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { stamp ->
                            OutlinedButton(
                                onClick = { onPickStamp(formatStamp(stamp), selectedColor) },
                                shape = FolioDialogInputShape,
                                border = BorderStroke(1.2.dp, tintColor.copy(alpha = 0.7f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    stamp,
                                    color = tintColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = customStamp,
                    onValueChange = { customStamp = it },
                    label = { Text("Custom stamp") },
                    placeholder = { Text("e.g. URGENT, RECEIVED", fontStyle = FontStyle.Italic) },
                    singleLine = true,
                    shape = FolioDialogInputShape,
                    colors = folioDialogTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            if (customStamp.isNotBlank()) {
                FolioDialogConfirmButton(
                    text = "Place",
                    onClick = { onPickStamp(formatStamp(customStamp), selectedColor) }
                )
            }
        },
        dismissButton = { FolioDialogCancelButton(onClick = onDismiss) }
    )
}
