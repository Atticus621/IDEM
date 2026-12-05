package com.example.idem.data.repository

import com.example.idem.InMemoryKeyValueStore
import com.example.idem.data.local.StoreKeys
import com.example.idem.data.model.Defaults
import com.example.idem.data.model.Label
import com.example.idem.data.model.LabelKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LabelRepositoryTest {

    private fun indexOf(list: List<com.example.idem.data.model.Label>, name: String) =
        list.indexOfFirst { it.name == name }

    @Test
    fun freshStore_loadsAndPersistsDefaults() {
        val store = InMemoryKeyValueStore()
        val repo = LabelRepository(store)
        assertEquals(Defaults.mainLabels, repo.mainLabels.value)
        assertTrue(store.contains(StoreKeys.MAIN_LABELS))
    }

    @Test
    fun intentionallyEmptyLabelList_staysEmptyAcrossRestart() {
        val store = InMemoryKeyValueStore()
        val repo = LabelRepository(store)
        while (repo.labels(LabelKind.Main).isNotEmpty()) {
            repo.delete(LabelKind.Main, 0)
        }
        assertEquals(emptyList<Label>(), repo.mainLabels.value)

        val reloaded = LabelRepository(store)
        assertEquals(emptyList<Label>(), reloaded.mainLabels.value)
    }

    @Test
    fun renamingMain_rewritesChildParents() {
        val repo = LabelRepository(InMemoryKeyValueStore())
        val index = indexOf(repo.labels(LabelKind.Main), "Sleep")
        assertEquals(OpResult.Success, repo.rename(LabelKind.Main, index, "Night"))

        assertTrue(repo.subLabels.value.any { it.name == "Nap" && it.parent == "Night" })
        assertTrue(repo.subLabels.value.none { it.parent == "Sleep" })
    }

    @Test
    fun deletingMain_detachesChildrenInsteadOfDeletingThem() {
        val repo = LabelRepository(InMemoryKeyValueStore())
        val index = indexOf(repo.labels(LabelKind.Main), "Sleep")
        repo.delete(LabelKind.Main, index)

        val nap = repo.subLabels.value.first { it.name == "Nap" }
        assertEquals("", nap.parent)
        assertTrue(repo.unassignedSubLabels().contains(nap))
    }

    @Test
    fun subLabels_areUniqueOnlyWithinTheirParent() {
        val repo = LabelRepository(InMemoryKeyValueStore())
        assertTrue(repo.add(LabelKind.Sub, "Nap", "#000000", parent = "Sleep") is OpResult.Failure)
        assertTrue(repo.add(LabelKind.Sub, "Nap", "#000000", parent = "Study") is OpResult.Success)
        assertTrue(repo.add(LabelKind.Sub, "Nap", "#000000", parent = "Study") is OpResult.Failure)
    }

    @Test
    fun subLabels_requireAParent() {
        val repo = LabelRepository(InMemoryKeyValueStore())
        assertTrue(repo.add(LabelKind.Sub, "Solo", "#000000") is OpResult.Failure)
    }

    @Test
    fun mainAndWeekNames_areUniqueCaseInsensitively() {
        val repo = LabelRepository(InMemoryKeyValueStore())
        assertTrue(repo.add(LabelKind.Main, "study", "#000000") is OpResult.Failure)
        assertTrue(repo.add(LabelKind.WeekCategory, "课程", "#000000") is OpResult.Failure)
        assertTrue(repo.add(LabelKind.WeekCategory, "社团", "#000000") is OpResult.Success)
    }

    @Test
    fun deleteThenRenameMissingIndex_isReported() {
        val repo = LabelRepository(InMemoryKeyValueStore())
        assertTrue(repo.rename(LabelKind.Main, 99, "X") is OpResult.Failure)
        assertTrue(repo.delete(LabelKind.Main, 99) is OpResult.Failure)
    }
}
