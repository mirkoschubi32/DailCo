package de.dailco.app

import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

// Consume only the unused vertical delta and velocity at the inner list's edges.
// Gestures outside the list still scroll the dashboard normally.
internal object ShoppingScrollBoundary:NestedScrollConnection {
    override fun onPostScroll(consumed:Offset,available:Offset,source:NestedScrollSource):Offset=Offset(0f,available.y)
    override suspend fun onPostFling(consumed:Velocity,available:Velocity):Velocity=Velocity(0f,available.y)
}

// Each group contributes one heading followed by its article rows.
internal fun shoppingHeaderIndices(groups: List<ShoppingGroup>): List<Int> =
    groups.runningFold(0) { index, group -> index + 1 + group.items.size }.dropLast(1)

private fun ShoppingGroup.heading(s: Settings) =
    if (key == "priority") s.tr("Markiert", "Marked")
    else label.ifBlank { s.tr("Ohne Kategorie", "Uncategorized") }

@Composable
private fun ShoppingNavigation(
    s: Settings, groups: List<ShoppingGroup>, list: LazyListState
) {
    val headers = remember(groups) { shoppingHeaderIndices(groups) }
    val strip = rememberLazyListState()
    // Near the end several headings can share the same final scroll position.
    var chosen by remember(groups) { mutableStateOf<Int?>(null) }
    val dragging by list.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(dragging) { if (dragging) chosen = null }
    val current by remember(headers, list) {
        derivedStateOf { headers.indexOfLast { it <= list.firstVisibleItemIndex } }
    }
    val selected = chosen ?: current
    fun select(index: Int) {
        if (index !in groups.indices) return
        chosen = index
        list.requestScrollToItem(headers[index])
    }

    // Horizontal browsing never changes the list. Resume following the
    // active heading on the next vertical drag, even within the same group.
    LaunchedEffect(selected, groups, dragging, chosen) {
        val layout = strip.layoutInfo
        val chip = layout.visibleItemsInfo.find { it.index == selected }
        if (chip == null || chip.offset < layout.viewportStartOffset ||
            chip.offset + chip.size > layout.viewportEndOffset) {
            strip.animateScrollToItem(selected)
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        LazyRow(
            state = strip,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f)
        ) {
            itemsIndexed(groups, key = { _, group -> group.key }) { index, group ->
                FilterChip(
                    selected = selected == index,
                    onClick = { select(index) },
                    label = { Text(group.heading(s), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.widthIn(max = 200.dp)
                )
            }
        }
        if (list.canScrollForward || list.canScrollBackward) {
            TextButton(onClick = { select(0) }) { Text(s.tr("↑ Oben", "↑ Top")) }
        }
    }
}

@Composable
internal fun ShoppingDashboard(s:Settings,onChange:(Settings)->Boolean) {
    var edit by remember { mutableStateOf<ShoppingItem?>(null) }
    var quantityFocus by remember{mutableStateOf(false)}
    var delete by remember { mutableStateOf<ShoppingItem?>(null) }
    var categoriesOpen by remember { mutableStateOf(false) }
    var lastCategory by remember { mutableStateOf("") }
    val listState=rememberLazyListState()
    var search by rememberSaveable{mutableStateOf("")}
    val groups=remember(s.shopping,s.shoppingCategories,s.shoppingAlphabetical,s.language,search){
        shoppingGroups(s.shopping.filter{noteMatches(it.title,search)||noteMatches(it.category,search)},s.shoppingCategories,s.shoppingAlphabetical,s.locale())
    }
    val colors=MaterialTheme.colorScheme

    Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=colors.surface,contentColor=colors.onSurface)){
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    Text(s.tr("Einkaufsliste","Shopping list"),style=if(s.shoppingExpanded)MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f,fill=false))
                    if(!s.shoppingExpanded)Text("${s.shopping.count{it.prioritized}} "+s.tr("markiert","marked"),style=MaterialTheme.typography.labelMedium,maxLines=2,modifier=Modifier.weight(1f))
                }
                InfoButton(s.tr("Einkaufsliste","Shopping list"),s.tr(
                    "Wische seitlich durch die Kategorien. Tippe eine Kategorie an, um zur Überschrift zu springen. Markierte Artikel stehen unabhängig von ihrer Kategorie immer oben. Automatisches Springen nach oben kann in den Einstellungen ein- oder ausgeschaltet werden. A–Z sortiert die markierten Artikel und die Artikel jeder Kategorie alphabetisch. Ohne A–Z bleibt die Anlegereihenfolge erhalten. Scrolle außerhalb der Liste, um das Dashboard weiterzubewegen. Die Liste fasst 500 Artikel.",
                    "Swipe to browse categories. Tap a category to jump to its heading. Marked items always appear first regardless of category. Automatic scrolling to the top can be enabled or disabled in settings. A–Z sorts marked items and items within each category alphabetically. Without A–Z, creation order is preserved. Scroll outside the list to move the dashboard. The list holds 500 items."))
                val label=s.tr("Einkaufsliste anzeigen","Show shopping list")
                Switch(checked=s.shoppingExpanded,onCheckedChange={onChange(s.copy(shoppingExpanded=it))},
                    modifier=Modifier.semantics{contentDescription=label})
            }
            if(s.shoppingExpanded){
                ListSearchField(s,search){search=it;listState.requestScrollToItem(0)}
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)){
                    TextButton(onClick={categoriesOpen=true},modifier=Modifier.weight(1f)){Text(s.tr("Kategorien","Categories"))}
                    FilterChip(selected=s.shoppingAlphabetical,onClick={
                        if(onChange(s.copy(shoppingAlphabetical=!s.shoppingAlphabetical)))listState.requestScrollToItem(0)
                    },label={Text("A–Z")})
                    TextButton(enabled=s.shopping.size<MAX_SHOPPING_ITEMS,onClick={
                        val cat=lastCategory.takeIf{it in s.shoppingCategories}.orEmpty()
                        quantityFocus=false;edit=s.newShoppingItem(category=cat)
                    }){Text(s.tr("+ Artikel","+ Item"))}
                }
                if(s.shopping.size>=MAX_SHOPPING_ITEMS)Text(s.tr("500 Artikel erreicht.","500 items reached."),style=MaterialTheme.typography.bodySmall)
                if(groups.isEmpty()){
                    Text(if(search.isBlank())s.tr("Noch keine Einkaufsartikel.","No shopping items yet.") else s.tr("Keine Treffer.","No matches."))
                    if(search.isNotBlank())TextButton(enabled=s.shopping.size<MAX_SHOPPING_ITEMS,onClick={
                        quantityFocus=false
                        edit=s.newShoppingItem(title=search.trim().take(200),category=lastCategory)
                    }){Text(s.tr("+ Gesuchten Artikel anlegen","+ Add searched item"))}
                }
                else {
                    key(search, s.shoppingAlphabetical) {
                        ShoppingNavigation(s, groups, listState)
                    }
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max=s.shoppingListHeight.dp).nestedScroll(ShoppingScrollBoundary),state=listState,
                        verticalArrangement=Arrangement.spacedBy(4.dp)){
                        for(group in groups) {
                            item(key="header:${group.key}"){
                                Text(group.heading(s),
                                    modifier=Modifier.fillMaxWidth().padding(top=6.dp,bottom=2.dp),
                                    style=MaterialTheme.typography.labelLarge,fontWeight=FontWeight.Bold,color=colors.primary)
                                HorizontalDivider(color=colors.outlineVariant)
                            }
                            items(group.items,key={it.id}){item->
                                val selected=item.prioritized
                                val fg=if(selected)colors.onPrimaryContainer else colors.onSurface
                                Surface(color=if(selected)colors.primaryContainer else colors.surface,contentColor=fg,shape=RoundedCornerShape(8.dp)){
                                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                                        val label=s.tr("Priorität für ","Priority for ")+item.title
                                        Checkbox(selected,onCheckedChange={checked->
                                            val index=listState.firstVisibleItemIndex
                                            val offset=listState.firstVisibleItemScrollOffset
                                            if(onChange(s.copy(shopping=s.shopping.map{if(it.id==item.id)it.copy(prioritized=checked) else it}))){
                                                if (checked) search = ""
                                                // Item priorities reorder the groups; explicitly preserve viewport index
                                                // instead of following the moved item's stable key.
                                                listState.requestScrollToItem(if(s.shoppingAutoScroll)0 else index,if(s.shoppingAutoScroll)0 else offset)
                                            }
                                        },modifier=Modifier.semantics{contentDescription=label},
                                            colors=CheckboxDefaults.colors(checkedColor=fg,checkmarkColor=colors.primaryContainer,uncheckedColor=fg))
                                        Column(Modifier.weight(1f)){
                                            Text(item.title,fontWeight=if(selected)FontWeight.Bold else FontWeight.Normal)
                                            if(selected&&item.category.isNotEmpty())Text(item.category,style=MaterialTheme.typography.labelSmall)
                                        }
                                        val quantityLabel=s.tr("Menge bearbeiten","Edit quantity")
                                        TextButton(onClick={quantityFocus=true;edit=item},modifier=Modifier.widthIn(max=76.dp).semantics{contentDescription=quantityLabel},contentPadding=PaddingValues(horizontal=4.dp)){
                                            Text(item.quantity.ifBlank{"+"},maxLines=1,overflow=TextOverflow.Ellipsis,color=fg)
                                        }
                                        val editLabel=s.tr("Artikel bearbeiten","Edit item")
                                        IconButton(onClick={quantityFocus=false;edit=item},modifier=Modifier.semantics{contentDescription=editLabel}){
                                            Text("✎",fontSize=22.sp,color=fg)
                                        }
                                        val deleteLabel=s.tr("Artikel löschen","Delete item")
                                        IconButton(onClick={delete=item},modifier=Modifier.semantics{contentDescription=deleteLabel}){
                                            Text("×",fontSize=22.sp,color=if(selected)fg else colors.error)
                                        }
                                    }
                                }
                                if(!selected)HorizontalDivider()
                            }
                        }
                    }
                }
            }
        }
    }

    edit?.let{original->
        ShoppingEditor(s,original,quantityFocus,onDismiss={edit=null},onSave={updated->
            val exists=s.shopping.any{it.id==updated.id}
            val items=if(exists)s.shopping.map{if(it.id==updated.id)updated else it} else s.shopping+updated
            if(items.size<=MAX_SHOPPING_ITEMS&&onChange(s.copy(shopping=items))){
                lastCategory=updated.category;edit=null
                if(!exists){
                    search=""
                    if(updated.prioritized&&s.shoppingAutoScroll)listState.requestScrollToItem(0)
                }
            }
        })
    }
    delete?.let{item->
        AlertDialog(onDismissRequest={delete=null},title={Text(s.tr("Artikel löschen?","Delete item?"))},text={Text(item.title)},
            confirmButton={TextButton(onClick={if(onChange(s.copy(shopping=s.shopping.filterNot{it.id==item.id})))delete=null}){Text(s.tr("Löschen","Delete"))}},
            dismissButton={TextButton(onClick={delete=null}){Text(s.tr("Abbrechen","Cancel"))}})
    }
    if(categoriesOpen)CategoryManager(s,onChange,onDismiss={categoriesOpen=false})
}

