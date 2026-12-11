package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatStrikethrough
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BookmarkEntity
import com.example.viewmodel.EditorToolMode
import com.example.viewmodel.ReaderToolSection

/**
 * Adobe Acrobat on Apple iPad-style vertical Left Side Tool Rail for tablets (width >= 600dp).
 * Maximizes vertical PDF reading space while keeping every tool mode completely separate
 * with its own dedicated vertical rail & solid-themed side popover controls.
 */
@Composable
fun TabletReaderLeftToolRail(
    activeToolSection: ReaderToolSection,
    activeTool: EditorToolMode,
    activeColorArgb: Long,
    activeStrokeWidth: Float,
    snapToShapeEnabled: Boolean,
    isRecordingVoice: Boolean,
    isAmoledNight: Boolean,
    showOutlineToggle: Boolean,
    isOutlinePanelOpen: Boolean,
    onToggleOutlinePanel: () -> Unit,
    onOpenToolSection: (ReaderToolSection) -> Unit,
    onOpenMoreTools: () -> Unit,
    onSelectEditorTool: (EditorToolMode) -> Unit,
    onSelectEditorColor: (Long) -> Unit,
    onSelectStrokeWidth: (Float) -> Unit,
    onToggleSnapToShape: () -> Unit,
    onAddSignatureClick: () -> Unit,
    onAddInitialsClick: () -> Unit,
    savedSignatureJson: String = "",
    savedInitialsJson: String = "",
    onPlaceSavedSignature: () -> Unit = {},
    onPlaceSavedInitials: () -> Unit = {},
    onClearSavedSignature: () -> Unit = {},
    onClearSavedInitials: () -> Unit = {},
    onOpenStampPicker: () -> Unit = {},
    onToggleVoiceComment: () -> Unit,
    onSelectAddText: () -> Unit,
    onSelectAddImage: () -> Unit,
    modifier: Modifier = Modifier
) {
    var openPopover by remember { mutableStateOf<String?>(null) } // "color" | "thickness" | "signature" | null
    LaunchedEffect(activeToolSection) {
        openPopover = null
    }

    val railBg = if (isAmoledNight) Color(0xFF080808) else MaterialTheme.colorScheme.surface
    val dividerColor = if (isAmoledNight) Color(0xFF1F1D1A) else MaterialTheme.colorScheme.outlineVariant
    val accent = MaterialTheme.colorScheme.primary
    val ink = MaterialTheme.colorScheme.onSurface

    Row(modifier = modifier.fillMaxHeight()) {
        Surface(
            color = railBg,
            contentColor = ink,
            tonalElevation = 0.dp,
            modifier = Modifier
                .width(74.dp)
                .fillMaxHeight()
                .testTag("tablet_reader_left_tool_rail")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 12.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (activeToolSection) {
                    ReaderToolSection.NONE -> {
                        TabletRailToolItem(
                            icon = Icons.Default.Edit,
                            label = "Edit PDF",
                            tint = Color(0xFFEC4899),
                            selected = false,
                            testTag = "tablet_rail_edit",
                            onClick = { onOpenToolSection(ReaderToolSection.EDIT_PDF) }
                        )
                        TabletRailToolItem(
                            icon = Icons.Default.ChatBubbleOutline,
                            label = "Comment",
                            tint = Color(0xFFF59E0B),
                            selected = false,
                            testTag = "tablet_rail_comment",
                            onClick = { onOpenToolSection(ReaderToolSection.COMMENT) }
                        )
                        TabletRailToolItem(
                            icon = Icons.Default.BorderColor,
                            label = "Highlight",
                            tint = Color(0xFFEAB308),
                            selected = false,
                            testTag = "tablet_rail_highlight",
                            onClick = { onOpenToolSection(ReaderToolSection.HIGHLIGHT) }
                        )
                        TabletRailToolItem(
                            icon = Icons.Default.Brush,
                            label = "Draw",
                            tint = Color(0xFFEF4444),
                            selected = false,
                            testTag = "tablet_rail_draw",
                            onClick = { onOpenToolSection(ReaderToolSection.DRAW) }
                        )
                        TabletRailToolItem(
                            icon = Icons.Default.Draw,
                            label = "Fill & Sign",
                            tint = Color(0xFF6366F1),
                            selected = false,
                            testTag = "tablet_rail_sign",
                            onClick = { onOpenToolSection(ReaderToolSection.FILL_SIGN) }
                        )
                        HorizontalDivider(
                            color = dividerColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                        TabletRailToolItem(
                            icon = Icons.Default.Apps,
                            label = "More",
                            tint = Color(0xFF14B8A6),
                            selected = false,
                            testTag = "tablet_rail_more_tools",
                            onClick = onOpenMoreTools
                        )
                    }

                    ReaderToolSection.HIGHLIGHT -> {
                        ModeIconButton(
                            icon = Icons.Default.BorderColor,
                            contentDescription = "Highlight",
                            selected = activeTool == EditorToolMode.HIGHLIGHT,
                            testTag = "tablet_highlight_mode_highlight",
                            onClick = { onSelectEditorTool(EditorToolMode.HIGHLIGHT) }
                        )
                        ModeIconButton(
                            icon = Icons.Default.FormatUnderlined,
                            contentDescription = "Underline",
                            selected = activeTool == EditorToolMode.UNDERLINE,
                            testTag = "tablet_highlight_mode_underline",
                            onClick = { onSelectEditorTool(EditorToolMode.UNDERLINE) }
                        )
                        ModeIconButton(
                            icon = Icons.Default.FormatStrikethrough,
                            contentDescription = "Strikethrough",
                            selected = activeTool == EditorToolMode.STRIKETHROUGH,
                            testTag = "tablet_highlight_mode_strike",
                            onClick = { onSelectEditorTool(EditorToolMode.STRIKETHROUGH) }
                        )
                        HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 10.dp))
                        ColorCircleToggleButton(
                            colorArgb = activeColorArgb,
                            expanded = openPopover == "color",
                            testTag = "tablet_highlight_color_toggle",
                            onClick = { openPopover = if (openPopover == "color") null else "color" }
                        )
                    }

                    ReaderToolSection.DRAW -> {
                        ModeIconButton(
                            icon = Icons.Default.Brush,
                            contentDescription = "Freehand Draw",
                            selected = activeTool == EditorToolMode.FREEHAND,
                            testTag = "tablet_draw_mode_pen",
                            onClick = { onSelectEditorTool(EditorToolMode.FREEHAND) }
                        )
                        ModeIconButton(
                            icon = Icons.Default.Delete,
                            contentDescription = "Eraser",
                            selected = activeTool == EditorToolMode.ERASER,
                            testTag = "tablet_draw_mode_eraser",
                            onClick = {
                                openPopover = null
                                onSelectEditorTool(EditorToolMode.ERASER)
                            }
                        )
                        HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 10.dp))
                        ModeIconButton(
                            icon = Icons.Default.Menu,
                            contentDescription = "Line thickness",
                            selected = openPopover == "thickness",
                            testTag = "tablet_draw_thickness_toggle",
                            onClick = { openPopover = if (openPopover == "thickness") null else "thickness" }
                        )
                        ColorCircleToggleButton(
                            colorArgb = activeColorArgb,
                            expanded = openPopover == "color",
                            testTag = "tablet_draw_color_toggle",
                            onClick = { openPopover = if (openPopover == "color") null else "color" }
                        )
                        HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 10.dp))
                        ModeIconButton(
                            icon = Icons.Default.AutoFixHigh,
                            contentDescription = "Snap to shape",
                            selected = snapToShapeEnabled,
                            testTag = "tablet_draw_snap_shape_toggle",
                            onClick = onToggleSnapToShape
                        )
                    }

                    ReaderToolSection.FILL_SIGN -> {
                        ColorCircleToggleButton(
                            colorArgb = activeColorArgb or 0xFF000000L,
                            expanded = openPopover == "fillsign_color",
                            testTag = "tablet_fillsign_color_toggle",
                            onClick = { openPopover = if (openPopover == "fillsign_color") null else "fillsign_color" }
                        )
                        HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 10.dp))
                        ModeIconButton(
                            icon = Icons.Default.TextFields,
                            contentDescription = "Add form text",
                            selected = activeTool == EditorToolMode.FORM_FIELD && openPopover == null,
                            testTag = "tablet_fillsign_text",
                            onClick = {
                                openPopover = null
                                onSelectEditorTool(EditorToolMode.FORM_FIELD)
                            }
                        )
                        ModeIconButton(
                            icon = Icons.Default.Check,
                            contentDescription = "Add Checkmark",
                            selected = activeTool == EditorToolMode.FORM_CHECK && openPopover == null,
                            testTag = "tablet_fillsign_check",
                            onClick = {
                                openPopover = null
                                onSelectEditorTool(EditorToolMode.FORM_CHECK)
                            }
                        )
                        ModeIconButton(
                            icon = Icons.Default.Close,
                            contentDescription = "Add Cross mark",
                            selected = activeTool == EditorToolMode.FORM_CROSS && openPopover == null,
                            testTag = "tablet_fillsign_cross",
                            onClick = {
                                openPopover = null
                                onSelectEditorTool(EditorToolMode.FORM_CROSS)
                            }
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (activeTool == EditorToolMode.FORM_DOT && openPopover == null)
                                        accent.copy(alpha = 0.22f) else Color.Transparent
                                )
                                .clickable {
                                    openPopover = null
                                    onSelectEditorTool(EditorToolMode.FORM_DOT)
                                }
                                .testTag("tablet_fillsign_dot")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (activeTool == EditorToolMode.FORM_DOT && openPopover == null)
                                            accent else ink
                                    )
                            )
                        }
                        ModeIconButton(
                            icon = Icons.Default.RadioButtonUnchecked,
                            contentDescription = "Add Circle mark",
                            selected = activeTool == EditorToolMode.FORM_OVAL_MARK && openPopover == null,
                            testTag = "tablet_fillsign_circle",
                            onClick = {
                                openPopover = null
                                onSelectEditorTool(EditorToolMode.FORM_OVAL_MARK)
                            }
                        )
                        ModeIconButton(
                            icon = Icons.Default.CropSquare,
                            contentDescription = "Add Box mark",
                            selected = activeTool == EditorToolMode.FORM_CIRCLE_MARK && openPopover == null,
                            testTag = "tablet_fillsign_box",
                            onClick = {
                                openPopover = null
                                onSelectEditorTool(EditorToolMode.FORM_CIRCLE_MARK)
                            }
                        )
                        ModeIconButton(
                            icon = Icons.Default.HorizontalRule,
                            contentDescription = "Add Line mark",
                            selected = activeTool == EditorToolMode.FORM_LINE_MARK && openPopover == null,
                            testTag = "tablet_fillsign_line",
                            onClick = {
                                openPopover = null
                                onSelectEditorTool(EditorToolMode.FORM_LINE_MARK)
                            }
                        )
                        ModeIconButton(
                            icon = Icons.Default.CalendarToday,
                            contentDescription = "Insert Today's Date",
                            selected = activeTool == EditorToolMode.FORM_DATE && openPopover == null,
                            testTag = "tablet_fillsign_date",
                            onClick = {
                                openPopover = null
                                onSelectEditorTool(EditorToolMode.FORM_DATE)
                            }
                        )
                        ModeIconButton(
                            icon = Icons.Default.Verified,
                            contentDescription = "Add Stamp",
                            selected = activeTool == EditorToolMode.STAMP && openPopover == null,
                            testTag = "tablet_fillsign_stamp",
                            onClick = {
                                openPopover = null
                                onSelectEditorTool(EditorToolMode.STAMP)
                                onOpenStampPicker()
                            }
                        )
                        ModeIconButton(
                            icon = Icons.Default.Draw,
                            contentDescription = "Signature & Initials",
                            selected = openPopover == "signature" || activeTool == EditorToolMode.SIGNATURE,
                            testTag = "tablet_fillsign_signature",
                            onClick = {
                                openPopover = if (openPopover == "signature") null else "signature"
                                onSelectEditorTool(EditorToolMode.SIGNATURE)
                            }
                        )
                    }

                    ReaderToolSection.COMMENT -> {
                        ModeIconButton(
                            icon = Icons.Default.ChatBubbleOutline,
                            contentDescription = "Text Comment",
                            selected = activeTool == EditorToolMode.STICKY_NOTE && !isRecordingVoice,
                            testTag = "tablet_comment_mode_text",
                            onClick = { onSelectEditorTool(EditorToolMode.STICKY_NOTE) }
                        )
                        ModeIconButton(
                            icon = if (isRecordingVoice) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = if (isRecordingVoice) "Stop Voice Comment" else "Voice Comment",
                            selected = isRecordingVoice || activeTool == EditorToolMode.VOICE_NOTE,
                            activeTint = if (isRecordingVoice) Color(0xFFEF4444) else accent,
                            testTag = "tablet_comment_mode_voice",
                            onClick = onToggleVoiceComment
                        )
                    }

                    ReaderToolSection.EDIT_PDF -> {
                        TabletRailToolItem(
                            icon = Icons.Default.TextFields,
                            label = "Add text",
                            tint = if (activeTool == EditorToolMode.EDIT_TEXT) accent else ink,
                            selected = activeTool == EditorToolMode.EDIT_TEXT,
                            testTag = "tablet_edit_pdf_add_text",
                            onClick = onSelectAddText
                        )
                        TabletRailToolItem(
                            icon = Icons.Default.AddPhotoAlternate,
                            label = "Add image",
                            tint = if (activeTool == EditorToolMode.IMAGE) accent else ink,
                            selected = activeTool == EditorToolMode.IMAGE,
                            testTag = "tablet_edit_pdf_add_image",
                            onClick = onSelectAddImage
                        )
                    }
                }

                if (showOutlineToggle && activeToolSection == ReaderToolSection.NONE) {
                    Spacer(Modifier.weight(1f, fill = false))
                    HorizontalDivider(
                        color = dividerColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    TabletRailToolItem(
                        icon = Icons.Default.GridView,
                        label = "Pages",
                        tint = if (isOutlinePanelOpen) accent else ink,
                        selected = isOutlinePanelOpen,
                        testTag = "tablet_rail_pages_toggle",
                        onClick = onToggleOutlinePanel
                    )
                }
            }
        }

        VerticalDivider(color = dividerColor)

        // Solid-themed iPad-style floating side popover for Color / Thickness / Signature options
        AnimatedVisibility(visible = openPopover != null) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 0.dp,
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, dividerColor),
                shape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp),
                modifier = Modifier
                    .width(304.dp)
                    .padding(vertical = 12.dp)
            ) {
                when (openPopover) {
                    "color" -> ColorAndOpacityPanel(
                        title = if (activeToolSection == ReaderToolSection.HIGHLIGHT) "Highlight color" else "Drawing color",
                        activeColorArgb = activeColorArgb,
                        onSelectColor = { c ->
                            onSelectEditorColor(c)
                            if (activeToolSection == ReaderToolSection.DRAW) {
                                onSelectEditorTool(EditorToolMode.FREEHAND)
                            }
                        },
                        onClose = { openPopover = null }
                    )

                    "thickness" -> LineThicknessPanel(
                        activeStrokeWidth = activeStrokeWidth,
                        activeColor = Color(extractRgb24(activeColorArgb) or 0xFF000000.toInt()),
                        onSelectStrokeWidth = { w ->
                            onSelectStrokeWidth(w)
                            onSelectEditorTool(EditorToolMode.FREEHAND)
                        },
                        onClose = { openPopover = null }
                    )

                    "fillsign_color" -> FillSignColorAndSizePanel(
                        activeColorArgb = activeColorArgb,
                        activeStrokeWidth = activeStrokeWidth,
                        onSelectColor = onSelectEditorColor,
                        onSelectStrokeWidth = onSelectStrokeWidth,
                        onClose = { openPopover = null }
                    )

                    "signature" -> Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val solidInkColor = Color((activeColorArgb or 0xFF000000L).toInt())
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Signature & Initials",
                                color = ink,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { openPopover = null }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = ink)
                            }
                        }
                        if (savedSignatureJson.isNotBlank()) {
                            SavedSignatureCard(
                                label = "Tap to place saved signature",
                                presetJson = savedSignatureJson,
                                inkColor = solidInkColor,
                                testTag = "tablet_fillsign_place_saved_signature",
                                onPlace = {
                                    openPopover = null
                                    onPlaceSavedSignature()
                                },
                                onCreateNew = {
                                    openPopover = null
                                    onAddSignatureClick()
                                },
                                onDelete = onClearSavedSignature
                            )
                        } else {
                            DashedActionCard(
                                label = "Add signature",
                                testTag = "tablet_fillsign_add_signature_card",
                                onClick = {
                                    openPopover = null
                                    onAddSignatureClick()
                                }
                            )
                        }
                        if (savedInitialsJson.isNotBlank()) {
                            SavedSignatureCard(
                                label = "Tap to place saved initials",
                                presetJson = savedInitialsJson,
                                inkColor = solidInkColor,
                                testTag = "tablet_fillsign_place_saved_initials",
                                onPlace = {
                                    openPopover = null
                                    onPlaceSavedInitials()
                                },
                                onCreateNew = {
                                    openPopover = null
                                    onAddInitialsClick()
                                },
                                onDelete = onClearSavedInitials
                            )
                        } else {
                            DashedActionCard(
                                label = "Add initials",
                                testTag = "tablet_fillsign_add_initials_card",
                                onClick = {
                                    openPopover = null
                                    onAddInitialsClick()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabletRailToolItem(
    icon: ImageVector,
    label: String,
    tint: Color,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            lineHeight = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

/**
 * Wide-tablet (width >= 840dp) docked right-hand Pages & Bookmarks Navigator Panel,
 * matching Adobe Acrobat iPad's collapsible page/outline inspector.
 */
@Composable
fun TabletPagesOutlineSidePanel(
    pageCount: Int,
    currentPage: Int,
    tocItems: List<Pair<String, Int>>,
    bookmarks: List<BookmarkEntity>,
    onJumpToPage: (Int) -> Unit,
    onAddBookmarkClick: () -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(0) } // 0 = Pages, 1 = Bookmarks/TOC
    val dividerColor = MaterialTheme.colorScheme.outlineVariant
    val accent = MaterialTheme.colorScheme.primary
    val ink = MaterialTheme.colorScheme.onSurface
    val subtle = MaterialTheme.colorScheme.onSurfaceVariant

    Row(modifier = modifier.fillMaxHeight()) {
        VerticalDivider(color = dividerColor)
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = ink,
            tonalElevation = 0.dp,
            modifier = Modifier
                .width(248.dp)
                .fillMaxHeight()
                .testTag("tablet_pages_outline_panel")
        ) {
            Column(modifier = Modifier.fillMaxHeight()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = if (activeTab == 0) "Pages ($pageCount)" else "Outline & Marks",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = ink,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close navigator", tint = subtle, modifier = Modifier.size(18.dp))
                    }
                }

                // Segmented solid toggle: Pages | Bookmarks
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Pages" to Icons.Default.GridView, "Bookmarks" to Icons.Default.BookmarkBorder).forEachIndexed { idx, (lbl, icon) ->
                        val selected = activeTab == idx
                        Surface(
                            onClick = { activeTab = idx },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) accent.copy(alpha = 0.18f) else Color.Transparent,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(vertical = 7.dp, horizontal = 6.dp)
                            ) {
                                Icon(icon, contentDescription = lbl, tint = if (selected) accent else subtle, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    lbl,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) accent else subtle
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = dividerColor, modifier = Modifier.padding(top = 6.dp))

                if (activeTab == 0) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(pageCount.coerceAtLeast(1)) { pageIdx ->
                            val isCurrent = pageIdx == currentPage
                            Surface(
                                onClick = { onJumpToPage(pageIdx) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isCurrent) accent else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (isCurrent) 2.dp else 1.dp,
                                    color = if (isCurrent) accent else dividerColor
                                ),
                                modifier = Modifier.height(54.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${pageIdx + 1}",
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 14.sp,
                                        color = if (isCurrent) Color.White else ink
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Bookmarks (${bookmarks.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ink,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = onAddBookmarkClick,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(2.dp))
                                    Text("Add", fontSize = 12.sp)
                                }
                            }
                        }
                        if (bookmarks.isEmpty()) {
                            item {
                                Text(
                                    "No bookmarks yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subtle
                                )
                            }
                        } else {
                            items(bookmarks, key = { it.id }) { bm ->
                                Surface(
                                    onClick = { onJumpToPage(bm.pageIndex) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, dividerColor),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(bm.label, fontSize = 13.sp, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("Page ${bm.pageIndex + 1}", fontSize = 11.sp, color = accent)
                                        }
                                        IconButton(onClick = { onDeleteBookmark(bm.id) }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete bookmark", tint = subtle, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                        if (tocItems.isNotEmpty()) {
                            item {
                                Spacer(Modifier.height(6.dp))
                                Text("Table of Contents", style = MaterialTheme.typography.labelLarge, color = ink)
                            }
                            items(tocItems) { (title, pg) ->
                                Surface(
                                    onClick = { onJumpToPage(pg) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            title,
                                            fontSize = 12.sp,
                                            color = ink,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("p.${pg + 1}", fontSize = 11.sp, color = accent, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
