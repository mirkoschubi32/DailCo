package de.dailco.app

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class ShoppingNavigationTest {
    private val items = listOf(
        ShoppingItem("1", "Apfel", category = "Obst"),
        ShoppingItem("2", "Birne", category = "Obst"),
        ShoppingItem("3", "Brot", prioritized = true),
        ShoppingItem("4", "Milch"),
        ShoppingItem("5", "Gurke", category = "Gemüse")
    )

    private fun groups(query: String) = shoppingGroups(
        items.filter { noteMatches(it.title, query) || noteMatches(it.category, query) },
        listOf("Gemüse", "Leer", "Obst"), true, Locale.GERMAN
    )

    @Test fun headingsIncludeMarkedAndUncategorizedInDisplayOrder() {
        val all = groups("")
        assertEquals(listOf("priority", "category:Gemüse", "category:Obst", "category:"), all.map { it.key })
        assertEquals(listOf(0, 2, 4, 7), shoppingHeaderIndices(all))
    }

    @Test fun searchRecomputesPositionsWithoutEmptyGroups() {
        assertEquals(listOf(0, 2, 4), shoppingHeaderIndices(groups("r")))
        assertEquals(listOf(0), shoppingHeaderIndices(groups("Obst")))
        assertEquals(emptyList<Int>(), shoppingHeaderIndices(groups("xyz")))
    }
}
