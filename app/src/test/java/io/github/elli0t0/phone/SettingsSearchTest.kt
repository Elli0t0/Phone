package io.github.elli0t0.phone

import io.github.elli0t0.phone.feature.settings.ResolvedSettingEntry
import io.github.elli0t0.phone.feature.settings.SettingEntry
import io.github.elli0t0.phone.feature.settings.SettingsDialogState
import io.github.elli0t0.phone.feature.settings.SettingsPage
import io.github.elli0t0.phone.feature.settings.allSettingEntries
import io.github.elli0t0.phone.feature.settings.normalizeSearchText
import io.github.elli0t0.phone.feature.settings.openSettingsPage
import io.github.elli0t0.phone.feature.settings.searchSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsSearchTest {

    private fun resolved(
        id: String,
        title: String,
        keywords: String = "",
        section: String = "",
        glassOnly: Boolean = false,
        minimalPage: SettingsPage? = null
    ): ResolvedSettingEntry {
        val entry = SettingEntry(
            id = id,
            titleRes = 0,
            sectionRes = 0,
            page = SettingsPage.MAIN,
            glassOnly = glassOnly,
            minimalPage = minimalPage
        )
        return ResolvedSettingEntry(entry, title, keywords, section)
    }

    @Test
    fun search_hidesGlassOnlyEntriesInMinimalMode() {
        val entries = listOf(
            resolved("glass_row", "Liquid glass", glassOnly = true),
            resolved("plain_row", "Liquid glass")
        )
        assertEquals(
            listOf("plain_row"),
            searchSettings("glass", entries, minimalMode = true).map { it.entry.id }
        )
        assertEquals(
            listOf("glass_row", "plain_row"),
            searchSettings("glass", entries, minimalMode = false).map { it.entry.id }
        )
    }

    @Test
    fun search_dualRowsOpenOldPageInMinimalMode() {
        val entries = listOf(
            resolved("density", "List density", minimalPage = SettingsPage.LAYOUT_NAV)
        )
        assertEquals(
            listOf(SettingsPage.LAYOUT_NAV),
            searchSettings("density", entries, minimalMode = true).map { it.entry.page }
        )
        assertEquals(
            listOf(SettingsPage.MAIN),
            searchSettings("density", entries, minimalMode = false).map { it.entry.page }
        )
    }

    @Test
    fun registry_movedRowsPointToGlassCustomize() {
        val byId = allSettingEntries.associateBy { it.id }
        val moved = listOf(
            "app_style", "accent", "pure_black", "header_size", "app_background",
            "glass_master", "glass_intensity", "reduce_transparency", "glass_dynamic_highlights",
            "keypad_style", "key_style", "quick_call_style",
            "bottom_labels", "bottom_bar_style", "bottom_bar_size", "bottom_bar_shrink",
            "list_density", "animations", "answer_style", "call_background"
        )
        for (id in moved) {
            assertEquals("page for $id", SettingsPage.GLASS_CUSTOMIZE, byId[id]?.page)
        }
        // The old Liquid glass row is gone; its entry is the Customize row.
        assertTrue(byId["nav_glass"] == null)
        assertEquals(SettingsPage.APPEARANCE, byId["customize_look"]?.page)
        assertTrue(byId["customize_look"]?.glassOnly == true)
        // Dual rows keep their Minimal page.
        assertEquals(SettingsPage.LAYOUT_NAV, byId["list_density"]?.minimalPage)
        assertEquals(SettingsPage.LAYOUT_NAV, byId["animations"]?.minimalPage)
        assertEquals(SettingsPage.CALLS, byId["answer_style"]?.minimalPage)
        assertEquals(SettingsPage.CALLS, byId["call_background"]?.minimalPage)
    }

    @Test
    fun normalize_unifiesArabicYehAndKaf() {
        assertEquals("ی", normalizeSearchText("ي"))
        assertEquals("ک", normalizeSearchText("ك"))
    }

    @Test
    fun normalize_stripsTashkeelAndJoiners() {
        assertEquals("سلام", normalizeSearchText("سَلَام"))
        assertEquals("نیمفاصله", normalizeSearchText("نیم‌فاصله"))
    }

    @Test
    fun normalize_mapsArabicAndPersianDigits() {
        assertEquals("0123", normalizeSearchText("٠١٢٣"))
        assertEquals("0123", normalizeSearchText("۰۱۲۳"))
    }

    @Test
    fun search_requiresAllTokens() {
        val entries = listOf(
            resolved("a", "Glass bottom bar", section = "Liquid glass"),
            resolved("b", "Glass cards", section = "Liquid glass")
        )
        val results = searchSettings("glass bottom", entries)
        assertEquals(listOf("a"), results.map { it.entry.id })
    }

    @Test
    fun search_titlePrefixMatchesFirst() {
        val entries = listOf(
            resolved("a", "Reduce transparency", keywords = "glass"),
            resolved("b", "Glass cards", section = "Liquid glass")
        )
        val results = searchSettings("glass", entries)
        assertEquals(listOf("b", "a"), results.map { it.entry.id })
    }

    @Test
    fun search_matchesKeywordsAndSection() {
        val entries = listOf(
            resolved("a", "Pair", keywords = "wireless debugging wifi", section = "Call recording")
        )
        assertEquals(
            listOf("a"),
            searchSettings("wifi", entries).map { it.entry.id }
        )
        assertEquals(
            listOf("a"),
            searchSettings("recording pair", entries).map { it.entry.id }
        )
    }

    @Test
    fun search_emptyQueryMatchesNothing() {
        val entries = listOf(resolved("a", "Theme"))
        assertTrue(searchSettings("", entries).isEmpty())
        assertTrue(searchSettings("   ", entries).isEmpty())
    }

    @Test
    fun registry_idsAreUnique() {
        val ids = allSettingEntries.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun registry_anchorsAreUniquePerPage() {
        val anchored = allSettingEntries.mapNotNull { entry ->
            entry.anchor?.let { entry.page to it }
        }
        assertEquals(anchored.size, anchored.toSet().size)
    }

    @Test
    fun registry_everyPageOpensAFlag() {
        for (page in SettingsPage.entries) {
            if (page == SettingsPage.MAIN) continue
            val dialogs = SettingsDialogState()
            openSettingsPage(dialogs, page)
            val opened = dialogs.showAppearancePage || dialogs.showGlassCustomizePage ||
                dialogs.showLayoutNavPage || dialogs.showKeypadPage || dialogs.showCallsPage ||
                dialogs.showContactsPage || dialogs.showPrivacyPage ||
                dialogs.showAboutPage || dialogs.showAppStylePage ||
                dialogs.showKeypadStylePage ||
                dialogs.showGlassStudioPage || dialogs.showCallBackgroundPage ||
                dialogs.showBlockedNumbers || dialogs.showRecordingPage ||
                dialogs.showAnswerStylePage || dialogs.showAppBackgroundPage ||
                dialogs.showSpeedDialPage || dialogs.showSpamPage
            assertTrue("no flag opens for $page", opened)
        }
    }

    @Test
    fun registry_everyEntryHasATitleAndSection() {
        for (entry in allSettingEntries) {
            assertTrue("titleRes is 0 for ${entry.id}", entry.titleRes != 0)
            assertTrue("sectionRes is 0 for ${entry.id}", entry.sectionRes != 0)
        }
    }
}
