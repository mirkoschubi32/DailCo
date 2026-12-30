package de.dailco.app

import java.util.Locale
import java.util.UUID

internal enum class BackupFormat(val extension:String) { JSON("json"), CSV("csv"), ENCRYPTED("dailco") }

private fun csvNeedsProtection(value:String):Boolean {
    val first=value.trimStart().firstOrNull()
    return value.startsWith("'") || value.startsWith('\t') || value.startsWith('\r') ||
        value.startsWith('\n') || first=='=' || first=='+' || first=='-' || first=='@'
}
// Avoid formulas in spreadsheets. Escape an existing apostrophe too, so our
// own output can be imported losslessly even when a title starts with a quote.
private fun csvProtect(value:String)=if(csvNeedsProtection(value)) "'$value" else value
private fun csvUnprotect(value:String)=if(value.startsWith("'")&&csvNeedsProtection(value.substring(1)))value.substring(1) else value
private fun csvCell(value:String)="\""+value.replace("\"","\"\"")+"\""
private fun csvLine(values:List<String>)=values.joinToString(";"){csvCell(it)}
private fun csvFlag(value:Boolean,german:Boolean)=if(value){if(german)"Ja" else "Yes"}else{if(german)"Nein" else "No"}

internal fun exportCsv(s:Settings,kind:BackupKind):String {
    require(kind!=BackupKind.ALL)
    val german=s.language=="de"
    val header=when(kind) {
        BackupKind.SHOPPING -> if(german)listOf("Artikel","Kategorie","Priorität","Menge") else listOf("Item","Category","Priority","Quantity")
        BackupKind.TODO -> if(german)listOf("Aufgabe","Erledigt") else listOf("Task","Completed")
        BackupKind.NEWS -> if(german)listOf("Name","URL","Suchbegriffe","Ausschließen","Artikelanzahl") else listOf("Name","URL","Keywords","Exclude","Article limit")
        else -> error("CSV nur für Listen / CSV for lists only")
    }
    val rows=when(kind) {
        BackupKind.SHOPPING -> s.shopping.map{listOf(csvProtect(it.title),csvProtect(it.category),csvFlag(it.prioritized,german),csvProtect(it.quantity))}
        BackupKind.TODO -> s.todos.map{listOf(csvProtect(it.title),csvFlag(it.completed,german))}
        BackupKind.NEWS -> s.feeds.map{listOf(csvProtect(it.name),csvProtect(it.url),csvProtect(it.keywords),csvProtect(it.exclude),it.limit.toString())}
        else -> emptyList()
    }
    // UTF-8 BOM helps spreadsheet programs identify accented characters.
    return "\uFEFF"+(listOf(header)+rows).joinToString("\r\n",postfix="\r\n",transform=::csvLine)
}

/** Strict CSV reader: quoted fields, doubled quotes, LF/CRLF/CR and blank lines.
 * Delimiters inside quoted cells and embedded line breaks are not separators.
 * Bounded column and row counts cap allocation even for malformed files. */
internal fun parseCsv(raw:String,delimiter:Char,maxRows:Int=MAX_SHOPPING_ITEMS+1,maxColumns:Int=3):List<List<String>> {
    val rows=ArrayList<List<String>>()
    var row=ArrayList<String>()
    val field=StringBuilder()
    var quote=false
    var closed=false
    var i=0
    val source=raw.removePrefix("\uFEFF")
    fun finishField(){
        require(row.size<maxColumns){"Zu viele CSV-Spalten / Too many CSV columns"}
        row.add(field.toString());field.setLength(0);closed=false
    }
    fun finishRow(){
        finishField()
        if(row.any{it.isNotBlank()}){
            require(rows.size<maxRows){"Zu viele CSV-Einträge / Too many CSV entries"}
            rows.add(row)
        }
        row=ArrayList()
    }
    while(i<source.length){
        val c=source[i++]
        if(quote){
            if(c=='"'){
                if(i<source.length&&source[i]=='"'){field.append('"');i++}
                else{quote=false;closed=true}
            }else field.append(c)
            continue
        }
        when(c){
            delimiter -> finishField()
            '\r','\n' -> {
                if(c=='\r'&&i<source.length&&source[i]=='\n')i++
                finishRow()
            }
            '"' -> {
                require(!closed&&field.isEmpty()){"Ungültiges CSV-Anführungszeichen / Invalid CSV quote"}
                quote=true
            }
            else -> {
                require(!closed){"Unerwarteter Text nach CSV-Anführungszeichen / Unexpected text after CSV quote"}
                field.append(c)
            }
        }
    }
    require(!quote){"CSV-Anführungszeichen nicht geschlossen / Unclosed CSV quote"}
    if(row.isNotEmpty()||field.isNotEmpty()||closed)finishRow()
    return rows
}

