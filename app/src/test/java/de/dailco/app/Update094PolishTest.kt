package de.dailco.app

import org.junit.Assert.*
import org.junit.Test
import java.util.Locale

class Update094PolishTest {
    private val first=Location("Testort 1",48.0,9.0)
    private val second=Location("Testort 2",54.0,12.0)

    @Test fun locationsCanBeRemovedIndependentlyAndRemainRemovedAfterReload() {
        val start=Settings(location=first,secondLocation=second)
        val withoutFirst=start.withWeatherLocation(second=false,value=null)
        assertNull(withoutFirst.location)
        assertEquals(second,withoutFirst.secondLocation)
        assertEquals(withoutFirst,Settings.decode(withoutFirst.json().toString()))
        val withoutSecond=start.withWeatherLocation(second=true,value=null)
        assertEquals(first,withoutSecond.location)
        assertNull(withoutSecond.secondLocation)
        assertEquals(withoutSecond,Settings.decode(withoutSecond.json().toString()))
        val withoutBoth=withoutFirst.withWeatherLocation(second=true,value=null)
        assertNull(withoutBoth.location)
        assertNull(withoutBoth.secondLocation)
        assertEquals(withoutBoth,Settings.decode(withoutBoth.json().toString()))
        assertEquals(start,withoutFirst.withWeatherLocation(second=false,value=first))
    }

    @Test fun newShoppingItemsDefaultToMarkedForExistingInstallations() {
        val current=Settings(shoppingCategories=listOf("Vorrat"))
        val oldJson=current.json().apply{remove("shoppingMarkNewItems")}
        val restored=Settings.decode(oldJson.toString())
        assertTrue(restored.shoppingMarkNewItems)
        assertTrue(restored.newShoppingItem().prioritized)
        val searchItem=restored.newShoppingItem("Haferflocken","Vorrat")
        assertTrue(searchItem.prioritized)
        assertEquals("Haferflocken",searchItem.title)
        assertEquals("Vorrat",searchItem.category)
    }

    @Test fun shoppingDefaultPersistsAndAllowsIndividualOverride() {
        val original=Settings(shoppingCategories=listOf("Vorrat"))
        val disabled=original.copy(shoppingMarkNewItems=false)
        val restored=Settings.decode(disabled.json().toString())
        assertEquals(disabled,restored)
        val unchecked=restored.newShoppingItem("Nudeln","Vorrat")
        assertFalse(unchecked.prioritized)
        val marked=unchecked.copy(prioritized=true)
        val manuallyUnmarked=original.newShoppingItem("Reis","Vorrat").copy(prioritized=false)
        val groups=shoppingGroups(listOf(manuallyUnmarked,marked),original.shoppingCategories,false,Locale.GERMANY)
        assertEquals("priority",groups.first().key)
        assertEquals(listOf(marked),groups.first().items)
        assertEquals(listOf(manuallyUnmarked),groups.last().items)
    }
}
