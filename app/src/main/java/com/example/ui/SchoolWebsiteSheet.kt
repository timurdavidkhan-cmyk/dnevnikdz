package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DiaryLessonDraft
import com.example.data.ScheduleTimeUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchoolWebsiteSheet(
    initialInstitution: String,
    initialWebsiteUrl: String,
    studentClassName: String,
    initialDay: Int,
    schoolWebsiteState: SchoolWebsiteState,
    onSearchSchoolWebsites: (String) -> Unit,
    onLoadWebsite: (url: String, classFilter: String) -> Unit,
    onParseManualText: (pastedText: String, sourceUrl: String, classFilter: String) -> Unit,
    onApplyLessons: (drafts: List<DiaryLessonDraft>, fallbackDay: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var schoolQuery by remember(initialInstitution) { mutableStateOf(initialInstitution) }
    var websiteUrl by remember(initialWebsiteUrl) { mutableStateOf(initialWebsiteUrl) }
    var classFilter by remember(studentClassName) { mutableStateOf(studentClassName) }
    var showPasteFallback by remember { mutableStateOf(false) }
    var manualSiteText by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Сайт школы и учителя", style = MaterialTheme.typography.headlineSmall)
            }
            Text(
                text = "Найдите сайт школы или вставьте ссылку — ИИ найдёт раздел расписания, учителей и выберет уроки вашего класса.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = classFilter,
                onValueChange = { classFilter = it.take(30) },
                label = { Text("Ваш класс для выборки расписания") },
                placeholder = { Text("Берётся из профиля") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = schoolQuery,
                onValueChange = { schoolQuery = it.take(120) },
                label = { Text("Название школы и город для поиска сайта") },
                placeholder = { Text("Например, Гимназия 12 Новосибирск") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("school_site_search_input")
            )

            OutlinedButton(
                onClick = { onSearchSchoolWebsites(schoolQuery) },
                enabled = schoolQuery.isNotBlank() &&
                    schoolWebsiteState !is SchoolWebsiteState.Searching &&
                    schoolWebsiteState !is SchoolWebsiteState.Loading,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Найти сайт школы автоматически")
            }

            OutlinedTextField(
                value = websiteUrl,
                onValueChange = { websiteUrl = it.take(300) },
                label = { Text("Адрес сайта школы (URL)") },
                placeholder = { Text("https://school.edu.ru") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("school_site_url_input")
            )

            Button(
                onClick = { onLoadWebsite(websiteUrl, classFilter) },
                enabled = websiteUrl.isNotBlank() &&
                    schoolWebsiteState !is SchoolWebsiteState.Loading &&
                    schoolWebsiteState !is SchoolWebsiteState.Searching,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("school_site_load_btn")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Считать сайт и найти учителей")
            }

            OutlinedButton(
                onClick = { showPasteFallback = !showPasteFallback },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (showPasteFallback) "Скрыть ручную вставку текста" else "Сайт не открывается? Вставить текст со страницы")
            }

            if (showPasteFallback) {
                OutlinedTextField(
                    value = manualSiteText,
                    onValueChange = { manualSiteText = it.take(12000) },
                    label = { Text("Скопированный текст со страницы сайта / расписания") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                FilledTonalButton(
                    onClick = { onParseManualText(manualSiteText, websiteUrl, classFilter) },
                    enabled = manualSiteText.isNotBlank() && schoolWebsiteState !is SchoolWebsiteState.Loading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Распознать вставленный текст ИИ")
                }
            }

            when (schoolWebsiteState) {
                SchoolWebsiteState.Idle -> Unit
                SchoolWebsiteState.Searching -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp))
                        Text("Ищем официальный сайт школы…")
                    }
                }
                SchoolWebsiteState.Loading -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp))
                        Text("Читаем страницы школы, расписание и список преподавателей…")
                    }
                }
                is SchoolWebsiteState.Candidates -> {
                    Text("Найденные сайты:", style = MaterialTheme.typography.titleSmall)
                    schoolWebsiteState.items.forEach { candidate ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    websiteUrl = candidate.websiteUrl
                                    onLoadWebsite(candidate.websiteUrl, classFilter)
                                }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(candidate.name, style = MaterialTheme.typography.titleSmall)
                                Text(candidate.websiteUrl, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text(candidate.addressHint, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                is SchoolWebsiteState.Error -> {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = schoolWebsiteState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                is SchoolWebsiteState.Success -> {
                    val result = schoolWebsiteState.result
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(result.schoolTitle, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text(
                                text = "Найдено учителей: ${result.teachers.size} • Уроков: ${result.lessons.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    if (result.teachers.isNotEmpty()) {
                        Text("Преподаватели по предметам:", style = MaterialTheme.typography.titleSmall)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 200.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            result.teachers.forEach { t ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(t.teacherName, style = MaterialTheme.typography.titleSmall)
                                            val room = if (t.room.isNotBlank()) " • ${t.room}" else ""
                                            Text("${t.subject}$room", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (result.lessons.isNotEmpty()) {
                        Text("Уроки с сайта:", style = MaterialTheme.typography.titleSmall)
                        result.lessons.take(8).forEach { lesson ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val dayLabel = if (lesson.dayOfWeek in 1..7) "${ScheduleTimeUtils.dayNameShort(lesson.dayOfWeek)} • " else ""
                                val teacherPart = if (lesson.teacher.isNotBlank()) " • ${lesson.teacher}" else ""
                                Text(
                                    text = "$dayLabel${lesson.orderIndex}. ${lesson.subject} (${lesson.startTime}–${lesson.endTime})$teacherPart",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        FilledTonalButton(
                            onClick = { onApplyLessons(result.lessons, initialDay) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("apply_school_site_lessons_btn")
                        ) {
                            Text("Загрузить уроки в расписание (${result.lessons.size})")
                        }
                    } else if (result.teachers.isNotEmpty()) {
                        Text(
                            text = "На открытых страницах найден список учителей, но сетка расписания по дням не опубликована. Попробуйте указать прямую ссылку на страницу расписания.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
