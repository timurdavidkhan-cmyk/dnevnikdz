package com.example.data

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TamagotchiState(
    val speciesId: String = PetSpecies.OWL.id,
    val petName: String = "Букля",
    val hunger: Int = 78,      // 0..100 (100 = full)
    val happiness: Int = 82,   // 0..100
    val energy: Int = 85,      // 0..100
    val xp: Int = 10,
    val level: Int = 1,
    val lastUpdatedMs: Long = System.currentTimeMillis()
) {
    val species: PetSpecies get() = PetSpecies.fromId(speciesId)
    val isHungry: Boolean get() = hunger < 35
    val isSad: Boolean get() = happiness < 35
    val isTired: Boolean get() = energy < 25

    val moodLabel: String
        get() = when {
            hunger < 25 -> "Очень хочет кушать!"
            energy < 25 -> "Устал, пора поспать"
            happiness < 30 -> "Скучает без игр"
            hunger >= 75 && happiness >= 75 && energy >= 60 -> "Счастлив и полон сил"
            else -> "Чувствует себя хорошо"
        }

    val currentEmoji: String
        get() = when {
            isHungry -> species.emojiHungry
            isTired -> species.emojiSleepy
            else -> species.emojiHappy
        }

    val xpForNextLevel: Int get() = level * 100
}

data class QuestProgressItem(
    val def: QuestDef,
    val progress: Int,
    val isClaimed: Boolean
) {
    val isReadyToClaim: Boolean get() = !isClaimed && progress >= def.targetCount
}

object EconomyPrefsStore {
    private const val PREFS_NAME = "doska_dz_economy_prefs"

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun prefix(sessionKey: String): String =
        sessionKey.replace(Regex("[^a-zA-Z0-9_]"), "_").take(36) + "_"

    fun loadTamagotchi(context: Context, sessionKey: String): TamagotchiState {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val p = prefix(sessionKey)
        val now = System.currentTimeMillis()
        val lastMs = prefs.getLong("${p}pet_last_ms", now)
        val rawHunger = prefs.getInt("${p}pet_hunger", 78)
        val rawHappiness = prefs.getInt("${p}pet_happiness", 82)
        val rawEnergy = prefs.getInt("${p}pet_energy", 85)
        val rawXp = prefs.getInt("${p}pet_xp", 10)
        val rawLevel = prefs.getInt("${p}pet_level", 1).coerceAtLeast(1)

        val elapsedHours = ((now - lastMs).coerceAtLeast(0L) / 3_600_000.0)
        val hungerDrop = (elapsedHours * 3.5).toInt()
        val happyDrop = (elapsedHours * 2.5).toInt()
        val energyGainOrDrop = (elapsedHours * 1.5).toInt()

        val decayed = TamagotchiState(
            speciesId = prefs.getString("${p}pet_species", PetSpecies.OWL.id) ?: PetSpecies.OWL.id,
            petName = prefs.getString("${p}pet_name", "Букля") ?: "Букля",
            hunger = (rawHunger - hungerDrop).coerceIn(0, 100),
            happiness = (rawHappiness - happyDrop).coerceIn(0, 100),
            energy = (rawEnergy - energyGainOrDrop).coerceIn(0, 100),
            xp = rawXp.coerceAtLeast(0),
            level = rawLevel,
            lastUpdatedMs = now
        )
        if (hungerDrop > 0 || happyDrop > 0 || !prefs.contains("${p}pet_last_ms")) {
            saveTamagotchi(context, sessionKey, decayed)
        }
        return decayed
    }

    fun saveTamagotchi(context: Context, sessionKey: String, state: TamagotchiState) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val p = prefix(sessionKey)
        var lvl = state.level.coerceAtLeast(1)
        var xp = state.xp.coerceAtLeast(0)
        while (xp >= lvl * 100) {
            xp -= lvl * 100
            lvl++
        }
        prefs.edit()
            .putString("${p}pet_species", state.speciesId)
            .putString("${p}pet_name", state.petName.take(24))
            .putInt("${p}pet_hunger", state.hunger.coerceIn(0, 100))
            .putInt("${p}pet_happiness", state.happiness.coerceIn(0, 100))
            .putInt("${p}pet_energy", state.energy.coerceIn(0, 100))
            .putInt("${p}pet_xp", xp)
            .putInt("${p}pet_level", lvl)
            .putLong("${p}pet_last_ms", System.currentTimeMillis())
            .apply()
    }

    fun getQuestsSnapshot(context: Context, sessionKey: String): List<QuestProgressItem> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val p = prefix(sessionKey)
        val day = todayKey()
        ensureDayReset(prefs, p, day)

        val claimed = prefs.getStringSet("${p}claimed_quests", emptySet()) ?: emptySet()
        return QuestCatalog.all.map { def ->
            val count = prefs.getInt("${p}q_prog_${def.id}", 0)
            val claimToken = if (def.period == QuestPeriod.DAILY) "${def.id}_$day" else def.id
            QuestProgressItem(
                def = def,
                progress = count.coerceAtMost(def.targetCount),
                isClaimed = claimToken in claimed
            )
        }
    }

    fun incrementQuestProgress(
        context: Context,
        sessionKey: String,
        questId: String,
        delta: Int = 1
    ): List<QuestProgressItem> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val p = prefix(sessionKey)
        val day = todayKey()
        ensureDayReset(prefs, p, day)
        val current = prefs.getInt("${p}q_prog_$questId", 0)
        val target = QuestCatalog.all.firstOrNull { it.id == questId }?.targetCount ?: 1
        val next = (current + delta).coerceAtMost(target)
        prefs.edit().putInt("${p}q_prog_$questId", next).apply()
        return getQuestsSnapshot(context, sessionKey)
    }

    fun markQuestClaimed(
        context: Context,
        sessionKey: String,
        questId: String
    ): List<QuestProgressItem> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val p = prefix(sessionKey)
        val day = todayKey()
        ensureDayReset(prefs, p, day)
        val def = QuestCatalog.all.firstOrNull { it.id == questId }
        val claimToken = if (def?.period == QuestPeriod.DAILY) "${questId}_$day" else questId
        val updated = (prefs.getStringSet("${p}claimed_quests", emptySet()) ?: emptySet()).toMutableSet()
        updated.add(claimToken)
        prefs.edit().putStringSet("${p}claimed_quests", updated).apply()
        return getQuestsSnapshot(context, sessionKey)
    }

    private fun ensureDayReset(
        prefs: android.content.SharedPreferences,
        p: String,
        day: String
    ) {
        val storedDay = prefs.getString("${p}quests_day", "")
        if (storedDay != day) {
            val editor = prefs.edit().putString("${p}quests_day", day)
            QuestCatalog.all.filter { it.period == QuestPeriod.DAILY }.forEach { def ->
                editor.putInt("${p}q_prog_${def.id}", 0)
            }
            editor.apply()
        }
    }
}
