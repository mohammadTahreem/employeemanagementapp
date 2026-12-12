package com.thrm.employeemanagementapp.domain.dsa

import com.thrm.employeemanagementapp.domain.model.Employee

/**
 * Prefix Trie indexing employee names, emails, and departments for instant autocomplete
 * suggestions and prefix-based employee ID lookup.
 *
 * Time complexity:
 * - [insertTerm]: O(L) where L = length of indexed token
 * - [rebuild]: O(n * W) where n = employees, W = total token characters per employee
 * - [searchEmployeeIds] / [suggestTerms]: O(P + K) where P = query prefix length and
 *   K = size of subtree visited up to result limit
 *
 * Space complexity: O(T) where T = total characters across unique indexed token prefixes.
 */
class EmployeeSearchTrie {
    private class TrieNode {
        val children = HashMap<Char, TrieNode>()
        val employeeIds = LinkedHashSet<Long>()
        val terminalTerms = LinkedHashSet<String>()
    }

    private var root = TrieNode()

    /**
     * Rebuilds the Trie from [employees].
     * Time complexity: O(n * W), Space complexity: O(T).
     */
    fun rebuild(employees: List<Employee>) {
        root = TrieNode()
        for (emp in employees) {
            val tokens = buildSet {
                add(emp.fullName.trim())
                emp.fullName.trim().split(Regex("\\s+")).forEach { if (it.isNotBlank()) add(it) }
                add(emp.email.trim())
                add(emp.department.displayName)
                add(emp.department.shortCode)
            }
            for (token in tokens) {
                insertTerm(token, emp.id)
            }
        }
    }

    /**
     * Inserts a searchable [term] associated with [employeeId] in O(L) time.
     */
    fun insertTerm(term: String, employeeId: Long) {
        val normalized = term.trim().lowercase()
        if (normalized.isEmpty()) return
        var current = root
        for (ch in normalized) {
            current = current.children.getOrPut(ch) { TrieNode() }
            current.employeeIds.add(employeeId)
        }
        current.terminalTerms.add(term.trim())
    }

    /**
     * Returns matching employee IDs for [prefix] in O(P) time.
     */
    fun searchEmployeeIds(prefix: String): Set<Long> {
        val node = findNode(prefix) ?: return emptySet()
        return node.employeeIds.toSet()
    }

    /**
     * Returns up to [limit] autocomplete suggestions matching [prefix] in O(P + K) time.
     */
    fun suggestTerms(prefix: String, limit: Int = 6): List<String> {
        val normalized = prefix.trim().lowercase()
        if (normalized.isEmpty() || limit <= 0) return emptyList()
        val startNode = findNode(normalized) ?: return emptyList()
        val results = LinkedHashSet<String>()
        collectTerms(startNode, results, limit)
        return results.toList()
    }

    private fun findNode(prefix: String): TrieNode? {
        val normalized = prefix.trim().lowercase()
        if (normalized.isEmpty()) return null
        var current = root
        for (ch in normalized) {
            current = current.children[ch] ?: return null
        }
        return current
    }

    private fun collectTerms(
        node: TrieNode,
        results: LinkedHashSet<String>,
        limit: Int,
    ) {
        if (results.size >= limit) return
        for (term in node.terminalTerms) {
            results.add(term)
            if (results.size >= limit) return
        }
        for (child in node.children.values) {
            collectTerms(child, results, limit)
            if (results.size >= limit) return
        }
    }
}

/**
 * Bounded FIFO/LRU-style Queue backed by [ArrayDeque] for tracking recently viewed employee IDs.
 *
 * Time complexity:
 * - [recordView]: O(k) where k <= [maxCapacity] (bounded O(1) since k = 5)
 * - [remove]: O(k)
 * - [items]: O(k)
 *
 * Space complexity: O(k) where k <= [maxCapacity] (bounded O(1)).
 */
class RecentlyViewedQueue(
    private val maxCapacity: Int = DEFAULT_MAX_CAPACITY,
) {
    private val queue = ArrayDeque<Long>()

    fun recordView(employeeId: Long) {
        if (maxCapacity <= 0) return
        queue.remove(employeeId)
        if (queue.size >= maxCapacity) {
            queue.removeLast()
        }
        queue.addFirst(employeeId)
    }

    fun remove(employeeId: Long) {
        queue.remove(employeeId)
    }

    fun items(): List<Long> = queue.toList()

    fun clear() {
        queue.clear()
    }

    companion object {
        const val DEFAULT_MAX_CAPACITY = 5
    }
}
