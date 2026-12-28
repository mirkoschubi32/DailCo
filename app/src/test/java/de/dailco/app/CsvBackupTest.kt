package de.dailco.app

import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class CsvBackupTest {
    private fun item(title:String,category:String="",prioritized:Boolean=false)=ShoppingItem(UUID.randomUUID().toString(),title,prioritized,category)
    private fun todo(title:String,completed:Boolean=false)=Todo(UUID.randomUUID().toString(),title,completed)

    @Test fun shoppingRoundTripAndFormulaProtection(){
        val original=Settings(
            userName="Alex",
            shoppingCategories=listOf("Gemüse/Obst","Trocken; Vorrat","Leer"),
            shoppingAlphabetical=true,
            shoppingExpanded=true,
            shopping=listOf(item("Äpfel, 1 kg","Gemüse/Obst",true),
                item("Nudeln; \"Vollkorn\"\n500 g","Trocken; Vorrat"),
                item("=1+1"),item("'Original"),item("- Artikel"),item("00123")),
            todos=listOf(todo("Aufgabe bleibt erhalten"))
        )
        val csv=exportCsv(original,BackupKind.SHOPPING)
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("\"'=1+1\""))
        assertTrue(csv.contains("\"''Original\""))
        val result=decodeCsv(csv,BackupKind.SHOPPING,original).applyTo(original)
        assertEquals(original.shopping.map{it.copy(id="")},result.shopping.map{it.copy(id="")})
        assertEquals(original.copy(shopping=result.shopping),result)
        assertEquals(result.shopping.size,result.shopping.map{it.id}.distinct().size)
    }

    @Test fun newCategoriesDetectedAndExistingSettingsPreserved(){
        val old=Settings(shoppingCategories=listOf("Obst","Leer"),shoppingAlphabetical=true,shoppingExpanded=true)
        val data="Artikel;Kategorie;Priorität\r\nApfel;obst;Ja\r\nTofu;Kühlregal;Nein\r\nSeife;;\r\n"
        val result=decodeCsv(data,BackupKind.SHOPPING,old).applyTo(old)
        assertEquals(listOf("Obst","Leer","Kühlregal"),result.shoppingCategories)
        assertEquals(listOf("Obst","Kühlregal",""),result.shopping.map{it.category})
        assertEquals(listOf(true,false,false),result.shopping.map{it.prioritized})
        assertTrue(result.shoppingAlphabetical)
        assertTrue(result.shoppingExpanded)
    }

    @Test fun todoRoundTripAndCommaSeparatedEnglish(){
        val old=Settings(language="en",todos=listOf(todo("Book\nappointment, call",true),todo("Äpfel kaufen")),
            shopping=listOf(item("Haferflocken")))
        val result=decodeCsv(exportCsv(old,BackupKind.TODO),BackupKind.TODO,old).applyTo(old)
        assertEquals(old.todos.map{it.copy(id="")},result.todos.map{it.copy(id="")})
        assertEquals(old.copy(todos=result.todos),result)
        val imported=decodeCsv("Completed,Task\n1,\"Visit, doctor\"\n0,Wash car",BackupKind.TODO,old)
        assertEquals(listOf("Visit, doctor","Wash car"),imported.todos.map{it.title})
        assertEquals(listOf(true,false),imported.todos.map{it.completed})
    }

    @Test fun headersErrorsAndLimits(){
        val s=Settings()
        assertTrue(decodeCsv("Aufgabe;Erledigt\n",BackupKind.TODO,s).todos.isEmpty())
        assertThrows(IllegalArgumentException::class.java){decodeCsv("",BackupKind.TODO,s)}
        assertThrows(IllegalArgumentException::class.java){decodeCsv("Aufgabe;Erledigt\nA;maybe",BackupKind.TODO,s)}
        assertThrows(IllegalArgumentException::class.java){decodeCsv("Aufgabe;Erledigt\n\"A;Ja",BackupKind.TODO,s)}
        assertThrows(IllegalArgumentException::class.java){decodeCsv("Aufgabe;Erledigt\nA;Ja;B",BackupKind.TODO,s)}
        assertThrows(IllegalArgumentException::class.java){decodeCsv("Artikel;Kategorie;Priorität\nBrot;;Nein",BackupKind.TODO,s)}
        val full=Settings(shopping=List(MAX_SHOPPING_ITEMS){item("Artikel $it")})
        assertEquals(MAX_SHOPPING_ITEMS,decodeCsv(exportCsv(full,BackupKind.SHOPPING),BackupKind.SHOPPING,s).count)
        assertThrows(IllegalArgumentException::class.java){decodeCsv(exportCsv(full.copy(shopping=full.shopping+item("Zu viel")),BackupKind.SHOPPING),BackupKind.SHOPPING,s)}
        val fullCats=Settings(shoppingCategories=List(MAX_SHOPPING_CATEGORIES){"Kategorie $it"})
        assertThrows(IllegalArgumentException::class.java){decodeCsv("Artikel;Kategorie;Priorität\nBrot;Neu;Nein",BackupKind.SHOPPING,fullCats)}
    }
}
