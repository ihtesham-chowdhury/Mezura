package rocks.ndot.widgets.widgets

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import rocks.ndot.widgets.instruments.habits.HabitMasterStore

class HabitsWidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }
        val preferences = HabitsWidget.preferences(this)
        val habits = HabitMasterStore.getHabits(this)
        setContent {
            var chosen by remember { mutableStateOf(HabitsWidget.selected(this, id).filter { key -> habits.any { it.id==key } }) }
            var color by remember { mutableIntStateOf(preferences.getInt("$id.accent",preferences.getInt("0.accent",0xFFFFBC49.toInt()))) }
            var opacity by remember { mutableIntStateOf(preferences.getInt("$id.opacity",preferences.getInt("0.opacity",92))) }
            Column(Modifier.fillMaxSize().background(Color(0xFF101113)).statusBarsPadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                BasicText("Habits widget", style = TextStyle(Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold))
                Column(Modifier.fillMaxWidth().background(Color(0xFF28292E).copy(alpha = opacity / 100f), RoundedCornerShape(20.dp)).padding(17.dp)) {
                    BasicText("HABITS", style = TextStyle(Color(color), fontSize = 13.sp))
                    chosen.mapNotNull { key -> habits.firstOrNull { it.id == key } }.forEach {
                        val value=HabitMasterStore.getDayTotalQuantity(this@HabitsWidgetConfigActivity,it.id,HabitMasterStore.today())
                        BasicText((if(value>=it.target) "✓   " else "○   ")+it.name+(if(it.target>1) "    "+value.toInt()+"/"+it.target.toInt() else ""), Modifier.padding(vertical = 7.dp), style = TextStyle(Color.White, fontSize = 15.sp))
                    }
                }
                BasicText("Choose up to three habits", style = TextStyle(Color.White, fontSize = 16.sp))
                habits.forEach { habit ->
                    val index = chosen.indexOf(habit.id)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        BasicText((if (index >= 0) "✓  " else "○  ") + habit.name, Modifier.weight(1f).clickable {
                            if (index >= 0) chosen = chosen - habit.id
                            else if (chosen.size < 3) chosen = chosen + habit.id
                        }.padding(vertical = 13.dp), style = TextStyle(Color.White, fontSize = 16.sp))
                        if (index > 0) BasicText("Move up", Modifier.clickable {
                            chosen = chosen.toMutableList().apply { add(index - 1, removeAt(index)) }
                        }.padding(13.dp), style = TextStyle(Color(color), fontSize = 14.sp))
                    }
                }
                BasicText("Appearance", style = TextStyle(Color.White, fontSize = 16.sp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    listOf(0xFF78EDC5, 0xFFFFBC49, 0xFFFF514D, 0xFF69B3FF).forEach { value ->
                        val tint = value.toInt()
                        BasicText(if (tint == color) "✓" else "●",
                            Modifier.background(Color(tint), RoundedCornerShape(24.dp)).clickable { color = tint }.padding(15.dp),
                            style = TextStyle(Color.Black, fontSize = 16.sp))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BasicText("−", Modifier.clickable { opacity = (opacity - 5).coerceAtLeast(55) }.padding(12.dp), style = TextStyle(Color.White))
                    BasicText("Opacity $opacity%", Modifier.padding(12.dp), style = TextStyle(Color.White))
                    BasicText("+", Modifier.clickable { opacity = (opacity + 5).coerceAtMost(100) }.padding(12.dp), style = TextStyle(Color.White))
                }
                BasicText("Save widget", Modifier.fillMaxWidth().background(Color(0xFFFF514D), RoundedCornerShape(18.dp))
                    .clickable(enabled = chosen.isNotEmpty()) {
                        preferences.edit().putString("$id.habits", chosen.joinToString(",")).putInt("$id.accent", color)
                            .putInt("$id.opacity", opacity).apply()
                        if(id==0) HabitsWidget.updateAll(this@HabitsWidgetConfigActivity) else HabitsWidget.render(this@HabitsWidgetConfigActivity, AppWidgetManager.getInstance(this@HabitsWidgetConfigActivity), id)
                        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
                        finish()
                    }.padding(16.dp), style = TextStyle(Color.Black, fontSize = 18.sp, fontWeight = FontWeight.Bold))
            }
        }
    }
}
