package com.fitness.agent.ui.home

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.BakeryDining
import androidx.compose.material.icons.filled.BreakfastDining
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DinnerDining
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.LunchDining
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fitness.agent.data.MealType
import com.fitness.agent.data.PresetCatalog
import com.fitness.agent.data.RemoteConfig
import com.fitness.agent.data.repository.FolderWithTemplates
import com.fitness.agent.data.repository.SessionSummary
import com.fitness.agent.ui.components.EmptyTip
import com.fitness.agent.ui.components.MutedTag
import com.fitness.agent.ui.components.PillChip
import com.fitness.agent.ui.components.ProgressRing
import com.fitness.agent.ui.components.SectionTitle
import com.fitness.agent.ui.components.SurfaceCard
import com.fitness.agent.ui.components.durationText
import com.fitness.agent.ui.components.fmt0
import com.fitness.agent.ui.components.fmt1
import com.fitness.agent.ui.components.fmtGoal
import com.fitness.agent.ui.components.monthDayText
import com.fitness.agent.ui.components.signed1
import com.fitness.agent.ui.components.weekdayText
import com.fitness.agent.ui.theme.Blue
import com.fitness.agent.ui.theme.BlueSoft
import com.fitness.agent.ui.theme.CardBg
import com.fitness.agent.ui.theme.CarbColor
import com.fitness.agent.ui.theme.FaintText
import com.fitness.agent.ui.theme.FatColor
import com.fitness.agent.ui.theme.Ink
import com.fitness.agent.ui.theme.Line
import com.fitness.agent.ui.theme.PageBg
import com.fitness.agent.ui.theme.ProteinColor
import com.fitness.agent.ui.theme.SubText
import com.fitness.agent.ui.theme.WaterColor

@Composable
fun HomeScreen(
    onOpenSession: () -> Unit,
    onStartTraining: () -> Unit,
    onStartPlan: (String, List<String>) -> Unit,
    onStartTemplate: (String, List<String>) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenTemplates: () -> Unit,
    onSessionsChanged: () -> Unit,
) {
    val vm: HomeViewModel = viewModel()
    val state by vm.uiState.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(Unit) { vm.refresh() }

    var dietCollapsed by rememberSaveable { mutableStateOf(false) }
    var mealSheet by rememberSaveable { mutableStateOf<String?>(null) }
    var waterSheet by rememberSaveable { mutableStateOf(false) }
    var weightSheet by rememberSaveable { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<SessionSummary?>(null) }

    Box(Modifier.fillMaxSize().background(PageBg)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                HomeTopBar(
                    onOpenLibrary = onOpenLibrary,
                    onMenu = onOpenProfile,
                )
            }
            item {
                DietCard(
                    state = state,
                    collapsed = dietCollapsed,
                    onToggle = { dietCollapsed = !dietCollapsed },
                    onMeal = { mealSheet = it },
                    onWater = { waterSheet = true },
                    onWeight = { weightSheet = true },
                )
            }
            item {
                TodayTraining(
                    state = state,
                    onOpenSession = onOpenSession,
                    onStartTraining = onStartTraining,
                    onDelete = { deleteTarget = it },
                )
            }
            item {
                TemplateEntryCard(
                    officialCount = RemoteConfig.current(context).plans.size,
                    personalCount = state.folders.sumOf { it.templates.size },
                    onClick = onOpenTemplates,
                )
            }
            item {
                Text(
                    "净平衡 ${signed1(state.netBalance)} kcal（摄入 ${fmt0(state.intake.calories)} − 运动 ${fmt1(state.burnedKcal)}）",
                    fontSize = 11.sp,
                    color = FaintText,
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                )
            }
        }

        mealSheet?.let { mealType ->
            MealSheet(
                mealType = mealType,
                state = state,
                onDismiss = { mealSheet = null },
                onAdd = { food, quantity -> vm.addFood(mealType, food, quantity) },
                onDelete = { vm.deleteFood(it) },
            )
        }
        if (waterSheet) {
            WaterSheet(
                state = state,
                onDismiss = { waterSheet = false },
                onAdd = { vm.addWater(it) },
            )
        }
        if (weightSheet) {
            WeightSheet(
                state = state,
                onDismiss = { weightSheet = false },
                onSave = { vm.logWeight(it) },
            )
        }
        deleteTarget?.let { target ->
            AlertDialog(
                onDismissRequest = { deleteTarget = null },
                title = { Text("删除这条训练记录？") },
                text = {
                    Text(
                        "「${target.session.title}」的 ${target.sets} 组记录会一并删除，且不可恢复。" +
                            if (target.session.endedAt == null) "当前会话正在训练中。" else "",
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            deleteTarget = null
                            vm.deleteSession(target.session.id) { onSessionsChanged() }
                        },
                    ) { Text("删除", color = FatColor, fontWeight = FontWeight.SemiBold) }
                },
                dismissButton = {
                    TextButton(onClick = { deleteTarget = null }) { Text("取消") }
                },
            )
        }
    }
}

