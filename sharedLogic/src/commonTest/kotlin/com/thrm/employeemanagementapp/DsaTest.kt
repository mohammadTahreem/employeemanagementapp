package com.thrm.employeemanagementapp

import com.thrm.employeemanagementapp.domain.dsa.DuplicateIndex
import com.thrm.employeemanagementapp.domain.dsa.EmployeeSearchTrie
import com.thrm.employeemanagementapp.domain.dsa.MinHeap
import com.thrm.employeemanagementapp.domain.dsa.RecentlyViewedQueue
import com.thrm.employeemanagementapp.domain.dsa.UndoDeleteStack
import com.thrm.employeemanagementapp.domain.dsa.topNBySalary
import com.thrm.employeemanagementapp.domain.model.Department
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DsaTest {

    @Test
    fun duplicateIndexDetectsEmailPhoneAndNameCaseInsensitively() {
        val index = DuplicateIndex()
        index.populate(
            listOf(
                testEmployee(id = 1L, fullName = "Alice Johnson", email = "alice@company.com", phone = "9876543210"),
            )
        )

        assertTrue(index.isDuplicate("ALICE@COMPANY.COM", "1112223333"))
        assertTrue(index.isDuplicate("other@company.com", "9876543210"))
        assertFalse(index.isDuplicate("bob@company.com", "1112223333"))
    }

    @Test
    fun duplicateIndexExcludesSelfWhenEditingAndUpdatesOnDelete() {
        val index = DuplicateIndex()
        val alice = testEmployee(id = 1L, fullName = "Alice Johnson", email = "alice@company.com", phone = "9876543210")
        val bob = testEmployee(id = 2L, fullName = "Bob Builder", email = "bob@company.com", phone = "9998887776")
        index.populate(listOf(alice, bob))

        val editSelf = index.checkDuplicate(
            email = "alice@company.com",
            normalizedPhone = "9876543210",
            fullName = "Alice Johnson",
            excludeEmployeeId = 1L,
        )
        assertFalse(editSelf.hasAnyDuplicate)

        val conflictWithBob = index.checkDuplicate(
            email = "bob@company.com",
            normalizedPhone = "9876543210",
            fullName = "Alice Johnson",
            excludeEmployeeId = 1L,
        )
        assertTrue(conflictWithBob.duplicateEmail)
        assertFalse(conflictWithBob.duplicatePhone)

        index.onDelete(bob)
        assertFalse(index.isDuplicate("bob@company.com", "9998887776"))
    }

    @Test
    fun minHeapPollsInAscendingOrder() {
        val heap = MinHeap<Int>(naturalOrder())
        listOf(42, 7, 19, 3, 25, 11).forEach { heap.add(it) }
        val drained = buildList {
            while (!heap.isEmpty()) add(heap.poll()!!)
        }
        assertEquals(listOf(3, 7, 11, 19, 25, 42), drained)
    }

    @Test
    fun topNBySalaryReturnsDescendingTopNWithHeap() {
        val employees = (1..12).map { i ->
            testEmployee(id = i.toLong(), fullName = "Emp $i", email = "emp$i@co.com", phone = "90000000${i.toString().padStart(2, '0')}", salary = i * 10_000.0)
        }
        val top5 = topNBySalary(employees, n = 5)
        assertEquals(listOf(120_000.0, 110_000.0, 100_000.0, 90_000.0, 80_000.0), top5.map { it.salary })

        val top3 = topNBySalary(employees, n = 3)
        assertEquals(listOf(12L, 11L, 10L), top3.map { it.id })
    }

    @Test
    fun topNBySalaryHandlesSmallAndEmptyInputs() {
        assertEquals(emptyList(), topNBySalary(emptyList(), 5))
        val two = listOf(
            testEmployee(id = 1L, salary = 50_000.0),
            testEmployee(id = 2L, email = "b@co.com", phone = "9111111111", salary = 80_000.0),
        )
        assertEquals(listOf(2L, 1L), topNBySalary(two, n = 5).map { it.id })
    }

    @Test
    fun undoDeleteStackMaintainsLifoOrderAndCapsAtMaxDepth() {
        val stack = UndoDeleteStack(maxDepth = 10)
        (1..12).forEach { i ->
            stack.push(testEmployee(id = i.toLong(), fullName = "User $i"))
        }
        assertEquals(10, stack.size)
        assertEquals(12L, stack.pop()?.id)
        assertEquals(11L, stack.pop()?.id)
        repeat(8) { stack.pop() }
        assertNull(stack.pop())
    }

    @Test
    fun searchTrieMatchesPrefixesAcrossNameEmailAndDepartment() {
        val trie = EmployeeSearchTrie()
        trie.rebuild(
            listOf(
                testEmployee(id = 1L, fullName = "Alice Johnson", email = "alice@acme.com", department = Department.ENGINEERING),
                testEmployee(id = 2L, fullName = "Alan Walker", email = "alan@acme.com", department = Department.DESIGN),
                testEmployee(id = 3L, fullName = "Priya Nair", email = "priya@acme.com", department = Department.ENGINEERING),
            )
        )

        assertEquals(setOf(1L, 2L), trie.searchEmployeeIds("al"))
        assertEquals(setOf(1L, 3L), trie.searchEmployeeIds("eng"))
        assertEquals(setOf(3L), trie.searchEmployeeIds("nair"))
        assertTrue(trie.suggestTerms("al", limit = 5).any { it.contains("Alice", ignoreCase = true) })
    }

    @Test
    fun recentlyViewedQueueDeduplicatesAndCapsCapacity() {
        val queue = RecentlyViewedQueue(maxCapacity = 3)
        queue.recordView(1L)
        queue.recordView(2L)
        queue.recordView(3L)
        queue.recordView(1L) // promote 1L to front
        assertEquals(listOf(1L, 3L, 2L), queue.items())

        queue.recordView(4L) // evicts 2L
        assertEquals(listOf(4L, 1L, 3L), queue.items())
    }
}
