package com.fitness.agent.ui.profile

import android.widget.Toast
import androidx.compose.foundation.background
import com.fitness.agent.domain.TrainingCalculator
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fitness.agent.BuildConfig
import com.fitness.agent.data.RemoteConfig
import com.fitness.agent.data.UpdateManager
import com.fitness.agent.domain.ActiveCoefficients
import com.fitness.agent.ui.components.HeaderTitle
import com.fitness.agent.ui.components.SurfaceCard
import com.fitness.agent.ui.components.fmt1
import com.fitness.agent.ui.theme.FaintText
import com.fitness.agent.ui.theme.Ink
import com.fitness.agent.ui.theme.Line
import com.fitness.agent.ui.theme.PageBg
import com.fitness.agent.ui.theme.SubText

@Composable
fun ProfileScreen() {
    val vm: ProfileViewModel = viewModel()
    val state by vm.uiState.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(Unit) { vm.refresh() }

    val goal = state.goal
    var calorie by remember(goal) { mutableStateOf(goal.calorieTarget?.let { fmt0(it) } ?: "") }
    var protein by remember(goal) { mutableStateOf(goal.proteinTargetG?.let { fmt0(it) } ?: "") }
    var carbs by remember(goal) { mutableStateOf(goal.carbTargetG?.let { fmt0(it) } ?: "") }
    var fat by remember(goal) { mutableStateOf(goal.fatTargetG?.let { fmt0(it) } ?: "") }
    var water by remember(goal) { mutableStateOf(goal.waterTargetMl?.toString() ?: "") }
    var weight by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(PageBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { HeaderTitle("我的", "目标、体重与数据说明") }

        item {
            SurfaceCard {
                Text("每日目标", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text(
                    "留空表示不设目标，首页对应圆环显示 --",
                    fontSize = 11.sp,
                    color = SubText,
                    modifier = Modifier.padding(top = 2.dp, bottom = 10.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GoalField("热量 kcal", calorie) { calorie = it }
                    GoalField("饮水 ml", water) { water = it }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 10.dp)) {
                    GoalField("蛋白 g", protein) { protein = it }
                    GoalField("碳水 g", carbs) { carbs = it }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 10.dp)) {
                    GoalField("脂肪 g", fat) { fat = it }
                }
                Button(
                    onClick = { vm.saveGoals(calorie, protein, carbs, fat, water) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                ) { Text("保存目标") }
            }
        }

        item {
            SurfaceCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("体重", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Text(
                            state.weightKg?.let { "最近 ${fmt1(it)} kg" } ?: "还没有记录",
                            fontSize = 12.sp,
                            color = SubText,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    OutlinedTextField(
                        value = weight,
                        onValueChange = { weight = it },
                        label = { Text("kg") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    )
                }
                Button(
                    onClick = { vm.logWeight(weight); weight = "" },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                ) { Text("记录今日体重") }
                Text(
                    "体重会作为自重动作的默认负荷参与容量与消耗估算",
                    fontSize = 10.sp,
                    color = FaintText,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }

        item {
            SurfaceCard {
                val effectiveConfig = RemoteConfig.current(context)
                Text("数据与算法", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
                HorizontalDivider(color = Line, modifier = Modifier.padding(vertical = 10.dp))
                InfoRow("版本", "${BuildConfig.VERSION_NAME}（${BuildConfig.VERSION_CODE}）· Room v5")
                OutlinedButton(
                    onClick = { UpdateManager.openLatest(context) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                ) { Text("获取最新版", fontSize = 13.sp) }
                Text(
                    "打开下载页面后下载安装即可覆盖更新，本地训练与饮食数据会保留。",
                    fontSize = 10.sp,
                    color = FaintText,
                    modifier = Modifier.padding(top = 6.dp),
                )
                InfoRow("动作库", "${state.exerciseCount} 个预置/自建动作")
                InfoRow("动作示范", "${state.guideCount} 个动作 · 50 类示范内容 · 33 组示意动画")
                InfoRow("食物库", "${state.foodCount} 种核心食物")
                InfoRow("官方计划", "13 套（含热身、家庭自重与肩健康）")
                InfoRow(
                    "消耗系数",
                    "${effectiveConfig.coefficientVersion}：复合 " +
                        "${ActiveCoefficients.compound} / 孤立 " +
                        "${ActiveCoefficients.isolation} kcal/(kg·次)",
                )
                InfoRow("每组基线", "${ActiveCoefficients.setBaseline} kcal/组")
                InfoRow("记录来源", "manual / preset（ocr 为后续版本）")
                InfoRow("数据位置", "本地 SQLite（fitness_agent.db）")
                InfoRow("AI 能力", "暂缓（PRD F4），当前全链路本地规则")
                Text(
                    "消耗按机械功与人体肌肉效率推导的保守下限，另加每组固定基线；" +
                        "不含基础代谢，首页净平衡仅扣运动消耗。用于自身前后一致的对比，" +
                        "不是运动处方或医学数据。",
                    fontSize = 10.sp,
                    color = FaintText,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }

        item {
            SurfaceCard {
                Text("数据导出与备份", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text(
                    "文件保存在手机「下载」目录，不需要权限、不联网。数据库备份为单个 SQLite 文件，" +
                        "与网页端 web/data/fitness_agent.db 同构，可直接互换查看。",
                    fontSize = 11.sp,
                    color = SubText,
                    lineHeight = 17.sp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
                )
                BackupKind.entries.forEach { kind ->
                    OutlinedButton(
                        onClick = {
                            vm.export(kind) { message, ok ->
                                Toast.makeText(
                                    context,
                                    if (ok) "已保存到下载目录：$message" else message,
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    ) {
                        Text("导出${kind.label}", fontSize = 13.sp, modifier = Modifier.weight(1f))
                    }
                }
                Text(
                    "导出前会自动执行 WAL checkpoint，确保备份包含最新一组记录。",
                    fontSize = 10.sp,
                    color = FaintText,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun RowScope.GoalField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.weight(1f),
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, fontSize = 12.sp, color = SubText)
        Text(value, fontSize = 12.sp, color = Ink, fontWeight = FontWeight.Medium)
    }
}

private fun fmt0(value: Double): String = com.fitness.agent.ui.components.fmt0(value)
