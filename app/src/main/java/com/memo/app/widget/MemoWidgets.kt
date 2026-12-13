package com.memo.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.memo.app.MainActivity
import com.memo.app.R
import com.memo.app.data.MemoRepository
import com.memo.app.data.local.HabitDayDao
import com.memo.app.data.local.HabitDayStatus
import com.memo.app.data.local.HabitDao
import com.memo.app.data.local.HabitEntity
import com.memo.app.domain.ClockProvider
import com.memo.app.domain.FlameState
import com.memo.app.domain.HabitScheduleCalculator
import com.memo.app.domain.SchedulingCoordinator
import com.memo.app.domain.StreakCalculator
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun repository(): MemoRepository
    fun habitDao(): HabitDao
    fun habitDayDao(): HabitDayDao
    fun clock(): ClockProvider
    fun schedulingCoordinator(): SchedulingCoordinator
}

data class WidgetSnapshot(
    val pendingHabits: List<HabitEntity>,
    val totalScheduledToday: Int,
    val flameState: FlameState
)

private suspend fun loadSnapshot(context: Context): WidgetSnapshot {
    val ep = EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
    val repo = ep.repository()
    repo.reconcileDays()
    val today = ep.clock().today()
    val todayStr = today.toString()

    val habits = ep.habitDao().getActiveHabits().filter { !it.paused && !it.archived }
    val allDays = ep.habitDayDao().getAll()
    val todayMap = allDays.filter { it.date == todayStr }.associateBy { it.habitId }

    val scheduledToday = habits.filter { HabitScheduleCalculator.isScheduledOn(it, today) || todayMap.containsKey(it.id) }
    val pending = scheduledToday.filter { (todayMap[it.id]?.status ?: HabitDayStatus.PENDING) == HabitDayStatus.PENDING }
    val streaks = StreakCalculator.computeGlobalStreaks(allDays, today)

    return WidgetSnapshot(
        pendingHabits = pending,
        totalScheduledToday = scheduledToday.size,
        flameState = streaks.flameState
    )
}

private val WidgetBlack = ColorProvider(Color(0xFF000000))
private val WidgetCharcoal = ColorProvider(Color(0xFF1A1A1E))
private val WidgetRed = ColorProvider(Color(0xFFE11D2E))
private val WidgetWhite = ColorProvider(Color(0xFFFFFFFF))
private val WidgetMuted = ColorProvider(Color(0xFFB3B3BC))

private val HabitIdKey = ActionParameters.Key<Long>("habit_id")

class MarkHabitDoneAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val habitId = parameters[HabitIdKey] ?: return
        val ep = EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
        val repo = ep.repository()
        val today = ep.clock().today()
        repo.setHabitDayStatus(habitId, today, HabitDayStatus.DONE)
        ep.schedulingCoordinator().cancelHabitReminders(habitId)
        MemoWidgetUpdater.updateAll(context)
    }
}

/** Widget compacto: contador + llama + sapo (adaptable al tamaño elegido). */
class MemoCompactWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = loadSnapshot(context)
        provideContent {
            CompactWidgetContent(snapshot)
        }
    }
}

