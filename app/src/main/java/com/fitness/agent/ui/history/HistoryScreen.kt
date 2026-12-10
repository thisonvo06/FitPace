package com.fitness.agent.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fitness.agent.data.repository.SessionSummary
import com.fitness.agent.ui.components.EmptyTip
import com.fitness.agent.ui.components.HeaderTitle
import com.fitness.agent.ui.components.MutedTag
import com.fitness.agent.ui.components.SurfaceCard
import com.fitness.agent.ui.components.durationText
import com.fitness.agent.ui.components.fmt0
import com.fitness.agent.ui.components.fmt1
import com.fitness.agent.ui.components.monthDayText
import com.fitness.agent.ui.components.weekdayText
import com.fitness.agent.ui.theme.Blue
import com.fitness.agent.ui.theme.FaintText
import com.fitness.agent.ui.theme.Ink
import com.fitness.agent.ui.theme.Line
import com.fitness.agent.ui.theme.PageBg
import com.fitness.agent.ui.theme.SubText

@Composable
fun HistoryScreen() {
    val vm: HistoryViewModel = viewModel()
    val state by vm.uiState.collectAsState()

    LaunchedEffect(Unit) { vm.refresh() }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(PageBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            HeaderTitle("历史", "共 ${state.totalSessions} 场训练 · 累计容量 ${fmt0(state.totalVolume)} kg")
        }
        item { TrendChart(state.trend) }
        if (state.groups.isEmpty()) {
            item { EmptyTip("还没有训练记录，去「动作」页选个动作开始吧") }
        }
        state.groups.forEach { group ->
            item(key = "day-${group.date}") {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    Text(
                        monthDayText(group.date),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(weekdayText(group.date), fontSize = 12.sp, color = SubText)
                    Spacer(Modifier.weight(1f))
                    Text(
                        "${group.sessions.size} 场 · ${group.sets} 组 · ${fmt0(group.volume)} kg",
                        fontSize = 11.sp,
                        color = SubText,
                    )
                }
            }
            group.sessions.forEach { summary ->
                item(key = "session-${summary.session.id}") {
                    HistorySessionCard(summary)
                }
            }
        }
    }
}

@Composable
private fun HistorySessionCard(summary: SessionSummary) {
    SurfaceCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        summary.session.title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink,
                    )
                    Spacer(Modifier.width(8.dp))
                    MutedTag(summary.session.planLabel)
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 6.dp),
                ) {
                    MutedTag("动作 ${summary.exerciseCount}")
                    MutedTag("组数 ${summary.sets}")
                    MutedTag("耗费 ${fmt1(summary.totalKcal)} kcal")
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    durationText(summary.session.durationSec()),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Blue,
                )
                Text("已完成", fontSize = 11.sp, color = SubText)
            }
        }
        HorizontalDivider(color = Line, modifier = Modifier.padding(top = 10.dp, bottom = 8.dp))
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            FooterMetric("容量", "${fmt0(summary.totalVolume)} kg")
            FooterMetric("组数", "${summary.sets}")
            FooterMetric("动作", "${summary.exerciseCount}")
            FooterMetric("消耗", "${fmt1(summary.totalKcal)} kcal")
        }
        if (summary.session.endedAt == null) {
            Text("进行中", fontSize = 11.sp, color = Blue, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

@Composable
private fun FooterMetric(label: String, value: String) {
    Column {
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        Text(label, fontSize = 10.sp, color = FaintText)
    }
}
