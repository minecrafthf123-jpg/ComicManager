package com.comicmanager.ui.viewmodel

import android.content.SharedPreferences

/** Enum names stay stable when later versions add or rearrange sort modes. */
class ShelfSortPreferences(private val preferences: SharedPreferences) {
    init {
        migrateLegacyCustomOrder()
    }

    fun read(): SortMode {
        val saved = readString(KEY_SORT_MODE)
        return SortMode.entries.firstOrNull { it.name == saved } ?: SortMode.TIME_DESC
    }

    fun write(mode: SortMode) {
        preferences.edit().putString(KEY_SORT_MODE, mode.name).apply()
    }

    internal fun readManualOrders(): Map<SortMode, List<Long>> = buildMap {
        SortMode.entries.forEach { mode -> readManualOrder(mode)?.let { put(mode, it) } }
    }

    internal fun readManualOrder(mode: SortMode): List<Long>? = readString(manualOrderKey(mode))?.split(',')
        ?.mapNotNull { it.toLongOrNull()?.takeIf { id -> id > 0 } }
        ?.distinct()

    internal fun writeManualOrder(mode: SortMode, ids: List<Long>) {
        preferences.edit().putString(manualOrderKey(mode), ids.joinToString(",")).apply()
    }

    private fun migrateLegacyCustomOrder() {
        val legacyOrder = readString(LEGACY_CUSTOM_ORDER)
        val wasCustom = readString(KEY_SORT_MODE) == LEGACY_CUSTOM_MODE
        if (legacyOrder == null && !wasCustom) return

        val defaultOrderKey = manualOrderKey(SortMode.TIME_DESC)
        val editor = preferences.edit().remove(LEGACY_CUSTOM_ORDER)
        if (legacyOrder != null && readString(defaultOrderKey) == null) {
            editor.putString(defaultOrderKey, legacyOrder)
        }
        if (wasCustom) editor.putString(KEY_SORT_MODE, SortMode.TIME_DESC.name)
        editor.apply()
    }

    private fun manualOrderKey(mode: SortMode): String = "manual_order_${mode.name}"

    private fun readString(key: String): String? = try {
        preferences.getString(key, null)
    } catch (_: ClassCastException) {
        null
    }

    companion object {
        const val FILE_NAME = "shelf_preferences"
        private const val KEY_SORT_MODE = "sort_mode"
        private const val LEGACY_CUSTOM_MODE = "CUSTOM"
        private const val LEGACY_CUSTOM_ORDER = "custom_order"
    }
}
