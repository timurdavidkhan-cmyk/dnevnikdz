package com.example.data

import androidx.compose.ui.graphics.Color

data class TitleDef(
    val id: String,
    val title: String,
    val badge: String,
    val description: String,
    val pricePoints: Int
)

object TitleCatalog {
    val all: List<TitleDef> = listOf(
        TitleDef("Новичок", "Новичок", "🌱", "Базовый титул ученика", 0),
        TitleDef("Хранитель дневника", "Хранитель дневника", "📓", "Для тех, кто держит расписание в порядке", 25),
        TitleDef("Гроза доски", "Гроза доски", "⚡", "Смело выходит к доске без шпаргалок", 45),
        TitleDef("Алхимик формул", "Алхимик формул", "🧪", "Покоритель алгебры, физики и химии", 65),
        TitleDef("Мастер переменки", "Мастер переменки", "♟️", "Чемпион шахмат, шашек и змейки", 85),
        TitleDef("Ночной гений", "Ночной гений", "🦉", "Решает задачи и днём, и вечером", 110),
        TitleDef("Легенда школы", "Легенда школы", "👑", "Редчайший золотой титул", 180)
    )

    fun byTitle(title: String): TitleDef =
        all.firstOrNull { it.title == title || it.id == title } ?: all.first()
}

data class ThemeDef(
    val id: String,
    val name: String,
    val subtitle: String,
    val pricePoints: Int,
    val previewPrimary: Long,
    val previewSecondary: Long,
    val previewTertiary: Long
)

object ThemeCatalog {
    val all: List<ThemeDef> = listOf(
        ThemeDef(
            id = "chalkboard",
            name = "Изумрудная доска",
            subtitle = "Классическая меловая классика",
            pricePoints = 0,
            previewPrimary = 0xFF1E3A34,
            previewSecondary = 0xFF2E6B5E,
            previewTertiary = 0xFFB45309
        ),
        ThemeDef(
            id = "cosmos",
            name = "Ночной космос",
            subtitle = "Глубокий индиго и звёздный сапфир",
            pricePoints = 35,
            previewPrimary = 0xFF1E293B,
            previewSecondary = 0xFF3B82F6,
            previewTertiary = 0xFFA855F7
        ),
        ThemeDef(
            id = "parchment",
            name = "Тёплый пергамент",
            subtitle = "Библиотечный дуб и терракота",
            pricePoints = 40,
            previewPrimary = 0xFF7C2D12,
            previewSecondary = 0xFFB45309,
            previewTertiary = 0xFF0F766E
        ),
        ThemeDef(
            id = "sakura",
            name = "Сакура и рассвет",
            subtitle = "Мягкий малиново-розовый акцент",
            pricePoints = 55,
            previewPrimary = 0xFF9D174D,
            previewSecondary = 0xFFDB2777,
            previewTertiary = 0xFF0EA5E9
        ),
        ThemeDef(
            id = "cyber",
            name = "Кибер-неон",
            subtitle = "Электрик бирюза и ультрафиолет",
            pricePoints = 75,
            previewPrimary = 0xFF0F766E,
            previewSecondary = 0xFF7C3AED,
            previewTertiary = 0xFFE11D48
        )
    )

    fun byId(id: String): ThemeDef = all.firstOrNull { it.id == id } ?: all.first()
}

data class AvatarFrameDef(
    val id: String,
    val title: String,
    val pricePoints: Int,
    val borderColor: Color,
    val glowLabel: String
)

object AvatarFrameCatalog {
    val all: List<AvatarFrameDef> = listOf(
        AvatarFrameDef("none", "Обычная рамка", 0, Color(0xFF94A3B8), "Без рамки"),
        AvatarFrameDef("gold", "Золотой контур", 30, Color(0xFFD97706), "Золото"),
        AvatarFrameDef("neon", "Неон-лазурь", 50, Color(0xFF06B6D4), "Неон"),
        AvatarFrameDef("royal", "Королевский аметист", 90, Color(0xFF9333EA), "Королевская")
    )

    fun byId(id: String): AvatarFrameDef = all.firstOrNull { it.id == id } ?: all.first()
}

enum class PetSpecies(
    val id: String,
    val titleRu: String,
    val emojiHappy: String,
    val emojiHungry: String,
    val emojiSleepy: String
) {
    OWL("owl", "Совёнок", "🦉", "🥺", "😴"),
    CAT("cat", "Котик", "😺", "😿", "💤"),
    FOX("fox", "Лисичка", "🦊", "🥀", "😪"),
    DRAGON("dragon", "Дракончик", "🐲", "🦖", "🥱");

    companion object {
        fun fromId(id: String): PetSpecies = entries.firstOrNull { it.id == id } ?: OWL
    }
}

data class PetShopItem(
    val id: String,
    val emoji: String,
    val title: String,
    val effectLabel: String,
    val costPoints: Int,
    val hungerDelta: Int = 0,
    val happinessDelta: Int = 0,
    val energyDelta: Int = 0,
    val xpGain: Int = 15
)

