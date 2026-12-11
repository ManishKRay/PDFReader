package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignJustify
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.FormatStrikethrough
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.text.font.FontStyle
import com.example.data.AnnotationEntity
import com.example.engine.PdfCoreEngine
import com.example.engine.PdfFontManager
import org.json.JSONObject
import com.example.engine.PdfTextStyleMeta
import com.example.viewmodel.EditorToolMode
import com.example.viewmodel.ReaderToolSection
import kotlin.math.roundToInt

/** 6x3 rich swatch palette matching the user's color picker screenshots. */
val ModeSwatchPaletteRgb: List<Int> = listOf(
    0x000000, 0x22C55E, 0xFFCA00, 0xFF6B00, 0xE61919, 0xA21CAF,
    0x00E5FF, 0x008A45, 0xFFF176, 0xFDBA74, 0xF472B6, 0xE879F9,
    0xFFFFFF, 0xD4D4D8, 0xA1A1AA, 0x71717A, 0x3F3F46, 0x2563EB
)

private val LineThicknessPresets: List<Float> = listOf(2f, 3.5f, 5.5f, 8f, 11f, 14.5f, 18.5f)

internal fun combineAlphaRgb(alpha: Float, rgb24: Int): Long {
    val a = (alpha.coerceIn(0.15f, 1f) * 255f).roundToInt().coerceIn(38, 255)
    return ((a.toLong() and 0xFFL) shl 24) or (rgb24.toLong() and 0x00FFFFFFL)
}

internal fun extractAlpha(argb: Long): Float = (((argb ushr 24) and 0xFFL).toFloat() / 255f).coerceIn(0.15f, 1f)
internal fun extractRgb24(argb: Long): Int = (argb and 0x00FFFFFFL).toInt()