private fun csvHeader(value:String)=when(value.trim().lowercase(Locale.ROOT)){
    "artikel","item","title" -> "item"
    "kategorie","category" -> "category"
    "menge","anzahl","quantity" -> "quantity"
    "priorität","prioritaet","priorisiert","priority","prioritized" -> "priority"
    "aufgabe","task","todo","to-do" -> "task"
    "erledigt","completed","done" -> "completed"
    "name" -> "name"
    "url","adresse","address" -> "url"
    "suchbegriffe","keywords" -> "keywords"
    "ausschließen","ausschliessen","exclude" -> "exclude"
    "artikelanzahl","article limit","limit" -> "limit"
    else -> ""
}
private fun csvBoolean(value:String):Boolean=when(value.trim().lowercase(Locale.ROOT)){
    "ja","yes","true","1","x","✓" -> true
    "nein","no","false","0","" -> false
    else -> throw IllegalArgumentException("Ungültiger Status / Invalid status: $value")
}

internal fun decodeCsv(raw:String,kind:BackupKind,current:Settings):ListImport {
    require(kind!=BackupKind.ALL)
    val expected=when(kind){
        BackupKind.SHOPPING->setOf("item","category","priority")
        BackupKind.TODO->setOf("task","completed")
        BackupKind.NEWS->setOf("name","url","keywords","exclude","limit")
        BackupKind.ALL->error("Not a list backup")
    }
    val limit=when(kind){BackupKind.SHOPPING->MAX_SHOPPING_ITEMS;BackupKind.TODO->200;BackupKind.NEWS->MAX_FEEDS;BackupKind.ALL->error("Not a list backup")}
    // Recognize the delimiter via the header, then parse the entire document
    // only with that separator. This preserves the real parse error if invalid.
    val headerLine=raw.removePrefix("\uFEFF").lineSequence().firstOrNull{it.isNotBlank()}.orEmpty()
    val separators=listOf(';',',','\t')
    val accepted=if(kind==BackupKind.SHOPPING)listOf(expected,expected+"quantity") else listOf(expected)
    val maxColumns=accepted.maxOf{it.size}
    val delimiter=separators.firstOrNull{d->
        runCatching{
            val row=parseCsv(headerLine,d,1,maxColumns).single()
            row.size==row.toSet().size && accepted.any{it.size==row.size&&row.map(::csvHeader).toSet()==it}
        }.getOrDefault(false)
    } ?: throw IllegalArgumentException("Falsche CSV-Kopfzeile / Incorrect CSV header")
    val rows=parseCsv(raw,delimiter,limit+1,maxColumns)
    val header=rows.first().map(::csvHeader)
    fun field(row:List<String>,key:String)=row[header.indexOf(key)]
    fun title(row:List<String>,key:String):String {
        val result=csvUnprotect(field(row,key)).trim()
        require(result.isNotEmpty()&&result.length<=200){"Ungültiger Titel / Invalid title"}
        return result
    }
    val records=rows.drop(1)
    require(records.all{it.size==header.size}){"CSV-Spaltenzahl stimmt nicht / Incorrect CSV column count"}
    if(kind==BackupKind.NEWS)return ListImport(kind,feeds=records.map{row->
        fun cell(key:String)=csvUnprotect(field(row,key))
        val articleLimit=cell("limit").trim().toIntOrNull() ?: error("Ungültige Artikelanzahl / Invalid article limit")
        checkedFeed(cell("name"),cell("url"),cell("keywords"),cell("exclude"),articleLimit)
    })
    if(kind==BackupKind.TODO)return ListImport(kind,todos=records.map{row->
        Todo(UUID.randomUUID().toString(),title(row,"task"),csvBoolean(field(row,"completed")))
    })
    // CSV carries only item rows. Preserve the user's already-created (also
    // empty) categories and A-Z preference, and create new categories by name.
    val categories=current.shoppingCategories.toMutableList()
    val items=records.map{row->
        val name=csvUnprotect(field(row,"category")).trim()
        val category=if(name.isEmpty())"" else categories.firstOrNull{it.equals(name,ignoreCase=true)} ?: name.also{
            require(categories.size<MAX_SHOPPING_CATEGORIES&&validCategory(it,categories)){"Ungültige oder zu viele Kategorien / Invalid or too many categories"}
            categories.add(it)
        }
        ShoppingItem(UUID.randomUUID().toString(),title(row,"item"),csvBoolean(field(row,"priority")),category,if("quantity" in header)checkedQuantity(csvUnprotect(field(row,"quantity"))) else "")
    }
    return ListImport(kind,items,categories,current.shoppingAlphabetical)
}
