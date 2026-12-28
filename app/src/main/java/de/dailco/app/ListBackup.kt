package de.dailco.app

import org.json.JSONArray
import org.json.JSONObject
import java.text.Collator
import java.util.Locale
import java.util.UUID

internal enum class BackupKind(val id:String) { ALL("settings"), SHOPPING("shopping"), TODO("todo") }

internal fun validCategory(name:String,categories:List<String>,except:String?=null):Boolean =
    name.isNotBlank() && name==name.trim() && name.length<=MAX_CATEGORY_LENGTH &&
        name.none{it.isISOControl()} && categories.none{it!=except && it.equals(name,ignoreCase=true)}

internal fun decodeCategories(array:JSONArray):List<String> {
    require(array.length()<=MAX_SHOPPING_CATEGORIES) { "Zu viele Kategorien / Too many categories" }
    return buildList {
        for(i in 0 until array.length()){
            val name=array.get(i) as? String ?: error("Kategorie muss Text sein / Category must be text")
            require(validCategory(name,this)) { "Ungültige oder doppelte Kategorie / Invalid or duplicate category" }
            add(name)
        }
    }
}

internal data class ShoppingGroup(val key:String,val label:String,val items:List<ShoppingItem>)
internal fun shoppingGroups(items:List<ShoppingItem>,categories:List<String>,alphabetical:Boolean,locale:Locale):List<ShoppingGroup> {
    val collator=Collator.getInstance(locale).apply{strength=Collator.SECONDARY}
    fun ordered(rows:List<ShoppingItem>)=if(alphabetical)rows.sortedWith(Comparator{a,b->collator.compare(a.title,b.title)}) else rows
    return buildList {
        val marked=items.filter{it.prioritized}
        if(marked.isNotEmpty())add(ShoppingGroup("priority","",ordered(marked)))
        for(category in categories+""){
            val rows=items.filter{!it.prioritized && it.category==category}
            if(rows.isNotEmpty())add(ShoppingGroup("category:$category",category,ordered(rows)))
        }
    }
}

// Separate, human-editable UTF-8 JSON files do not require internal UUIDs.
// New IDs prevent repeated or edited entries from causing duplicate lazy-list keys.
internal fun exportList(s:Settings,kind:BackupKind):String {
    val j=JSONObject().put("format","DailCo-${kind.id}").put("schema",1)
    when(kind){
        BackupKind.SHOPPING -> j.put("categories",JSONArray(s.shoppingCategories))
            .put("alphabetical",s.shoppingAlphabetical)
            .put("items",JSONArray(s.shopping.map{JSONObject().put("title",it.title).put("category",it.category).put("prioritized",it.prioritized)}))
        BackupKind.TODO -> j.put("items",JSONArray(s.todos.map{JSONObject().put("title",it.title).put("completed",it.completed)}))
        // Private iCal links may contain access tokens. Only encrypted full backups include them.
        BackupKind.ALL -> return s.json().apply{remove("calendarSubscriptions")}.toString(2)
    }
    return j.toString(2)
}

internal data class ListImport(val kind:BackupKind,val shopping:List<ShoppingItem> = emptyList(),val categories:List<String> = emptyList(),val alphabetical:Boolean=false,val todos:List<Todo> = emptyList()) {
    val count get()=if(kind==BackupKind.SHOPPING)shopping.size else todos.size
    fun applyTo(s:Settings)=if(kind==BackupKind.SHOPPING)s.copy(shopping=shopping,shoppingCategories=categories,shoppingAlphabetical=alphabetical)
        else s.copy(todos=todos)
}

internal fun decodeList(raw:String,kind:BackupKind):ListImport {
    require(kind!=BackupKind.ALL)
    val j=JSONObject(raw)
    require(j.getString("format")=="DailCo-${kind.id}" && j.getInt("schema")==1) { "Falsches Dateiformat / Wrong file format" }
    val rows=j.getJSONArray("items")
    val limit=if(kind==BackupKind.SHOPPING)MAX_SHOPPING_ITEMS else 200
    require(rows.length()<=limit) { "Zu viele Einträge / Too many entries" }
    fun title(item:JSONObject):String {
        val t=(item.get("title") as? String ?: error("Titel muss Text sein / Title must be text")).trim()
        require(t.isNotEmpty()&&t.length<=200) { "Ungültiger Eintrag / Invalid entry" }
        return t
    }
    fun bool(item:JSONObject,key:String,default:Boolean=false):Boolean =
        if(!item.has(key))default else item.get(key) as? Boolean ?: error("Ungültiger Schalter / Invalid boolean")
    if(kind==BackupKind.TODO)return ListImport(kind,todos=List(rows.length()){
        val i=rows.getJSONObject(it);Todo(UUID.randomUUID().toString(),title(i),bool(i,"completed"))
    })
    val categories=if(j.has("categories"))decodeCategories(j.getJSONArray("categories")) else emptyList()
    val items=List(rows.length()){
        val i=rows.getJSONObject(it)
        val cat=if(i.has("category"))i.get("category") as? String ?: error("Ungültige Kategorie / Invalid category") else ""
        require(cat.isEmpty()||cat in categories) { "Unbekannte Kategorie / Unknown category: $cat" }
        ShoppingItem(UUID.randomUUID().toString(),title(i),bool(i,"prioritized"),cat)
    }
    return ListImport(kind,items,categories,bool(j,"alphabetical"))
}
