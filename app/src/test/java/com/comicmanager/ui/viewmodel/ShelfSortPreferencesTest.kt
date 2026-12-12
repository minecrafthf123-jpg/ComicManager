package com.comicmanager.ui.viewmodel

import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.lang.reflect.Proxy

class ShelfSortPreferencesTest {
    @Test
    fun recreatingThePreferenceReaderRestoresEverySortModeByName() {
        val backing = PreferenceMemory()
        for (mode in SortMode.entries) {
            ShelfSortPreferences(backing.preferences).write(mode)
            assertEquals(mode.name, backing.values.values.single())
            assertEquals(mode, ShelfSortPreferences(backing.preferences).read())
        }
    }

    @Test
    fun upgradesWithoutSavedPreferenceKeepThePreviousDefault() {
        assertEquals(SortMode.TIME_DESC, ShelfSortPreferences(PreferenceMemory().preferences).read())
    }

    @Test
    fun unknownOrWrongTypePreferenceDoesNotBreakStartup() {
        val backing = PreferenceMemory()
        ShelfSortPreferences(backing.preferences).write(SortMode.NAME_NUM_ASC)
        val key = backing.values.keys.single()
        backing.values[key] = "REMOVED_MODE"
        assertEquals(SortMode.TIME_DESC, ShelfSortPreferences(backing.preferences).read())
        backing.values[key] = 42
        assertEquals(SortMode.TIME_DESC, ShelfSortPreferences(backing.preferences).read())
    }

    @Test
    fun manualOrdersPersistIndependentlyPerSortMode() {
        val backing = PreferenceMemory()
        val preferences = ShelfSortPreferences(backing.preferences)
        assertNull(preferences.readManualOrder(SortMode.TIME_ASC))
        val orders = mapOf(
            SortMode.TIME_DESC to listOf(8L, 42L, 10L),
            SortMode.TIME_ASC to listOf(42L, 10L, 8L),
            SortMode.NAME_NUM_ASC to emptyList(),
            SortMode.NAME_NUM_DESC to listOf(10L, 8L, 42L)
        )
        orders.forEach { (mode, order) -> preferences.writeManualOrder(mode, order) }
        assertEquals(orders, ShelfSortPreferences(backing.preferences).readManualOrders())
    }

    @Test
    fun manualOrderIgnoresMalformedOrDuplicatedIds() {
        val backing = PreferenceMemory()
        val preferences = ShelfSortPreferences(backing.preferences)
        preferences.writeManualOrder(SortMode.TIME_ASC, listOf(1L))
        backing.values[backing.values.keys.single()] = "3,oops,3,-1,0,2"
        assertEquals(listOf(3L, 2L), preferences.readManualOrder(SortMode.TIME_ASC))
    }

    @Test
    fun upgradingCustomModeRestoresItsOrderUnderRecentlyImported() {
        val backing = PreferenceMemory()
        backing.values["sort_mode"] = "CUSTOM"
        backing.values["custom_order"] = "42,10,8"

        val upgraded = ShelfSortPreferences(backing.preferences)
        assertEquals(SortMode.TIME_DESC, upgraded.read())
        assertEquals(mapOf(SortMode.TIME_DESC to listOf(42L, 10L, 8L)), upgraded.readManualOrders())
        assertEquals(SortMode.TIME_DESC.name, backing.values["sort_mode"])
        assertNull(backing.values["custom_order"])
    }

    @Test
    fun migratingSavedOrderKeepsAnAlreadySelectedOrdinarySort() {
        val backing = PreferenceMemory()
        backing.values["sort_mode"] = SortMode.NAME_NUM_ASC.name
        backing.values["custom_order"] = "42,10,8"

        val upgraded = ShelfSortPreferences(backing.preferences)
        assertEquals(SortMode.NAME_NUM_ASC, upgraded.read())
        assertEquals(listOf(42L, 10L, 8L), upgraded.readManualOrder(SortMode.TIME_DESC))
        assertNull(upgraded.readManualOrder(SortMode.NAME_NUM_ASC))
    }

    private class PreferenceMemory {
        val values = mutableMapOf<String, Any?>()
        val preferences = Proxy.newProxyInstance(
            SharedPreferences::class.java.classLoader,
            arrayOf(SharedPreferences::class.java)
        ) { _, method, arguments ->
            when (method.name) {
                "getString" -> {
                    val value = values[arguments!![0] as String] ?: arguments[1]
                    if (value != null && value !is String) throw ClassCastException()
                    value
                }
                "edit" -> editor()
                else -> error("Unexpected preference call: ${method.name}")
            }
        } as SharedPreferences

        private fun editor(): SharedPreferences.Editor {
            val pending = mutableMapOf<String, Any?>()
            return Proxy.newProxyInstance(
                SharedPreferences.Editor::class.java.classLoader,
                arrayOf(SharedPreferences.Editor::class.java)
            ) { proxy, method, arguments ->
                when (method.name) {
                    "putString" -> {
                        pending[arguments!![0] as String] = arguments[1]
                        proxy
                    }
                    "remove" -> {
                        pending[arguments!![0] as String] = null
                        proxy
                    }
                    "apply" -> {
                        pending.forEach { (key, value) ->
                            if (value == null) values.remove(key) else values[key] = value
                        }
                        null
                    }
                    else -> error("Unexpected editor call: ${method.name}")
                }
            } as SharedPreferences.Editor
        }
    }
}
