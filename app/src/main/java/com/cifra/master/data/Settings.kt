package com.cifra.master.data

import android.content.Context
import com.cifra.master.music.Tuning
import com.cifra.master.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ChordNotation(val label: String) { BRAZILIAN("Brasileira (7M, m7(b5), °)"), AMERICAN("Americana (maj7, m7b5, dim7)") }

data class AppSettings(
    val tuningId: String = Tuning.STANDARD.id,
    val leftHanded: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val notation: ChordNotation = ChordNotation.BRAZILIAN,
    val steelStrings: Boolean = false,
    val stageFontSize: Int = 22,
    val showNoteNames: Boolean = true,
    val a4: Int = 440,
    val onboardingDone: Boolean = false,
) {
    val tuning: Tuning get() = Tuning.byId(tuningId)
}

/** Preferências locais (SharedPreferences) expostas como StateFlow. */
class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("cifra_master_settings", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    val state: StateFlow<AppSettings> = _state.asStateFlow()

    private fun load() = AppSettings(
        tuningId = prefs.getString("tuning", Tuning.STANDARD.id)!!,
        leftHanded = prefs.getBoolean("leftHanded", false),
        themeMode = runCatching { ThemeMode.valueOf(prefs.getString("theme", ThemeMode.SYSTEM.name)!!) }.getOrDefault(ThemeMode.SYSTEM),
        notation = runCatching { ChordNotation.valueOf(prefs.getString("notation", ChordNotation.BRAZILIAN.name)!!) }.getOrDefault(ChordNotation.BRAZILIAN),
        steelStrings = prefs.getBoolean("steel", false),
        stageFontSize = prefs.getInt("stageFont", 22),
        showNoteNames = prefs.getBoolean("noteNames", true),
        a4 = prefs.getInt("a4", 440),
        onboardingDone = prefs.getBoolean("onboarding", false),
    )

    fun update(transform: (AppSettings) -> AppSettings) {
        val s = transform(_state.value)
        prefs.edit()
            .putString("tuning", s.tuningId)
            .putBoolean("leftHanded", s.leftHanded)
            .putString("theme", s.themeMode.name)
            .putString("notation", s.notation.name)
            .putBoolean("steel", s.steelStrings)
            .putInt("stageFont", s.stageFontSize)
            .putBoolean("noteNames", s.showNoteNames)
            .putInt("a4", s.a4)
            .putBoolean("onboarding", s.onboardingDone)
            .apply()
        _state.value = s
    }
}