@Composable
private fun ShoppingEditor(s:Settings,original:ShoppingItem,quantityFocus:Boolean,onDismiss:()->Unit,onSave:(ShoppingItem)->Unit){
    var title by remember(original.id){mutableStateOf(original.title)}
    var quantity by remember(original.id){mutableStateOf(original.quantity)}
    var category by remember(original.id){mutableStateOf(original.category)}
    var marked by remember(original.id){mutableStateOf(original.prioritized)}
    var menu by remember{mutableStateOf(false)}
    val exists=s.shopping.any{it.id==original.id}
    AlertDialog(onDismissRequest=onDismiss,title={Text(if(exists)s.tr("Artikel bearbeiten","Edit item") else s.tr("Artikel hinzufügen","Add item"))},
        text={
            Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
                val focus=remember{FocusRequester()}
                val keyboard=LocalSoftwareKeyboardController.current
                OutlinedTextField(title,{title=it.take(200)},label={Text(s.tr("Artikel","Item"))},singleLine=true,
                    modifier=if(quantityFocus)Modifier.fillMaxWidth() else Modifier.fillMaxWidth().focusRequester(focus))
                OutlinedTextField(quantity,{quantity=it.filterNot{c->c.isISOControl()}.take(MAX_QUANTITY_LENGTH)},label={Text(s.tr("Menge (optional)","Quantity (optional)"))},singleLine=true,
                    modifier=if(quantityFocus)Modifier.fillMaxWidth().focusRequester(focus) else Modifier.fillMaxWidth())
                LaunchedEffect(original.id){
                    // Wait for the dialog to attach its window so the IME can open.
                    delay(150);focus.requestFocus();keyboard?.show()
                }
                Box {
                    OutlinedButton(onClick={menu=true},modifier=Modifier.fillMaxWidth()){
                        Text(category.ifBlank{s.tr("Ohne Kategorie","Uncategorized")},modifier=Modifier.weight(1f),maxLines=1,overflow=TextOverflow.Ellipsis)
                        Text(" ▾")
                    }
                    DropdownMenu(expanded=menu,onDismissRequest={menu=false},modifier=Modifier.heightIn(max=280.dp)){
                        (listOf("")+s.shoppingCategories).forEach{cat->
                            DropdownMenuItem(text={Text(cat.ifBlank{s.tr("Ohne Kategorie","Uncategorized")})},onClick={category=cat;menu=false})
                        }
                    }
                }
                if(!exists)Row(Modifier.fillMaxWidth().toggleable(value=marked,role=Role.Checkbox,onValueChange={marked=it}),verticalAlignment=Alignment.CenterVertically){
                    Checkbox(checked=marked,onCheckedChange=null,modifier=Modifier.padding(12.dp))
                    Text(s.tr("In Liste markieren","Mark in list"))
                }
            }
        },
        confirmButton={TextButton(enabled=title.isNotBlank()&&(exists||s.shopping.size<MAX_SHOPPING_ITEMS),
            onClick={onSave(original.copy(title=title.trim(),category=category.takeIf{it in s.shoppingCategories}.orEmpty(),quantity=checkedQuantity(quantity),prioritized=if(exists)original.prioritized else marked))}){Text(s.tr("Speichern","Save"))}},
        dismissButton={TextButton(onClick=onDismiss){Text(s.tr("Abbrechen","Cancel"))}})
}

