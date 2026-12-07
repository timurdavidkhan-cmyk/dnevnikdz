package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CheatSheetsCatalog
import com.example.data.SchoolWebsiteParser
import com.example.data.TextbookItem
import com.example.data.UiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    textbooksState: UiState<List<TextbookItem>>,
    textbookAiState: TextbookAiState,
    onImportPhoto: suspend (Uri) -> String?,
    onAddTextbook: (
        subject: String,
        title: String,
        author: String,
        grade: String,
        fileUriOrUrl: String,
        localPhotoPath: String,
        notes: String,
        onSaved: () -> Unit
    ) -> Unit,
    onDeleteTextbook: (TextbookItem) -> Unit,
    onAskAiTextbook: (TextbookItem, String) -> Unit,
    onResetTextbookAi: () -> Unit,
    onCheatSheetOpened: () -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedSubject by remember { mutableStateOf("Все") }
    var expandedCheatId by remember { mutableStateOf<String?>(null) }
    var showAddBookSheet by remember { mutableStateOf(false) }
    var askingBook by remember { mutableStateOf<TextbookItem?>(null) }
    var aiPromptText by remember { mutableStateOf("") }

    val subjects = remember {
        listOf("Все") + CheatSheetsCatalog.items.map { it.subject }.distinct()
    }

    val filteredCheats = remember(searchQuery, selectedSubject) {
        CheatSheetsCatalog.items.filter { item ->
            val matchSubj = selectedSubject == "Все" || item.subject == selectedSubject
            val q = searchQuery.trim()
            val matchQuery = q.isEmpty() ||
                item.title.contains(q, ignoreCase = true) ||
                item.subject.contains(q, ignoreCase = true) ||
                item.content.contains(q, ignoreCase = true)
            matchSubj && matchQuery
        }
    }

    val textbooks = (textbooksState as? UiState.Success)?.data ?: emptyList()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Шпаргалки и Учебники") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        },
        floatingActionButton = {
            if (activeTab == 1) {
                FloatingActionButton(
                    onClick = { showAddBookSheet = true },
                    modifier = Modifier.testTag("add_textbook_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Добавить учебник")
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        label = { Text("Шпаргалки") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("lib_tab_cheatsheets")
                    )
                    FilterChip(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        label = { Text("Мои учебники (${textbooks.size})") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("lib_tab_textbooks")
                    )
                }

                if (activeTab == 0) {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Image(
                                painter = painterResource(id = R.drawable.img_library_cheatsheet_1796614978518),
                                contentDescription = "Библиотека и шпаргалки",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(128.dp)
                                    .clip(RoundedCornerShape(18.dp))
                            )
                        }

                        item {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                label = { Text("Поиск по формулам и правилам") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cheatsheet_search_input")
                            )
                        }

                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                subjects.forEach { subj ->
                                    FilterChip(
                                        selected = selectedSubject == subj,
                                        onClick = { selectedSubject = subj },
                                        label = { Text(subj) }
                                    )
                                }
                            }
                        }

                        items(filteredCheats, key = { it.id }) { item ->
                            val isExpanded = expandedCheatId == item.id
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                                ),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateContentSize()
                                    .clickable {
                                        val next = if (isExpanded) null else item.id
                                        expandedCheatId = next
                                        if (next != null) onCheatSheetOpened()
                                    }
                                    .testTag("cheat_card_${item.id}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                shape = RoundedCornerShape(999.dp)
                                            ) {
                                                Text(
                                                    text = item.subject,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(text = item.title, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                text = item.summary,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = if (isExpanded) "Свернуть" else "Развернуть"
                                        )
                                    }
                                    if (isExpanded) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = item.content,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                ),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.MenuBook,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Учебники по программе",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Text(
                                            text = "Прикрепляйте PDF-учебники, ссылки или фото страниц и спрашивайте ИИ по параграфу.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                        )
                                    }
                                    Button(onClick = { showAddBookSheet = true }) {
                                        Text("Добавить")
                                    }
                                }
                            }
                        }

                        if (textbooks.isEmpty()) {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Пока нет добавленных учебников. Нажмите «Добавить» или «+», чтобы прикрепить PDF, ссылку или фото учебника.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(textbooks, key = { it.id }) { book ->
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                                    ),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${book.subject}${if (book.grade.isNotBlank()) " • ${book.grade}" else ""}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = book.title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (book.author.isNotBlank()) {
                                                    Text(
                                                        text = "Автор: ${book.author}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = { onDeleteTextbook(book) },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Удалить учебник",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }

                                        if (book.notes.isNotBlank()) {
                                            Text(
                                                text = book.notes,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (book.fileUriOrUrl.isNotBlank()) {
                                                OutlinedButton(
                                                    onClick = {
                                                        val raw = book.fileUriOrUrl
                                                        val intent = if (raw.startsWith("http://", true) || raw.startsWith("https://", true)) {
                                                            val safe = SchoolWebsiteParser.normalizeAndValidatePublicUrl(raw)
                                                            if (safe != null) Intent(Intent.ACTION_VIEW, Uri.parse(safe)) else null
                                                        } else {
                                                            Intent(Intent.ACTION_VIEW).apply {
                                                                data = Uri.parse(raw)
                                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                            }
                                                        }
                                                        if (intent != null) {
                                                            try {
                                                                context.startActivity(intent)
                                                            } catch (_: Exception) {
                                                                onShowMessage("Не найдено приложение для открытия файла учебника")
                                                            }
                                                        } else {
                                                            onShowMessage("Некорректная ссылка учебника")
                                                        }
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Открыть", maxLines = 1)
                                                }
                                            }
                                            FilledTonalButton(
                                                onClick = {
                                                    askingBook = book
                                                    aiPromptText = ""
                                                    onResetTextbookAi()
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Спросить ИИ", maxLines = 1)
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
    }

    if (showAddBookSheet) {
        AddTextbookSheet(
            onImportPhoto = onImportPhoto,
            onSave = { subj, title, author, grade, fileUri, photoPath, notes ->
                onAddTextbook(subj, title, author, grade, fileUri, photoPath, notes) {
                    showAddBookSheet = false
                }
            },
            onDismiss = { showAddBookSheet = false }
        )
    }

    askingBook?.let { book ->
        AlertDialog(
            onDismissRequest = { askingBook = null },
            title = { Text("ИИ по учебнику: ${book.title}", maxLines = 2, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = aiPromptText,
                        onValueChange = { aiPromptText = it.take(400) },
                        label = { Text("Какой параграф или тему объяснить?") },
                        placeholder = { Text("Например: §14 Теорема Виета") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    when (textbookAiState) {
                        TextbookAiState.Loading -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp))
                            Text("ИИ готовит объяснение…")
                        }
                        is TextbookAiState.Answer -> Text(textbookAiState.text, style = MaterialTheme.typography.bodySmall)
                        is TextbookAiState.Error -> Text(textbookAiState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        TextbookAiState.Idle -> Unit
                    }
                }
            },
            confirmButton = {
                Button(onClick = { onAskAiTextbook(book, aiPromptText) }) {
                    Text("Объяснить")
                }
            },
            dismissButton = {
                TextButton(onClick = { askingBook = null }) {
                    Text("Закрыть")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddTextbookSheet(
    onImportPhoto: suspend (Uri) -> String?,
    onSave: (subject: String, title: String, author: String, grade: String, fileUriOrUrl: String, localPhotoPath: String, notes: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var subject by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }
    var grade by remember { mutableStateOf("") }
    var fileUriOrUrl by remember { mutableStateOf("") }
    var localPhotoPath by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val fileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            fileUriOrUrl = uri.toString()
        }
    }

    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = onImportPhoto(uri)
                if (saved != null) localPhotoPath = saved
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Добавить свой учебник", style = MaterialTheme.typography.headlineSmall)

            OutlinedTextField(
                value = subject,
                onValueChange = { subject = it.take(80); errorMsg = null },
                label = { Text("Предмет *") },
                placeholder = { Text("Например, Физика") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(120); errorMsg = null },
                label = { Text("Название учебника *") },
                placeholder = { Text("Физика 9 класс (Пёрышкин)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = author,
                    onValueChange = { author = it.take(80) },
                    label = { Text("Автор") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = grade,
                    onValueChange = { grade = it.take(20) },
                    label = { Text("Класс") },
                    singleLine = true,
                    modifier = Modifier.width(100.dp)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilledTonalButton(
                    onClick = { fileLauncher.launch(arrayOf("application/pdf", "text/*", "*/*")) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (fileUriOrUrl.startsWith("content:")) "Файл выбран ✓" else "PDF / файл", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { photoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (localPhotoPath.isNotBlank()) "Фото готово ✓" else "Фото стр.", maxLines = 1)
                }
            }

            OutlinedTextField(
                value = fileUriOrUrl,
                onValueChange = { fileUriOrUrl = it.take(600) },
                label = { Text("Ссылка на электронный учебник или URI файла") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(4000) },
                label = { Text("Конспект, параграфы или заметки") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMsg != null) {
                Text(errorMsg.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    if (subject.isBlank() || title.isBlank()) {
                        errorMsg = "Укажите предмет и название учебника."
                    } else {
                        onSave(subject, title, author, grade, fileUriOrUrl, localPhotoPath, notes)
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Сохранить учебник")
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
