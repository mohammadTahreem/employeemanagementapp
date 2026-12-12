package com.thrm.employeemanagementapp.domain.dsa

import com.thrm.employeemanagementapp.domain.model.Employee

/**
 * Bounded LIFO stack backed by [ArrayDeque] to support Undo Delete (max depth = 10).
 *
 * Time complexity:
 * - [push]: O(1) amortized (removes oldest bottom entry in O(1) via ArrayDeque.removeFirst when full)
 * - [pop]: O(1)
 * - [peek]: O(1)
 *
 * Space complexity: O(k) where k <= [maxDepth] (bounded O(1), default 10).
 */
class UndoDeleteStack(
    private val maxDepth: Int = DEFAULT_MAX_DEPTH,
) {
    private val stack = ArrayDeque<Employee>()

    val size: Int get() = stack.size

    fun isEmpty(): Boolean = stack.isEmpty()

    /**
     * Pushes [employee] onto the top of the stack in O(1) time.
     * Evicts the oldest entry if [maxDepth] is reached.
     */
    fun push(employee: Employee) {
        if (maxDepth <= 0) return
        if (stack.size >= maxDepth) {
            stack.removeFirst()
        }
        stack.addLast(employee)
    }

    /**
     * Pops and returns the most recently deleted employee in O(1) time, or null if empty.
     */
    fun pop(): Employee? = stack.removeLastOrNull()

    fun peek(): Employee? = stack.lastOrNull()

    fun clear() {
        stack.clear()
    }

    companion object {
        const val DEFAULT_MAX_DEPTH = 10
        const val UNDO_SNACKBAR_DURATION_MS = 5_000L
    }
}
