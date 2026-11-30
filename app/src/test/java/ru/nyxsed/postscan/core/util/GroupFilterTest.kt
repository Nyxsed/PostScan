package ru.nyxsed.postscan.core.util

import ru.nyxsed.postscan.stubGroup
import kotlin.test.Test
import kotlin.test.assertEquals

class GroupFilterTest {

    private val manga = stubGroup(groupId = 1L, name = "Манга дня", screenName = "daily_manga")
    private val art = stubGroup(groupId = 2L, name = "Art", screenName = "club2")
    private val groups = listOf(manga, art)

    @Test
    fun `blank query keeps all groups`() {
        assertEquals(groups, groups.filterByQuery("  "))
    }

    @Test
    fun `name is matched ignoring case and surrounding spaces`() {
        assertEquals(listOf(manga), groups.filterByQuery(" МАНГА "))
    }

    @Test
    fun `screen name is matched`() {
        assertEquals(listOf(art), groups.filterByQuery("Club"))
    }

    @Test
    fun `unknown query gives empty list`() {
        assertEquals(emptyList(), groups.filterByQuery("nothing"))
    }
}