@Composable
private fun HomeTopBar(onOpenLibrary: () -> Unit, onMenu: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "${monthDayText(java.time.LocalDate.now().toString())} ${weekdayText(java.time.LocalDate.now().toString())}",
            fontSize = 14.sp,
            color = SubText,
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.weight(1f))
        TextButton(onClick = onOpenLibrary) {
            Icon(Icons.AutoMirrored.Filled.DirectionsRun, contentDescription = null, tint = Ink, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("动作示范", fontSize = 13.sp, color = Ink)
        }
        IconButton(onClick = onMenu) {
            Icon(Icons.Filled.Apps, contentDescription = "更多", tint = Ink)
        }
    }
}

@Composable
private fun DietCard(
    state: HomeUiState,
    collapsed: Boolean,
    onToggle: () -> Unit,
    onMeal: (String) -> Unit,
    onWater: () -> Unit,
    onWeight: () -> Unit,
) {
    SurfaceCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("饮食记录", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onToggle) {
                Icon(
                    imageVector = if (collapsed) Icons.Filled.ChevronRight else Icons.Filled.ExpandMore,
                    contentDescription = if (collapsed) "展开" else "收起",
                    tint = SubText,
                )
            }
        }

        if (!collapsed) {
            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 2.dp)) {
                Text(fmt0(state.intake.calories), fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text(
                    " / 目标 ${fmtGoal(state.goal.calorieTarget)} 大卡",
                    fontSize = 13.sp,
                    color = SubText,
                    modifier = Modifier.padding(bottom = 3.dp),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                NutrientRing(
                    label = "蛋白(g)",
                    current = state.intake.protein,
                    target = state.goal.proteinTargetG,
                    color = ProteinColor,
                )
                NutrientRing(
                    label = "碳水(g)",
                    current = state.intake.carbs,
                    target = state.goal.carbTargetG,
                    color = CarbColor,
                )
                NutrientRing(
                    label = "脂肪(g)",
                    current = state.intake.fat,
                    target = state.goal.fatTargetG,
                    color = FatColor,
                )
                NutrientRing(
                    label = "饮水(ml)",
                    current = state.waterMl.toDouble(),
                    target = state.goal.waterTargetMl?.toDouble(),
                    color = WaterColor,
                )
            }
        }

        HorizontalDivider(color = Line, modifier = Modifier.padding(vertical = 12.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            QuickAction("早餐", Icons.Filled.BreakfastDining) { onMeal(MealType.BREAKFAST) }
            QuickAction("午餐", Icons.Filled.LunchDining) { onMeal(MealType.LUNCH) }
            QuickAction("晚餐", Icons.Filled.DinnerDining) { onMeal(MealType.DINNER) }
            QuickAction("加餐", Icons.Filled.BakeryDining) { onMeal(MealType.SNACK) }
            QuickAction("饮水", Icons.Filled.LocalDrink, onWater)
            QuickAction("记体重", Icons.Filled.MonitorWeight, onWeight)
        }
    }
}

