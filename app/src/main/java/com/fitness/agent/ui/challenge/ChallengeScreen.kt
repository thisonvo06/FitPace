package com.fitness.agent.ui.challenge

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fitness.agent.ui.components.HeaderTitle
import com.fitness.agent.ui.components.SurfaceCard
import com.fitness.agent.ui.components.fmt0
import com.fitness.agent.ui.components.monthDayText
import com.fitness.agent.ui.theme.Blue
import com.fitness.agent.ui.theme.BlueSoft
import com.fitness.agent.ui.theme.FaintText
import com.fitness.agent.ui.theme.Ink
import com.fitness.agent.ui.theme.PageBg
import com.fitness.agent.ui.theme.SubText
import com.fitness.agent.ui.theme.WaterColor

@Composable
fun ChallengeScreen() {
    val vm: ChallengeViewModel = viewModel()
    val state by vm.uiState.collectAsState()

    LaunchedEffect(Unit) { vm.refresh() }

    val volumeTarget = state.volumeTarget
    val sessionTarget = state.sessionTarget
    var targetDialog by rememberSaveable { mutableStateOf(false) }
    var volumeText by rememberSaveable { mutableStateOf("") }
    var sessionsText by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(PageBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            HeaderTitle(
                "挑战",
                "本周从 ${monthDayText(state.weekStart)} 开始 · 全部本地规则统计",
            )
        }
        item {
            SurfaceCard {
                Text("本周训练容量", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
                Row(
                    modifier = Modifier.padding(top = 6.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(fmt0(state.weekVolume), fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Text(
                        " / ${fmt0(volumeTarget)} kg",
                        fontSize = 13.sp,
                        color = SubText,
                        modifier = Modifier.padding(bottom = 5.dp),
                    )
                }
                LinearProgressIndicator(
                    progress = { (state.weekVolume / volumeTarget).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    color = Blue,
                    trackColor = BlueSoft,
                    strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
                )
                Text(
                    "目标 ${fmt0(volumeTarget)} kg/周 · 点下方按钮可调整",
                    fontSize = 11.sp,
                    color = FaintText,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
        item {
            SurfaceCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("本周训练次数", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Text(
                            "记录 ${state.weekSessions} 天",
                            fontSize = 12.sp,
                            color = SubText,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    Text(
                        "${state.weekSessions} / $sessionTarget",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (state.weekSessions >= sessionTarget) WaterColor else Blue,
                    )
                }
                LinearProgressIndicator(
                    progress = { (state.weekSessions.toFloat() / sessionTarget).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    color = WaterColor,
                    trackColor = Color(0xFFE8F6F4),
                    strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
                )
            }
        }
        item {
            SurfaceCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("连续打卡", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Text(
                            "以有训练记录的自然日计",
                            fontSize = 12.sp,
                            color = SubText,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    Text("${state.streakDays} 天", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Ink)
                }
            }
        }
        item {
            SurfaceCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("本周估算消耗", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Text("按训练容量 × 经验系数估算", fontSize = 11.sp, color = SubText)
                    }
                    Text("${fmt0(state.weekKcal)} kcal", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Blue)
                }
            }
        }

        item {
            TextButton(
                onClick = {
                    volumeText = fmt0(volumeTarget)
                    sessionsText = sessionTarget.toString()
                    targetDialog = true
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("设置本周目标", fontSize = 12.sp, color = Blue) }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BlueSoft, RoundedCornerShape(16.dp))
                    .padding(14.dp),
            ) {
                Text("挑战只是本地统计", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Blue)
                Text(
                    "当前版本不做社交排行、不做激励任务；这里的数字只用来观察训练量是否稳定。",
                    fontSize = 11.sp,
                    color = SubText,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }

    if (targetDialog) {
        AlertDialog(
            onDismissRequest = { targetDialog = false },
            title = { Text("设置本周目标") },
            text = {
                Column {
                    OutlinedTextField(
                        value = volumeText,
                        onValueChange = { volumeText = it },
                        label = { Text("训练容量目标 kg") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    OutlinedTextField(
                        value = sessionsText,
                        onValueChange = { sessionsText = it },
                        label = { Text("训练天数目标") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (vm.saveTargets(volumeText, sessionsText)) targetDialog = false
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { targetDialog = false }) { Text("取消") } },
        )
    }
}
