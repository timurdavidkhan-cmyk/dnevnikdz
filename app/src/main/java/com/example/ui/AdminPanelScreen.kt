package com.example.ui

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AvatarFrameCatalog
import com.example.data.StickerCatalog
import com.example.data.SupportTicket
import com.example.data.ThemeCatalog
import com.example.data.TitleCatalog
import com.example.data.UserProfile

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminPanelScreen(
    isGuest: Boolean,
    hasServerAdminAccess: Boolean,
    adminProfiles: List<UserProfile>,
    adminTickets: List<SupportTicket>,
    onAdminUpdateUser: (
        targetUserId: String,
        points: Long,
        blocked: Boolean,
        role: String,
        unlockedStickers: List<String>,
        equippedTitle: String,
        unlockedTitles: List<String>,
        activeThemeId: String,
        unlockedThemes: List<String>,
        avatarFrameId: String,
        unlockedFrames: List<String>
    ) -> Unit,
    onAdminResetTamagotchi: (targetUserId: String) -> Unit,
    onAdminReplyTicket: (ticketId: String, reply: String, status: String) -> Unit,
    onLockAdmin: () -> Unit,
    onBack: () -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var userFilter by remember { mutableIntStateOf(0) } // 0=Все, 1=Блок, 2=Топ (100+ б.)
    var ticketFilter by remember { mutableStateOf("all") } // all, open, answered, closed
    var detailUser by remember { mutableStateOf<UserProfile?>(null) }

    val filteredUsers = remember(adminProfiles, searchQuery, userFilter) {
        val q = searchQuery.trim().lowercase()
        adminProfiles.filter { u ->
            val matchesQuery = q.isEmpty() ||
                u.displayName.lowercase().contains(q) ||
                u.className.lowercase().contains(q) ||
                u.institution.lowercase().contains(q) ||
                u.userId.lowercase().contains(q)
            val matchesFilter = when (userFilter) {
                1 -> u.blocked
                2 -> u.points >= 100L
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }

    val filteredTickets = remember(adminTickets, ticketFilter) {
        if (ticketFilter == "all") adminTickets else adminTickets.filter { it.status == ticketFilter }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Окно администратора")
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Закрыть окно")
                    }
                },
                actions = {
                    IconButton(
                        onClick = onLockAdmin,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Заблокировать и выйти")
                    }
                }
            )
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
                    .widthIn(max = 680.dp)
            ) {
                if (!isGuest && !hasServerAdminAccess) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Локальный режим админа. Для глобального редактирования базы облака требуется подтверждённый Google-аккаунт администратора.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Summary bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        label = { Text("Пользователи (${adminProfiles.size})") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_tab_users")
                    )
                    FilterChip(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        label = {
                            val openCount = adminTickets.count { it.status == "open" }
                            Text("Тикеты (${adminTickets.size}${if (openCount > 0) " • $openCount нов." else ""})")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_tab_tickets")
                    )
                }

                if (activeTab == 0) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it.take(80) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Очистить")
                                    }
                                }
                            },
                            placeholder = { Text("Поиск по имени, классу, школе или UID") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = userFilter == 0, onClick = { userFilter = 0 }, label = { Text("Все") })
                            FilterChip(selected = userFilter == 1, onClick = { userFilter = 1 }, label = { Text("Заблокированные") })
                            FilterChip(selected = userFilter == 2, onClick = { userFilter = 2 }, label = { Text("100+ баллов") })
                        }
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (filteredUsers.isEmpty()) {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Пользователи по фильтру не найдены.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(filteredUsers, key = { it.userId }) { user ->
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (user.blocked) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
                                        else MaterialTheme.colorScheme.surfaceContainerLowest
                                    ),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${user.displayName.ifBlank { user.userId }} • «${user.equippedTitle}»",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                val info = listOf(user.className, user.institution, "Роль: ${user.role}")
                                                    .filter { it.isNotBlank() }
                                                    .joinToString(" • ")
                                                Text(
                                                    text = info,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = "UID: ${user.userId.take(18)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Icon(
                                                imageVector = if (user.blocked) Icons.Rounded.Block else Icons.Rounded.AdminPanelSettings,
                                                contentDescription = null,
                                                tint = if (user.blocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                            )
                                        }

                                        Text(
                                            text = "Баллы: ${user.points} ⭐ • Стикеры: ${user.unlockedStickers.size}/${StickerCatalog.all.size} • Темы: ${user.unlockedThemes.size}/${ThemeCatalog.all.size}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )

                                        // Quick anti-abuse & reward point controls
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    onAdminUpdateUser(
                                                        user.userId,
                                                        (user.points - 50L).coerceAtLeast(0L),
                                                        user.blocked, user.role,
                                                        user.unlockedStickers, user.equippedTitle, user.unlockedTitles,
                                                        user.activeThemeId, user.unlockedThemes, user.avatarFrameId, user.unlockedFrames
                                                    )
                                                },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("-50 б.", color = MaterialTheme.colorScheme.error, maxLines = 1)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    onAdminUpdateUser(
                                                        user.userId,
                                                        (user.points - 10L).coerceAtLeast(0L),
                                                        user.blocked, user.role,
                                                        user.unlockedStickers, user.equippedTitle, user.unlockedTitles,
                                                        user.activeThemeId, user.unlockedThemes, user.avatarFrameId, user.unlockedFrames
                                                    )
                                                },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("-10 б.", color = MaterialTheme.colorScheme.error, maxLines = 1)
                                            }
                                            FilledTonalButton(
                                                onClick = {
                                                    onAdminUpdateUser(
                                                        user.userId,
                                                        (user.points + 25L).coerceAtMost(1_000_000L),
                                                        user.blocked, user.role,
                                                        user.unlockedStickers, user.equippedTitle, user.unlockedTitles,
                                                        user.activeThemeId, user.unlockedThemes, user.avatarFrameId, user.unlockedFrames
                                                    )
                                                },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("+25 б.", maxLines = 1)
                                            }
                                            OutlinedButton(
                                                onClick = { detailUser = user },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text("Детали", maxLines = 1)
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("Блокировка пользователя", style = MaterialTheme.typography.bodySmall)
                                            Switch(
                                                checked = user.blocked,
                                                onCheckedChange = { blk ->
                                                    onAdminUpdateUser(
                                                        user.userId,
                                                        user.points,
                                                        blk, user.role,
                                                        user.unlockedStickers, user.equippedTitle, user.unlockedTitles,
                                                        user.activeThemeId, user.unlockedThemes, user.avatarFrameId, user.unlockedFrames
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(selected = ticketFilter == "all", onClick = { ticketFilter = "all" }, label = { Text("Все") })
                        FilterChip(selected = ticketFilter == "open", onClick = { ticketFilter = "open" }, label = { Text("Открытые") })
                        FilterChip(selected = ticketFilter == "answered", onClick = { ticketFilter = "answered" }, label = { Text("С ответом") })
                        FilterChip(selected = ticketFilter == "closed", onClick = { ticketFilter = "closed" }, label = { Text("Закрытые") })
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (filteredTickets.isEmpty()) {
                            item {
                                Text("Обращений в этой категории нет.", style = MaterialTheme.typography.bodyMedium)
                            }
                        } else {
                            items(filteredTickets, key = { it.id }) { ticket ->
                                var replyDraft by remember(ticket.id, ticket.adminReply) { mutableStateOf(ticket.adminReply) }
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(ticket.senderName, style = MaterialTheme.typography.titleSmall)
                                            Text(ticket.status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                        Text(ticket.message, style = MaterialTheme.typography.bodyMedium)
                                        OutlinedTextField(
                                            value = replyDraft,
                                            onValueChange = { replyDraft = it.take(1500) },
                                            label = { Text("Ответ администратора") },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { onAdminReplyTicket(ticket.id, replyDraft, "answered") },
                                                enabled = replyDraft.isNotBlank(),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Ответить")
                                            }
                                            OutlinedButton(
                                                onClick = { onAdminReplyTicket(ticket.id, replyDraft.ifBlank { "Обращение закрыто" }, "closed") },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("Закрыть")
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

    val editing = detailUser
    if (editing != null) {
        var pointsInput by remember(editing.userId, editing.points) { mutableStateOf(editing.points.toString()) }
        var roleDraft by remember(editing.userId, editing.role) { mutableStateOf(editing.role) }
        var blockedDraft by remember(editing.userId, editing.blocked) { mutableStateOf(editing.blocked) }
        var stickersDraft by remember(editing.userId) { mutableStateOf(editing.unlockedStickers.toSet()) }
        var titlesDraft by remember(editing.userId) { mutableStateOf((editing.unlockedTitles + "Новичок").toSet()) }
        var equippedTitleDraft by remember(editing.userId) { mutableStateOf(editing.equippedTitle.ifBlank { "Новичок" }) }
        var themesDraft by remember(editing.userId) { mutableStateOf((editing.unlockedThemes + "chalkboard").toSet()) }
        var activeThemeDraft by remember(editing.userId) { mutableStateOf(editing.activeThemeId.ifBlank { "chalkboard" }) }
        var framesDraft by remember(editing.userId) { mutableStateOf((editing.unlockedFrames + "none").toSet()) }
        var activeFrameDraft by remember(editing.userId) { mutableStateOf(editing.avatarFrameId.ifBlank { "none" }) }

        AlertDialog(
            onDismissRequest = { detailUser = null },
            title = { Text("Управление: ${editing.displayName.ifBlank { editing.userId }}") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Точное редактирование баллов (снятие при абузе или награда):", style = MaterialTheme.typography.labelMedium)
                    OutlinedTextField(
                        value = pointsInput,
                        onValueChange = { txt -> pointsInput = txt.filter { it.isDigit() }.take(7) },
                        label = { Text("Баллы (0..1000000)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { pointsInput = "0" }, modifier = Modifier.weight(1f)) {
                            Text("Сброс в 0", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                val cur = pointsInput.toLongOrNull() ?: 0L
                                pointsInput = (cur - 100L).coerceAtLeast(0L).toString()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("-100", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = {
                                val cur = pointsInput.toLongOrNull() ?: 0L
                                pointsInput = (cur + 100L).coerceAtMost(1_000_000L).toString()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("+100", maxLines = 1)
                        }
                    }

                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Роль администратора", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = roleDraft == "admin",
                            onCheckedChange = { isAdm -> roleDraft = if (isAdm) "admin" else "student" }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Заблокирован", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = blockedDraft, onCheckedChange = { blockedDraft = it })
                    }

                    HorizontalDivider()
                    Text("Стикеры (выдать / забрать):", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StickerCatalog.all.forEach { st ->
                            val has = st.id in stickersDraft
                            FilterChip(
                                selected = has,
                                onClick = {
                                    stickersDraft = if (has && st.id != "starter") stickersDraft - st.id else stickersDraft + st.id
                                },
                                label = { Text("${st.emoji} ${st.title}") }
                            )
                        }
                    }

                    HorizontalDivider()
                    Text("Титулы (выдать / забрать):", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        TitleCatalog.all.forEach { t ->
                            val has = t.title in titlesDraft
                            FilterChip(
                                selected = has,
                                onClick = {
                                    if (has && t.title != "Новичок") {
                                        titlesDraft = titlesDraft - t.title
                                        if (equippedTitleDraft == t.title) equippedTitleDraft = "Новичок"
                                    } else {
                                        titlesDraft = titlesDraft + t.title
                                        equippedTitleDraft = t.title
                                    }
                                },
                                label = { Text("${t.badge} ${t.title}") }
                            )
                        }
                    }

                    HorizontalDivider()
                    Text("Темы оформления (выдать / забрать):", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ThemeCatalog.all.forEach { th ->
                            val has = th.id in themesDraft
                            FilterChip(
                                selected = has,
                                onClick = {
                                    if (has && th.id != "chalkboard") {
                                        themesDraft = themesDraft - th.id
                                        if (activeThemeDraft == th.id) activeThemeDraft = "chalkboard"
                                    } else {
                                        themesDraft = themesDraft + th.id
                                    }
                                },
                                label = { Text(th.name) }
                            )
                        }
                    }

                    HorizontalDivider()
                    Text("Рамки профиля:", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        AvatarFrameCatalog.all.forEach { fr ->
                            val has = fr.id in framesDraft
                            FilterChip(
                                selected = has,
                                onClick = {
                                    if (has && fr.id != "none") {
                                        framesDraft = framesDraft - fr.id
                                        if (activeFrameDraft == fr.id) activeFrameDraft = "none"
                                    } else {
                                        framesDraft = framesDraft + fr.id
                                    }
                                },
                                label = { Text(fr.title) }
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { onAdminResetTamagotchi(editing.userId) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Сбросить локального питомца")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val finalPoints = (pointsInput.toLongOrNull() ?: editing.points).coerceIn(0L, 1_000_000L)
                        onAdminUpdateUser(
                            editing.userId,
                            finalPoints,
                            blockedDraft,
                            roleDraft,
                            stickersDraft.toList(),
                            equippedTitleDraft,
                            titlesDraft.toList(),
                            activeThemeDraft,
                            themesDraft.toList(),
                            activeFrameDraft,
                            framesDraft.toList()
                        )
                        detailUser = null
                    }
                ) {
                    Text("Применить")
                }
            },
            dismissButton = {
                TextButton(onClick = { detailUser = null }) {
                    Text("Отмена")
                }
            }
        )
    }
}
