package rocks.ndot.widgets.instruments.folio.sessions

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import rocks.ndot.widgets.kit.Ink

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReadingTabs(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onLongPressDefault: ((Int) -> Unit)? = null,
    light: Boolean = false
) {
    val trackBg = if (light) Color(0xFFFFFFFF) else Color(0xFF191B1F)
    val hairline = if (light) Color(0xFFD2C8B9) else Color(0xFF45413A)
    val divider = if (light) Color(0xFFE3DBCE) else Color(0xFF33302B)
    val activeBg = if (light) Color(0xFF925707) else Color(0xFFE8B25C)
    val activeInk = if (light) Color(0xFFFFFFFF) else Color(0xFF211609)
    val inactiveInk = if (light) Color(0xFF625B51) else Color(0xFFC0B8AA)
    val pillShape = RoundedCornerShape(16.dp)
    val innerShape = RoundedCornerShape(13.dp)

    Box(
        modifier = Modifier
            .height(48.dp)
            .wrapContentWidth(),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier
                .height(30.dp)
                .widthIn(min = 184.dp)
                .clip(pillShape)
                .background(trackBg)
                .border(1.dp, hairline, pillShape)
                .padding(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { index, label ->
                val active = index == selectedIndex
                if (index > 0) {
                    val showDivider = !active && (index - 1) != selectedIndex
                    if (showDivider) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(12.dp)
                                .background(divider)
                        )
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }
                }
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 56.dp)
                        .fillMaxHeight()
                        .clip(innerShape)
                        .background(if (active) activeBg else Color.Transparent)
                        .semantics {
                            role = Role.Tab
                            selected = active
                        }
                        .combinedClickable(
                            onClick = { onSelect(index) },
                            onLongClick = { onLongPressDefault?.invoke(index) }
                        )
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = label,
                        style = TextStyle(
                            color = if (active) activeInk else inactiveInk,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
