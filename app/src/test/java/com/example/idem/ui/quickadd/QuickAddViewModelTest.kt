package com.example.idem.ui.quickadd

import com.example.idem.FakeClock
import com.example.idem.InMemoryKeyValueStore
import com.example.idem.core.Dates
import com.example.idem.data.repository.LabelRepository
import com.example.idem.data.repository.RecordRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickAddViewModelTest {

    private val day = Dates.fromDate(2026, 11, 5)
    private val clock = FakeClock(Dates.atTime(day, 20, 45))
    private val labels = LabelRepository(InMemoryKeyValueStore())
    private val records = RecordRepository(InMemoryKeyValueStore())
    private val vm = QuickAddViewModel(records, labels, clock)

    private val study = labels.mainLabels.value.first { it.name == "Study" }
    private val phone = labels.mainLabels.value.first { it.name == "Phone" }
    private val classSub = labels.subLabels.value.first { it.name == "Class" }

    @Test
    fun saveWithoutMainLabel_doesNothing() {
        assertNull(vm.saveNow())
        assertTrue(records.records.value.isEmpty())
    }

    @Test
    fun saveStoresSelectedMainSubAndCurrentTime() {
        vm.selectMain(study)
        vm.selectSub(classSub)

        val record = vm.saveNow()!!

        assertEquals("Study", record.mainName)
        assertEquals("Class", record.subName)
        assertEquals(clock.now(), record.timestamp)
        assertEquals(listOf(record), records.records.value)
    }

    @Test
    fun changingMainClearsSubFromAnotherParent() {
        vm.selectMain(study)
        vm.selectSub(classSub)
        vm.selectMain(phone)

        assertNull(vm.selectedSub)
    }

    @Test
    fun tappingSelectedSubTwiceClearsIt() {
        vm.selectMain(study)
        vm.selectSub(classSub)
        vm.selectSub(classSub)

        assertNull(vm.selectedSub)
    }
}
