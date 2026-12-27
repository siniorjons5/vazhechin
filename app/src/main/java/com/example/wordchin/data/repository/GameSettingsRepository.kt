package com.example.wordchin.data.repository

import com.example.wordchin.domain.model.GameSettings

/**
 * Repository interface for persisting and retrieving user game settings.
 */
interface GameSettingsRepository {
    fun getSettings(): GameSettings
    fun updateSettings(settings: GameSettings)
}

/**
 * In-memory implementation of GameSettingsRepository for Phase 0.
 * Can be substituted with SharedPreferences, DataStore, or Room in subsequent phases.
 */
class InMemoryGameSettingsRepository(
    initialSettings: GameSettings = GameSettings()
) : GameSettingsRepository {
    private var currentSettings: GameSettings = initialSettings

    override fun getSettings(): GameSettings = currentSettings

    override fun updateSettings(settings: GameSettings) {
        currentSettings = settings
    }
}
