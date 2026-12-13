package com.example.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BookmarkEntity
import com.example.data.PdfColorFilterMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class BookmarkSortOrder(val label: String) {
    PAGE("Page Order"),
    RECENT("Newest First")
}

/**
 * Sleek slide-out side panel for viewing, filtering, adding, and jumping to
 * custom bookmarks (plus optional document contents) instantaneously.
 */
@Composable
internal fun BookmarksSlideOutPanel(
    visible: Boolean,
    bookmarks: List<BookmarkEntity>,
    tocItems: List<Pair<String, Int>>,
    currentPage: Int,
    pageCount: Int,
    pageBitmaps: Map<Int, Bitmap>,
    colorFilterMode: PdfColorFilterMode,
    nightWarmth: Float,
    onRequestPageBitmap: (Int) -> Unit,
    onJumpToPage: (Int) -> Unit,
    onAddBookmark: (String) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = visible) {
        onDismiss()
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Custom Bookmarks, 1 = Contents
    var filterQuery by remember { mutableStateOf("") }
    var sortOrder by remember { mutableStateOf(BookmarkSortOrder.PAGE) }
    var showInlineComposer by remember { mutableStateOf(false) }
    var draftLabel by remember { mutableStateOf("") }

    // Reset transient composer state whenever panel opens
    LaunchedEffect(visible) {
        if (visible) {
            selectedTab = 0
            showInlineComposer = false
            draftLabel = "Page ${currentPage + 1}"
        }
    }

    val panelBg = when (colorFilterMode) {
        PdfColorFilterMode.AMOLED_NIGHT -> Color(0xFF0C0C0E)
        PdfColorFilterMode.SEPIA -> sepiaPaperColor(nightWarmth)
        PdfColorFilterMode.NONE -> MaterialTheme.colorScheme.surface
    }
    val cardBg = when (colorFilterMode) {
        PdfColorFilterMode.AMOLED_NIGHT -> Color(0xFF16161A)
        PdfColorFilterMode.SEPIA -> Color(0xFFEDE2C8)
        PdfColorFilterMode.NONE -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val panelInk = when (colorFilterMode) {
        PdfColorFilterMode.AMOLED_NIGHT -> kindleAmoledTextColor(nightWarmth)
        PdfColorFilterMode.SEPIA -> sepiaInkColor()
        PdfColorFilterMode.NONE -> MaterialTheme.colorScheme.onSurface
    }
    val subtleInk = when (colorFilterMode) {
        PdfColorFilterMode.AMOLED_NIGHT -> panelInk.copy(alpha = 0.65f)
        PdfColorFilterMode.SEPIA -> Color(0xFF6B5A42)
        PdfColorFilterMode.NONE -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val borderCol = when (colorFilterMode) {
        PdfColorFilterMode.AMOLED_NIGHT -> Color(0xFF282622)
        PdfColorFilterMode.SEPIA -> Color(0xFFD2BE96)
        PdfColorFilterMode.NONE -> MaterialTheme.colorScheme.outlineVariant
    }
    val accentColor = MaterialTheme.colorScheme.primary

    val filteredBookmarks = remember(bookmarks, filterQuery, sortOrder) {
        val q = filterQuery.trim().lowercase()
        val matching = if (q.isEmpty()) bookmarks else bookmarks.filter {
            it.label.lowercase().contains(q) || "page ${it.pageIndex + 1}".contains(q)
        }
        when (sortOrder) {
            BookmarkSortOrder.PAGE -> matching.sortedWith(compareBy<BookmarkEntity> { it.pageIndex }.thenByDescending { it.createdAt })
            BookmarkSortOrder.RECENT -> matching.sortedByDescending { it.createdAt }
        }
    }

    val dateFormatter = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }

    Box(modifier = modifier.fillMaxSize()) {
        // Dimmed backdrop scrim
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
                    .testTag("bookmarks_panel_scrim")
            )
        }

        // Slide-out drawer surface from the right edge
        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                initialOffsetX = { fullWidth -> fullWidth }
            ),
            exit = slideOutHorizontally(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                targetOffsetX = { fullWidth -> fullWidth }
            ),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            var swipeAccumX by remember { mutableFloatStateOf(0f) }

            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp),
                color = panelBg,
                contentColor = panelInk,
                shadowElevation = 16.dp,
                border = BorderStroke(1.dp, borderCol),
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.86f)
                    .widthIn(min = 280.dp, max = 356.dp)
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = { swipeAccumX = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                swipeAccumX += dragAmount
                            },
                            onDragEnd = {
                                if (swipeAccumX > 90f) {
                                    onDismiss()
                                }
                                swipeAccumX = 0f
                            }
                        )
                    }
                    .testTag("bookmarks_slide_out_panel")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    // Top header bar
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 8.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(accentColor.copy(alpha = 0.14f))
                        ) {
                            Icon(
                                Icons.Default.Bookmarks,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Bookmarks",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = panelInk
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = accentColor.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "${bookmarks.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = accentColor,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Page ${currentPage + 1} of ${pageCount.coerceAtLeast(1)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = subtleInk
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("bookmarks_panel_close_button")
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Close bookmarks panel",
                                tint = subtleInk
                            )
                        }
                    }

                    // Optional switcher between Custom Bookmarks and Embedded Table of Contents
                    if (tocItems.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            listOf(
                                Triple(0, "Custom (${bookmarks.size})", Icons.Default.Bookmark),
                                Triple(1, "Contents (${tocItems.size})", Icons.AutoMirrored.Filled.FormatListBulleted)
                            ).forEach { (idx, label, icon) ->
                                val active = selectedTab == idx
                                Surface(
                                    onClick = { selectedTab = idx },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) accentColor.copy(alpha = 0.16f) else cardBg,
                                    border = BorderStroke(1.dp, if (active) accentColor else borderCol),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("bookmarks_panel_tab_$idx")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                    ) {
                                        Icon(
                                            icon,
                                            contentDescription = null,
                                            tint = if (active) accentColor else subtleInk,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (active) accentColor else panelInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (selectedTab == 0) {
                        // Quick Add Bookmark Action + Inline Composer
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!showInlineComposer) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Surface(
                                        onClick = {
                                            draftLabel = "Page ${currentPage + 1}"
                                            showInlineComposer = true
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = accentColor.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("bookmarks_panel_add_current_button")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.BookmarkAdd,
                                                contentDescription = null,
                                                tint = accentColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "Bookmark Page ${currentPage + 1}",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = accentColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (bookmarks.size > 1) {
                                        Surface(
                                            onClick = {
                                                sortOrder = if (sortOrder == BookmarkSortOrder.PAGE) {
                                                    BookmarkSortOrder.RECENT
                                                } else {
                                                    BookmarkSortOrder.PAGE
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            color = cardBg,
                                            border = BorderStroke(1.dp, borderCol),
                                            modifier = Modifier.testTag("bookmarks_panel_sort_button")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.SwapVert,
                                                    contentDescription = "Sort bookmarks",
                                                    tint = subtleInk,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = if (sortOrder == BookmarkSortOrder.PAGE) "Page" else "New",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = panelInk
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = cardBg,
                                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = draftLabel,
                                            onValueChange = { draftLabel = it },
                                            label = { Text("Bookmark label") },
                                            placeholder = { Text("Chapter 3, Important formula…") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                            keyboardActions = KeyboardActions(
                                                onDone = {
                                                    if (draftLabel.isNotBlank()) {
                                                        onAddBookmark(draftLabel.trim())
                                                        showInlineComposer = false
                                                    }
                                                }
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("bookmarks_panel_label_input")
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.End,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            TextButton(
                                                onClick = { showInlineComposer = false },
                                                modifier = Modifier.testTag("bookmarks_panel_cancel_add")
                                            ) {
                                                Text("Cancel")
                                            }
                                            Spacer(Modifier.width(6.dp))
                                            Button(
                                                onClick = {
                                                    if (draftLabel.isNotBlank()) {
                                                        onAddBookmark(draftLabel.trim())
                                                        showInlineComposer = false
                                                    }
                                                },
                                                enabled = draftLabel.isNotBlank(),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.testTag("bookmarks_panel_save_add")
                                            ) {
                                                Text("Save")
                                            }
                                        }
                                    }
                                }
                            }

                            // Quick filter input when there are 4+ bookmarks
                            if (bookmarks.size >= 4) {
                                OutlinedTextField(
                                    value = filterQuery,
                                    onValueChange = { filterQuery = it },
                                    placeholder = { Text("Filter bookmarks…", fontSize = 13.sp) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Search,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    trailingIcon = {
                                        if (filterQuery.isNotEmpty()) {
                                            IconButton(
                                                onClick = { filterQuery = "" },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Close,
                                                    contentDescription = "Clear filter",
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("bookmarks_panel_filter_input")
                                )
                            }
                        }

                        HorizontalDivider(color = borderCol.copy(alpha = 0.55f))

                        if (filteredBookmarks.isEmpty()) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(24.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(accentColor.copy(alpha = 0.12f))
                                    ) {
                                        Icon(
                                            Icons.Default.Bookmark,
                                            contentDescription = null,
                                            tint = accentColor,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                    Text(
                                        text = if (filterQuery.isNotBlank()) "No matching bookmarks" else "No custom bookmarks yet",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = panelInk,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = if (filterQuery.isNotBlank()) {
                                            "Try a different keyword or page number."
                                        } else {
                                            "Save important pages with custom labels to jump back to them instantly."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = subtleInk,
                                        textAlign = TextAlign.Center
                                    )
                                    if (filterQuery.isBlank() && !showInlineComposer) {
                                        Spacer(Modifier.height(4.dp))
                                        Button(
                                            onClick = {
                                                draftLabel = "Page ${currentPage + 1}"
                                                showInlineComposer = true
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.testTag("bookmarks_panel_empty_add_button")
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Bookmark Page ${currentPage + 1}")
                                        }
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                items(filteredBookmarks, key = { it.id }) { bm ->
                                    val isCurrent = bm.pageIndex == currentPage
                                    val bmp = pageBitmaps[bm.pageIndex]
                                    LaunchedEffect(bm.pageIndex) {
                                        if (bmp == null) onRequestPageBitmap(bm.pageIndex)
                                    }
                                    Surface(
                                        onClick = {
                                            onJumpToPage(bm.pageIndex)
                                            onDismiss()
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isCurrent) accentColor.copy(alpha = 0.13f) else cardBg,
                                        border = BorderStroke(
                                            width = if (isCurrent) 1.5.dp else 1.dp,
                                            color = if (isCurrent) accentColor else borderCol
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("bookmark_panel_item_${bm.id}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
                                        ) {
                                            // Mini page preview thumbnail or crisp page pill
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (bmp != null) Color.White else accentColor.copy(alpha = 0.14f),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isCurrent) accentColor else borderCol
                                                ),
                                                modifier = Modifier.size(width = 40.dp, height = 52.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                                    if (bmp != null) {
                                                        Image(
                                                            bitmap = bmp.asImageBitmap(),
                                                            contentDescription = "Page ${bm.pageIndex + 1} preview",
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                    } else {
                                                        Text(
                                                            text = "${bm.pageIndex + 1}",
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontWeight = FontWeight.Bold,
                                                            color = accentColor
                                                        )
                                                    }
                                                }
                                            }

                                            Spacer(Modifier.width(12.dp))

                                            Column(
                                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(
                                                    text = bm.label,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = panelInk,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = "Page ${bm.pageIndex + 1}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (isCurrent) accentColor else subtleInk
                                                    )
                                                    Text(
                                                        text = "• ${dateFormatter.format(Date(bm.createdAt))}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = subtleInk
                                                    )
                                                    if (isCurrent) {
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = accentColor.copy(alpha = 0.18f)
                                                        ) {
                                                            Text(
                                                                text = "Current",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = accentColor,
                                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            IconButton(
                                                onClick = { onDeleteBookmark(bm.id) },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("bookmark_panel_delete_${bm.id}")
                                            ) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = "Delete bookmark ${bm.label}",
                                                    tint = subtleInk,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Embedded Table of Contents tab
                        HorizontalDivider(color = borderCol.copy(alpha = 0.55f))
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            items(tocItems) { (title, pg) ->
                                val isCurrent = pg == currentPage
                                Surface(
                                    onClick = {
                                        onJumpToPage(pg)
                                        onDismiss()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isCurrent) accentColor.copy(alpha = 0.13f) else cardBg,
                                    border = BorderStroke(1.dp, if (isCurrent) accentColor else borderCol),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                                    ) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                            color = panelInk,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "p.${pg + 1}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accentColor
                                        )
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

/**
 * Compact, tactile right-edge bookmark pull tab that opens the slide-out Bookmarks panel
 * on tap or left-swipe without crowding the reader toolbar.
 */
@Composable
internal fun BookmarksEdgeHandle(
    bookmarkCount: Int,
    colorFilterMode: PdfColorFilterMode,
    nightWarmth: Float,
    onOpenPanel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val handleBg = when (colorFilterMode) {
        PdfColorFilterMode.AMOLED_NIGHT -> Color(0xE6141418)
        PdfColorFilterMode.SEPIA -> sepiaPaperColor(nightWarmth).copy(alpha = 0.96f)
        PdfColorFilterMode.NONE -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f)
    }
    val handleBorder = when (colorFilterMode) {
        PdfColorFilterMode.AMOLED_NIGHT -> Color(0xFF2B261E)
        PdfColorFilterMode.SEPIA -> Color(0xFFCBB68E)
        PdfColorFilterMode.NONE -> MaterialTheme.colorScheme.outlineVariant
    }
    val accentColor = MaterialTheme.colorScheme.primary
    var dragAccumX by remember { mutableFloatStateOf(0f) }

    Surface(
        onClick = onOpenPanel,
        shape = RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp),
        color = handleBg,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, handleBorder),
        modifier = modifier
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccumX = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAccumX += dragAmount
                    },
                    onDragEnd = {
                        if (dragAccumX < -32f) {
                            onOpenPanel()
                        }
                        dragAccumX = 0f
                    }
                )
            }
            .testTag("bookmarks_edge_handle")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .widthIn(min = 36.dp)
                .padding(start = 8.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
        ) {
            Icon(
                imageVector = if (bookmarkCount > 0) Icons.Default.Bookmarks else Icons.Default.BookmarkAdd,
                contentDescription = "Open Bookmarks Panel",
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
            if (bookmarkCount > 0) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "$bookmarkCount",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            }
        }
    }
}