@Composable
private fun CategoryManager(s:Settings,onChange:(Settings)->Boolean,onDismiss:()->Unit){
    var name by remember{mutableStateOf("")}
    var rename by remember{mutableStateOf<String?>(null)}
    var remove by remember{mutableStateOf<String?>(null)}
    val trimmed=name.trim()
    val canSave=validCategory(trimmed,s.shoppingCategories,rename)&&(rename!=null||s.shoppingCategories.size<MAX_SHOPPING_CATEGORIES)
    AlertDialog(onDismissRequest=onDismiss,title={Text(s.tr("Einkaufskategorien","Shopping categories"))},
        text={
            Column(Modifier.fillMaxWidth().heightIn(max=390.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
                if(remove!=null){
                    Text(s.tr("Kategorie „$remove“ löschen? Die Artikel bleiben ohne Kategorie erhalten.","Delete category “$remove”? Items will remain uncategorized."))
                    Row{
                        TextButton(onClick={remove=null}){Text(s.tr("Abbrechen","Cancel"))}
                        TextButton(onClick={
                            val old=remove
                            if(onChange(s.copy(shoppingCategories=s.shoppingCategories.filterNot{it==old},
                                shopping=s.shopping.map{if(it.category==old)it.copy(category="") else it}))){
                                if(rename==old){rename=null;name=""};remove=null
                            }
                        }){Text(s.tr("Löschen","Delete"))}
                    }
                } else {
                    s.shoppingCategories.forEach{cat->
                        Row(verticalAlignment=Alignment.CenterVertically){
                            Text(cat,modifier=Modifier.weight(1f))
                            val renameLabel=s.tr("Kategorie umbenennen","Rename category")
                            IconButton(onClick={rename=cat;name=cat},modifier=Modifier.semantics{contentDescription=renameLabel}){Text("✎",fontSize=22.sp)}
                            val removeLabel=s.tr("Kategorie löschen","Delete category")
                            IconButton(onClick={remove=cat},modifier=Modifier.semantics{contentDescription=removeLabel}){Text("×",fontSize=22.sp)}
                        }
                        HorizontalDivider()
                    }
                    OutlinedTextField(name,{name=it.take(MAX_CATEGORY_LENGTH)},label={Text(if(rename==null)s.tr("Neue Kategorie","New category") else s.tr("Kategorie umbenennen","Rename category"))},
                        singleLine=true,isError=name.isNotBlank()&&!canSave,modifier=Modifier.fillMaxWidth())
                    Row(verticalAlignment=Alignment.CenterVertically){
                        TextButton(enabled=canSave,onClick={
                            val old=rename
                            val cats=if(old==null)s.shoppingCategories+trimmed else s.shoppingCategories.map{if(it==old)trimmed else it}
                            val entries=if(old==null)s.shopping else s.shopping.map{if(it.category==old)it.copy(category=trimmed) else it}
                            if(onChange(s.copy(shoppingCategories=cats,shopping=entries))){name="";rename=null}
                        }){Text(if(rename==null)s.tr("+ Kategorie","+ Category") else s.tr("Ändern","Rename"))}
                        if(rename!=null)TextButton(onClick={rename=null;name=""}){Text(s.tr("Abbrechen","Cancel"))}
                    }
                }
            }
        },confirmButton={TextButton(onClick=onDismiss){Text(s.tr("Fertig","Done"))}})
}
