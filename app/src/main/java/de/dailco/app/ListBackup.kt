package de.dailco.app

import org.json.JSONArray
import org.json.JSONObject
import java.text.Collator
import java.util.Locale
import java.util.UUID

internal const val MAX_QUANTITY_LENGTH=40
internal fun checkedQuantity(value:String):String = value.trim().also{require(it.length<=MAX_QUANTITY_LENGTH&&it.none{c->c.isISOControl()}){"Ungültige Menge / Invalid quantity"}}

internal enum class BackupKind(val id:String) { ALL("settings"), SHOPPING("shopping"), TODO("todo"), NEWS("news") }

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
    val j=JSONObject().put("format","DailCo-${kind.id}").put("schema",if(kind==BackupKind.SHOPPING)2 else 1)
    when(kind){
        BackupKind.SHOPPING -> j.put("categories",JSONArray(s.shoppingCategories))
            .put("alphabetical",s.shoppingAlphabetical)
            .put("items",JSONArray(s.shopping.map{JSONObject().put("title",it.title).put("category",it.category).put("prioritized",it.prioritized).put("quantity",it.quantity)}))
        BackupKind.TODO -> j.put("items",JSONArray(s.todos.map{JSONObject().put("title",it.title).put("completed",it.completed)}))
        BackupKind.NEWS -> j.put("items",JSONArray(s.feeds.map{feedJson(it)}))
        // Private iCal links may contain access tokens. Only encrypted full backups include them.
        BackupKind.ALL -> return s.json().apply{remove("calendarSubscriptions")}.toString(2)
    }
    return j.toString(2)
}

internal data class ListImport(val kind:BackupKind,val shopping:List<ShoppingItem> = emptyList(),val categories:List<String> = emptyList(),val alphabetical:Boolean=false,val todos:List<Todo> = emptyList(),val feeds:List<Feed> = emptyList()) {
    val count get()=when(kind){BackupKind.SHOPPING->shopping.size;BackupKind.TODO->todos.size;BackupKind.NEWS->feeds.size;BackupKind.ALL->error("Not a list backup")}
    fun applyTo(s:Settings)=when(kind){
        BackupKind.SHOPPING->s.copy(shopping=shopping,shoppingCategories=categories,shoppingAlphabetical=alphabetical)
        BackupKind.TODO->s.copy(todos=todos)
        BackupKind.NEWS->s.copy(feeds=feeds)
        BackupKind.ALL->error("Not a list backup")
    }
}

internal fun feedJson(feed:Feed)=JSONObject().put("name",feed.name).put("url",feed.url).put("keywords",feed.keywords).put("exclude",feed.exclude).put("limit",feed.limit)

internal fun checkedFeed(name:String,url:String,keywords:String,exclude:String,limit:Int):Feed {
    val cleanUrl=url.trim()
    require(validHttps(cleanUrl)){"Nur gültige HTTPS-Adressen / Valid HTTPS URLs only"}
    require(name.length<=100&&keywords.length<=500&&exclude.length<=500){"Text zu lang / Text too long"}
    require(limit in 1..MAX_FEED_LIMIT){"Ungültige Artikelanzahl / Invalid article limit"}
    return Feed(name,cleanUrl,keywords,exclude,limit)
}

private fun readFeed(item:JSONObject):Feed {
    fun text(field:String)=item.get(field) as? String ?: error("Ungültiger Text / Invalid text")
    val limit=item.get("limit") as? Number ?: error("Ungültige Artikelanzahl / Invalid article limit")
    require(limit.toDouble() in 1.0..MAX_FEED_LIMIT.toDouble()&&limit.toDouble()==limit.toInt().toDouble())
    return checkedFeed(text("name"),text("url"),text("keywords"),text("exclude"),limit.toInt())
}

internal fun decodeList(raw:String,kind:BackupKind):ListImport {
    require(kind!=BackupKind.ALL)
    val j=JSONObject(raw)
    require(j.getString("format")=="DailCo-${kind.id}" && j.getInt("schema") in (if(kind==BackupKind.SHOPPING)1..2 else 1..1)) { "Falsches Dateiformat / Wrong file format" }
    val rows=j.getJSONArray("items")
    val limit=when(kind){BackupKind.SHOPPING->MAX_SHOPPING_ITEMS;BackupKind.TODO->200;BackupKind.NEWS->MAX_FEEDS;BackupKind.ALL->error("Not a list backup")}
    require(rows.length()<=limit) { "Zu viele Einträge / Too many entries" }
    if(kind==BackupKind.NEWS)return ListImport(kind,feeds=List(rows.length()){readFeed(rows.getJSONObject(it))})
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
        ShoppingItem(UUID.randomUUID().toString(),title(i),bool(i,"prioritized"),cat,if(i.has("quantity"))checkedQuantity(i.get("quantity") as? String ?: error("Invalid quantity")) else "")
    }
    return ListImport(kind,items,categories,bool(j,"alphabetical"))
}