@Composable
fun ReaderModeTopBar(
    section: ReaderToolSection,
    canUndo: Boolean,
    onDone: () -> Unit,
    onUndo: () -> Unit,
    onSavePdf: () -> Unit
) {
    val barBg = MaterialTheme.colorScheme.surface
    val ink = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary

    Surface(
        color = barBg,
        contentColor = ink,
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (section == ReaderToolSection.EDIT_PDF) {
                TextButton(
                    onClick = onDone,
                    modifier = Modifier.testTag("mode_done_button")
                ) {
                    Text(
                        "Done",
                        color = ink,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp
                    )
                }
            } else {
                IconButton(
                    onClick = onDone,
                    modifier = Modifier.size(44.dp).testTag("mode_done_button")
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = "Done",
                        tint = accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            if (section == ReaderToolSection.HIGHLIGHT) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.padding(end = 6.dp)
                ) {
                    Text(
                        text = "Auto-saved",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            IconButton(
                enabled = canUndo,
                onClick = onUndo,
                modifier = Modifier.size(42.dp).testTag("mode_undo_button")
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Undo,
                    contentDescription = "Undo",
                    tint = if (canUndo) ink else ink.copy(alpha = 0.3f),
                    modifier = Modifier.size(22.dp)
                )
            }

            if (section != ReaderToolSection.HIGHLIGHT) {
                IconButton(
                    onClick = onSavePdf,
                    modifier = Modifier.size(42.dp).testTag("editor_save_pdf_button")
                ) {
                    Icon(
                        Icons.Default.Save,
                        contentDescription = "Save PDF",
                        tint = Color(0xFF10B981),
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }
}

/**
 * 1. HIGHLIGHT MODE — ONLY Highlight, Underline, Strikethrough, and Color + Opacity picker.
 */
@Composable
fun HighlightModeBottomBar(
    activeTool: EditorToolMode,
    activeColorArgb: Long,
    onSelectTool: (EditorToolMode) -> Unit,
    onSelectColor: (Long) -> Unit
) {
    var showColorPanel by remember { mutableStateOf(false) }
    val barBg = MaterialTheme.colorScheme.surface
    val dividerColor = MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(barBg)
    ) {
        AnimatedVisibility(visible = showColorPanel) {
            ColorAndOpacityPanel(
                title = "Highlight color",
                activeColorArgb = activeColorArgb,
                onSelectColor = onSelectColor,
                onClose = { showColorPanel = false }
            )
        }
        HorizontalDivider(color = dividerColor)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            ModeIconButton(
                icon = Icons.Default.BorderColor,
                contentDescription = "Highlight",
                selected = activeTool == EditorToolMode.HIGHLIGHT,
                testTag = "highlight_mode_highlight",
                onClick = { onSelectTool(EditorToolMode.HIGHLIGHT) }
            )
            ModeIconButton(
                icon = Icons.Default.FormatUnderlined,
                contentDescription = "Underline",
                selected = activeTool == EditorToolMode.UNDERLINE,
                testTag = "highlight_mode_underline",
                onClick = { onSelectTool(EditorToolMode.UNDERLINE) }
            )
            ModeIconButton(
                icon = Icons.Default.FormatStrikethrough,
                contentDescription = "Strikethrough",
                selected = activeTool == EditorToolMode.STRIKETHROUGH,
                testTag = "highlight_mode_strike",
                onClick = { onSelectTool(EditorToolMode.STRIKETHROUGH) }
            )
            VerticalDivider(modifier = Modifier.height(24.dp), color = dividerColor)
            ColorCircleToggleButton(
                colorArgb = activeColorArgb,
                expanded = showColorPanel,
                testTag = "highlight_color_toggle",
                onClick = { showColorPanel = !showColorPanel }
            )
        }
    }
}

/**
 * 2. DRAW MODE — ONLY Freehand Pen, Eraser, Line Thickness, Drawing Color + Opacity, and Snap to Shape.
 */
@Composable
fun DrawModeBottomBar(
    activeTool: EditorToolMode,
    activeColorArgb: Long,
    activeStrokeWidth: Float,
    snapToShapeEnabled: Boolean,
    onSelectTool: (EditorToolMode) -> Unit,
    onSelectColor: (Long) -> Unit,
    onSelectStrokeWidth: (Float) -> Unit,
    onToggleSnapToShape: () -> Unit
) {
    var openPanel by remember { mutableStateOf<String?>(null) } // "thickness" | "color" | null
    val barBg = MaterialTheme.colorScheme.surface
    val dividerColor = MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(barBg)
    ) {
        AnimatedVisibility(visible = openPanel == "thickness") {
            LineThicknessPanel(
                activeStrokeWidth = activeStrokeWidth,
                activeColor = Color(extractRgb24(activeColorArgb) or 0xFF000000.toInt()),
                onSelectStrokeWidth = {
                    onSelectStrokeWidth(it)
                    onSelectTool(EditorToolMode.FREEHAND)
                },
                onClose = { openPanel = null }
            )
        }
        AnimatedVisibility(visible = openPanel == "color") {
            ColorAndOpacityPanel(
                title = "Drawing color",
                activeColorArgb = activeColorArgb,
                onSelectColor = {
                    onSelectColor(it)
                    onSelectTool(EditorToolMode.FREEHAND)
                },
                onClose = { openPanel = null }
            )
        }
        HorizontalDivider(color = dividerColor)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            ModeIconButton(
                icon = Icons.Default.Brush,
                contentDescription = "Freehand Draw",
                selected = activeTool == EditorToolMode.FREEHAND,
                testTag = "draw_mode_pen",
                onClick = { onSelectTool(EditorToolMode.FREEHAND) }
            )
            ModeIconButton(
                icon = Icons.Default.Delete,
                contentDescription = "Eraser",
                selected = activeTool == EditorToolMode.ERASER,
                testTag = "draw_mode_eraser",
                onClick = {
                    openPanel = null
                    onSelectTool(EditorToolMode.ERASER)
                }
            )
            VerticalDivider(modifier = Modifier.height(24.dp), color = dividerColor)
            ModeIconButton(
                icon = Icons.Default.Menu,
                contentDescription = "Line thickness",
                selected = openPanel == "thickness",
                testTag = "draw_thickness_toggle",
                onClick = { openPanel = if (openPanel == "thickness") null else "thickness" }
            )
            ColorCircleToggleButton(
                colorArgb = activeColorArgb,
                expanded = openPanel == "color",
                testTag = "draw_color_toggle",
                onClick = { openPanel = if (openPanel == "color") null else "color" }
            )
            VerticalDivider(modifier = Modifier.height(24.dp), color = dividerColor)
            ModeIconButton(
                icon = Icons.Default.AutoFixHigh,
                contentDescription = "Snap to shape",
                selected = snapToShapeEnabled,
                testTag = "draw_snap_shape_toggle",
                onClick = onToggleSnapToShape
            )
        }
    }
}

/**
 * Curated solid ink palette for Fill & Sign (Form Text, Check/Cross/Dot/Circle/Box/Line, Date, Stamp, Signatures).
 */
internal val FILL_SIGN_INK_COLORS: List<Pair<String, Long>> = listOf(
    "Black" to 0xFF18181BL,
    "Navy" to 0xFF1B2A4AL,
    "Royal Blue" to 0xFF1D4ED8L,
    "Crimson" to 0xFFDC2626L,
    "Forest Green" to 0xFF15803DL,
    "Purple" to 0xFF6D28D9L,
    "Brown" to 0xFF78350FL,
    "Slate" to 0xFF475569L
)

/**
 * 3. FILL & SIGN MODE — Ink Color & Size picker, Form Text, Check, Cross, Dot, Circle, Box, Line,
 * Today's Date, Color Stamps, and Reusable Signature & Initials.
 */
@Composable
fun FillSignModeBottomBar(
    activeTool: EditorToolMode,
    activeColorArgb: Long,
    activeStrokeWidth: Float,
    savedSignatureJson: String = "",
    savedInitialsJson: String = "",
    onSelectTool: (EditorToolMode) -> Unit,
    onSelectColor: (Long) -> Unit,
    onSelectStrokeWidth: (Float) -> Unit,
    onAddSignatureClick: () -> Unit,
    onAddInitialsClick: () -> Unit,
    onPlaceSavedSignature: () -> Unit = {},
    onPlaceSavedInitials: () -> Unit = {},
    onClearSavedSignature: () -> Unit = {},
    onClearSavedInitials: () -> Unit = {},
    onOpenStampPicker: () -> Unit = {}
) {
    var openTray by remember { mutableStateOf<String?>(null) } // "color" | "signature" | null
    val barBg = MaterialTheme.colorScheme.surface
    val sheetBg = MaterialTheme.colorScheme.surfaceContainerHigh
    val accent = MaterialTheme.colorScheme.primary
    val ink = MaterialTheme.colorScheme.onSurface
    val dividerColor = MaterialTheme.colorScheme.outlineVariant
    val solidInkColor = Color((activeColorArgb or 0xFF000000L).toInt())

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(barBg)
    ) {
        AnimatedVisibility(visible = openTray == "color") {
            FillSignColorAndSizePanel(
                activeColorArgb = activeColorArgb,
                activeStrokeWidth = activeStrokeWidth,
                onSelectColor = onSelectColor,
                onSelectStrokeWidth = onSelectStrokeWidth,
                onClose = { openTray = null }
            )
        }
        AnimatedVisibility(visible = openTray == "signature") {
            Surface(
                color = sheetBg,
                tonalElevation = 0.dp,
                shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(ink.copy(alpha = 0.3f))
                    )
                    if (savedSignatureJson.isNotBlank()) {
                        SavedSignatureCard(
                            label = "Tap to place saved signature",
                            presetJson = savedSignatureJson,
                            inkColor = solidInkColor,
                            testTag = "fillsign_place_saved_signature",
                            onPlace = {
                                openTray = null
                                onPlaceSavedSignature()
                            },
                            onCreateNew = {
                                openTray = null
                                onAddSignatureClick()
                            },
                            onDelete = onClearSavedSignature
                        )
                    } else {
                        DashedActionCard(
                            label = "Add signature",
                            testTag = "fillsign_add_signature_card",
                            onClick = {
                                openTray = null
                                onAddSignatureClick()
                            }
                        )
                    }
                    if (savedInitialsJson.isNotBlank()) {
                        SavedSignatureCard(
                            label = "Tap to place saved initials",
                            presetJson = savedInitialsJson,
                            inkColor = solidInkColor,
                            testTag = "fillsign_place_saved_initials",
                            onPlace = {
                                openTray = null
                                onPlaceSavedInitials()
                            },
                            onCreateNew = {
                                openTray = null
                                onAddInitialsClick()
                            },
                            onDelete = onClearSavedInitials
                        )
                    } else {
                        DashedActionCard(
                            label = "Add initials",
                            testTag = "fillsign_add_initials_card",
                            onClick = {
                                openTray = null
                                onAddInitialsClick()
                            }
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = dividerColor)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ColorCircleToggleButton(
                colorArgb = activeColorArgb or 0xFF000000L,
                expanded = openTray == "color",
                testTag = "fillsign_color_toggle",
                onClick = { openTray = if (openTray == "color") null else "color" }
            )
            VerticalDivider(
                color = dividerColor,
                modifier = Modifier
                    .height(24.dp)
                    .padding(horizontal = 2.dp)
            )
            ModeIconButton(
                icon = Icons.Default.TextFields,
                contentDescription = "Add form text",
                selected = activeTool == EditorToolMode.FORM_FIELD && openTray == null,
                testTag = "fillsign_text",
                onClick = {
                    openTray = null
                    onSelectTool(EditorToolMode.FORM_FIELD)
                }
            )
            ModeIconButton(
                icon = Icons.Default.Check,
                contentDescription = "Add Checkmark",
                selected = activeTool == EditorToolMode.FORM_CHECK && openTray == null,
                testTag = "fillsign_check",
                onClick = {
                    openTray = null
                    onSelectTool(EditorToolMode.FORM_CHECK)
                }
            )
            ModeIconButton(
                icon = Icons.Default.Close,
                contentDescription = "Add Cross mark",
                selected = activeTool == EditorToolMode.FORM_CROSS && openTray == null,
                testTag = "fillsign_cross",
                onClick = {
                    openTray = null
                    onSelectTool(EditorToolMode.FORM_CROSS)
                }
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (activeTool == EditorToolMode.FORM_DOT && openTray == null)
                            accent.copy(alpha = 0.22f) else Color.Transparent
                    )
                    .clickable {
                        openTray = null
                        onSelectTool(EditorToolMode.FORM_DOT)
                    }
                    .testTag("fillsign_dot")
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (activeTool == EditorToolMode.FORM_DOT && openTray == null)
                                accent else ink
                        )
                )
            }
            ModeIconButton(
                icon = Icons.Default.RadioButtonUnchecked,
                contentDescription = "Add Circle mark",
                selected = activeTool == EditorToolMode.FORM_OVAL_MARK && openTray == null,
                testTag = "fillsign_circle",
                onClick = {
                    openTray = null
                    onSelectTool(EditorToolMode.FORM_OVAL_MARK)
                }
            )
            ModeIconButton(
                icon = Icons.Default.CropSquare,
                contentDescription = "Add Box mark",
                selected = activeTool == EditorToolMode.FORM_CIRCLE_MARK && openTray == null,
                testTag = "fillsign_box",
                onClick = {
                    openTray = null
                    onSelectTool(EditorToolMode.FORM_CIRCLE_MARK)
                }
            )
            ModeIconButton(
                icon = Icons.Default.HorizontalRule,
                contentDescription = "Add Line mark",
                selected = activeTool == EditorToolMode.FORM_LINE_MARK && openTray == null,
                testTag = "fillsign_line",
                onClick = {
                    openTray = null
                    onSelectTool(EditorToolMode.FORM_LINE_MARK)
                }
            )
            ModeIconButton(
                icon = Icons.Default.CalendarToday,
                contentDescription = "Insert Today's Date",
                selected = activeTool == EditorToolMode.FORM_DATE && openTray == null,
                testTag = "fillsign_date",
                onClick = {
                    openTray = null
                    onSelectTool(EditorToolMode.FORM_DATE)
                }
            )
            ModeIconButton(
                icon = Icons.Default.Verified,
                contentDescription = "Add Stamp",
                selected = activeTool == EditorToolMode.STAMP && openTray == null,
                testTag = "fillsign_stamp",
                onClick = {
                    openTray = null
                    onSelectTool(EditorToolMode.STAMP)
                    onOpenStampPicker()
                }
            )
            ModeIconButton(
                icon = Icons.Default.Draw,
                contentDescription = "Signature & Initials",
                selected = openTray == "signature" || activeTool == EditorToolMode.SIGNATURE,
                testTag = "fillsign_signature",
                onClick = {
                    openTray = if (openTray == "signature") null else "signature"
                    onSelectTool(EditorToolMode.SIGNATURE)
                }
            )
        }
    }
}

