package com.example.wordchin.presentation.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CrimsonLight
import com.example.ui.theme.CrimsonMid
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldRich
import com.example.ui.theme.InkDarkBrown
import com.example.wordchin.domain.validator.PersianNormalizer
import com.example.wordchin.presentation.ui.components.PersianDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Full-screen Word Bank Manager allowing the user to search, filter by length,
 * multi-select unwanted words, and remove them with a floating delete button.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordBankScreen(
    words: List<String>,
    deletedWordsCount: Int,
    isLoading: Boolean,
    onDeleteWords: (Set<String>) -> Unit,
    onRestoreAll: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    bankTitle: String? = null,
    defaultExportFileName: String = "persian_words.txt",
    temporaryWords: List<String> = emptyList(),
    wordBadgeLabels: Map<String, String> = emptyMap(),
    allowRestoreDeleted: Boolean = true,
    onClearTemporaryWords: () -> Unit = {},
    feedbackMessage: String? = null,
    onDismissFeedback: () -> Unit = {},
    onImportFromUri: (String) -> Unit = {},
    onImportFromText: (String) -> Unit = {},
    onExportToUri: (String, List<String>?) -> Unit = { _, _ -> }
) {
    var searchQuery by remember { mutableStateOf("") }
    // 0 = all, 2..5 = exact visible length, 6 = 6+
    var selectedLengthFilter by remember { mutableIntStateOf(0) }
    var selectedWords by remember { mutableStateOf(emptySet<String>()) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showRestoreConfirm by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var pendingExportWords by remember { mutableStateOf<List<String>?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current

    val openTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            showImportDialog = false
            onImportFromUri(uri.toString())
        }
    }

    val createTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        val snapshot = pendingExportWords
        pendingExportWords = null
        if (uri != null) {
            showExportDialog = false
            onExportToUri(uri.toString(), snapshot)
        }
    }

    LaunchedEffect(feedbackMessage) {
        if (!feedbackMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(feedbackMessage)
            onDismissFeedback()
        }
    }

    val deletedSnackbarTemplate = stringResource(R.string.word_bank_deleted_snackbar_format)
    val restoredSnackbarText = stringResource(R.string.word_bank_restored_snackbar)
    val tempCopiedTemplate = stringResource(R.string.word_bank_temporary_copied_format)
    val tempClearedText = stringResource(R.string.word_bank_temporary_cleared_snackbar)
    val exportCopiedTemplate = stringResource(R.string.word_bank_export_copied_snackbar_format)

    // Filter off the main thread so large custom word banks remain responsive while typing
    val filteredWords by produceState(
        initialValue = words,
        words,
        searchQuery,
        selectedLengthFilter
    ) {
        value = withContext(Dispatchers.Default) {
            val normalizedQuery = PersianNormalizer.normalize(searchQuery)
            words.filter { word ->
                val matchesQuery = normalizedQuery.isEmpty() || word.contains(normalizedQuery)
                if (!matchesQuery) return@filter false
                val len = countVisibleChars(word)
                when (selectedLengthFilter) {
                    0 -> true
                    6 -> len >= 6
                    else -> len == selectedLengthFilter
                }
            }
        }
    }

    val allFilteredSelected = remember(filteredWords, selectedWords) {
        filteredWords.isNotEmpty() &&
            selectedWords.size >= filteredWords.size &&
            filteredWords.all { selectedWords.contains(it) }
    }

    // Pressing back clears active selection before closing the screen
    BackHandler {
        if (selectedWords.isNotEmpty()) {
            selectedWords = emptySet()
        } else {
            onBack()
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .imePadding()
                )
            },
            floatingActionButton = {
                AnimatedVisibility(
                    visible = selectedWords.isNotEmpty(),
                    enter = fadeIn() + scaleIn(initialScale = 0.8f),
                    exit = fadeOut() + scaleOut(targetScale = 0.8f)
                ) {
                    ExtendedFloatingActionButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier
                            .testTag("word_bank_delete_fab")
                            .navigationBarsPadding()
                            .height(54.dp),
                        containerColor = CrimsonMid,
                        contentColor = Color.White,
                        elevation = FloatingActionButtonDefaults.elevation(
                            defaultElevation = 6.dp,
                            pressedElevation = 10.dp
                        ),
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = stringResource(R.string.word_bank_delete_fab_description)
                            )
                        },
                        text = {
                            Text(
                                text = stringResource(
                                    R.string.word_bank_delete_fab_format,
                                    PersianDigits.format(selectedWords.size)
                                ),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.ExtraBold
                                )
                            )
                        }
                    )
                }
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp)
                ) {
                    // Header bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = {
                                if (selectedWords.isNotEmpty()) {
                                    selectedWords = emptySet()
                                } else {
                                    onBack()
                                }
                            },
                            modifier = Modifier
                                .testTag("word_bank_back_button")
                                .size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (selectedWords.isNotEmpty()) {
                                    Icons.Rounded.Close
                                } else {
                                    Icons.AutoMirrored.Filled.ArrowBack
                                },
                                contentDescription = if (selectedWords.isNotEmpty()) {
                                    stringResource(R.string.word_bank_clear_selection)
                                } else {
                                    stringResource(R.string.back_button_description)
                                },
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (selectedWords.isNotEmpty()) {
                                    stringResource(
                                        R.string.word_bank_selected_count_format,
                                        PersianDigits.format(selectedWords.size)
                                    )
                                } else {
                                    bankTitle ?: stringResource(R.string.word_bank_title)
                                },
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (selectedWords.isNotEmpty()) {
                                    CrimsonMid
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.word_bank_selection_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (allowRestoreDeleted && deletedWordsCount > 0) {
                            IconButton(
                                onClick = { showRestoreConfirm = true },
                                modifier = Modifier
                                    .testTag("word_bank_restore_button")
                                    .size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Restore,
                                    contentDescription = stringResource(R.string.word_bank_restore_action),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // Import & Export Action Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { showImportDialog = true },
                            enabled = !isLoading,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = GoldBright.copy(alpha = 0.25f),
                                contentColor = InkDarkBrown
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("word_bank_import_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.UploadFile,
                                contentDescription = stringResource(R.string.word_bank_import_button_desc),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = stringResource(R.string.word_bank_import_button),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1
                            )
                        }

                        FilledTonalButton(
                            onClick = { showExportDialog = true },
                            enabled = !isLoading && words.isNotEmpty(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("word_bank_export_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = stringResource(R.string.word_bank_export_button_desc),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = stringResource(R.string.word_bank_export_button),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Search box
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.word_bank_search_hint),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.word_bank_clear_search)
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldRich,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("word_bank_search_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Length filter chips
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        val filters = listOf(0, 2, 3, 4, 5, 6)
                        items(filters, key = { it }) { filterValue ->
                            val isSelected = selectedLengthFilter == filterValue
                            val label = when (filterValue) {
                                0 -> stringResource(R.string.word_bank_filter_all)
                                6 -> stringResource(R.string.word_bank_filter_six_plus)
                                else -> stringResource(
                                    R.string.word_bank_filter_length_format,
                                    PersianDigits.format(filterValue)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .testTag("word_bank_filter_$filterValue")
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) GoldBright
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                    )
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) GoldRich
                                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { selectedLengthFilter = filterValue }
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) InkDarkBrown else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Matching count & Select All / Clear Selection row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(
                                R.string.word_bank_matching_count_format,
                                PersianDigits.format(filteredWords.size, useGrouping = true)
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (filteredWords.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    selectedWords = if (allFilteredSelected) {
                                        selectedWords - filteredWords.toSet()
                                    } else {
                                        selectedWords + filteredWords
                                    }
                                },
                                modifier = Modifier
                                    .testTag("word_bank_select_all_button")
                                    .height(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (allFilteredSelected) {
                                        Icons.Rounded.Close
                                    } else {
                                        Icons.Rounded.SelectAll
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    text = stringResource(
                                        if (allFilteredSelected) R.string.word_bank_clear_selection
                                        else R.string.word_bank_select_all
                                    ),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )

                    // Word List Body
                    when {
                        isLoading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = GoldRich)
                            }
                        }
                        filteredWords.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteSweep,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.word_bank_empty_message),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                        else -> {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .testTag("word_bank_list"),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 10.dp,
                                    bottom = if (selectedWords.isNotEmpty()) 96.dp else 24.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (temporaryWords.isNotEmpty()) {
                                    item(key = "temporary_words_summary") {
                                        TemporaryWordsSummaryCard(
                                            temporaryWords = temporaryWords,
                                            onCopyAll = {
                                                clipboardManager.setText(AnnotatedString(temporaryWords.joinToString("\n")))
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(
                                                        tempCopiedTemplate.format(PersianDigits.format(temporaryWords.size))
                                                    )
                                                }
                                            },
                                            onClearAll = {
                                                onClearTemporaryWords()
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(tempClearedText)
                                                }
                                            }
                                        )
                                    }
                                }
                                items(
                                    items = filteredWords,
                                    key = { it }
                                ) { word ->
                                    val isSelected = selectedWords.contains(word)
                                    WordBankRow(
                                        word = word,
                                        letterCount = countVisibleChars(word),
                                        badgeLabel = wordBadgeLabels[word],
                                        isSelected = isSelected,
                                        onToggle = {
                                            selectedWords = if (isSelected) {
                                                selectedWords - word
                                            } else {
                                                selectedWords + word
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && selectedWords.isNotEmpty()) {
        val count = selectedWords.size
        val previewWords = remember(selectedWords) { selectedWords.take(8) }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirm = false },
                title = {
                    Text(
                        text = stringResource(R.string.word_bank_delete_dialog_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(
                                R.string.word_bank_delete_dialog_message_format,
                                PersianDigits.format(count, useGrouping = true)
                            ),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            previewWords.forEach { w ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = CrimsonMid.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, CrimsonMid.copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        text = w,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = CrimsonMid,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (count > previewWords.size) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = "+${PersianDigits.format(count - previewWords.size)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val toDelete = selectedWords
                            showDeleteConfirm = false
                            selectedWords = emptySet()
                            onDeleteWords(toDelete)
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    String.format(
                                        deletedSnackbarTemplate,
                                        PersianDigits.format(toDelete.size, useGrouping = true)
                                    )
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonMid,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.testTag("confirm_delete_words_button")
                    ) {
                        Text(
                            text = stringResource(R.string.word_bank_confirm_delete),
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirm = false }) {
                        Text(text = stringResource(R.string.word_bank_cancel))
                    }
                }
            )
        }
    }

    if (showRestoreConfirm) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            AlertDialog(
                onDismissRequest = { showRestoreConfirm = false },
                title = {
                    Text(
                        text = stringResource(R.string.word_bank_restore_dialog_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                text = {
                    Text(
                        text = stringResource(
                            R.string.word_bank_restore_dialog_message_format,
                            PersianDigits.format(deletedWordsCount, useGrouping = true)
                        ),
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showRestoreConfirm = false
                            selectedWords = emptySet()
                            onRestoreAll()
                            scope.launch {
                                snackbarHostState.showSnackbar(restoredSnackbarText)
                            }
                        },
                        modifier = Modifier.testTag("confirm_restore_words_button")
                    ) {
                        Text(
                            text = stringResource(R.string.word_bank_restore_confirm),
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showRestoreConfirm = false }) {
                        Text(text = stringResource(R.string.word_bank_cancel))
                    }
                }
            )
        }
    }

    if (showImportDialog) {
        ImportWordBankDialog(
            onPickFile = {
                openTxtLauncher.launch(arrayOf("text/plain", "text/*"))
            },
            onImportText = { rawText ->
                showImportDialog = false
                onImportFromText(rawText)
            },
            onDismiss = { showImportDialog = false }
        )
    }

    if (showExportDialog) {
        val selectedOrdered = remember(words, selectedWords) {
            if (selectedWords.isEmpty()) emptyList() else words.filter { selectedWords.contains(it) }
        }
        ExportWordBankDialog(
            totalCount = words.size,
            filteredCount = if (filteredWords.size != words.size) filteredWords.size else null,
            selectedCount = selectedOrdered.size,
            onExportAll = {
                pendingExportWords = null
                createTxtLauncher.launch(defaultExportFileName)
            },
            onExportFiltered = {
                pendingExportWords = filteredWords
                createTxtLauncher.launch(defaultExportFileName)
            },
            onExportSelected = {
                pendingExportWords = selectedOrdered
                createTxtLauncher.launch(defaultExportFileName)
            },
            onCopyAll = {
                val target = if (selectedOrdered.isNotEmpty()) selectedOrdered else filteredWords
                clipboardManager.setText(AnnotatedString(target.joinToString("\n")))
                showExportDialog = false
                scope.launch {
                    snackbarHostState.showSnackbar(
                        String.format(
                            exportCopiedTemplate,
                            PersianDigits.format(target.size, useGrouping = true)
                        )
                    )
                }
            },
            onDismiss = { showExportDialog = false }
        )
    }
}

@Composable
private fun ExportWordBankDialog(
    totalCount: Int,
    filteredCount: Int?,
    selectedCount: Int,
    onExportAll: () -> Unit,
    onExportFiltered: () -> Unit,
    onExportSelected: () -> Unit,
    onCopyAll: () -> Unit,
    onDismiss: () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = {
                Text(
                    text = stringResource(R.string.word_bank_export_dialog_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(
                            R.string.word_bank_export_dialog_subtitle_format,
                            PersianDigits.format(totalCount, useGrouping = true)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = onExportAll,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("export_all_words_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldBright,
                            contentColor = InkDarkBrown
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = stringResource(
                                R.string.word_bank_export_all_button_format,
                                PersianDigits.format(totalCount, useGrouping = true)
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            maxLines = 1
                        )
                    }

                    if (filteredCount != null && filteredCount > 0) {
                        FilledTonalButton(
                            onClick = onExportFiltered,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("export_filtered_words_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.word_bank_export_filtered_button_format,
                                    PersianDigits.format(filteredCount, useGrouping = true)
                                ),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }
                    }

                    if (selectedCount > 0) {
                        FilledTonalButton(
                            onClick = onExportSelected,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("export_selected_words_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.word_bank_export_selected_button_format,
                                    PersianDigits.format(selectedCount, useGrouping = true)
                                ),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }
                    }

                    FilledTonalButton(
                        onClick = onCopyAll,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("export_copy_words_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = stringResource(R.string.word_bank_export_copy_button),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("cancel_export_dialog_button")
                ) {
                    Text(text = stringResource(R.string.word_bank_cancel))
                }
            }
        )
    }
}

@Composable
private fun ImportWordBankDialog(
    onPickFile: () -> Unit,
    onImportText: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var rawText by remember { mutableStateOf("") }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = {
                Text(
                    text = stringResource(R.string.word_bank_import_dialog_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.word_bank_import_dialog_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onPickFile,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pick_txt_file_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldBright,
                            contentColor = InkDarkBrown
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.UploadFile,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = stringResource(R.string.word_bank_import_pick_file_button),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                        )
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )

                    Text(
                        text = stringResource(R.string.word_bank_import_or_paste),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    OutlinedTextField(
                        value = rawText,
                        onValueChange = { rawText = it },
                        minLines = 3,
                        maxLines = 6,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.word_bank_import_text_hint),
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldRich,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("import_words_text_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { onImportText(rawText) },
                    enabled = rawText.isNotBlank(),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("confirm_import_text_button")
                ) {
                    Text(
                        text = stringResource(R.string.word_bank_import_text_confirm),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("cancel_import_dialog_button")
                ) {
                    Text(text = stringResource(R.string.word_bank_cancel))
                }
            }
        )
    }
}

@Composable
private fun WordBankRow(
    word: String,
    letterCount: Int,
    badgeLabel: String? = null,
    isSelected: Boolean,
    onToggle: () -> Unit
) {
    val containerColor = if (isSelected) {
        CrimsonLight.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val borderColor = if (isSelected) {
        CrimsonMid
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("word_bank_item_$word")
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = CrimsonMid,
                    checkmarkColor = Color.White
                )
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = word,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        fontSize = 17.sp
                    ),
                    color = if (isSelected) CrimsonMid else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!badgeLabel.isNullOrBlank()) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
            ) {
                Text(
                    text = stringResource(
                        R.string.word_bank_filter_length_format,
                        PersianDigits.format(letterCount)
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    maxLines = 1
                )
            }
        }
    }
}

private fun countVisibleChars(text: String): Int {
    var count = 0
    for (i in 0 until text.length) {
        val c = text[i]
        if (c != '\u200C' && !c.isWhitespace()) {
            count++
        }
    }
    return count
}

@Composable
private fun TemporaryWordsSummaryCard(
    temporaryWords: List<String>,
    onCopyAll: () -> Unit,
    onClearAll: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp)
            .testTag("temporary_words_summary_card"),
        shape = RoundedCornerShape(16.dp),
        color = GoldBright.copy(alpha = 0.14f),
        border = BorderStroke(1.2.dp, GoldRich.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.word_bank_temporary_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onCopyAll,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("copy_temp_words_all")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.word_bank_temporary_copy_desc),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                TextButton(
                    onClick = onClearAll,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("clear_temporary_words_button")
                ) {
                    Text(
                        text = stringResource(R.string.word_bank_temporary_clear),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = CrimsonMid
                    )
                }
            }

            Text(
                text = temporaryWords.joinToString("، "),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
