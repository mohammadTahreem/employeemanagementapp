package com.thrm.employeemanagementapp.domain.dsa

import com.thrm.employeemanagementapp.domain.model.Employee

/**
 * Pure Kotlin Multiplatform binary min-heap implementation (replaces JVM-only PriorityQueue).
 *
 * Time complexity:
 * - [add]: O(log k) where k = heap size
 * - [poll]: O(log k)
 * - [peek]: O(1)
 *
 * Space complexity: O(k)
 */
class MinHeap<T>(
    private val comparator: Comparator<T>,
) {
    private val elements = mutableListOf<T>()

    val size: Int get() = elements.size

    fun isEmpty(): Boolean = elements.isEmpty()

    fun peek(): T? = elements.firstOrNull()

    fun add(item: T) {
        elements.add(item)
        siftUp(elements.lastIndex)
    }

    fun poll(): T? {
        if (elements.isEmpty()) return null
        val top = elements[0]
        val last = elements.removeAt(elements.lastIndex)
        if (elements.isNotEmpty()) {
            elements[0] = last
            siftDown(0)
        }
        return top
    }

    fun toList(): List<T> = elements.toList()

    private fun siftUp(startIndex: Int) {
        var index = startIndex
        while (index > 0) {
            val parent = (index - 1) / 2
            if (comparator.compare(elements[index], elements[parent]) < 0) {
                swap(index, parent)
                index = parent
            } else {
                break
            }
        }
    }

    private fun siftDown(startIndex: Int) {
        var index = startIndex
        val count = elements.size
        while (true) {
            val left = 2 * index + 1
            val right = 2 * index + 2
            var smallest = index
            if (left < count && comparator.compare(elements[left], elements[smallest]) < 0) {
                smallest = left
            }
            if (right < count && comparator.compare(elements[right], elements[smallest]) < 0) {
                smallest = right
            }
            if (smallest != index) {
                swap(index, smallest)
                index = smallest
            } else {
                break
            }
        }
    }

    private fun swap(i: Int, j: Int) {
        val tmp = elements[i]
        elements[i] = elements[j]
        elements[j] = tmp
    }
}

object TopEarnersConfig {
    const val DEFAULT_TOP_N = 5
    const val MIN_TOP_N = 1
    const val MAX_TOP_N = 10
}

/**
 * Returns the top [n] employees by salary using a fixed-size min-heap of size [n].
 *
 * Time complexity: O(m log n) where m = total employees, n = top count.
 * Space complexity: O(n) — the heap holds at most n entries.
 *
 * Why not sort? Full sorting takes O(m log m) time and O(m) space. When n << m
 * (e.g., n = 5, m = 500), maintaining a min-heap of size n avoids sorting the
 * lower m - n elements and uses bounded O(n) extra space.
 */
fun topNBySalary(
    employees: List<Employee>,
    n: Int = TopEarnersConfig.DEFAULT_TOP_N,
): List<Employee> {
    if (n <= 0 || employees.isEmpty()) return emptyList()
    val minHeap = MinHeap<Employee>(
        compareBy<Employee> { it.salary }.thenByDescending { it.id }
    )
    for (emp in employees) {
        if (minHeap.size < n) {
            minHeap.add(emp)
        } else {
            val smallestTop = minHeap.peek()
            if (smallestTop != null && emp.salary > smallestTop.salary) {
                minHeap.poll()
                minHeap.add(emp)
            }
        }
    }
    return minHeap.toList().sortedByDescending { it.salary }
}
