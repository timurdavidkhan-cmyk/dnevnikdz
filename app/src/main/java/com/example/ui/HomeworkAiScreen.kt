package com.example.ui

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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.HomeworkItem
import com.example.data.HomeworkSource
import com.example.data.Lesson
import com.example.data.ScheduleTimeUtils
import com.example.data.UiState
import java.io.File

private enum class HomeworkFilter(val label: String) {
    ACTIVE("Активные"),
    COMPLETED("Выполненные"),
    ALL("Все")
}

@Composable
fun HomeworkAiScreen(
    homeworksState: UiState<List<HomeworkItem>>,
    onTakePhotoClick: () -> Unit,
    onPickGalleryClick: () -> Unit,
    onManualAddClick: () -> Unit,
    onToggleCompleted: (HomeworkItem) -> Unit,
    onOpenDetail: (HomeworkItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf(HomeworkFilter.ACTIVE) }
    val allHomeworks = (homeworksState as? UiState.Success)?.data ?: emptyList()

    val filtered = remember(allHomeworks, filter) {
        when (filter) {
            HomeworkFilter.ACTIVE -> allHomeworks.filter { !it.completed }
            HomeworkFilter.COMPLETED -> allHomeworks.filter { it.completed }
            HomeworkFilter.ALL -> allHomeworks
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    ),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Сфоткай ДЗ с доски или загрузи из галереи",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = "ИИ распознает задание, добавит краткую заметку на виджет и разберёт решение по шагам.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onTakePhotoClick,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.tertiary,
                                    contentColor = MaterialTheme.colorScheme.onTertiary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("hw_tab_camera_btn")
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Камера", maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = onPickGalleryClick,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("hw_tab_gallery_btn")
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Галерея", maxLines = 1)
                            }
                        }
                        OutlinedButton(
                            onClick = onManualAddClick,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Добавить ДЗ текстом")
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HomeworkFilter.entries.forEach { entry ->
                        FilterChip(
                            selected = filter == entry,
                            onClick = { filter = entry },
                            label = { Text(entry.label) }
                        )
                    }
                }
            }

            if (homeworksState is UiState.Error) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = homeworksState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else if (filtered.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                        ),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_blackboard_empty_1796572179398),
                                contentDescription = "Пустой список домашних заданий",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = when (filter) {
                                    HomeworkFilter.ACTIVE -> "Активных домашних заданий пока нет"
                                    HomeworkFilter.COMPLETED -> "Выполненных заданий пока нет"
                                    HomeworkFilter.ALL -> "Список ДЗ пуст"
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Сфотографируйте доску или выберите фото из галереи — ИИ сразу поможет с решением.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    HomeworkCard(
                        item = item,
                        onToggleCompleted = { onToggleCompleted(item) },
                        onClick = { onOpenDetail(item) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun HomeworkCard(
    item: HomeworkItem,
    onToggleCompleted: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("homework_card_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (item.localPhotoPath.isNotBlank() && File(item.localPhotoPath).exists()) {
                AsyncImage(
                    model = File(item.localPhotoPath),
                    contentDescription = "Миниатюра фото ДЗ",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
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
                    if (item.aiHelp.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "ИИ-разбор",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (item.completed) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                val dayHint = if (item.targetDayOfWeek.toInt() in 1..7) {
                    " • ${ScheduleTimeUtils.dayNameShort(item.targetDayOfWeek.toInt())}"
                } else {
                    ""
                }
                Text(
                    text = "${HomeworkSource.fromWire(item.sourceType).labelRu}$dayHint",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = onToggleCompleted,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = if (item.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (item.completed) "Выполнено" else "Отметить выполненным",
                    tint = if (item.completed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddHomeworkSheet(
    initialPhotoPath: String,
    initialSource: HomeworkSource,
    lessons: List<Lesson>,
    aiAnalysisState: AiTaskState,
    onPickCamera: () -> Unit,
    onPickGallery: () -> Unit,
    onAnalyzeWithAi: (photoPath: String, subjectHint: String, note: String) -> Unit,
    onSave: (
        subject: String,
        title: String,
        details: String,
        aiHelp: String,
        photoPath: String,
        source: HomeworkSource,
        targetDayOfWeek: Int
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val knownSubjects = remember(lessons) {
        lessons.map { it.subject }.distinct().take(8)
    }

    var subject by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var aiHelp by remember { mutableStateOf("") }
    var targetDay by remember { mutableIntStateOf(0) }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(aiAnalysisState) {
        if (aiAnalysisState is AiTaskState.Success) {
            val res = aiAnalysisState.result
            if (res.subject.isNotBlank()) subject = res.subject
            if (res.shortWidgetSummary.isNotBlank()) title = res.shortWidgetSummary
            if (res.recognizedTask.isNotBlank()) details = res.recognizedTask
            if (res.stepByStepHelp.isNotBlank()) aiHelp = res.stepByStepHelp
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Новое домашнее задание",
                style = MaterialTheme.typography.headlineSmall
            )

            if (initialPhotoPath.isNotBlank() && File(initialPhotoPath).exists()) {
                AsyncImage(
                    model = File(initialPhotoPath),
                    contentDescription = "Загруженное фото ДЗ",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(18.dp))
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPickCamera,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (initialPhotoPath.isBlank()) "Сфоткать" else "Переснять")
                }
                OutlinedButton(
                    onClick = onPickGallery,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Из галереи")
                }
            }

            Button(
                onClick = {
                    validationError = null
                    onAnalyzeWithAi(
                        initialPhotoPath,
                        subject,
                        details.ifBlank { title }
                    )
                },
                enabled = aiAnalysisState !is AiTaskState.Loading &&
                    (initialPhotoPath.isNotBlank() || details.isNotBlank() || title.isNotBlank()),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("analyze_hw_ai_button")
            ) {
                if (aiAnalysisState is AiTaskState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onTertiary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ИИ анализирует задание...")
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Распознать и разобрать с ИИ")
                }
            }

            if (aiAnalysisState is AiTaskState.Error) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = aiAnalysisState.message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (knownSubjects.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    knownSubjects.forEach { subj ->
                        SuggestionChip(
                            onClick = { subject = subj },
                            label = { Text(subj) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = subject,
                onValueChange = {
                    subject = it
                    validationError = null
                },
                label = { Text("Предмет *") },
                placeholder = { Text("Например, Алгебра") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hw_subject_input")
            )

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    validationError = null
                },
                label = { Text("Кратко для виджета *") },
                placeholder = { Text("Например, §14, №125–128") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hw_title_input")
            )

            OutlinedTextField(
                value = details,
                onValueChange = { details = it },
                label = { Text("Текст задания или заметка") },
                minLines = 2,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hw_details_input")
            )

            if (aiHelp.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Подсказка ИИ готова",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = aiHelp,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 6,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Text(
                text = "К какому дню (опционально)",
                style = MaterialTheme.typography.labelLarge
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = targetDay == 0,
                    onClick = { targetDay = 0 },
                    label = { Text("Любой") }
                )
                (1..7).forEach { day ->
                    FilterChip(
                        selected = targetDay == day,
                        onClick = { targetDay = day },
                        label = { Text(ScheduleTimeUtils.dayNameShort(day)) }
                    )
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = {
                    when {
                        subject.isBlank() -> validationError = "Укажите предмет."
                        title.isBlank() -> validationError = "Укажите краткое описание для виджета."
                        else -> onSave(
                            subject,
                            title,
                            details,
                            aiHelp,
                            initialPhotoPath,
                            initialSource,
                            targetDay
                        )
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_hw_button")
            ) {
                Text("Сохранить ДЗ")
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