object TamagotchiCatalog {
    val shopItems: List<PetShopItem> = listOf(
        PetShopItem(
            id = "apple",
            emoji = "🍎",
            title = "Хрустящее яблоко",
            effectLabel = "+25 сытость • +5 счастье",
            costPoints = 5,
            hungerDelta = 25,
            happinessDelta = 5,
            xpGain = 15
        ),
        PetShopItem(
            id = "lunch",
            emoji = "🍱",
            title = "Школьный обед",
            effectLabel = "+55 сытость • +15 энергия",
            costPoints = 12,
            hungerDelta = 55,
            energyDelta = 15,
            xpGain = 30
        ),
        PetShopItem(
            id = "cake",
            emoji = "🧁",
            title = "Кекс отличника",
            effectLabel = "+35 сытость • +35 счастье",
            costPoints = 15,
            hungerDelta = 35,
            happinessDelta = 35,
            xpGain = 40
        ),
        PetShopItem(
            id = "ball",
            emoji = "⚽",
            title = "Игрушечный мячик",
            effectLabel = "+35 счастье • -10 энергия",
            costPoints = 8,
            happinessDelta = 35,
            energyDelta = -10,
            xpGain = 25
        ),
        PetShopItem(
            id = "vitamins",
            emoji = "⚡",
            title = "Витаминки бодрости",
            effectLabel = "+45 энергия • +15 счастье",
            costPoints = 10,
            happinessDelta = 15,
            energyDelta = 45,
            xpGain = 25
        ),
        PetShopItem(
            id = "crown_treat",
            emoji = "🍕",
            title = "Пицца всей группе",
            effectLabel = "Макс. сытость и +40 счастье",
            costPoints = 20,
            hungerDelta = 85,
            happinessDelta = 40,
            energyDelta = 10,
            xpGain = 60
        )
    )
}

enum class QuestPeriod(val labelRu: String) {
    DAILY("Сегодня"),
    ONE_TIME("Особое")
}

data class QuestDef(
    val id: String,
    val title: String,
    val description: String,
    val rewardPoints: Int,
    val targetCount: Int,
    val period: QuestPeriod,
    val emoji: String,
    val unlockStickerId: String? = null
)

object QuestCatalog {
    val all: List<QuestDef> = listOf(
        QuestDef(
            id = "daily_photo_hw",
            title = "Снайпер доски",
            description = "Загрузи 1 фото ДЗ с доски или галереи",
            rewardPoints = 15,
            targetCount = 1,
            period = QuestPeriod.DAILY,
            emoji = "📸",
            unlockStickerId = "photo_hunter"
        ),
        QuestDef(
            id = "daily_complete_2_hw",
            title = "Двойной зачёт",
            description = "Отметь выполненными 2 домашних задания",
            rewardPoints = 20,
            targetCount = 2,
            period = QuestPeriod.DAILY,
            emoji = "✅"
        ),
        QuestDef(
            id = "daily_focus_timer",
            title = "Глубокий фокус",
            description = "Заверши 1 сессию Фокус-таймера без отвлечений",
            rewardPoints = 25,
            targetCount = 1,
            period = QuestPeriod.DAILY,
            emoji = "⏱️"
        ),
        QuestDef(
            id = "daily_board_win",
            title = "Победа на переменке",
            description = "Поставь мат в Шахматах или выиграй в Шашки",
            rewardPoints = 20,
            targetCount = 1,
            period = QuestPeriod.DAILY,
            emoji = "♟️",
            unlockStickerId = "grandmaster"
        ),
        QuestDef(
            id = "daily_snake_50",
            title = "Змейка 50+",
            description = "Набери 50+ очков в классической Змейке",
            rewardPoints = 20,
            targetCount = 1,
            period = QuestPeriod.DAILY,
            emoji = "🐍",
            unlockStickerId = "snake_pro"
        ),
        QuestDef(
            id = "daily_study_cheat",
            title = "Знаток формул",
            description = "Изучи 2 шпаргалки или добавь учебник",
            rewardPoints = 10,
            targetCount = 2,
            period = QuestPeriod.DAILY,
            emoji = "📚",
            unlockStickerId = "bookworm"
        ),
        QuestDef(
            id = "once_setup_commute",
            title = "Точный маршрут",
            description = "Настрой дорогу и будильник до школы",
            rewardPoints = 25,
            targetCount = 1,
            period = QuestPeriod.ONE_TIME,
            emoji = "🚌",
            unlockStickerId = "punctual"
        ),
        QuestDef(
            id = "once_import_schedule",
            title = "Мастер расписания",
            description = "Загрузи расписание по фото или с сайта школы",
            rewardPoints = 30,
            targetCount = 1,
            period = QuestPeriod.ONE_TIME,
            emoji = "🗓️",
            unlockStickerId = "schedule_lord"
        )
    )
}
