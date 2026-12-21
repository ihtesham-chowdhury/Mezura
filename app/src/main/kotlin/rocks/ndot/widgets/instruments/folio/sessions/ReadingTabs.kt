package rocks.ndot.widgets.instruments.folio.sessions

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import rocks.ndot.widgets.kit.Ink

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReadingTabs(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit, onLongPressDefault: ((Int) -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().height(44.dp).clip(CircleShape).background(Ink.SURFACE_1)
        .border(1.dp, Ink.HAIRLINE_V4, CircleShape).padding(3.dp), horizontalArrangement=Arrangement.spacedBy(3.dp)) {
        options.forEachIndexed { index, label ->
            val active = index == selectedIndex
            Box(Modifier.weight(1f).fillMaxHeight().clip(CircleShape)
                .background(if(active) Ink.BRASS else Ink.SURFACE_1)
                .semantics { selected=active }
                .combinedClickable(onClick={ onSelect(index) },onLongClick={ onLongPressDefault?.invoke(index) }),
                contentAlignment=Alignment.Center) {
                BasicText(label,style=TextStyle(color=if(active) Ink.GROUND else Ink.TEXT_MUTED_V4,
                    fontSize=11.sp,fontFamily=FontFamily.Monospace,fontWeight=if(active) FontWeight.Bold else FontWeight.Medium), maxLines=1)
            }
        }
    }
}
