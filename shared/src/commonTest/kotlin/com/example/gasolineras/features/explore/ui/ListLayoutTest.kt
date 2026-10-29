package com.example.gasolineras.features.explore.ui

import com.example.gasolineras.features.explore.domain.PriceGroup
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ListLayoutTest {
    private fun group(from: Int, size: Int) = PriceGroup(from, size, price = 1.599)

    // ------------------------------------------------------------------ native ad positions

    @Test
    fun `given no groups when placing the native ads then they go after 5 and then every 15`() {
        assertEquals(listOf(5, 20, 35), nativeAdPositions(emptyList(), total = 50))
    }

    @Test
    fun `given a list that ends at the position when placing the native ads then none goes at the end`() {
        assertEquals(emptyList(), nativeAdPositions(emptyList(), total = 5))
        assertEquals(listOf(5), nativeAdPositions(emptyList(), total = 6))
    }

    @Test
    fun `given the first position inside a group when placing the native ads then it moves to the end of the group`() {
        // Group on rows 3 to 8: the ad that would go after row 4 goes after row 8, and the next ones count from there.
        assertEquals(listOf(9, 24, 39), nativeAdPositions(listOf(group(from = 3, size = 6)), total = 50))
    }

    @Test
    fun `given a position at the edge of a group when placing the native ads then it stays between groups`() {
        assertEquals(listOf(5, 20, 35), nativeAdPositions(listOf(group(from = 5, size = 3)), total = 40))
        assertEquals(listOf(5, 20, 35), nativeAdPositions(listOf(group(from = 2, size = 3)), total = 40))
    }

    @Test
    fun `given a group that runs to the end of the list when placing the native ads then none is placed in it`() {
        assertEquals(emptyList(), nativeAdPositions(listOf(group(from = 3, size = 10)), total = 13))
    }

    @Test
    fun `given a later position inside another group when placing the native ads then each one is moved`() {
        val groups = listOf(group(from = 3, size = 6), group(from = 20, size = 8))
        // 5 -> 9; 9 + 15 = 24 is inside 20..27 -> 28; 28 + 15 = 43.
        assertEquals(listOf(9, 28, 43), nativeAdPositions(groups, total = 50))
    }

    // ------------------------------------------------------------------ entries

    @Test
    fun `given no groups and no ads when listing entries then every row is one segment`() {
        val entries = listEntries(total = 3, groups = emptyList(), adPositions = emptyList())
        assertEquals(listOf(ListEntry.Row(0, 0, 3), ListEntry.Row(1, 1, 3), ListEntry.Row(2, 2, 3)), entries)
    }

    @Test
    fun `given a group when listing entries then it has a header and its own segment`() {
        val g = group(from = 1, size = 2)
        val entries = listEntries(total = 5, groups = listOf(g), adPositions = emptyList())
        assertEquals(
            listOf(
                ListEntry.Row(0, 0, 1),
                ListEntry.Header(g),
                ListEntry.Row(1, 0, 2),
                ListEntry.Row(2, 1, 2),
                ListEntry.Row(3, 0, 2),
                ListEntry.Row(4, 1, 2)
            ),
            entries
        )
    }

    @Test
    fun `given an ad when listing entries then it splits the segment`() {
        val entries = listEntries(total = 4, groups = emptyList(), adPositions = listOf(2))
        assertEquals(
            listOf(
                ListEntry.Row(0, 0, 2),
                ListEntry.Row(1, 1, 2),
                ListEntry.Ad(0),
                ListEntry.Row(2, 0, 2),
                ListEntry.Row(3, 1, 2)
            ),
            entries
        )
    }

    @Test
    fun `given an ad between two groups when listing entries then it comes before the next header`() {
        val first = group(from = 0, size = 2)
        val second = group(from = 2, size = 2)
        val entries = listEntries(total = 4, groups = listOf(first, second), adPositions = listOf(2))
        assertEquals(
            listOf(
                ListEntry.Header(first),
                ListEntry.Row(0, 0, 2),
                ListEntry.Row(1, 1, 2),
                ListEntry.Ad(0),
                ListEntry.Header(second),
                ListEntry.Row(2, 0, 2),
                ListEntry.Row(3, 1, 2)
            ),
            entries
        )
    }

    // ------------------------------------------------------------------ paging

    private val paged = listEntries(
        total = 40,
        groups = listOf(group(from = 18, size = 4)),
        adPositions = nativeAdPositions(listOf(group(from = 18, size = 4)), total = 40)
    )

    @Test
    fun `given a page that cuts a group when listing visible entries then the header keeps the whole size`() {
        val visible = visibleEntries(paged, visibleRows = 20)

        assertEquals(ListEntry.Row(19, 1, 4), visible.last())
        val header = visible.filterIsInstance<ListEntry.Header>().single()
        assertEquals(4, header.group.size)
    }

    @Test
    fun `given a page that ends before a group when listing visible entries then its header waits`() {
        val visible = visibleEntries(paged, visibleRows = 18)
        assertIs<ListEntry.Row>(visible.last())
        assertTrue(visible.none { it is ListEntry.Header })
    }

    @Test
    fun `given an ad at the end of the page when listing visible entries then it waits for the next row`() {
        val plain = listEntries(total = 30, groups = emptyList(), adPositions = listOf(5, 20))
        assertEquals(ListEntry.Row(19, 14, 15), visibleEntries(plain, visibleRows = 20).last())
        val next = visibleEntries(plain, visibleRows = 21)
        assertEquals(ListEntry.Ad(1), next[next.size - 2])
    }
}
