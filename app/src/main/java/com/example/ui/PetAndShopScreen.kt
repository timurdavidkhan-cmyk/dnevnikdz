package com.example.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AvatarFrameCatalog
import com.example.data.AvatarFrameDef
import com.example.data.PetShopItem
import com.example.data.PetSpecies
import com.example.data.QuestProgressItem
import com.example.data.TamagotchiCatalog
import com.example.data.TamagotchiState
import com.example.data.ThemeCatalog
import com.example.data.ThemeDef
import com.example.data.TitleCatalog
import com.example.data.TitleDef
import com.example.data.UserProfile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PetAndShopScreen(
    initialTab: Int = 0, // 0=Тамагочи, 1=Задания, 2=Магазин
    profile: UserProfile?,
    tamagotchiState: TamagotchiState,
    questsState: List<QuestProgressItem>,
    onSelectPet: (PetSpecies, String) -> Unit,
    onBuyPetItem: (PetShopItem) -> Unit,
    onRestPet: () -> Unit,
    onTestPetNotification: () -> Unit,
    onClaimQuest: (String) -> Unit,
    onBuyOrEquipTitle: (TitleDef) -> Unit,
    onBuyOrEquipTheme: (ThemeDef) -> Unit,
    onBuyOrEquipFrame: (AvatarFrameDef) -> Unit,
    onBack: () -> Unit
) {
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var showPickPetDialog by remember { mutableStateOf(false) }

    val points = profile?.points ?: 0L
    val readyQuestsCount = questsState.count { it.isReadyToClaim }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Питомец, Задания и Магазин") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onTertiaryContainer)
                            Text(
                                text = "$points б.",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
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
                    .widthIn(max = 660.dp)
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
                        leadingIcon = { Icon(Icons.Rounded.Pets, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Тамагочи", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tab_tamagotchi")
                    )
                    FilterChip(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = {
                            Text(
                                text = if (readyQuestsCount > 0) "Задания ($readyQuestsCount)" else "Задания",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tab_quests")
                    )
                    FilterChip(
                        selected = activeTab == 2,
                        onClick = { activeTab = 2 },
                        leadingIcon = { Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Магазин", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tab_shop")
                    )
                }

                when (activeTab) {
                    0 -> TamagotchiTab(
                        pet = tamagotchiState,
                        points = points,
                        onPickPetClick = { showPickPetDialog = true },
                        onBuyItem = onBuyPetItem,
                        onRestPet = onRestPet,
                        onTestNotification = onTestPetNotification
                    )
                    1 -> QuestsTab(
                        points = points,
                        quests = questsState,
                        onClaimQuest = onClaimQuest
                    )
                    else -> ShopTab(
                        profile = profile,
                        points = points,
                        onBuyOrEquipTitle = onBuyOrEquipTitle,
                        onBuyOrEquipTheme = onBuyOrEquipTheme,
                        onBuyOrEquipFrame = onBuyOrEquipFrame
                    )
                }
            }
        }
    }

    if (showPickPetDialog) {
        var selectedSpecies by remember(tamagotchiState.speciesId) { mutableStateOf(tamagotchiState.species) }
        var nameInput by remember(tamagotchiState.petName) { mutableStateOf(tamagotchiState.petName) }

        AlertDialog(
            onDismissRequest = { showPickPetDialog = false },
            title = { Text("Выбрать питомца и имя") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PetSpecies.entries.forEach { sp ->
                            val isSel = sp == selectedSpecies
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSel) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerLow
                                ),
                                border = if (isSel) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        selectedSpecies = sp
                                        if (nameInput.isBlank() || PetSpecies.entries.any { it.titleRu == nameInput }) {
                                            nameInput = sp.titleRu
                                        }
                                    }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(sp.emojiHappy, fontSize = 26.sp)
                                    Text(sp.titleRu, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it.take(24) },
                        label = { Text("Кличка питомца") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSelectPet(selectedSpecies, nameInput)
                        showPickPetDialog = false
                    }
                ) {
                    Text("Сохранить")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPickPetDialog = false }) {
                    Text("Отмена")
                }
            }
        )
    }
}

@Composable
private fun TamagotchiTab(
    pet: TamagotchiState,
    points: Long,
    onPickPetClick: () -> Unit,
    onBuyItem: (PetShopItem) -> Unit,
    onRestPet: () -> Unit,
    onTestNotification: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = CircleShape,
                            modifier = Modifier.size(76.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(pet.currentEmoji, fontSize = 42.sp)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "${pet.petName} (Ур. ${pet.level})",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                IconButton(
                                    onClick = onPickPetClick,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Изменить питомца", modifier = Modifier.size(16.dp))
                                }
                            }
                            Text(
                                text = pet.moodLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Опыт: ${pet.xp}/${pet.xpForNextLevel} XP",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                            LinearProgressIndicator(
                                progress = { (pet.xp.toFloat() / pet.xpForNextLevel.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                        }
                    }

                    PetStatRow("Сытость 🍎", pet.hunger)
                    PetStatRow("Настроение 🎈", pet.happiness)
                    PetStatRow("Энергия ⚡", pet.energy)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = onRestPet,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Bedtime, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Поспать (+25 ⚡)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onTestNotification,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Напомнить", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Корм, витаминки и игрушки (за баллы)",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Баллы редкие — зарабатывай их в «Заданиях» и заботься о питомце!",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(TamagotchiCatalog.shopItems, key = { it.id }) { item ->
            val canAfford = points >= item.costPoints
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(item.emoji, fontSize = 30.sp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall)
                        Text(item.effectLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(
                        onClick = { onBuyItem(item) },
                        enabled = canAfford,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("pet_buy_${item.id}")
                    ) {
                        Text("-${item.costPoints} б.")
                    }
                }
            }
        }
    }
}

