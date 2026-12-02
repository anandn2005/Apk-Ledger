package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CustomerWithBalance
import com.example.data.NoteChecklistItem
import com.example.data.NoteEntity
import androidx.compose.ui.graphics.RectangleShape
import com.example.ui.AppHaptics
import com.example.ui.components.AppMotion
import com.example.ui.components.ConfirmActionSheet
import com.example.ui.components.EmptyStateType
import com.example.ui.components.LocalReducedMotion
import com.example.ui.components.NotesListSkeleton
import com.example.ui.components.PremiumEmptyState
import com.example.ui.components.SwipeActionController
import com.example.ui.components.SwipeActionItem
import com.example.ui.components.SwipeActionRow
import com.example.ui.components.cardPressScale
import com.example.ui.components.rememberDelayedSkeletonVisible
import com.example.ui.components.rememberSwipeActionController
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

private const val FILTER_ALL = "ALL"
private const val FILTER_DONE = "DONE"

@Composable
fun NotesHeaderIconButton(
    hasDueReminder: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkMode.current
    val ledgerColors = LocalLedgerColors.current
    val lang = LocalAppLanguage.current
    val view = LocalView.current
    val bgTint = ledgerColors.creditContainer
    val iconTint = ledgerColors.creditStrong
    val borderTint = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.25f else 0.30f)

    Box(
        modifier = modifier.size(38.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            onClick = {
                AppHaptics.light(view)
                onClick()
            },
            shape = CircleShape,
            color = bgTint,
            border = BorderStroke(0.5.dp, borderTint),
            modifier = Modifier
                .size(36.dp)
                .testTag("open_notes_header_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.StickyNote2,
                    contentDescription = AppStrings.notes(lang),
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Small dot when a note has a reminder due today or overdue
        if (hasDueReminder) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-1).dp, y = 1.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.background)
                    .padding(1.5.dp)
                    .clip(CircleShape)
                    .background(ledgerColors.debit)
                    .testTag("notes_due_reminder_dot")
            )
        }
    }
}

private data class NoteSectionGroup(
    val key: String,
    val title: String,
    val isPinnedSection: Boolean,
    val notes: List<NoteEntity>
)

