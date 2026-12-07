package com.example.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DiaryLessonDraft
import com.example.data.HomeworkSource
import com.example.data.ScheduleTimeUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryImportSheet(
    initialDay: Int,
    studentClassName: String,
    photoPaths: List<String>,
    initialSource: HomeworkSource,
    diaryImportState: DiaryImportState,
    onPickGalleryMultiple: () -> Unit,
    onPickCamera: () -> Unit,
    onRemovePhoto: (String) -> Unit,
    onParseAi: (photoPaths: List<String>, rawText: String, targetDayHint: Int, classFilter: String) -> Unit,
    onParseQuickText: (rawText: String, targetDayHint: Int) -> Unit,
    onApplySchedule: (
        dayOfWeek: Int,
        drafts: List<DiaryLessonDraft>,
        replaceExisting: Boolean,
        importHomeworks: Boolean,
        source: HomeworkSource
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val todayDay = remember { ScheduleTimeUtils.todayIsoDay() }
    val tomorrowDay = remember(todayDay) { (todayDay % 7) + 1 }

    var selectedDay by remember(initialDay) { mutableIntStateOf(initialDay) }
    var classFilter by remember(studentClassName) { mutableStateOf(studentClassName) }
    var rawText by remember { mutableStateOf("") }
    var editableDrafts by remember { mutableStateOf<List<DiaryLessonDraft>>(emptyList()) }
    var replaceExisting by remember { mutableStateOf(true) }
    var importHomeworks by remember { mutableStateOf(true) }

    LaunchedEffect(diaryImportState) {
        if (diaryImportState is DiaryImportState.Preview) {
            editableDrafts = diaryImportState.drafts
            if (diaryImportState.detectedDayOfWeek in 1..7) {
                selectedDay = diaryImportState.detectedDayOfWeek
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Загрузка расписания",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Выберите фото (до 5 шт.) или скрины школьного расписания. Если в таблице вся школа, ИИ автоматически выберет только ваш класс.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = classFilter,
                onValueChange = { classFilter = it.take(30) },
                label = { Text("Фильтр класса (подставлен из профиля)") },
                placeholder = { Text("Например, ваш класс из анкеты") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("diary_class_filter_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedDay == todayDay,
                    onClick = { selectedDay = todayDay },
                    label = { Text("Сегодня (${ScheduleTimeUtils.dayNameShort(todayDay)})") },
                    modifier = Modifier.testTag("diary_day_today")
                )
                FilterChip(
                    selected = selectedDay == tomorrowDay,
                    onClick = { selectedDay = tomorrowDay },
                    label = { Text("Завтра (${ScheduleTimeUtils.dayNameShort(tomorrowDay)})") },
                    modifier = Modifier.testTag("diary_day_tomorrow")
                )
                (1..7).filter { it != todayDay && it != tomorrowDay }.forEach { d ->
                    FilterChip(
                        selected = selectedDay == d,
                        onClick = { selectedDay = d },
                        label = { Text(ScheduleTimeUtils.dayNameShort(d)) }
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (photoPaths.isNotEmpty()) {
                        Text(
                            text = "Добавлено фото: ${photoPaths.size} из 5",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(photoPaths, key = { it }) { path ->
                                val bmp = remember(path) { BitmapFactory.decodeFile(path) }
                                Box(modifier = Modifier.size(110.dp)) {
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = "Фото расписания",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(110.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                        )
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(28.dp)
                                    ) {
                                        IconButton(
                                            onClick = { onRemovePhoto(path) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = "Убрать фото",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onPickGalleryMultiple,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("diary_pick_gallery_btn")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (photoPaths.isNotEmpty()) "+ Фото (до 5)" else "Несколько фото", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onPickCamera,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("diary_pick_camera_btn")
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Камера", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = rawText,
                onValueChange = { rawText = it.take(3000) },
                label = { Text("Или вставьте текст расписания") },
                placeholder = { Text("1. Алгебра 08:30\n2. Физика 09:25 каб. 312\n3. Русский язык") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("diary_raw_text_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onParseAi(photoPaths, rawText, selectedDay, classFilter) },
                    enabled = (photoPaths.isNotEmpty() || rawText.isNotBlank()) && diaryImportState !is DiaryImportState.Loading,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("diary_parse_ai_btn")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Распознать ИИ", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                if (rawText.isNotBlank()) {
                    OutlinedButton(
                        onClick = { onParseQuickText(rawText, selectedDay) },
                        enabled = diaryImportState !is DiaryImportState.Loading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("diary_quick_parse_btn")
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Быстро", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            when (diaryImportState) {
                DiaryImportState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Text(
                            text = "Читаем фото дневника, время уроков и учителей…",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                is DiaryImportState.Error -> {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = diaryImportState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                is DiaryImportState.Preview -> {
                    if (editableDrafts.isNotEmpty()) {
                        Text(
                            text = "Распознано уроков: ${editableDrafts.size}",
                            style = MaterialTheme.typography.titleMedium
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            editableDrafts.forEachIndexed { index, draft ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = CircleShape,
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = draft.orderIndex.toString(),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            val dayTag = if (draft.dayOfWeek in 1..7) "${ScheduleTimeUtils.dayNameShort(draft.dayOfWeek)} • " else ""
                                            Text(
                                                text = "$dayTag${draft.subject}",
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val roomPart = if (draft.room.isNotBlank()) " • ${draft.room}" else ""
                                            val teacherPart = if (draft.teacher.isNotBlank()) " • ${draft.teacher}" else ""
                                            Text(
                                                text = "${draft.startTime}–${draft.endTime}$roomPart$teacherPart",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (draft.homeworkSummary.isNotBlank()) {
                                                Text(
                                                    text = "ДЗ: ${draft.homeworkSummary}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.tertiary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                editableDrafts = editableDrafts.filterIndexed { i, _ -> i != index }
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Убрать урок")
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Заменить уроки выбранных дней", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "Старые уроки заменятся новыми с фото",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = replaceExisting,
                                onCheckedChange = { replaceExisting = it }
                            )
                        }

                        if (editableDrafts.any { it.homeworkSummary.isNotBlank() }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Сохранить найденные ДЗ",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = importHomeworks,
                                    onCheckedChange = { importHomeworks = it }
                                )
                            }
                        }

                        Button(
                            onClick = {
                                onApplySchedule(
                                    selectedDay,
                                    editableDrafts,
                                    replaceExisting,
                                    importHomeworks,
                                    initialSource
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("save_diary_schedule_btn")
                        ) {
                            Text("Сохранить расписание (${editableDrafts.size} ур.)")
                        }
                    }
                }
                DiaryImportState.Idle -> Unit
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}