@Composable
private fun CompactWidgetContent(snapshot: WidgetSnapshot) {
    val size = LocalSize.current
    val isUltraCompact = size.height < 85.dp
    val allDone = snapshot.totalScheduledToday > 0 && snapshot.pendingHabits.isEmpty()
    val toadRes = if (allDone || snapshot.totalScheduledToday == 0) {
        R.drawable.toad_happy
    } else {
        R.drawable.toad_worried
    }
    val flameRes = if (snapshot.flameState.isLit) {
        R.drawable.ic_widget_flame_lit
    } else {
        R.drawable.ic_widget_flame_off
    }

    val statusText = when {
        snapshot.totalScheduledToday == 0 -> "Sin rachas"
        snapshot.pendingHabits.isEmpty() -> "Todo listo"
        snapshot.pendingHabits.size == 1 -> "Falta 1"
        else -> "Faltan ${snapshot.pendingHabits.size}"
    }

    if (isUltraCompact) {
        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(WidgetBlack)
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                provider = ImageProvider(toadRes),
                contentDescription = "Sapo de Memo",
                modifier = GlanceModifier.size(28.dp)
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
            Text(
                text = statusText,
                style = TextStyle(
                    color = if (snapshot.pendingHabits.isEmpty()) WidgetWhite else WidgetRed,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = GlanceModifier.defaultWeight()
            )
            Image(
                provider = ImageProvider(flameRes),
                contentDescription = "Llama de racha",
                modifier = GlanceModifier.size(22.dp)
            )
            Spacer(modifier = GlanceModifier.width(3.dp))
            Text(
                text = "${snapshot.flameState.streakDays}d",
                style = TextStyle(color = WidgetWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            )
        }
    } else {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(WidgetBlack)
                .padding(10.dp)
                .clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    provider = ImageProvider(toadRes),
                    contentDescription = "Sapo de Memo",
                    modifier = GlanceModifier.size(30.dp)
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Image(
                    provider = ImageProvider(flameRes),
                    contentDescription = "Llama de racha",
                    modifier = GlanceModifier.size(24.dp)
                )
                Spacer(modifier = GlanceModifier.width(4.dp))
                Text(
                    text = "${snapshot.flameState.streakDays}d",
                    style = TextStyle(color = WidgetWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                )
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            Text(
                text = statusText,
                style = TextStyle(
                    color = if (snapshot.pendingHabits.isEmpty()) WidgetWhite else WidgetRed,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

/** Widget grande: cabecera con sapo/llama + lista interactiva de pendientes. */
class MemoLargeWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = loadSnapshot(context)
        provideContent {
            LargeWidgetContent(snapshot)
        }
    }
}

@Composable
private fun LargeWidgetContent(snapshot: WidgetSnapshot) {
    val allDone = snapshot.totalScheduledToday > 0 && snapshot.pendingHabits.isEmpty()
    val toadRes = if (allDone || snapshot.totalScheduledToday == 0) {
        R.drawable.toad_happy
    } else {
        R.drawable.toad_worried
    }
    val flameRes = if (snapshot.flameState.isLit) {
        R.drawable.ic_widget_flame_lit
    } else {
        R.drawable.ic_widget_flame_off
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetBlack)
            .padding(14.dp)
    ) {
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                provider = ImageProvider(toadRes),
                contentDescription = "Sapo de Memo",
                modifier = GlanceModifier.size(32.dp)
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
            Text(
                text = if (snapshot.pendingHabits.isEmpty()) "Todo listo" else "Faltan ${snapshot.pendingHabits.size}",
                style = TextStyle(color = WidgetWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Image(
                provider = ImageProvider(flameRes),
                contentDescription = "Llama",
                modifier = GlanceModifier.size(24.dp)
            )
            Spacer(modifier = GlanceModifier.width(4.dp))
            Text(
                text = "${snapshot.flameState.streakDays} días",
                style = TextStyle(color = WidgetWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            )
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        if (snapshot.pendingHabits.isEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(WidgetCharcoal)
                    .cornerRadius(12.dp)
                    .padding(12.dp)
                    .clickable(actionStartActivity<MainActivity>()),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (snapshot.totalScheduledToday == 0) {
                        "Hoy no tenés rachas programadas."
                    } else {
                        "Todo listo por hoy. La llama está encendida."
                    },
                    style = TextStyle(color = WidgetMuted, fontSize = 14.sp)
                )
            }
        } else {
            Column(modifier = GlanceModifier.fillMaxWidth()) {
                snapshot.pendingHabits.take(4).forEach { habit ->
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .background(WidgetCharcoal)
                            .cornerRadius(10.dp)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .clickable(
                                actionRunCallback<MarkHabitDoneAction>(
                                    actionParametersOf(HabitIdKey to habit.id)
                                )
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = GlanceModifier
                                .size(10.dp)
                                .background(WidgetRed)
                                .cornerRadius(5.dp)
                        ) {}
                        Spacer(modifier = GlanceModifier.width(10.dp))
                        Text(
                            text = habit.name,
                            style = TextStyle(color = WidgetWhite, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                            modifier = GlanceModifier.defaultWeight()
                        )
                        Text(
                            text = "Marcar",
                            style = TextStyle(color = WidgetRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

class MemoCompactWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MemoCompactWidget()
}

class MemoLargeWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MemoLargeWidget()
}

object MemoWidgetUpdater {
    suspend fun updateAll(context: Context) {
        try {
            MemoCompactWidget().updateAll(context)
            MemoLargeWidget().updateAll(context)
        } catch (_: Exception) {
            // Evitar fallos si aún no hay widgets colocados en el launcher
        }
    }
}