@Composable
internal fun FillSignColorAndSizePanel(
    activeColorArgb: Long,
    activeStrokeWidth: Float,
    onSelectColor: (Long) -> Unit,
    onSelectStrokeWidth: (Float) -> Unit,
    onClose: () -> Unit
) {
    val sheetBg = MaterialTheme.colorScheme.surfaceContainerHigh
    val ink = MaterialTheme.colorScheme.onSurface
    val subtle = MaterialTheme.colorScheme.onSurfaceVariant
    val accent = MaterialTheme.colorScheme.primary
    val activeRgb = extractRgb24(activeColorArgb)

    Surface(
        color = sheetBg,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Ink color & size",
                    color = ink,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close color picker", tint = ink)
                }
            }
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                FILL_SIGN_INK_COLORS.forEach { (name, argb) ->
                    val isSelected = extractRgb24(argb) == activeRgb
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) accent else MaterialTheme.colorScheme.outlineVariant,
                                shape = CircleShape
                            )
                            .padding(3.dp)
                            .clip(CircleShape)
                            .background(Color(argb.toInt()))
                            .clickable { onSelectColor(argb) }
                            .testTag("fillsign_color_${name.lowercase().replace(' ', '_')}")
                    ) {
                        if (isSelected) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = name,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Size", color = subtle, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.width(4.dp))
                listOf("Small" to 3.5f, "Medium" to 6f, "Large" to 9.5f).forEach { (lbl, w) ->
                    val selected = kotlin.math.abs(activeStrokeWidth - w) < 1.5f
                    Surface(
                        onClick = { onSelectStrokeWidth(w) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) accent else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fillsign_size_${lbl.lowercase()}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 7.dp)
                        ) {
                            Text(
                                lbl,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) accent else ink
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SavedSignatureCard(
    label: String,
    presetJson: String,
    inkColor: Color,
    testTag: String,
    onPlace: () -> Unit,
    onCreateNew: () -> Unit,
    onDelete: () -> Unit
) {
    val parsed = remember(presetJson) {
        runCatching { JSONObject(presetJson) }.getOrNull()
    }
    val kind = parsed?.optString("kind", "vector") ?: "vector"
    val strokes = remember(presetJson) {
        if (kind == "vector") {
            val raw = parsed?.optString("strokes", "") ?: presetJson
            PdfCoreEngine.parseNormalizedStrokes(raw)
        } else emptyList()
    }
    val typedText = parsed?.optString("text", "") ?: ""
    val typedFont = parsed?.optString("font", "SERIF") ?: "SERIF"
    val typedItalic = parsed?.optBoolean("italic", true) ?: true

    Surface(
        onClick = onPlace,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(126.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
                    .padding(6.dp)
            ) {
                if (kind == "typed" && typedText.isNotBlank()) {
                    val ff = when (typedFont) {
                        "MONO" -> FontFamily.Monospace
                        "SANS" -> FontFamily.SansSerif
                        else -> FontFamily.Serif
                    }
                    Text(
                        text = typedText,
                        color = inkColor,
                        fontFamily = ff,
                        fontStyle = if (typedItalic) FontStyle.Italic else FontStyle.Normal,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        strokes.forEach { stroke ->
                            if (stroke.size >= 2) {
                                val p = Path().apply {
                                    moveTo(stroke[0].first * size.width, stroke[0].second * size.height)
                                    for (i in 1 until stroke.size) {
                                        lineTo(stroke[i].first * size.width, stroke[i].second * size.height)
                                    }
                                }
                                drawPath(
                                    path = p,
                                    color = inkColor,
                                    style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2
                )
            }
            TextButton(onClick = onCreateNew) {
                Text("New", fontSize = 12.sp)
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete saved signature",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * 4. COMMENT MODE — ONLY Text Comment (💬) and Voice Comment (🎙).
 */
@Composable
fun CommentModeBottomBar(
    activeTool: EditorToolMode,
    isRecordingVoice: Boolean,
    onSelectTextComment: () -> Unit,
    onToggleVoiceComment: () -> Unit
) {
    val barBg = MaterialTheme.colorScheme.surface
    val dividerColor = MaterialTheme.colorScheme.outlineVariant
    val accent = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(barBg)
    ) {
        HorizontalDivider(color = dividerColor)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 48.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            ModeIconButton(
                icon = Icons.Default.ChatBubbleOutline,
                contentDescription = "Text Comment",
                selected = activeTool == EditorToolMode.STICKY_NOTE && !isRecordingVoice,
                testTag = "comment_mode_text",
                onClick = onSelectTextComment
            )
            ModeIconButton(
                icon = if (isRecordingVoice) Icons.Default.Stop else Icons.Default.Mic,
                contentDescription = if (isRecordingVoice) "Stop Voice Comment" else "Voice Comment",
                selected = isRecordingVoice || activeTool == EditorToolMode.VOICE_NOTE,
                activeTint = if (isRecordingVoice) Color(0xFFEF4444) else accent,
                testTag = "comment_mode_voice",
                onClick = onToggleVoiceComment
            )
        }
    }
}

/**
 * 5. EDIT PDF MODE —
 *   - Default: ONLY [Add text] and [Add image]
 *   - When a text block is selected for direct inline editing:
 *     Inline Font Recognition & Download banner (if PDF font isn't downloaded yet) +
 *     Dedicated 8-button Text Formatting Bar [B I U Size Ag Color Align Bullets]
 */
@Composable
fun EditPdfModeBottomBar(
    activeTool: EditorToolMode,
    selectedTextAnnotation: AnnotationEntity?,
    downloadedFontIds: Set<String> = emptySet(),
    downloadingFontId: String? = null,
    onDownloadFont: (String) -> Unit = {},
    onSelectAddText: () -> Unit,
    onSelectAddImage: () -> Unit,
    onUpdateSelectedAnnotation: (AnnotationEntity) -> Unit
) {
    val context = LocalContext.current
    var openFormatPanel by remember { mutableStateOf<String?>(null) } // "size" | "font" | "color" | "align" | "bullet" | null
    val barBg = MaterialTheme.colorScheme.surface
    val sheetBg = MaterialTheme.colorScheme.surfaceContainerHigh
    val ink = MaterialTheme.colorScheme.onSurface
    val subtle = MaterialTheme.colorScheme.onSurfaceVariant
    val accent = MaterialTheme.colorScheme.primary
    val dividerColor = MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(barBg)
    ) {
        if (selectedTextAnnotation == null) {
            HorizontalDivider(color = dividerColor)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 48.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onSelectAddText)
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("edit_pdf_add_text")
                ) {
                    Icon(
                        Icons.Default.TextFields,
                        contentDescription = "Add text",
                        tint = if (activeTool == EditorToolMode.EDIT_TEXT) accent else ink,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "Add text",
                        color = if (activeTool == EditorToolMode.EDIT_TEXT) accent else ink,
                        fontSize = 12.sp
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onSelectAddImage)
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("edit_pdf_add_image")
                ) {
                    Icon(
                        Icons.Default.AddPhotoAlternate,
                        contentDescription = "Add image",
                        tint = if (activeTool == EditorToolMode.IMAGE) accent else ink,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "Add image",
                        color = if (activeTool == EditorToolMode.IMAGE) accent else ink,
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            val meta = remember(selectedTextAnnotation.extraPathOrLabel) {
                PdfTextStyleMeta.fromJson(selectedTextAnnotation.extraPathOrLabel)
            }
            val currentFontSpec = remember(meta.fontFamily) { PdfFontManager.findSpec(meta.fontFamily) }
            val isCurrentFontInstalled = currentFontSpec.isBuiltIn || currentFontSpec.id in downloadedFontIds
            val isDownloadingCurrent = downloadingFontId == currentFontSpec.id

            val updateStyle: (PdfTextStyleMeta) -> Unit = { newMeta ->
                onUpdateSelectedAnnotation(selectedTextAnnotation.copy(extraPathOrLabel = newMeta.toJson()))
            }

            // Auto-Recognized Missing Font Banner with 1-Tap Download Option!
            if (!isCurrentFontInstalled) {
                Surface(
                    color = sheetBg,
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (meta.detectedFontName.isNotBlank()) {
                                    "Detected PDF font: ${meta.detectedFontName}"
                                } else {
                                    "Font: ${currentFontSpec.displayName}"
                                },
                                color = ink,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Not installed locally — download ${currentFontSpec.displayName}",
                                color = subtle,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            onClick = { if (!isDownloadingCurrent) onDownloadFont(currentFontSpec.id) },
                            shape = RoundedCornerShape(10.dp),
                            color = accent,
                            modifier = Modifier.testTag("download_detected_font_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                if (isDownloadingCurrent) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                } else {
                                    Icon(
                                        Icons.Default.CloudDownload,
                                        contentDescription = "Download font",
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (isDownloadingCurrent) "Downloading…" else "Download",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Expandable sub-panel for Size / Font Type + Downloader / Color / Alignment / Bullets
            AnimatedVisibility(visible = openFormatPanel != null) {
                Surface(color = sheetBg, tonalElevation = 0.dp, modifier = Modifier.fillMaxWidth()) {
                    when (openFormatPanel) {
                        "size" -> Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 10.dp)
                        ) {
                            Text("Size ${meta.fontSizeSp.roundToInt()}pt", color = ink, fontSize = 13.sp)
                            Spacer(Modifier.width(12.dp))
                            Slider(
                                value = meta.fontSizeSp.coerceIn(7f, 36f),
                                onValueChange = { updateStyle(meta.copy(fontSizeSp = it)) },
                                valueRange = 7f..36f,
                                colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        "font" -> Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (meta.detectedFontName.isNotBlank()) {
                                        "Font Type (Detected: ${meta.detectedFontName})"
                                    } else {
                                        "Font Type"
                                    },
                                    color = ink,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { openFormatPanel = null }, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Default.Close, contentDescription = "Close fonts", tint = subtle, modifier = Modifier.size(18.dp))
                                }
                            }
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(PdfFontManager.catalog, key = { it.id }) { spec ->
                                    val selected = currentFontSpec.id == spec.id
                                    val available = spec.isBuiltIn || spec.id in downloadedFontIds
                                    val isDownloading = downloadingFontId == spec.id
                                    val previewFamily = remember(spec.id, downloadedFontIds) {
                                        PdfFontManager.resolveComposeFontFamily(context, spec.id)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) accent.copy(alpha = 0.16f) else Color.Transparent,
                                        border = if (selected) BorderStroke(1.dp, accent.copy(alpha = 0.55f)) else null,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                updateStyle(meta.copy(fontFamily = spec.id))
                                            }
                                            .testTag("font_option_${spec.id.lowercase()}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = spec.displayName,
                                                    fontFamily = previewFamily,
                                                    fontSize = 15.sp,
                                                    color = if (selected) accent else ink,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${spec.category} • ${if (available) "Ready" else "Downloadable"}",
                                                    fontSize = 11.sp,
                                                    color = subtle
                                                )
                                            }
                                            if (!available) {
                                                Surface(
                                                    onClick = { if (!isDownloading) onDownloadFont(spec.id) },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                                    modifier = Modifier.testTag("download_font_${spec.id.lowercase()}")
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                                    ) {
                                                        if (isDownloading) {
                                                            CircularProgressIndicator(
                                                                modifier = Modifier.size(13.dp),
                                                                strokeWidth = 2.dp,
                                                                color = accent
                                                            )
                                                        } else {
                                                            Icon(
                                                                Icons.Default.CloudDownload,
                                                                contentDescription = "Download ${spec.displayName}",
                                                                tint = accent,
                                                                modifier = Modifier.size(15.dp)
                                                            )
                                                        }
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(
                                                            if (isDownloading) "…" else "Get",
                                                            color = accent,
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    }
                                                }
                                            } else if (selected) {
                                                Icon(
                                                    Icons.Default.Check,
                                                    contentDescription = "Selected",
                                                    tint = accent,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        "color" -> ColorAndOpacityPanel(
                            title = "Text color",
                            activeColorArgb = selectedTextAnnotation.colorArgb or 0xFF000000L,
                            showOpacity = false,
                            onSelectColor = { c ->
                                onUpdateSelectedAnnotation(selectedTextAnnotation.copy(colorArgb = c or 0xFF000000L))
                            },
                            onClose = { openFormatPanel = null }
                        )
                        "align" -> Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 32.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            listOf(
                                Triple("LEFT", Icons.AutoMirrored.Filled.FormatAlignLeft, "Align Left"),
                                Triple("CENTER", Icons.Default.FormatAlignCenter, "Align Center"),
                                Triple("RIGHT", Icons.AutoMirrored.Filled.FormatAlignRight, "Align Right"),
                                Triple("JUSTIFY", Icons.Default.FormatAlignJustify, "Justify")
                            ).forEach { (al, icon, desc) ->
                                ModeIconButton(
                                    icon = icon,
                                    contentDescription = desc,
                                    selected = meta.alignment == al,
                                    testTag = "edit_align_${al.lowercase()}",
                                    onClick = { updateStyle(meta.copy(alignment = al)) }
                                )
                            }
                        }
                        "bullet" -> Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf("None" to "", "•" to "• ", "◦" to "◦ ", "▪" to "▪ ", "✓" to "✓ ").forEach { (lbl, prefix) ->
                                val stripped = selectedTextAnnotation.textContent.replaceFirst(Regex("^[•◦▪✓]\\s+"), "")
                                val hasPrefix = if (prefix.isEmpty()) stripped == selectedTextAnnotation.textContent
                                else selectedTextAnnotation.textContent.startsWith(prefix)
                                Text(
                                    text = lbl,
                                    color = if (hasPrefix) accent else ink,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            val updated = if (prefix.isEmpty()) stripped else "$prefix$stripped"
                                            onUpdateSelectedAnnotation(selectedTextAnnotation.copy(textContent = updated))
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = dividerColor)
            // Dedicated 8-button Text Formatting Bar: B | I | U | T↕ | Ag | ● | ≡ | ⋮≡
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ModeIconButton(
                    icon = Icons.Default.FormatBold,
                    contentDescription = "Bold",
                    selected = meta.isBold,
                    testTag = "edit_format_bold",
                    onClick = { updateStyle(meta.copy(isBold = !meta.isBold)) }
                )
                ModeIconButton(
                    icon = Icons.Default.FormatItalic,
                    contentDescription = "Italic",
                    selected = meta.isItalic,
                    testTag = "edit_format_italic",
                    onClick = { updateStyle(meta.copy(isItalic = !meta.isItalic)) }
                )
                ModeIconButton(
                    icon = Icons.Default.FormatUnderlined,
                    contentDescription = "Underline",
                    selected = meta.isUnderlined,
                    testTag = "edit_format_underline",
                    onClick = { updateStyle(meta.copy(isUnderlined = !meta.isUnderlined)) }
                )
                ModeIconButton(
                    icon = Icons.Default.FormatSize,
                    contentDescription = "Font size",
                    selected = openFormatPanel == "size",
                    testTag = "edit_format_size",
                    onClick = { openFormatPanel = if (openFormatPanel == "size") null else "size" }
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (openFormatPanel == "font") accent.copy(alpha = 0.22f) else Color.Transparent)
                        .clickable { openFormatPanel = if (openFormatPanel == "font") null else "font" }
                        .testTag("edit_format_font")
                ) {
                    Text(
                        "Ag",
                        color = if (openFormatPanel == "font") accent else ink,
                        fontSize = 16.sp,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Medium
                    )
                }
                ColorCircleToggleButton(
                    colorArgb = selectedTextAnnotation.colorArgb or 0xFF000000L,
                    expanded = openFormatPanel == "color",
                    testTag = "edit_format_color",
                    onClick = { openFormatPanel = if (openFormatPanel == "color") null else "color" }
                )
                ModeIconButton(
                    icon = Icons.AutoMirrored.Filled.FormatAlignLeft,
                    contentDescription = "Alignment",
                    selected = openFormatPanel == "align",
                    testTag = "edit_format_align",
                    onClick = { openFormatPanel = if (openFormatPanel == "align") null else "align" }
                )
                ModeIconButton(
                    icon = Icons.AutoMirrored.Filled.FormatListBulleted,
                    contentDescription = "Bullets",
                    selected = openFormatPanel == "bullet",
                    testTag = "edit_format_bullets",
                    onClick = { openFormatPanel = if (openFormatPanel == "bullet") null else "bullet" }
                )
            }
        }
    }
}

@Composable
internal fun ColorAndOpacityPanel(
    title: String,
    activeColorArgb: Long,
    showOpacity: Boolean = true,
    onSelectColor: (Long) -> Unit,
    onClose: () -> Unit
) {
    val activeRgb = extractRgb24(activeColorArgb)
    val activeAlpha = extractAlpha(activeColorArgb)
    val sheetBg = MaterialTheme.colorScheme.surfaceContainerHigh
    val ink = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary
    val borderCol = MaterialTheme.colorScheme.outline

    Surface(
        color = sheetBg,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(ink.copy(alpha = 0.3f))
                    .clickable(onClick = onClose)
            )
            Text(
                text = title,
                color = ink,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            )
            // 6x3 color grid
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ModeSwatchPaletteRgb.chunked(6).forEach { rowSwatches ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        rowSwatches.forEach { rgb ->
                            val isSelected = activeRgb == rgb
                            val swatchColor = Color(rgb or 0xFF000000.toInt())
                            val isLight = rgb in setOf(0xFFFFFF, 0xFFF176, 0xFFCA00, 0xD4D4D8, 0x00E5FF, 0xFDBA74)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(swatchColor)
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) accent else borderCol,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        onSelectColor(combineAlphaRgb(if (showOpacity) activeAlpha else 1f, rgb))
                                    }
                            ) {
                                if (isSelected) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = "Selected color",
                                        tint = if (isLight) Color.Black else Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (showOpacity) {
                Text(
                    text = "Opacity",
                    color = ink,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val solidCol = Color(activeRgb or 0xFF000000.toInt())
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .clip(RoundedCornerShape(6.dp))
                    ) {
                        val cell = size.height / 2f
                        val cols = (size.width / cell).toInt() + 1
                        for (r in 0..1) {
                            for (c in 0 until cols) {
                                val bg = if ((r + c) % 2 == 0) Color(0xFF8B8B92) else Color(0xFF424248)
                                drawRect(bg, Offset(c * cell, r * cell), Size(cell, cell))
                            }
                        }
                        drawRect(
                            brush = Brush.horizontalGradient(
                                listOf(solidCol.copy(alpha = 0.1f), solidCol.copy(alpha = 1f))
                            )
                        )
                    }
                    Slider(
                        value = activeAlpha,
                        onValueChange = { nextA -> onSelectColor(combineAlphaRgb(nextA, activeRgb)) },
                        valueRange = 0.15f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = solidCol,
                            activeTrackColor = Color.Transparent,
                            inactiveTrackColor = Color.Transparent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
internal fun LineThicknessPanel(
    activeStrokeWidth: Float,
    activeColor: Color,
    onSelectStrokeWidth: (Float) -> Unit,
    onClose: () -> Unit
) {
    val sheetBg = MaterialTheme.colorScheme.surfaceContainerHigh
    val ink = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary

    Surface(
        color = sheetBg,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(ink.copy(alpha = 0.3f))
                    .clickable(onClick = onClose)
            )
            Text(
                text = "Line thickness",
                color = ink,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LineThicknessPresets.forEach { preset ->
                    val selected = kotlin.math.abs(activeStrokeWidth - preset) < 1.2f
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 44.dp, height = 44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(
                                width = if (selected) 2.dp else 0.dp,
                                color = if (selected) accent else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { onSelectStrokeWidth(preset) }
                    ) {
                        Box(
                            modifier = Modifier
                                .width(30.dp)
                                .height((preset * 0.55f).coerceIn(1.5f, 11f).dp)
                                .background(activeColor, RoundedCornerShape(2.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun DashedActionCard(
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    val ink = MaterialTheme.colorScheme.onSurface
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRoundRect(
                color = ink.copy(alpha = 0.35f),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                style = Stroke(
                    width = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
            )
        }
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
            Icon(Icons.Default.Add, contentDescription = label, tint = ink, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
internal fun ModeIconButton(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    testTag: String,
    activeTint: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {
    val ink = MaterialTheme.colorScheme.onSurface
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) activeTint.copy(alpha = 0.2f) else Color.Transparent)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) activeTint else ink,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
internal fun ColorCircleToggleButton(
    colorArgb: Long,
    expanded: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val ink = MaterialTheme.colorScheme.onSurface
    val dotColor = Color(extractRgb24(colorArgb) or 0xFF000000.toInt())
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (expanded) ink.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(dotColor)
                .border(1.5.dp, ink.copy(alpha = 0.65f), CircleShape)
        )
    }
}
