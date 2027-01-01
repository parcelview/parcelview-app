package dev.parcelview.core.storage.preferences

import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PreferencesStoreRealTest {

    private val store = PreferencesStoreReal(MapSettings())

    @Test
    fun missingKeyIsNull() {
        assertNull(store.getString("server"))
    }

    @Test
    fun putThenGetReturnsValue() {
        store.putString("server", "https://example.com")
        assertEquals("https://example.com", store.getString("server"))
    }

    @Test
    fun removeDeletesValue() {
        store.putString("server", "https://example.com")
        store.remove("server")
        assertNull(store.getString("server"))
    }
}