@Composable
private fun NutrientRing(label: String, current: Double, target: Double?, color: Color) {
    val targetValue = target ?: 0.0
    val progress = if (targetValue > 0) (current / targetValue).toFloat() else 0f
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(74.dp)) {
        ProgressRing(progress = progress, color = color, size = 66.dp, strokeWidth = 5.dp) {
            Text(fmt0(current), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
        }
        Text(
            "${fmt0(current)} / ${fmtGoal(target)}",
            fontSize = 10.sp,
            color = SubText,
            modifier = Modifier.padding(top = 4.dp),
        )
        Text(label, fontSize = 12.sp, color = Ink, modifier = Modifier.padding(top = 1.dp))
        Text(
            "${(progress.coerceIn(0f, 1f) * 100).toInt()}%",
            fontSize = 10.sp,
            color = FaintText,
        )
    }
}

@Composable
private fun QuickAction(label: String, icon: ImageVector, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(52.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
    ) {
        Icon(icon, contentDescription = label, tint = Ink, modifier = Modifier.size(23.dp))
        Text(label, fontSize = 10.sp, color = SubText, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun TodayTraining(
    state: HomeUiState,
    onOpenSession: () -> Unit,
    onStartTraining: () -> Unit,
    onDelete: (SessionSummary) -> Unit,
) {
    SectionTitle("今日训练")
    if (state.sessions.isEmpty()) {
        SurfaceCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("今天还没有训练", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                    Text("选好动作，逐组记录即可实时看到容量与消耗", fontSize = 12.sp, color = SubText)
                }
                OutlinedButton(onClick = onStartTraining, shape = RoundedCornerShape(50)) {
                    Text("开始", fontSize = 12.sp)
                }
            }
        }
    } else {
        state.sessions.asReversed().forEach { summary ->
            SessionSummaryCard(
                summary = summary,
                onClick = if (summary.session.endedAt == null) onOpenSession else null,
                onDelete = { onDelete(summary) },
            )
        }
    }
}

@Composable
private fun SessionSummaryCard(
    summary: SessionSummary,
    onClick: (() -> Unit)?,
    onDelete: () -> Unit,
) {
    SurfaceCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(summary.session.title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(Modifier.width(8.dp))
                    MutedTag(summary.session.planLabel)
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    MutedTag("动作 ${summary.exerciseCount}")
                    MutedTag("组数 ${summary.sets}")
                    MutedTag("容量 ${fmt0(summary.totalVolume)}kg")
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    durationText(summary.session.durationSec()),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                )
                Text(
                    if (summary.session.endedAt == null) "进行中 · 点击继续" else "已完成",
                    fontSize = 11.sp,
                    color = if (summary.session.endedAt == null) Blue else SubText,
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.padding(start = 2.dp).size(32.dp)) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = "删除训练",
                    tint = FaintText,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

/** 首页入口：两类模版集中到一个页面选择，不再把长列表铺在首页。 */
@Composable
private fun TemplateEntryCard(officialCount: Int, personalCount: Int, onClick: () -> Unit) {
    SurfaceCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(12.dp), color = BlueSoft, modifier = Modifier.size(44.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Text("模版", fontSize = 11.sp, color = Blue, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("训练模版", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text(
                    "官方计划 $officialCount 套 · 个人模版 $personalCount 个，选一套开始训练",
                    fontSize = 11.sp,
                    color = SubText,
                )
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = SubText, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun OfficialPlanCard(
    name: String,
    focus: String,
    exerciseCount: Int,
    onStart: () -> Unit,
) {
    SurfaceCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(12.dp), color = BlueSoft, modifier = Modifier.size(44.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Text("计划", fontSize = 11.sp, color = Blue, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text("$focus · $exerciseCount 个动作", fontSize = 11.sp, color = SubText)
            }
            TextButton(onClick = onStart) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Blue, modifier = Modifier.size(18.dp))
                Text("开始", color = Blue, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun FolderSectionHeader(count: Int, expanded: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (expanded) Icons.Filled.ExpandMore else Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = SubText,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text("我的模版集 ($count)", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink)
    }
}

@Composable
private fun FolderRow(
    folder: FolderWithTemplates,
    expanded: Boolean,
    onToggle: () -> Unit,
    onStartTemplate: (String, List<String>) -> Unit,
    onCreateTemplate: () -> Unit,
) {
    SurfaceCard {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = Blue, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(folder.folder.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink, modifier = Modifier.weight(1f))
            Text("${folder.templates.size} 个模版", fontSize = 11.sp, color = SubText)
            Icon(
                if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = null,
                tint = SubText,
                modifier = Modifier.size(18.dp),
            )
        }
        if (expanded) {
            HorizontalDivider(color = Line, modifier = Modifier.padding(vertical = 10.dp))
            if (folder.templates.isEmpty()) {
                Text("这个文件夹还没有模版", fontSize = 12.sp, color = FaintText)
            }
            folder.templates.forEach { template ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
                    Box(Modifier.weight(1f)) {
                        Column {
                            Text(template.template.name, fontSize = 14.sp, color = Ink)
                            Text(
                                template.exerciseNames.joinToString(" · ").ifEmpty { "未预设动作" },
                                fontSize = 11.sp,
                                color = SubText,
                                maxLines = 1,
                            )
                        }
                    }
                    TextButton(onClick = { onStartTemplate(template.template.name, template.exerciseNames) }) {
                        Text("开始", fontSize = 12.sp, color = Blue)
                    }
                }
            }
            TextButton(onClick = onCreateTemplate, modifier = Modifier.padding(top = 2.dp)) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("新建模版", fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun AddFolderRow(onAdd: () -> Unit, onRefresh: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(BlueSoft.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
            .clickable(onClick = onAdd)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Folder, contentDescription = null, tint = Blue, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("新增文件夹", fontSize = 14.sp, color = Blue, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        IconButton(onClick = onRefresh) {
            Icon(Icons.Filled.Refresh, contentDescription = "刷新", tint = SubText, modifier = Modifier.size(18.dp))
        }
    }
}

// ---------------------------------------------------------------------------
// 训练模版中心：官方计划 / 个人模版 两个选项集中在同一页面选择
// ---------------------------------------------------------------------------

private enum class TemplateKind(val label: String, val icon: ImageVector) {
    OFFICIAL("官方计划", Icons.AutoMirrored.Filled.EventNote),
    PERSONAL("个人模版", Icons.Filled.FolderOpen),
}

@Composable
fun TemplateHubScreen(
    onBack: () -> Unit,
    onStartPlan: (String, List<String>) -> Unit,
    onStartTemplate: (String, List<String>) -> Unit,
) {
    val vm: HomeViewModel = viewModel()
    val state by vm.uiState.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(Unit) { vm.refresh() }

    var selected by rememberSaveable { mutableIntStateOf(0) }
    var expandedPlan by rememberSaveable { mutableStateOf<String?>(null) }
    var foldersOpen by rememberSaveable { mutableStateOf(true) }
    var expandedFolders by remember { mutableStateOf(emptySet<Long>()) }
    var folderDialog by rememberSaveable { mutableStateOf(false) }
    var templateFolder by remember { mutableStateOf<FolderWithTemplates?>(null) }

    BackHandler { onBack() }

    Column(
        Modifier
            .fillMaxSize()
            .background(PageBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = Ink)
            }
            Column(Modifier.weight(1f)) {
                Text("训练模版", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text("两类模版集中选择 · 全部本地离线", fontSize = 11.sp, color = SubText)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TemplateKind.entries.forEachIndexed { index, kind ->
                        val active = index == selected
                        Surface(
                            onClick = { selected = index; expandedPlan = null },
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) BlueSoft else CardBg,
                            border = BorderStroke(1.dp, if (active) Blue else Line),
                            modifier = Modifier.weight(1f).height(74.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    kind.icon,
                                    contentDescription = null,
                                    tint = if (active) Blue else SubText,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        kind.label,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) Blue else Ink,
                                    )
                                    Text(
                                        if (kind == TemplateKind.OFFICIAL) {
                                            "${RemoteConfig.current(context).plans.size} 套计划"
                                        } else {
                                            "${state.folders.sumOf { it.templates.size }} 个自建模版"
                                        },
                                        fontSize = 11.sp,
                                        color = SubText,
                                    )
                                }
                                if (active) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = "已选",
                                        tint = Blue,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            when (TemplateKind.entries[selected]) {
                TemplateKind.OFFICIAL -> {
                    RemoteConfig.current(context).plans.forEach { plan ->
                        item(key = "hub-plan-${plan.name}") {
                            HubPlanCard(
                                name = plan.name,
                                focus = plan.focus,
                                exerciseNames = plan.exerciseNames,
                                expanded = expandedPlan == plan.name,
                                onToggle = {
                                    expandedPlan = if (expandedPlan == plan.name) null else plan.name
                                },
                                onStart = { onStartPlan(plan.name, plan.exerciseNames) },
                            )
                        }
                    }
                }

                TemplateKind.PERSONAL -> {
                    item {
                        FolderSectionHeader(
                            count = state.folders.size,
                            expanded = foldersOpen,
                            onToggle = { foldersOpen = !foldersOpen },
                        )
                    }
                    if (foldersOpen) {
                        if (state.folders.isEmpty()) {
                            item { EmptyTip("还没有模版集，先新建一个文件夹") }
                        }
                        state.folders.forEach { folder ->
                            item(key = "hub-folder-${folder.folder.id}") {
                                FolderRow(
                                    folder = folder,
                                    expanded = expandedFolders.contains(folder.folder.id),
                                    onToggle = {
                                        expandedFolders = if (expandedFolders.contains(folder.folder.id)) {
                                            expandedFolders - folder.folder.id
                                        } else {
                                            expandedFolders + folder.folder.id
                                        }
                                    },
                                    onStartTemplate = onStartTemplate,
                                    onCreateTemplate = { templateFolder = folder },
                                )
                            }
                        }
                    }
                    item {
                        AddFolderRow(
                            onAdd = { folderDialog = true },
                            onRefresh = { vm.refresh() },
                        )
                    }
                }
            }

            item {
                Text(
                    "按 PRD F4，AI 生成个人计划暂缓；当前版本不引入 AI。模版启动后会自动带入动作清单，" +
                        "训练中可在「本场动作」窗口查看与切换。",
                    fontSize = 11.sp,
                    color = FaintText,
                    lineHeight = 16.sp,
                )
            }
        }
    }

    if (folderDialog) {
        FolderDialog(
            onDismiss = { folderDialog = false },
            onCreate = { vm.createFolder(it) },
        )
    }
    templateFolder?.let { folder ->
        TemplateDialog(
            folderName = folder.folder.name,
            exercises = state.exercises,
            onDismiss = { templateFolder = null },
            onCreate = { name, names -> vm.createTemplate(folder.folder.id, name, names) },
        )
    }
}

@Composable
private fun HubPlanCard(
    name: String,
    focus: String,
    exerciseNames: List<String>,
    expanded: Boolean,
    onToggle: () -> Unit,
    onStart: () -> Unit,
) {
    SurfaceCard {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(shape = RoundedCornerShape(12.dp), color = BlueSoft, modifier = Modifier.size(40.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Text("计划", fontSize = 11.sp, color = Blue, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text("$focus · ${exerciseNames.size} 个动作", fontSize = 11.sp, color = SubText)
            }
            Icon(
                if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = null,
                tint = SubText,
                modifier = Modifier.size(18.dp),
            )
        }
        if (expanded) {
            HorizontalDivider(color = Line, modifier = Modifier.padding(vertical = 10.dp))
            exerciseNames.forEachIndexed { index, exercise ->
                Text(
                    "${index + 1}. $exercise",
                    fontSize = 12.sp,
                    color = SubText,
                    modifier = Modifier.padding(vertical = 2.dp),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 10.dp)) {
            OutlinedButton(onClick = onToggle, modifier = Modifier.weight(1f)) {
                Text(if (expanded) "收起动作" else "查看动作", fontSize = 12.sp)
            }
            Button(onClick = onStart, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("开始训练", fontSize = 12.sp)
            }
        }
    }
}