@Composable
private fun PetStatRow(label: String, value: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text("$value%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        LinearProgressIndicator(
            progress = { (value / 100f).coerceIn(0f, 1f) },
            color = when {
                value < 30 -> MaterialTheme.colorScheme.error
                value < 60 -> MaterialTheme.colorScheme.tertiary
                else -> MaterialTheme.colorScheme.primary
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
        )
    }
}

@Composable
private fun QuestsTab(
    points: Long,
    quests: List<QuestProgressItem>,
    onClaimQuest: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Редкие учебные баллы • Баланс: $points ⭐",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "Баллы больше не выдаются просто так — выполняй задания и забирай награду!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
        }

        items(quests, key = { it.def.id }) { q ->
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (q.isReadyToClaim) MaterialTheme.colorScheme.tertiaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(q.def.emoji, fontSize = 28.sp)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(q.def.title, style = MaterialTheme.typography.titleSmall)
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = q.def.period.labelRu,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = q.def.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "+${q.def.rewardPoints} б.",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { (q.progress.toFloat() / q.def.targetCount.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                        Text("${q.progress}/${q.def.targetCount}", style = MaterialTheme.typography.labelSmall)
                    }

                    if (q.isClaimed) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text("Награда получена", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    } else {
                        Button(
                            onClick = { onClaimQuest(q.def.id) },
                            enabled = q.isReadyToClaim,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("claim_quest_${q.def.id}")
                        ) {
                            Text(if (q.isReadyToClaim) "Забрать +${q.def.rewardPoints} б." else "В процессе…")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopTab(
    profile: UserProfile?,
    points: Long,
    onBuyOrEquipTitle: (TitleDef) -> Unit,
    onBuyOrEquipTheme: (ThemeDef) -> Unit,
    onBuyOrEquipFrame: (AvatarFrameDef) -> Unit
) {
    val ownedTitles = (profile?.unlockedTitles ?: listOf("Новичок")).toSet() + "Новичок"
    val equippedTitle = profile?.equippedTitle ?: "Новичок"
    val ownedThemes = (profile?.unlockedThemes ?: listOf("chalkboard")).toSet() + "chalkboard"
    val activeThemeId = profile?.activeThemeId ?: "chalkboard"
    val ownedFrames = (profile?.unlockedFrames ?: listOf("none")).toSet() + "none"
    val activeFrameId = profile?.avatarFrameId ?: "none"

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Магазин титулов", style = MaterialTheme.typography.titleMedium)
            Text(
                "Титул виден в профиле и в общем лидерборде школы.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(TitleCatalog.all, key = { it.id }) { titleDef ->
            val owned = titleDef.title in ownedTitles || titleDef.pricePoints == 0
            val equipped = equippedTitle == titleDef.title
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (equipped) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                border = if (equipped) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(titleDef.badge, fontSize = 26.sp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(titleDef.title, style = MaterialTheme.typography.titleSmall)
                        Text(titleDef.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    when {
                        equipped -> Text("Надет ✅", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        owned -> OutlinedButton(onClick = { onBuyOrEquipTitle(titleDef) }) { Text("Надеть") }
                        else -> Button(
                            onClick = { onBuyOrEquipTitle(titleDef) },
                            enabled = points >= titleDef.pricePoints
                        ) { Text("${titleDef.pricePoints} б.") }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Кастомизация: Цветовые темы", style = MaterialTheme.typography.titleMedium)
            }
        }

        items(ThemeCatalog.all, key = { it.id }) { themeDef ->
            val owned = themeDef.id in ownedThemes || themeDef.pricePoints == 0
            val active = activeThemeId == themeDef.id
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (active) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                border = if (active) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.size(18.dp).clip(CircleShape).background(Color(themeDef.previewPrimary)))
                        Box(Modifier.size(18.dp).clip(CircleShape).background(Color(themeDef.previewSecondary)))
                        Box(Modifier.size(18.dp).clip(CircleShape).background(Color(themeDef.previewTertiary)))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(themeDef.name, style = MaterialTheme.typography.titleSmall)
                        Text(themeDef.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    when {
                        active -> Text("Активна ✅", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        owned -> OutlinedButton(onClick = { onBuyOrEquipTheme(themeDef) }) { Text("Выбрать") }
                        else -> Button(
                            onClick = { onBuyOrEquipTheme(themeDef) },
                            enabled = points >= themeDef.pricePoints
                        ) { Text("${themeDef.pricePoints} б.") }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text("Кастомизация: Рамки профиля", style = MaterialTheme.typography.titleMedium)
        }

        items(AvatarFrameCatalog.all, key = { it.id }) { frameDef ->
            val owned = frameDef.id in ownedFrames || frameDef.pricePoints == 0
            val active = activeFrameId == frameDef.id
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (active) MaterialTheme.colorScheme.tertiaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(3.dp, frameDef.borderColor),
                        shape = CircleShape,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) { Text("🎒", fontSize = 18.sp) }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(frameDef.title, style = MaterialTheme.typography.titleSmall)
                        Text("Эффект: ${frameDef.glowLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    when {
                        active -> Text("Выбрана ✅", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        owned -> OutlinedButton(onClick = { onBuyOrEquipFrame(frameDef) }) { Text("Надеть") }
                        else -> Button(
                            onClick = { onBuyOrEquipFrame(frameDef) },
                            enabled = points >= frameDef.pricePoints
                        ) { Text("${frameDef.pricePoints} б.") }
                    }
                }
            }
        }
    }
}
