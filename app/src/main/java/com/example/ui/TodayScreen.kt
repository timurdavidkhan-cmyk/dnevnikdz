package com.example.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.border
import com.example.data.AvatarFrameCatalog
import com.example.data.CommutePlan
import com.example.data.HomeworkItem
import com.example.data.HomeworkSource
import com.example.data.Lesson
import com.example.data.LiveStudyStatus
import com.example.data.StickerCatalog
import com.example.data.TamagotchiState
import com.example.data.TitleCatalog
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.widget.StudyWidgetProvider

@Composable
fun TodayScreen(
    liveStatus: LiveStudyStatus,
    userProfile: UserProfile?,
    tamagotchiState: TamagotchiState? = null,
    lessonsState: UiState<List<Lesson>>,
    homeworksState: UiState<List<HomeworkItem>>,
    commutePlan: CommutePlan?,
    onTakePhotoClick: () -> Unit,
    onPickGalleryClick: () -> Unit,
    onManualHomeworkClick: () -> Unit,
    onOpenDiaryImport: () -> Unit,
    onOpenCommuteTab: () -> Unit,
    onOpenScheduleTab: () -> Unit,
    onOpenLibraryShortcut: () -> Unit,
    onOpenSchoolSiteShortcut: () -> Unit,
    onOpenStickersShortcut: () -> Unit,
    onOpenPetShortcut: () -> Unit = {},
    onOpenHomeworkDetail: (HomeworkItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showWidgetGuideDialog by remember { mutableStateOf(false) }

    val allLessons = (lessonsState as? UiState.Success)?.data ?: emptyList()
    val todayLessons = remember(allLessons, liveStatus.dayOfWeek) {
        allLessons.filter { it.dayOfWeek.toInt() == liveStatus.dayOfWeek }
    }
    val allHomeworks = (homeworksState as? UiState.Success)?.data ?: emptyList()

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (userProfile != null && userProfile.displayName.isNotBlank()) {
                item {
                    val badge = StickerCatalog.byId(userProfile.favoriteStickerId)
                    val titleDef = TitleCatalog.byTitle(userProfile.equippedTitle)
                    val frameDef = AvatarFrameCatalog.byId(userProfile.avatarFrameId)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenStickersShortcut)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .border(
                                            width = if (frameDef.id == "none") 1.dp else 2.5.dp,
                                            color = frameDef.borderColor,
                                            shape = CircleShape
                                        )
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(badge.emoji, style = MaterialTheme.typography.titleMedium)
                                    }
                                }
                                Column {
                                    Text(
                                        text = userProfile.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${titleDef.badge} ${titleDef.title}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val meta = listOf(userProfile.className, userProfile.institution)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" • ")
                                    if (meta.isNotBlank()) {
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "${userProfile.points} ⭐",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                LiveChalkboardHeroCard(
                    status = liveStatus,
                    onHomeworkClick = { hw -> onOpenHomeworkDetail(hw) }
                )
            }

            item {
                QuickHomeworkCaptureRow(
                    onTakePhotoClick = onTakePhotoClick,
                    onPickGalleryClick = onPickGalleryClick,
                    onManualClick = onManualHomeworkClick,
                    onDiaryImportClick = onOpenDiaryImport
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenLibraryShortcut,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Шпаргалки", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onOpenSchoolSiteShortcut,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Сайт школы", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            if (tamagotchiState != null) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenPetShortcut)
                            .testTag("today_pet_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(tamagotchiState.currentEmoji, style = MaterialTheme.typography.headlineSmall)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${tamagotchiState.petName} • Уровень ${tamagotchiState.level}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${tamagotchiState.moodLabel} • Сытость ${tamagotchiState.hunger}% • Бодрость ${tamagotchiState.energy}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "Питомец →",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item {
                CommuteQuickCard(
                    plan = commutePlan,
                    onClick = onOpenCommuteTab
                )
            }

            item {
                WidgetPreviewCard(
                    status = liveStatus,
                    onPinWidgetClick = {
                        val requested = StudyWidgetProvider.requestPinWidget(context)
                        if (!requested) {
                            showWidgetGuideDialog = true
                        }
                    },
                    onShowGuideClick = { showWidgetGuideDialog = true }
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Уроки сегодня (${liveStatus.dayLabel})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(onClick = onOpenScheduleTab) {
                        Text("Всё расписание")
                    }
                }
            }

            if (lessonsState is UiState.Error) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = lessonsState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else if (todayLessons.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "На ${liveStatus.dayLabel.lowercase()} уроков пока нет",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Добавьте уроки в расписание — они сразу появятся на главном экране и в виджете.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            FilledTonalButton(
                                onClick = onOpenScheduleTab,
                                modifier = Modifier.testTag("today_add_schedule_btn")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Настроить расписание")
                            }
                        }
                    }
                }
            } else {
                items(todayLessons, key = { it.id }) { lesson ->
                    val isCurrent = liveStatus.currentLesson?.id == lesson.id
                    val isNext = liveStatus.nextLesson?.id == lesson.id
                    val pendingHw = allHomeworks.firstOrNull {
                        !it.completed && it.subject.equals(lesson.subject, ignoreCase = true)
                    }
                    TodayLessonRow(
                        lesson = lesson,
                        isCurrent = isCurrent,
                        isNext = isNext,
                        pendingHomework = pendingHw,
                        onHomeworkClick = { hw -> onOpenHomeworkDetail(hw) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showWidgetGuideDialog) {
        AlertDialog(
            onDismissRequest = { showWidgetGuideDialog = false },
            title = { Text("Как добавить виджет") },
            text = {
                Text(
                    "1. Удерживайте палец на свободном месте рабочего стола.\n" +
                        "2. Нажмите «Виджеты».\n" +
                        "3. Найдите «Доска ДЗ» (Уроки и ДЗ) и перетащите на экран.\n\n" +
                        "Виджет автоматически показывает текущий урок, следующий урок и загруженное ДЗ."
                )
            },
            confirmButton = {
                TextButton(onClick = { showWidgetGuideDialog = false }) {
                    Text("Понятно")
                }
            }
        )
    }
}

@Composable
private fun LiveChalkboardHeroCard(
    status: LiveStudyStatus,
    onHomeworkClick: (HomeworkItem) -> Unit
) {
    val chalkboardBrush = Brush.linearGradient(
        colors = listOf(Color(0xFF1E3A34), Color(0xFF132622))
    )
    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .clip(RoundedCornerShape(26.dp))
            .background(chalkboardBrush)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = status.dayLabel.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFA7D3C5)
                )
                Surface(
                    color = if (status.isLessonActive) Color(0xFFD97706) else Color(0xFF2B5248),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = status.statusBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (status.currentLesson != null) {
                val cur = status.currentLesson
                Text(
                    text = cur.subject,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                val roomText = if (cur.room.isNotBlank()) " • ${cur.room}" else ""
                val leftText = status.minutesRemaining?.let { " • осталось $it мин" } ?: ""
                Text(
                    text = "${cur.startTime}–${cur.endTime}$roomText$leftText",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFCDE8DF)
                )
                Spacer(modifier = Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { status.lessonProgress },
                    color = Color(0xFFFBBF24),
                    trackColor = Color(0xFF2D5349),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            } else {
                Text(
                    text = if (status.nextLesson != null && status.nextLessonDayLabel == "сегодня") {
                        "Сейчас перемена"
                    } else {
                        "Свободное время"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = status.minutesUntilNext?.let {
                        "До следующего урока $it мин"
                    } ?: "Время разобрать домашние задания с ИИ",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFCDE8DF)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            val nextText = if (status.nextLesson != null) {
                val nxt = status.nextLesson
                val dayHint = if (status.nextLessonDayLabel != null && status.nextLessonDayLabel != "сегодня") {
                    " (${status.nextLessonDayLabel})"
                } else {
                    ""
                }
                "Следующий: ${nxt.subject} в ${nxt.startTime}$dayHint"
            } else {
                "Следующий урок пока не добавлен"
            }
            Text(
                text = nextText,
                style = MaterialTheme.typography.titleSmall,
                color = Color(0xFFFDE68A)
            )

            if (status.highlightedHomework != null) {
                val hw = status.highlightedHomework
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    color = Color(0xFF284B43),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onHomeworkClick(hw) }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ДЗ • ${hw.subject}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFA7D3C5)
                            )
                            Text(
                                text = hw.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickHomeworkCaptureRow(
    onTakePhotoClick: () -> Unit,
    onPickGalleryClick: () -> Unit,
    onManualClick: () -> Unit,
    onDiaryImportClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Быстро загрузить ДЗ и уроки",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onTakePhotoClick,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("capture_camera_button")
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Сфоткать доску", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            FilledTonalButton(
                onClick = onPickGalleryClick,
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("capture_gallery_button")
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Из галереи", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onManualClick,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("capture_manual_button")
            ) {
                Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("ДЗ текстом / ИИ", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = onDiaryImportClick,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("today_diary_import_button")
            ) {
                Icon(Icons.Rounded.EventNote, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Скрин дневника", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun CommuteQuickCard(
    plan: CommutePlan?,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("today_commute_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.secondary,
                shape = CircleShape,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (plan != null) Icons.Rounded.Alarm else Icons.Rounded.DirectionsBus,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (plan != null) {
                        "Выход в ${plan.leaveHomeTime} • Будильник ${plan.wakeUpTime}"
                    } else {
                        "Дорога в школу и будильник"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = if (plan != null) {
                        "Уроки в ${plan.lessonStartTime} (${plan.lessonDayHint}) • в пути ~${plan.totalCommuteMin} мин"
                    } else {
                        "Укажите школу, транспорт (трамвай/маршрутка) и время — рассчитаем маршрут и будильник"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "Маршрут →",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun WidgetPreviewCard(
    status: LiveStudyStatus,
    onPinWidgetClick: () -> Unit,
    onShowGuideClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Widgets,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Виджет на рабочий стол",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onShowGuideClick) {
                    Text("Инструкция")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Live miniature matching widget_study_board.xml
            Surface(
                color = Color(0xFF1E3A34),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Доска ДЗ • ${status.dayLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFB8DCD1)
                        )
                        Surface(
                            color = Color(0xFFD97706),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = status.statusBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = status.currentLesson?.subject ?: if (status.nextLesson != null) "Перемена" else "Уроков нет",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = status.nextLesson?.let { "Дальше: ${it.subject} в ${it.startTime}" }
                            ?: "Следующий урок не запланирован",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFFDE68A)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = Color(0xFF27473F),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val hw = status.highlightedHomework
                        val text = if (hw != null) {
                            val icon = if (HomeworkSource.fromWire(hw.sourceType) != HomeworkSource.MANUAL) "📷 " else "📝 "
                            "${icon}ДЗ (${hw.subject}): ${hw.title}"
                        } else {
                            "ДЗ не загружено"
                        }
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFF4FAF7),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onPinWidgetClick,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pin_widget_button")
            ) {
                Icon(Icons.Rounded.Widgets, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Добавить виджет на экран")
            }
        }
    }
}

@Composable
private fun TodayLessonRow(
    lesson: Lesson,
    isCurrent: Boolean,
    isNext: Boolean,
    pendingHomework: HomeworkItem?,
    onHomeworkClick: (HomeworkItem) -> Unit
) {
    val containerColor = when {
        isCurrent -> MaterialTheme.colorScheme.primaryContainer
        isNext -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerLowest
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = CircleShape,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = lesson.orderIndex.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isCurrent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = lesson.subject,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isCurrent) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "Сейчас",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        } else if (isNext) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiary,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "Следующий",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    val roomPart = if (lesson.room.isNotBlank()) " • ${lesson.room}" else ""
                    Text(
                        text = "${lesson.startTime} – ${lesson.endTime}$roomPart",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (pendingHomework != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onHomeworkClick(pendingHomework) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "ДЗ: ${pendingHomework.title}",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "ИИ →",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