private data class ActiveNoteSession(
    val note: NoteEntity,
    val isNew: Boolean
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun NotesSheetScreen(
    notes: List<NoteEntity>,
    customLabels: List<String>,
    customers: List<CustomerWithBalance>,
    initialNoteIdToOpen: String? = null,
    isLoading: Boolean = false,
    onConsumeInitialNoteId: () -> Unit = {},
    onSaveNote: (NoteEntity) -> Unit,
    onDeleteNotes: (List<NoteEntity>) -> Unit,
    onRestoreNotes: (List<NoteEntity>) -> Unit,
    onSetNotesPinned: (Collection<String>, Boolean) -> Unit,
    onSetNotesDone: (Collection<String>, Boolean) -> Unit,
    onAddCustomLabel: (String) -> String,
    onDeleteCustomLabel: (String) -> Unit,
    onClose: () -> Unit
) {
    val isDark = LocalIsDarkMode.current
    val ledgerColors = LocalLedgerColors.current
    val lang = LocalAppLanguage.current
    val view = LocalView.current

    val sheetBg = MaterialTheme.colorScheme.background
    val cardBg = MaterialTheme.colorScheme.surface
    val pinnedCardBg = if (isDark) MaterialTheme.colorScheme.surface else ledgerColors.creditContainer.copy(alpha = 0.55f)
    val pinnedBorder = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.28f else 0.30f)
    val accentGreen = MaterialTheme.colorScheme.primary
    val accentGreenStrong = ledgerColors.creditStrong
    val onAccent = MaterialTheme.colorScheme.onPrimary
    val softGreenChip = ledgerColors.creditContainer
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = restingCardBorderColor(isDark)
    val dangerRed = ledgerColors.debit
    val dangerRedStrong = ledgerColors.debitStrong

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(FILTER_ALL) }
    var selectedNoteIds by remember { mutableStateOf(setOf<String>()) }
    val isSelectionMode = selectedNoteIds.isNotEmpty()

    var activeEditorSession by remember { mutableStateOf<ActiveNoteSession?>(null) }
    var undoDeletedNotes by remember { mutableStateOf<List<NoteEntity>>(emptyList()) }
    var undoBannerMessage by remember { mutableStateOf<String?>(null) }

    // Open note from notification tap if requested
    LaunchedEffect(initialNoteIdToOpen, notes) {
        if (!initialNoteIdToOpen.isNullOrBlank()) {
            val found = notes.firstOrNull { it.id == initialNoteIdToOpen }
            if (found != null) {
                activeEditorSession = ActiveNoteSession(note = found, isNew = false)
                onConsumeInitialNoteId()
            }
        }
    }

    // Auto-dismiss undo banner after 4.5 seconds
    LaunchedEffect(undoBannerMessage) {
        if (undoBannerMessage != null) {
            delay(4500)
            undoBannerMessage = null
            undoDeletedNotes = emptyList()
        }
    }

    BackHandler(enabled = activeEditorSession == null) {
        if (isSelectionMode) {
            selectedNoteIds = emptySet()
        } else {
            onClose()
        }
    }

    val createNewNote = {
        AppHaptics.light(view)
        val activeLabel = when (selectedFilter) {
            FILTER_ALL, FILTER_DONE -> NoteEntity.LABEL_GENERAL
            else -> selectedFilter
        }
        val startsAsChecklist = activeLabel == NoteEntity.LABEL_PURCHASE_LIST
        val initialChecklistJson = if (startsAsChecklist) {
            NoteEntity.encodeChecklist(listOf(NoteChecklistItem(text = "", isChecked = false)))
        } else {
            "[]"
        }
        val blankNote = NoteEntity(
            id = UUID.randomUUID().toString(),
            text = "",
            label = activeLabel,
            isChecklist = startsAsChecklist,
            checklistJson = initialChecklistJson,
            isPinned = false,
            isDone = false
        )
        activeEditorSession = ActiveNoteSession(note = blankNote, isNew = true)
    }

    // Filter & group notes
    val filteredNotes = remember(notes, searchQuery, selectedFilter) {
        val q = searchQuery.trim().lowercase()
        notes.filter { note ->
            if (note.isEmptyNote) return@filter false
            val matchesFilter = when (selectedFilter) {
                FILTER_DONE -> note.isDone
                FILTER_ALL -> !note.isDone
                else -> !note.isDone && note.label.equals(selectedFilter, ignoreCase = true)
            }
            if (!matchesFilter) return@filter false
            q.isEmpty() || note.searchTokens.contains(q)
        }.sortedByDescending { it.updatedAt }
    }

    val groupedSections = remember(filteredNotes, selectedFilter, lang) {
        buildNoteSections(filteredNotes, lang)
    }

    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 44
        }
    }
    val swipeController = rememberSwipeActionController(listState)
    var pendingDeleteNotes by remember { mutableStateOf<List<NoteEntity>?>(null) }
    val reducedMotion = LocalReducedMotion.current
    val collapsedHeaderAlpha by animateFloatAsState(
        targetValue = if (isScrolled) 1f else 0f,
        animationSpec = AppMotion.fadeInSpec(reducedMotion, durationMillis = 180),
        label = "collapsedHeaderAlpha"
    )

    @OptIn(ExperimentalSharedTransitionApi::class)
    SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
        val sharedTransitionScope = this
        AnimatedContent(
            targetState = activeEditorSession,
            transitionSpec = {
                if (targetState != null) {
                    (fadeIn(animationSpec = AppMotion.fadeInSpec(reducedMotion, 180)) +
                        scaleIn(
                            initialScale = 0.96f,
                            animationSpec = AppMotion.navigationSpec(reducedMotion)
                        )).togetherWith(fadeOut(animationSpec = AppMotion.fadeOutSpec(reducedMotion, 150)))
                } else {
                    fadeIn(animationSpec = AppMotion.fadeInSpec(reducedMotion, 180)).togetherWith(
                        fadeOut(animationSpec = AppMotion.fadeOutSpec(reducedMotion, 150)) +
                            scaleOut(
                                targetScale = 0.96f,
                                animationSpec = AppMotion.navigationSpec(reducedMotion)
                            )
                    )
                }
            },
            label = "NotesSharedTransition"
        ) { session ->
            val animatedVisibilityScope = this
            if (session != null) {
                NoteEditorScreen(
                    initialNote = session.note,
                    isNewNote = session.isNew,
                    customers = customers,
                    customLabels = customLabels,
                    onAutoSave = { updated ->
                        onSaveNote(updated)
                    },
                    onAddCustomLabel = onAddCustomLabel,
                    onDeleteCustomLabel = onDeleteCustomLabel,
                    onClose = { finalNote ->
                        onSaveNote(finalNote)
                        activeEditorSession = null
                    },
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope
                )
            } else {
        Scaffold(
            containerColor = sheetBg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                // Frosted iOS top header bar
                Surface(
                    color = if (isScrolled || isSelectionMode) {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                    } else {
                        sheetBg
                    },
                    tonalElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                    ) {
                        if (isSelectionMode) {
                            val selectedNotes = remember(notes, selectedNoteIds) {
                                notes.filter { it.id in selectedNoteIds }
                            }
                            val anyUnpinned = selectedNotes.any { !it.isPinned }
                            val anyNotDone = selectedNotes.any { !it.isDone }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            selectedNoteIds = emptySet()
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = AppStrings.cancel(lang),
                                            tint = textPrimary
                                        )
                                    }
                                    Text(
                                        text = "${selectedNoteIds.size}",
                                        style = AmountTextStyle.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 16.sp
                                        ),
                                        color = textPrimary
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    // Pin / Unpin selected
                                    IconButton(
                                        onClick = {
                                            AppHaptics.light(view)
                                            onSetNotesPinned(selectedNoteIds, anyUnpinned)
                                            selectedNoteIds = emptySet()
                                        },
                                        modifier = Modifier.testTag("notes_bulk_pin_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.PushPin,
                                            contentDescription = if (anyUnpinned) AppStrings.pin(lang) else AppStrings.unpin(lang),
                                            tint = accentGreen
                                        )
                                    }

                                    // Mark done / Restore selected
                                    IconButton(
                                        onClick = {
                                            AppHaptics.success(view)
                                            onSetNotesDone(selectedNoteIds, anyNotDone)
                                            selectedNoteIds = emptySet()
                                        },
                                        modifier = Modifier.testTag("notes_bulk_done_button")
                                    ) {
                                        Icon(
                                            imageVector = if (anyNotDone) Icons.Outlined.CheckCircle else Icons.Outlined.Restore,
                                            contentDescription = if (anyNotDone) AppStrings.markAsDone(lang) else AppStrings.restore(lang),
                                            tint = accentGreen
                                        )
                                    }

                                    // Delete selected via ConfirmActionSheet (with Undo banner after confirm)
                                    IconButton(
                                        onClick = {
                                            val toDelete = notes.filter { it.id in selectedNoteIds }
                                            if (toDelete.isNotEmpty()) {
                                                pendingDeleteNotes = toDelete
                                            }
                                        },
                                        modifier = Modifier.testTag("notes_bulk_delete_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = AppStrings.delete(lang),
                                            tint = dangerRed
                                        )
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TextButton(
                                    onClick = {
                                        onClose()
                                    },
                                    modifier = Modifier.testTag("notes_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                        contentDescription = AppStrings.close(lang),
                                        tint = accentGreenStrong,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = AppStrings.close(lang),
                                        color = accentGreenStrong,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 16.sp
                                    )
                                }

                                // Shrunk header title when scrolled
                                Text(
                                    text = AppStrings.notes(lang),
                                    color = textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 17.sp,
                                    modifier = Modifier.alpha(collapsedHeaderAlpha)
                                )

                                // Count badge on right
                                TintedBadge(
                                    text = filteredNotes.size.toString(),
                                    tone = BadgeTone.Primary,
                                    tabularDigits = true,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                            }
                        }

                        if (isScrolled || isSelectionMode) {
                            HairlineDivider()
                        }
                    }
                }
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = createNewNote,
                    containerColor = accentGreen,
                    contentColor = onAccent,
                    shape = CircleShape,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                    modifier = Modifier
                        .navigationBarsPadding()
                        .size(58.dp)
                        .testTag("notes_fab_add")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = AppStrings.newNote(lang),
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val notesReducedMotion = LocalReducedMotion.current
                val showNotesSkeleton = rememberDelayedSkeletonVisible(
                    isLoading = isLoading && notes.isEmpty() && searchQuery.isBlank()
                )
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 110.dp)
                ) {
                    // 1. Large iOS "Notes" title that shrinks into the header on scroll
                    item(key = "large_title_and_search") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = AppStrings.notes(lang),
                                color = textPrimary,
                                fontSize = 32.sp,
                                lineHeight = 38.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.4).sp,
                                modifier = Modifier
                                    .alpha(1f - collapsedHeaderAlpha)
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            // Instant Search Bar
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = AppShapes.Medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = null,
                                        tint = textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (searchQuery.isEmpty()) {
                                            Text(
                                                text = AppStrings.searchNotes(lang),
                                                color = textSecondary,
                                                fontSize = 15.sp
                                            )
                                        }
                                        BasicTextField(
                                            value = searchQuery,
                                            onValueChange = { searchQuery = it },
                                            singleLine = true,
                                            textStyle = TextStyle(
                                                color = textPrimary,
                                                fontSize = 15.sp
                                            ),
                                            cursorBrush = SolidColor(accentGreen),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("notes_search_input")
                                        )
                                    }
                                    if (searchQuery.isNotEmpty()) {
                                        Icon(
                                            imageVector = Icons.Outlined.Cancel,
                                            contentDescription = AppStrings.cancel(lang),
                                            tint = textSecondary,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clickable { searchQuery = "" }
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Filter Chips Row: All, Purchase List, Customers, Important Dates, To Remember, Done, + custom labels
                            val filterItems = remember(customLabels, lang) {
                                buildList {
                                    add(FILTER_ALL to AppStrings.all(lang))
                                    add(NoteEntity.LABEL_PURCHASE_LIST to AppStrings.labelPurchaseList(lang))
                                    add(NoteEntity.LABEL_CUSTOMERS to AppStrings.labelCustomers(lang))
                                    add(NoteEntity.LABEL_IMPORTANT_DATES to AppStrings.labelImportantDates(lang))
                                    add(NoteEntity.LABEL_TO_REMEMBER to AppStrings.labelToRemember(lang))
                                    add(FILTER_DONE to AppStrings.done(lang))
                                    customLabels.forEach { custom ->
                                        add(custom to custom)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                filterItems.forEach { (key, displayLabel) ->
                                    val isSelected = selectedFilter.equals(key, ignoreCase = true)
                                    Surface(
                                        onClick = {
                                            AppHaptics.light(view)
                                            selectedFilter = key
                                        },
                                        shape = AppShapes.Pill,
                                        color = if (isSelected) accentGreen else cardBg,
                                        border = if (isSelected) null else BorderStroke(0.5.dp, dividerColor),
                                        modifier = Modifier.testTag("notes_filter_chip_$key")
                                    ) {
                                        Text(
                                            text = displayLabel,
                                            color = if (isSelected) onAccent else textPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }

                    if (showNotesSkeleton) {
                        item(key = "notes_skeleton") {
                            NotesListSkeleton()
                        }
                    } else if (groupedSections.isEmpty()) {
                        val hasQuery = searchQuery.isNotBlank()
                        val hasFilter = selectedFilter != FILTER_ALL
                        item(key = "notes_empty_state") {
                            when {
                                hasQuery -> PremiumEmptyState(
                                    type = EmptyStateType.SEARCH,
                                    title = AppStrings.noResultsForQuery(searchQuery.trim(), lang),
                                    subtitle = AppStrings.noResultsSubtitle(lang),
                                    actionLabel = AppStrings.clearFilters(lang),
                                    onActionClick = {
                                        searchQuery = ""
                                        selectedFilter = FILTER_ALL
                                    },
                                    actionTestTag = "notes_clear_search_button",
                                    modifier = Modifier.padding(top = Spacing.xl)
                                )
                                hasFilter -> PremiumEmptyState(
                                    type = EmptyStateType.FILTER,
                                    title = AppStrings.noMatchesTitle(lang),
                                    subtitle = AppStrings.noMatchesSubtitle(lang),
                                    actionLabel = AppStrings.clearFilters(lang),
                                    onActionClick = { selectedFilter = FILTER_ALL },
                                    actionTestTag = "notes_clear_filters_button",
                                    modifier = Modifier.padding(top = Spacing.xl)
                                )
                                else -> PremiumEmptyState(
                                    type = EmptyStateType.NOTES,
                                    title = AppStrings.notesEmptyTitle(lang),
                                    subtitle = AppStrings.notesEmptySubtitle(lang),
                                    actionLabel = AppStrings.newNote(lang),
                                    onActionClick = createNewNote,
                                    actionTestTag = "notes_empty_new_button",
                                    modifier = Modifier.padding(top = Spacing.xl)
                                )
                            }
                        }
                    } else {
                        // Grouped Note Sections in iOS-style rounded cards
                        items(
                            items = groupedSections,
                            key = { it.key }
                        ) { section ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem(
                                        fadeInSpec = AppMotion.fadeInSpec(notesReducedMotion),
                                        fadeOutSpec = AppMotion.fadeOutSpec(notesReducedMotion),
                                        placementSpec = AppMotion.standardIntOffsetSpec(notesReducedMotion)
                                    )
                                    .padding(horizontal = Spacing.lg, vertical = Spacing.sm)
                            ) {
                                // Section Header
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (section.isPinnedSection) {
                                        Icon(
                                            imageVector = Icons.Filled.PushPin,
                                            contentDescription = null,
                                            tint = accentGreen,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = section.title,
                                        color = if (section.isPinnedSection) accentGreen else textSecondary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "(${section.notes.size})",
                                        style = AmountTextStyle.copy(
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = textSecondary.copy(alpha = 0.75f)
                                    )
                                }

                                // Rounded Grouped Card
                                Surface(
                                    color = if (section.isPinnedSection) pinnedCardBg else cardBg,
                                    shape = AppShapes.Large,
                                    border = if (section.isPinnedSection) {
                                        BorderStroke(0.5.dp, pinnedBorder)
                                    } else {
                                        restingCardBorder(isDark)
                                    },
                                    shadowElevation = CardElevations.Resting,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        section.notes.forEachIndexed { index, note ->
                                            key(note.id) {
                                                SwipeableNoteRow(
                                                    note = note,
                                                    swipeController = swipeController,
                                                    isSelected = note.id in selectedNoteIds,
                                                    isSelectionMode = isSelectionMode,
                                                    accentGreen = accentGreen,
                                                    softGreenChip = softGreenChip,
                                                    textPrimary = textPrimary,
                                                    textSecondary = textSecondary,
                                                    dangerRed = dangerRed,
                                                    lang = lang,
                                                    sharedTransitionScope = sharedTransitionScope,
                                                    animatedVisibilityScope = animatedVisibilityScope,
                                                    onClick = {
                                                        if (isSelectionMode) {
                                                            AppHaptics.selection(view)
                                                            selectedNoteIds = if (note.id in selectedNoteIds) {
                                                                selectedNoteIds - note.id
                                                            } else {
                                                                selectedNoteIds + note.id
                                                            }
                                                        } else {
                                                            activeEditorSession = ActiveNoteSession(note = note, isNew = false)
                                                        }
                                                    },
                                                    onLongClick = {
                                                        AppHaptics.medium(view)
                                                        selectedNoteIds = if (note.id in selectedNoteIds) {
                                                            selectedNoteIds - note.id
                                                        } else {
                                                            selectedNoteIds + note.id
                                                        }
                                                    },
                                                    onSwipePinToggle = {
                                                        AppHaptics.medium(view)
                                                        onSetNotesPinned(listOf(note.id), !note.isPinned)
                                                    },
                                                    onSwipeDelete = {
                                                        pendingDeleteNotes = listOf(note)
                                                    }
                                                )
                                                if (index < section.notes.lastIndex) {
                                                    HairlineDivider(startIndent = 16.dp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Undo Toast Bar when a note is deleted
                val undoReducedMotion = LocalReducedMotion.current
                AnimatedVisibility(
                    visible = undoBannerMessage != null && undoDeletedNotes.isNotEmpty(),
                    enter = slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = AppMotion.navigationIntOffsetSpec(undoReducedMotion)
                    ) + fadeIn(animationSpec = AppMotion.fadeInSpec(undoReducedMotion)),
                    exit = slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = AppMotion.navigationIntOffsetSpec(undoReducedMotion)
                    ) + fadeOut(animationSpec = AppMotion.fadeOutSpec(undoReducedMotion)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = Spacing.xl, vertical = Spacing.xl)
                ) {
                    com.example.ui.theme.UnifiedToastBanner(
                        message = undoBannerMessage ?: "",
                        actionLabel = AppStrings.undo(lang),
                        onActionClick = {
                            val toRestore = undoDeletedNotes
                            undoBannerMessage = null
                            undoDeletedNotes = emptyList()
                            onRestoreNotes(toRestore)
                        },
                        modifier = Modifier.testTag("notes_undo_delete_button")
                    )
                }
            }
        }
            }
        }
    }

    val toConfirmDelete = pendingDeleteNotes
    if (!toConfirmDelete.isNullOrEmpty()) {
        val count = toConfirmDelete.size
        ConfirmActionSheet(
            title = if (count == 1) "Delete Note?" else "Delete $count Notes?",
            message = if (count == 1) {
                "This note will be removed. You can undo right after deleting."
            } else {
                "These $count notes will be removed. You can undo right after deleting."
            },
            confirmLabel = if (count == 1) AppStrings.delete(lang) else "${AppStrings.delete(lang)} ($count)",
            cancelLabel = AppStrings.cancel(lang),
            onConfirm = {
                undoDeletedNotes = toConfirmDelete
                undoBannerMessage = AppStrings.notesDeletedMessage(toConfirmDelete.size, lang)
                onDeleteNotes(toConfirmDelete)
                selectedNoteIds = selectedNoteIds - toConfirmDelete.map { it.id }.toSet()
                pendingDeleteNotes = null
            },
            onDismiss = { pendingDeleteNotes = null },
            confirmTestTag = "confirm_delete_note_button"
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalSharedTransitionApi::class)
@Composable
private fun SwipeableNoteRow(
    note: NoteEntity,
    swipeController: SwipeActionController,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    accentGreen: Color,
    softGreenChip: Color,
    textPrimary: Color,
    textSecondary: Color,
    dangerRed: Color,
    lang: AppLanguage,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onSwipePinToggle: () -> Unit,
    onSwipeDelete: () -> Unit
) {
    val swipeActions = remember(note.id, note.isPinned, accentGreen, dangerRed, lang) {
        listOf(
            SwipeActionItem(
                label = if (note.isPinned) AppStrings.unpin(lang) else AppStrings.pin(lang),
                icon = Icons.Outlined.PushPin,
                containerColor = accentGreen,
                contentColor = Color.White,
                onClick = onSwipePinToggle,
                testTag = "note_swipe_pin_${note.id}"
            ),
            SwipeActionItem(
                label = AppStrings.delete(lang),
                icon = Icons.Outlined.Delete,
                containerColor = dangerRed,
                contentColor = Color.White,
                onClick = onSwipeDelete,
                testTag = "note_swipe_delete_${note.id}"
            )
        )
    }

    SwipeActionRow(
        itemKey = note.id,
        controller = swipeController,
        actions = swipeActions,
        enabled = !isSelectionMode,
        shape = RectangleShape,
        actionWidth = 68.dp
    ) {
        val rowBg = if (isSelected) {
            accentGreen.copy(alpha = 0.14f)
        } else {
            Color.Transparent
        }

        val dateStr = remember(note.updatedAt, lang) {
            formatNoteRowDate(note.updatedAt, lang)
        }
        val isOverdueReminder = !note.isDone && note.reminderTime in 1L until System.currentTimeMillis()

        val rowSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
            with(sharedTransitionScope) {
                Modifier.sharedBounds(
                    sharedContentState = rememberSharedContentState(key = "note_container_${note.id}"),
                    animatedVisibilityScope = animatedVisibilityScope,
                    boundsTransform = { _, _ -> spring(dampingRatio = 0.84f, stiffness = 380f) }
                )
            }
        } else Modifier

        val titleSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
            with(sharedTransitionScope) {
                Modifier.sharedBounds(
                    sharedContentState = rememberSharedContentState(key = "note_title_${note.id}"),
                    animatedVisibilityScope = animatedVisibilityScope,
                    boundsTransform = { _, _ -> spring(dampingRatio = 0.84f, stiffness = 380f) }
                )
            }
        } else Modifier

        val labelSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
            with(sharedTransitionScope) {
                Modifier.sharedBounds(
                    sharedContentState = rememberSharedContentState(key = "note_label_${note.id}"),
                    animatedVisibilityScope = animatedVisibilityScope,
                    boundsTransform = { _, _ -> spring(dampingRatio = 0.84f, stiffness = 380f) }
                )
            }
        } else Modifier

        val rowInteractionSource = remember(note.id) { MutableInteractionSource() }
        Row(
            modifier = rowSharedModifier
                .fillMaxWidth()
                .cardPressScale(interactionSource = rowInteractionSource)
                .background(rowBg)
                .alpha(if (note.isDone) 0.58f else 1f)
                .combinedClickable(
                    interactionSource = rowInteractionSource,
                    indication = null,
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("note_row_${note.id}"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelectionMode) {
                Icon(
                    imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (isSelected) accentGreen else textSecondary,
                    modifier = Modifier
                        .padding(end = 12.dp)
                        .size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                // First line: Title + tiny status icons on right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = note.titleText.ifBlank { AppStrings.untitledNote(lang) },
                        color = textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textDecoration = if (note.isDone) TextDecoration.LineThrough else TextDecoration.None,
                        modifier = titleSharedModifier.weight(1f)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        if (note.isPinned) {
                            Icon(
                                imageVector = Icons.Filled.PushPin,
                                contentDescription = AppStrings.pinned(lang),
                                tint = accentGreen,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        if (note.reminderTime > 0L) {
                            val rowLedgerColors = LocalLedgerColors.current
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = AppStrings.reminder(lang),
                                tint = if (isOverdueReminder) rowLedgerColors.debitStrong else rowLedgerColors.warningStrong,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        if (note.linkedCustomerName.isNotBlank()) {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = note.linkedCustomerName,
                                tint = LocalLedgerColors.current.creditStrong,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                // Second line: Short preview
                if (note.previewText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = note.previewText,
                        color = textSecondary,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Bottom metadata row: Last edited date, small label tag, checklist progress (3/8), linked customer name, overdue reminder time
                val rowLedgerColors = LocalLedgerColors.current
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = dateStr,
                        style = AmountTextStyle.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = textSecondary
                    )

                    // Small label tag
                    TintedBadge(
                        text = AppStrings.translateNoteLabel(note.label, lang),
                        tone = BadgeTone.Primary,
                        compact = true,
                        modifier = labelSharedModifier
                    )

                    // Checklist progress (e.g., 3/8)
                    if (note.isChecklist && note.totalChecklistCount > 0) {
                        TintedBadge(
                            text = "${note.completedChecklistCount}/${note.totalChecklistCount}",
                            tone = BadgeTone.Neutral,
                            icon = Icons.Outlined.Checklist,
                            tabularDigits = true,
                            compact = true
                        )
                    }

                    // Linked customer pill
                    if (note.linkedCustomerName.isNotBlank()) {
                        Text(
                            text = "• ${note.linkedCustomerName}",
                            color = rowLedgerColors.creditStrong,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Overdue or upcoming reminder time
                    if (note.reminderTime > 0L) {
                        val remStr = remember(note.reminderTime) {
                            SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(note.reminderTime))
                        }
                        Text(
                            text = remStr,
                            style = AmountTextStyle.copy(
                                fontSize = 11.sp,
                                fontWeight = if (isOverdueReminder) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (isOverdueReminder) rowLedgerColors.debitStrong else textSecondary
                        )
                    }
                }
            }
        }
    }
}

private fun buildNoteSections(notes: List<NoteEntity>, lang: AppLanguage): List<NoteSectionGroup> {
    if (notes.isEmpty()) return emptyList()

    val pinned = notes.filter { it.isPinned }.sortedByDescending { it.updatedAt }
    val unpinned = notes.filter { !it.isPinned }.sortedByDescending { it.updatedAt }

    val result = mutableListOf<NoteSectionGroup>()
    if (pinned.isNotEmpty()) {
        result.add(
            NoteSectionGroup(
                key = "section_pinned",
                title = AppStrings.pinned(lang),
                isPinnedSection = true,
                notes = pinned
            )
        )
    }

    val nowCal = Calendar.getInstance()
    val todayStart = (nowCal.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val yesterdayStart = todayStart - 24L * 3600L * 1000L
    val prev7DaysStart = todayStart - 7L * 24L * 3600L * 1000L

    val todayNotes = mutableListOf<NoteEntity>()
    val yesterdayNotes = mutableListOf<NoteEntity>()
    val prev7DaysNotes = mutableListOf<NoteEntity>()
    val monthBuckets = linkedMapOf<String, MutableList<NoteEntity>>()
    val monthFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())

    for (note in unpinned) {
        val ts = note.updatedAt
        when {
            ts >= todayStart -> todayNotes.add(note)
            ts >= yesterdayStart -> yesterdayNotes.add(note)
            ts >= prev7DaysStart -> prev7DaysNotes.add(note)
            else -> {
                val monthTitle = monthFormat.format(Date(ts))
                monthBuckets.getOrPut(monthTitle) { mutableListOf() }.add(note)
            }
        }
    }

    if (todayNotes.isNotEmpty()) {
        result.add(
            NoteSectionGroup(
                key = "section_today",
                title = AppStrings.today(lang),
                isPinnedSection = false,
                notes = todayNotes
            )
        )
    }
    if (yesterdayNotes.isNotEmpty()) {
        result.add(
            NoteSectionGroup(
                key = "section_yesterday",
                title = AppStrings.yesterday(lang),
                isPinnedSection = false,
                notes = yesterdayNotes
            )
        )
    }
    if (prev7DaysNotes.isNotEmpty()) {
        result.add(
            NoteSectionGroup(
                key = "section_prev_7_days",
                title = AppStrings.previous7Days(lang),
                isPinnedSection = false,
                notes = prev7DaysNotes
            )
        )
    }
    for ((monthTitle, monthList) in monthBuckets) {
        result.add(
            NoteSectionGroup(
                key = "section_month_$monthTitle",
                title = monthTitle,
                isPinnedSection = false,
                notes = monthList
            )
        )
    }

    return result
}

private fun formatNoteRowDate(timestamp: Long, lang: AppLanguage): String {
    val nowCal = Calendar.getInstance()
    val todayStart = (nowCal.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val yesterdayStart = todayStart - 24L * 3600L * 1000L

    return when {
        timestamp >= todayStart -> SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(timestamp))
        timestamp >= yesterdayStart -> AppStrings.yesterday(lang)
        else -> SimpleDateFormat("dd/MM/yy", Locale.getDefault()).format(Date(timestamp))
    }
}
