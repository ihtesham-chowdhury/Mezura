package rocks.ndot.widgets.instruments.folio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.*
import rocks.ndot.widgets.kit.*

@Composable
internal fun CategoryManager(books: List<BookItem>, dismiss: () -> Unit) {
    val context = LocalContext.current
    var tag by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var removing by remember { mutableStateOf(false) }
    var ids by remember { mutableStateOf(emptySet<String>()) }
    val tags = remember(books) { books.flatMap { it.categories }.map { it.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }.sortedBy { it.lowercase() } }
    val key = tags.find { it.equals(tag.trim(),true) } ?: tag.trim()
    val shown = books.filter { b ->
        (b.title.contains(query,true) || b.author.contains(query,true)) &&
            b.categories.any { it.trim().equals(key,true) } == removing
    }
    val style = TextStyle(color = Ink.TEXT_WARM, fontSize = 15.sp)
    val chip = Modifier.clip(RoundedCornerShape(12.dp)).background(Ink.SURFACE_2)
    NdotSheet(onDismiss = dismiss) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(.84f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                BasicText("Batch categories",style=style.copy(fontSize=20.sp))
                BasicText("Done",Modifier.clickable { dismiss() }.padding(6.dp),style=style.copy(color=Ink.BRASS))
            }
            BasicTextField(tag,{ tag=it.replace(",",""); ids=emptySet() },chip.fillMaxWidth().padding(12.dp),singleLine=true,textStyle=style,cursorBrush=SolidColor(Ink.BRASS),
                decorationBox={ inner -> Box { if(tag.isEmpty()) BasicText("Enter a category or choose below",style=style.copy(color=Ink.TEXT_MUTED_V4)); inner() } })
            LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                items(tags) { name -> BasicText(name,chip.clickable { tag=name; ids=emptySet() }.padding(10.dp),style=style.copy(color=if(key==name) Ink.BRASS else Ink.TEXT_WARM)) }
            }
            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                listOf("Add to","Remove from").forEachIndexed { index, label ->
                    BasicText(label,chip.clickable { removing=index==1; ids=emptySet() }.padding(10.dp),style=style.copy(color=if(removing==(index==1)) Ink.BRASS else Ink.TEXT_MUTED_V4))
                }
            }
            BasicTextField(query,{query=it},chip.fillMaxWidth().padding(12.dp),singleLine=true,textStyle=style,cursorBrush=SolidColor(Ink.BRASS),
                decorationBox={ inner -> Box { if(query.isEmpty()) BasicText("Search title or author",style=style.copy(color=Ink.TEXT_MUTED_V4)); inner() } })
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                BasicText("Select visible ("+shown.size+")",Modifier.clickable { ids=ids+shown.map { it.id } }.padding(6.dp),style=style)
                BasicText("Clear",Modifier.clickable { ids=emptySet() }.padding(6.dp),style=style)
            }
            LazyColumn(Modifier.weight(1f)) {
                items(shown,key={it.id}) { b ->
                    val picked=b.id in ids
                    Row(Modifier.fillMaxWidth().clickable { ids=if(picked) ids-b.id else ids+b.id }.padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically) {
                        CoverImage(book=b,cornerRadius=4.dp,showProgressBar=false,modifier=Modifier.size(38.dp,56.dp))
                        Column(Modifier.weight(1f).padding(horizontal=12.dp)) {
                            BasicText(b.title,style=style,maxLines=2)
                            BasicText(b.author+"  ·  "+b.categories.joinToString(", "),style=style.copy(color=Ink.TEXT_MUTED_V4,fontSize=12.sp),maxLines=2)
                        }
                        BasicText(if(picked) "✓" else "○",style=style.copy(color=Ink.BRASS,fontSize=22.sp))
                    }
                }
            }
            val ready=ids.isNotEmpty() && key.isNotEmpty()
            BasicText((if(removing) "Remove" else "Add")+" · "+key+" · "+ids.size+" selected",
                chip.fillMaxWidth().clickable(enabled=ready) {
                    runCatching { BookStore.tagBooks(context,ids,key,removing) }.onSuccess {
                        android.widget.Toast.makeText(context,"Categories updated",android.widget.Toast.LENGTH_SHORT).show()
                        ids=emptySet(); query=""
                    }.onFailure {
                        android.widget.Toast.makeText(context,"Could not save categories. Please retry.",android.widget.Toast.LENGTH_LONG).show()
                    }
                }.padding(15.dp),style=style.copy(color=if(ready) Ink.BRASS else Ink.TEXT_MUTED_V4))
        }
    }
}
