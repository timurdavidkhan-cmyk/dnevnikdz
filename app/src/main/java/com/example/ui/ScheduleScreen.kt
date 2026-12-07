package com.example.ui

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.HomeworkItem
import com.example.data.Lesson
import com.example.data.ScheduleTimeUtils
import com.example.data.UiState

@Composable
fun ScheduleScreen(
    selectedDay: Int,
    onSelectDay: (Int) -> Unit,
    lessonsState: UiState<List<Lesson>>,
    homeworksState: UiState<List<HomeworkItem>>,
    onSaveLesson: (
        lessonId: String?,
        dayOfWeek: Int,
        orderIndex: Int,
        subject: String,
        startTime: String,
        endTime: String,
        room: String,
        teacher: String,
        onSaved: () -> Unit
    ) -> Unit,
    onDeleteLesson: (String) -> Unit,
    onClearDay: (Int) -> Unit,
    onOpenDiaryImport: () -> Unit,
    onOpenSchoolWebsite: () -> Unit,
    onSeedStarterDay: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingLesson by remember { mutableStateOf<Lesson?>(null) }
    var showLessonSheet by remember { mutableStateOf(false) }

    val todayDay = remember { ScheduleTimeUtils.todayIsoDay() }
    val tomorrowDay = remember(todayDay) { (todayDay % 7) + 1 }

    val allLessons = (lessonsState as? UiState.Success)?.data ?: emptyList()
    val dayLessons = remember(allLessons, selectedDay) {
        allLessons.filter { it.dayOfWeek.toInt() == selectedDay }
    }
    val allHomeworks = (homeworksState as? UiState.Success)?.data ?: emptyList()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingLesson = null
                    showLessonSheet = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_lesson_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Добавить урок")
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
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedDay == todayDay,
                        onClick = { onSelectDay(todayDay) },
                        label = { Text("Сегодня") },
                        modifier = Modifier.testTag("day_chip_today")
                    )
                    FilterChip(
                        selected = selectedDay == tomorrowDay,
                        onClick = { onSelectDay(tomorrowDay) },
                        label = { Text("Завтра") },
                        modifier = Modifier.testTag("day_chip_tomorrow")
                    )
                    (1..7).forEach { day ->
                        val hasLessons = allLessons.any { it.dayOfWeek.toInt() == day }
                        FilterChip(
                            selected = selectedDay == day,
                            onClick = { onSelectDay(day) },
                            label = {
                                Text(
                                    text = if (hasLessons) "${ScheduleTimeUtils.dayNameShort(day)} •" else ScheduleTimeUtils.dayNameShort(day)
                                )
                            },
                            modifier = Modifier.testTag("day_chip_$day")
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp, top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Быстрая загрузка расписания",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = "Несколько фото дневника (МЭШ, Дневник.ру) или автоматический поиск на сайте школы.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                        )
                                    }
                                    Button(
                                        onClick = onOpenDiaryImport,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("open_diary_import_btn")
                                    ) {
                                        Text("Фото / ИИ")
                                    }
                                }
                                OutlinedButton(
                                    onClick = onOpenSchoolWebsite,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("schedule_open_school_site_btn")
                                ) {
                                    Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Загрузить с сайта школы и найти учителей")
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = ScheduleTimeUtils.dayNameFull(selectedDay),
                                style = MaterialTheme.typography.headlineSmall
                            )
                            if (dayLessons.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = { onClearDay(selectedDay) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("clear_day_schedule_btn")
                                ) {
                                    Text("Очистить день", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    if (dayLessons.isEmpty()) {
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
                                        painter = painterResource(id = R.drawable.img_study_hero_1796572180283),
                                        contentDescription = "Иллюстрация расписания",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(140.dp)
                                            .clip(RoundedCornerShape(16.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = "Уроки на ${ScheduleTimeUtils.dayNameFull(selectedDay).lowercase()} ещё не добавлены",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Загрузите скрин электронного дневника, вставьте текст или добавьте уроки вручную.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = onOpenDiaryImport,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Скрин дневника")
                                        }
                                        OutlinedButton(
                                            onClick = { onSeedStarterDay(selectedDay) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("seed_schedule_button")
                                        ) {
                                            Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Пример дня")
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        items(dayLessons, key = { it.id }) { lesson ->
                            val hwCount = allHomeworks.count {
                                !it.completed && it.subject.equals(lesson.subject, ignoreCase = true)
                            }
                            ScheduleLessonCard(
                                lesson = lesson,
                                activeHomeworkCount = hwCount,
                                onEdit = {
                                    editingLesson = lesson
                                    showLessonSheet = true
                                },
                                onDelete = { onDeleteLesson(lesson.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showLessonSheet) {
        LessonEditorSheet(
            initialDay = selectedDay,
            nextOrderIndex = (dayLessons.maxOfOrNull { it.orderIndex.toInt() } ?: 0) + 1,
            existingLesson = editingLesson,
            onDismiss = { showLessonSheet = false },
            onSave = { day, order, subject, start, end, room, teacher ->
                onSaveLesson(
                    editingLesson?.id,
                    day,
                    order,
                    subject,
                    start,
                    end,
                    room,
                    teacher
                ) {
                    showLessonSheet = false
                }
            }
        )
    }
}

@Composable
private fun ScheduleLessonCard(
    lesson: Lesson,
    activeHomeworkCount: Int,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = lesson.orderIndex.toString(),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lesson.subject,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val roomPart = if (lesson.room.isNotBlank()) " • ${lesson.room}" else ""
                val teacherPart = if (lesson.teacher.isNotBlank()) " • ${lesson.teacher}" else ""
                Text(
                    text = "${lesson.startTime} – ${lesson.endTime}$roomPart$teacherPart",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (activeHomeworkCount > 0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "Активное ДЗ: $activeHomeworkCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = onEdit,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = "Редактировать урок")
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Удалить урок",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LessonEditorSheet(
    initialDay: Int,
    nextOrderIndex: Int,
    existingLesson: Lesson?,
    onDismiss: () -> Unit,
    onSave: (day: Int, order: Int, subject: String, start: String, end: String, room: String, teacher: String) -> Unit
) {
    val presets = listOf(
        "08:30" to "09:15",
        "09:25" to "10:10",
        "10:30" to "11:15",
        "11:25" to "12:10",
        "12:20" to "13:05",
        "13:15" to "14:00"
    )
    val defaultSlot = presets.getOrElse((nextOrderIndex - 1).coerceIn(0, presets.lastIndex)) { "09:00" to "09:45" }

    var day by remember { mutableIntStateOf(existingLesson?.dayOfWeek?.toInt() ?: initialDay) }
    var orderText by remember { mutableStateOf((existingLesson?.orderIndex?.toInt() ?: nextOrderIndex.coerceIn(1, 15)).toString()) }
    var subject by remember { mutableStateOf(existingLesson?.subject ?: "") }
    var startTime by remember { mutableStateOf(existingLesson?.startTime ?: defaultSlot.first) }
    var endTime by remember { mutableStateOf(existingLesson?.endTime ?: defaultSlot.second) }
    var room by remember { mutableStateOf(existingLesson?.room ?: "") }
    var teacher by remember { mutableStateOf(existingLesson?.teacher ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existingLesson == null) "Новый урок" else "Редактировать урок",
                style = MaterialTheme.typography.headlineSmall
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (1..7).forEach { d ->
                    FilterChip(
                        selected = day == d,
                        onClick = { day = d },
                        label = { Text(ScheduleTimeUtils.dayNameShort(d)) }
                    )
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
                    .testTag("lesson_subject_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "Алгебра", "Геометрия", "Русский язык", "Литература",
                    "Физика", "Химия", "Биология", "История", "Английский язык", "Информатика"
                ).forEach { quickSubj ->
                    SuggestionChip(
                        onClick = {
                            subject = quickSubj
                            validationError = null
                        },
                        label = { Text(quickSubj) }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presets.forEachIndexed { idx, slot ->
                    SuggestionChip(
                        onClick = {
                            orderText = (idx + 1).toString()
                            startTime = slot.first
                            endTime = slot.second
                            validationError = null
                        },
                        label = { Text("${idx + 1}: ${slot.first}") }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = orderText,
                    onValueChange = { orderText = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text("№") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.width(72.dp)
                )
                OutlinedTextField(
                    value = startTime,
                    onValueChange = { startTime = it.take(5) },
                    label = { Text("Начало") },
                    placeholder = { Text("09:00") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = endTime,
                    onValueChange = { endTime = it.take(5) },
                    label = { Text("Конец") },
                    placeholder = { Text("09:45") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it.take(40) },
                    label = { Text("Кабинет") },
                    placeholder = { Text("каб. 204") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = teacher,
                    onValueChange = { teacher = it.take(80) },
                    label = { Text("Преподаватель") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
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
                    val order = orderText.toIntOrNull() ?: 1
                    val sMin = ScheduleTimeUtils.parseMinutes(startTime)
                    val eMin = ScheduleTimeUtils.parseMinutes(endTime)
                    when {
                        subject.isBlank() -> validationError = "Введите название предмета."
                        order !in 1..15 -> validationError = "Номер урока должен быть от 1 до 15."
                        sMin == null || eMin == null -> validationError = "Формат времени: ЧЧ:ММ (например 09:00)."
                        eMin <= sMin -> validationError = "Время окончания должно быть позже начала."
                        else -> onSave(day, order, subject, startTime, endTime, room, teacher)
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_lesson_button")
            ) {
                Text("Сохранить урок")
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
