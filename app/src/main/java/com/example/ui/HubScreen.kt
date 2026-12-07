package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AvatarFrameCatalog
import com.example.data.StickerCatalog
import com.example.data.TamagotchiState
import com.example.data.ThemeCatalog
import com.example.data.TitleCatalog
import com.example.data.UserProfile
import com.example.notifications.NotificationSettings
import com.example.notifications.StudyNotificationHelper
import java.util.Locale

enum class HubSubDestination {
    NONE,
    LIBRARY,
    GAMES,
    STICKERS,
    LEADERBOARD,
    SUPPORT,
    PET_SHOP,
    QUESTS,
    SHOP
}

@Composable
fun HubScreen(
    profile: UserProfile?,
    fallbackName: String,
    tamagotchiState: TamagotchiState,
    readyQuestsCount: Int,
    focusSecondsRemaining: Int,
    focusTotalSeconds: Int,
    focusRunning: Boolean,
    isAdminUnlocked: Boolean,
    notificationSettings: NotificationSettings,
    onUpdateNotifications: (NotificationSettings) -> Unit,
    onTestLessonNotification: () -> Unit,
    onTestPetNotification: () -> Unit,
    onStartFocus: (minutes: Int) -> Unit,
    onStopFocus: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenSchoolWebsite: () -> Unit,
    onNavigateSub: (HubSubDestination) -> Unit,
    onOpenAdminWindow: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sticker = StickerCatalog.byId(profile?.favoriteStickerId ?: "starter")
    val equippedTitle = TitleCatalog.byTitle(profile?.equippedTitle ?: "Новичок")
    val avatarFrame = AvatarFrameCatalog.byId(profile?.avatarFrameId ?: "none")
    val activeTheme = ThemeCatalog.byId(profile?.activeThemeId ?: "chalkboard")

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onUpdateNotifications(notificationSettings.copy(focusOnLessonEnabled = true))
            onTestLessonNotification()
        } else {
            onShowMessage("Разрешение на уведомления не выдано — напоминания отключены")
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box {
                        Image(
                            painter = painterResource(id = R.drawable.img_school_hub_banner_1796614978545),
                            contentDescription = "Школьный центр Доска ДЗ",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                        )
                        Surface(
                            color = Color(0xFF132622).copy(alpha = 0.78f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "Школьный хаб: питомец, магазин и игры",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Profile summary card with equipped Title & Avatar Frame
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val borderWidth = if (avatarFrame.id == "none") 1.dp else 3.dp
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(56.dp)
                                .border(borderWidth, avatarFrame.borderColor, CircleShape)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(sticker.emoji, fontSize = 28.sp)
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile?.displayName?.ifBlank { fallbackName } ?: fallbackName,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
                            ) {
                                Text(
                                    text = "${equippedTitle.badge} ${equippedTitle.title}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            val sub = listOf(
                                profile?.className.orEmpty(),
                                profile?.institution.orEmpty()
                            ).filter { it.isNotBlank() }.joinToString(" • ")
                            Text(
                                text = sub.ifBlank { "Заполните класс и школу" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${profile?.points ?: 0} ⭐ • ${profile?.unlockedStickers?.size ?: 1} стикеров",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        IconButton(
                            onClick = onEditProfile,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("hub_edit_profile_btn")
                        ) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "Редактировать профиль",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            // Tamagotchi & Quests & Shop row
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HubTileCard(
                        icon = Icons.Rounded.Pets,
                        title = "Тамагочи",
                        subtitle = "${tamagotchiState.currentEmoji} ${tamagotchiState.petName} • Ур.${tamagotchiState.level}",
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        onClick = { onNavigateSub(HubSubDestination.PET_SHOP) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hub_open_tamagotchi")
                    )
                    HubTileCard(
                        icon = Icons.Rounded.TaskAlt,
                        title = "Задания",
                        subtitle = if (readyQuestsCount > 0) "Готово к зачёту: $readyQuestsCount 🎁" else "Редкие баллы за цели",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        onClick = { onNavigateSub(HubSubDestination.QUESTS) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hub_open_quests")
                    )
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HubTileCard(
                        icon = Icons.Rounded.Storefront,
                        title = "Магазин и Темы",
                        subtitle = activeTheme.name,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        onClick = { onNavigateSub(HubSubDestination.SHOP) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hub_open_shop")
                    )
                    HubTileCard(
                        icon = Icons.Rounded.SportsEsports,
                        title = "Игры переменки",
                        subtitle = "Шахматы, Шашки, Змейка",
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        onClick = { onNavigateSub(HubSubDestination.GAMES) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hub_open_games")
                    )
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HubTileCard(
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        title = "Шпаргалки и Учебники",
                        subtitle = "Формулы + свои PDF",
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        onClick = { onNavigateSub(HubSubDestination.LIBRARY) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hub_open_library")
                    )
                    HubTileCard(
                        icon = Icons.Rounded.Language,
                        title = "Сайт школы",
                        subtitle = "Учителя и расписание",
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        onClick = onOpenSchoolWebsite,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hub_open_school_site")
                    )
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HubTileCard(
                        icon = Icons.Rounded.Style,
                        title = "Доска стикеров",
                        subtitle = "Твои значки и награды",
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        onClick = { onNavigateSub(HubSubDestination.STICKERS) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hub_open_stickers")
                    )
                    HubTileCard(
                        icon = Icons.Rounded.EmojiEvents,
                        title = "Лидерборд",
                        subtitle = "Рейтинг учеников",
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        onClick = { onNavigateSub(HubSubDestination.LEADERBOARD) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hub_open_leaderboard")
                    )
                }
            }

            item {
                HubTileCard(
                    icon = Icons.Rounded.SupportAgent,
                    title = "Поддержка и обратная связь",
                    subtitle = "Написать команде или на почту",
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    onClick = { onNavigateSub(HubSubDestination.SUPPORT) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hub_open_support")
                )
            }

            // Focus Timer card (Pomodoro linked to daily quest)
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ),
                    shape = RoundedCornerShape(20.dp),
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
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Фокус-таймер для ДЗ", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Заверши сессию без отвлечений — засчитается задание на +25 ⭐",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (focusRunning) {
                            val mins = focusSecondsRemaining / 60
                            val secs = focusSecondsRemaining % 60
                            val formatted = String.format(Locale.ROOT, "%02d:%02d", mins, secs)
                            val progress = if (focusTotalSeconds > 0) {
                                1f - (focusSecondsRemaining.toFloat() / focusTotalSeconds.toFloat())
                            } else 0f

                            Text(
                                text = "Осталось: $formatted",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            LinearProgressIndicator(
                                progress = { progress.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                            OutlinedButton(
                                onClick = onStopFocus,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("stop_focus_timer_btn")
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Остановить таймер")
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onStartFocus(15) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("start_focus_15_btn")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("15 мин")
                                }
                                FilledTonalButton(
                                    onClick = { onStartFocus(25) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("start_focus_25_btn")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("25 мин")
                                }
                            }
                        }
                    }
                }
            }

            // Notifications card (Lesson focus + Evening HW + Tamagotchi)
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Умные уведомления", style = MaterialTheme.typography.titleMedium)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Фокус во время урока 😉", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "Напомнит «Занимайся уроком, а не в телефоне сиди», если уйти в игры или свернуть приложение",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = notificationSettings.focusOnLessonEnabled,
                                onCheckedChange = { checked ->
                                    if (checked && !StudyNotificationHelper.hasNotificationPermission(context) &&
                                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onUpdateNotifications(notificationSettings.copy(focusOnLessonEnabled = checked))
                                    }
                                }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Уведомления Тамагочи 🐾", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "Предупредит, если питомец проголодался, устал или соскучился",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = notificationSettings.tamagotchiAlertsEnabled,
                                onCheckedChange = { checked ->
                                    if (checked && !StudyNotificationHelper.hasNotificationPermission(context) &&
                                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onUpdateNotifications(notificationSettings.copy(tamagotchiAlertsEnabled = checked))
                                    }
                                }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Вечернее напоминание о ДЗ", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "В 18:30 напомнит проверить уроки и будильник на завтра",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = notificationSettings.eveningHomeworkReminder,
                                onCheckedChange = { checked ->
                                    if (checked && !StudyNotificationHelper.hasNotificationPermission(context) &&
                                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onUpdateNotifications(notificationSettings.copy(eveningHomeworkReminder = checked))
                                    }
                                }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (!StudyNotificationHelper.hasNotificationPermission(context) &&
                                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onTestLessonNotification()
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("test_focus_notification_btn")
                            ) {
                                Text("Тест урока", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    if (!StudyNotificationHelper.hasNotificationPermission(context) &&
                                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onTestPetNotification()
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("test_pet_notification_btn")
                            ) {
                                Text("Тест питомца", maxLines = 1)
                            }
                        }
                    }
                }
            }

            // ONLY visible after the hidden unlock sequence was completed
            if (isAdminUnlocked) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenAdminWindow)
                            .testTag("hub_reopen_admin_window")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Открыть окно администратора",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = "Управление баллами, титулами, темами и обращениями",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun HubTileCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .height(114.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(26.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
