package com.fitness.agent.ui.training

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitness.agent.data.BodyPart
import com.fitness.agent.data.ExerciseGuideCatalog
import com.fitness.agent.data.entity.ExerciseLibrary
import com.fitness.agent.data.entity.ExerciseLog
import com.fitness.agent.domain.RestState
import com.fitness.agent.ui.components.EquipmentGlyph
import com.fitness.agent.ui.components.PillChip
import com.fitness.agent.ui.components.ProgressRing
import com.fitness.agent.ui.components.StatCell
import com.fitness.agent.ui.components.SurfaceCard
import com.fitness.agent.ui.components.durationText
import com.fitness.agent.ui.components.fmt1
import com.fitness.agent.ui.theme.Blue
import com.fitness.agent.ui.theme.BlueSoft
import com.fitness.agent.ui.theme.FaintText
import com.fitness.agent.ui.theme.Ink
import com.fitness.agent.ui.theme.Line
import com.fitness.agent.ui.theme.PageBg
import com.fitness.agent.ui.theme.SubText

private val restChoices = listOf<Int?>(null, 3, 4, 5)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionScreen(
    vm: TrainingViewModel,
    onClose: () -> Unit,
    onOpenDemo: (String) -> Unit,
) {
    val state by vm.uiState.collectAsState()
    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    var exercisesOpen by rememberSaveable { mutableStateOf(false) }
    var finishConfirm by rememberSaveable { mutableStateOf(false) }
    var weight by rememberSaveable { mutableStateOf("") }
    var reps by rememberSaveable { mutableStateOf("") }
    var inputError by rememberSaveable { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) { vm.refresh() }
    BackHandler { onClose() }

    Column(
        Modifier
            .fillMaxSize()
            .background(PageBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        SessionTopBar(
            title = state.session?.title ?: "训练",
            subtitle = state.session?.let { "${it.planLabel} · ${durationText(state.elapsedSec)}" } ?: "",
            onBack = onClose,
            onFinish = { finishConfirm = true },
            finishEnabled = state.session != null,
        )

        if (state.session == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = Blue, modifier = Modifier.size(28.dp))
                    Text("准备中…", color = SubText, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { SessionStatsCard(state) }
                item {
                    CurrentExerciseCard(
                        state = state,
                        onPick = { pickerOpen = true },
                        onDemo = { state.selectedExercise?.let { onOpenDemo(it.name) } },
                        onOpenExercises = { exercisesOpen = true },
                        onPlannedSets = vm::setPlannedTotalSets,
                        onBodyweight = vm::setBodyweight,
                    )
                }
                item {
                    InputCard(
                        state = state,
                        weight = weight,
                        reps = reps,
                        error = inputError,
                        onWeight = { weight = it; inputError = null },
                        onReps = { reps = it; inputError = null },
                        onAdd = {
                            val ok = vm.addSet(weight, reps)
                            if (ok) {
                                weight = ""
                                reps = ""
                                focusManager.clearFocus()
                                keyboard?.hide()
                            } else {
                                inputError = "请填写有效的重量与次数"
                            }
                        },
                    )
                }
                item {
                    RestCard(
                        state = state,
                        onContinue = vm::onContinue,
                        onSkip = vm::onSkip,
                        onEndExercise = vm::onEnd,
                    )
                }
                item {
                    SessionRecapCard(
                        logs = state.logs,
                        exerciseCount = state.logs.map { it.exerciseName }.distinct().size,
                        onClick = { exercisesOpen = true },
                    )
                }
            }
        }
    }

    if (exercisesOpen) {
        ModalBottomSheet(
            onDismissRequest = { exercisesOpen = false },
            containerColor = Color.White,
        ) {
            SessionExercisesSheet(
                state = state,
                onSelect = { name ->
                    vm.selectExercise(name)
                    exercisesOpen = false
                },
                onDemo = { name ->
                    exercisesOpen = false
                    onOpenDemo(name)
                },
                onDeleteSet = { vm.deleteSet(it) },
                onAddExercise = {
                    exercisesOpen = false
                    pickerOpen = true
                },
            )
        }
    }

    if (pickerOpen) {
        ModalBottomSheet(
            onDismissRequest = { pickerOpen = false },
            containerColor = Color.White,
        ) {
            ExercisePickerSheet(
                exercises = state.exercises,
                selectedName = state.selectedExercise?.name,
                onSelect = {
                    vm.selectExercise(it.name)
                    pickerOpen = false
                },
                onDemo = {
                    pickerOpen = false
                    onOpenDemo(it)
                },
            )
        }
    }

    if (finishConfirm) {
        AlertDialog(
            onDismissRequest = { finishConfirm = false },
            title = { Text("结束本场训练？") },
            text = { Text("本场已记录 ${state.logs.size} 组，结束后会出现在历史记录中。") },
            confirmButton = {
                TextButton(onClick = {
                    finishConfirm = false
                    vm.finishSession { onClose() }
                }) { Text("结束") }
            },
            dismissButton = {
                TextButton(onClick = { finishConfirm = false }) { Text("继续训练") }
            },
        )
    }
}

@Composable
private fun SessionTopBar(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    onFinish: () -> Unit,
    finishEnabled: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = Ink)
        }
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Ink)
            if (subtitle.isNotEmpty()) Text(subtitle, fontSize = 12.sp, color = SubText)
        }
        TextButton(onClick = onFinish, enabled = finishEnabled) {
            Text("结束", color = if (finishEnabled) Blue else FaintText, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SessionStatsCard(state: TrainingUiState) {
    SurfaceCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            StatCell("总容量", fmt1(state.totalVolume), unit = "kg")
            Box(Modifier.width(1.dp).height(30.dp).background(Line))
            StatCell("估算消耗", fmt1(state.totalKcal), unit = "kcal", valueColor = Blue)
            Box(Modifier.width(1.dp).height(30.dp).background(Line))
            StatCell("完成组数", state.logs.size.toString(), unit = "组")
        }
    }
}

@Composable
private fun CurrentExerciseCard(
    state: TrainingUiState,
    onPick: () -> Unit,
    onDemo: () -> Unit,
    onOpenExercises: () -> Unit,
    onPlannedSets: (Int?) -> Unit,
    onBodyweight: (Boolean) -> Unit,
) {
    val exercise = state.selectedExercise
    SurfaceCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PageBg,
                modifier = Modifier.size(52.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    EquipmentGlyph(exercise?.equipment ?: "", Modifier.size(30.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(exercise?.name ?: "未选择动作", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text(
                    exercise?.let { "${it.bodyPart} · ${it.equipment} · 间歇 ${it.targetRestSeconds ?: DEFAULT_REST_SECONDS}s" }
                        ?: "请选择一个动作",
                    fontSize = 12.sp,
                    color = SubText,
                    modifier = Modifier.padding(top = 2.dp),
                )
                if (exercise != null) {
                    TextButton(onClick = onDemo, modifier = Modifier.padding(start = 0.dp)) {
                        Text("查看动作示范", fontSize = 12.sp, color = Blue)
                    }
                }
            }
            OutlinedButton(onClick = onPick, shape = RoundedCornerShape(50)) {
                Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("更换", fontSize = 12.sp)
            }
        }

        OutlinedButton(
            onClick = onOpenExercises,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        ) {
            Icon(
                Icons.AutoMirrored.Filled.EventNote,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = Blue,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "本场动作（${sessionExerciseNames(state).size}）· 集中查看与切换",
                fontSize = 12.sp,
                modifier = Modifier.weight(1f),
            )
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = SubText, modifier = Modifier.size(15.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("本次项目总组数", fontSize = 13.sp, color = SubText)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                restChoices.forEach { total ->
                    PillChip(
                        text = total?.toString() ?: "不设",
                        selected = state.plannedTotalSets == total,
                        onClick = { onPlannedSets(total) },
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("自重动作（重量可留空）", fontSize = 13.sp, color = SubText)
            Switch(checked = state.isBodyweight, onCheckedChange = onBodyweight)
        }
    }
}

@Composable
private fun InputCard(
    state: TrainingUiState,
    weight: String,
    reps: String,
    error: String?,
    onWeight: (String) -> Unit,
    onReps: (String) -> Unit,
    onAdd: () -> Unit,
) {
    SurfaceCard {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = weight,
                onValueChange = onWeight,
                label = { Text(if (state.isBodyweight) "负重 kg（可空）" else "重量 kg") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = reps,
                onValueChange = onReps,
                label = { Text("次数") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f),
            )
        }
        if (error != null) {
            Text(error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
        }
        Button(
            onClick = onAdd,
            enabled = state.selectedExercise != null,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("记录本组")
        }
        Text(
            "录入即刷新容量与消耗；组间歇倒计时在下方控制",
            fontSize = 11.sp,
            color = FaintText,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun RestCard(
    state: TrainingUiState,
    onContinue: () -> Unit,
    onSkip: () -> Unit,
    onEndExercise: () -> Unit,
) {
    val rest = state.restState
    SurfaceCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("组间歇", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.weight(1f))
            if (rest is RestState.Counting && !state.exactAlarmsAllowed) {
                Text("精确闹钟未授权，息屏提醒可能延后", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
            }
        }
        when (rest) {
            is RestState.Idle -> {
                Text(
                    "未在计时。录入一组后，按预设时长自动开始或等待你的继续/结束。",
                    fontSize = 12.sp,
                    color = SubText,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            is RestState.WaitingForDecision -> {
                Text(
                    "第 ${rest.justCompletedSet} 组已完成，还有后续组吗？",
                    fontSize = 13.sp,
                    color = Ink,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 10.dp)) {
                    Button(onClick = onContinue, shape = RoundedCornerShape(12.dp)) { Text("继续，开始间歇") }
                    OutlinedButton(onClick = onEndExercise, shape = RoundedCornerShape(12.dp)) { Text("结束该项目") }
                }
            }

            is RestState.Counting -> {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ProgressRing(
                        progress = if (rest.targetRestSeconds > 0) {
                            state.restRemainingSec.toFloat() / rest.targetRestSeconds
                        } else {
                            0f
                        },
                        color = Blue,
                        size = 92.dp,
                        strokeWidth = 7.dp,
                    ) {
                        Text(
                            durationText(state.restRemainingSec.toLong()),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Blue,
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text("第 ${rest.justCompletedSet} 组后休息", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                        Text("预设 ${rest.targetRestSeconds}s，到点通知提醒", fontSize = 12.sp, color = SubText)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 10.dp)) {
                            OutlinedButton(onClick = onSkip, shape = RoundedCornerShape(12.dp)) { Text("提前跳过") }
                            TextButton(onClick = onEndExercise) { Text("结束该项目") }
                        }
                    }
                }
            }
        }
    }
}

/** 本场动作窗口的数据源：计划动作 ∪ 已记录动作，去重且保持计划顺序。 */
private fun sessionExerciseNames(state: TrainingUiState): List<String> {
    val planned = state.session?.plannedList().orEmpty()
    val logged = state.logs.map { it.exerciseName }.distinct()
    return (planned + logged).distinct()
}

@Composable
private fun SessionRecapCard(logs: List<ExerciseLog>, exerciseCount: Int, onClick: () -> Unit) {
    SurfaceCard(onClick = onClick) {
        Text("本场记录", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
        Text(
            if (logs.isEmpty()) {
                "还没有记录，从上方录入第一组"
            } else {
                val last = logs.last()
                "已记录 ${logs.size} 组 · $exerciseCount 个动作；最近一组 ${last.exerciseName} " +
                    "${fmt1(last.weightKg)} kg × ${last.reps}"
            },
            fontSize = 12.sp,
            color = SubText,
            modifier = Modifier.padding(top = 4.dp),
        )
        Text(
            "所有动作与逐组明细集中在「本场动作」窗口查看、切换与删除",
            fontSize = 11.sp,
            color = FaintText,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun SessionExercisesSheet(
    state: TrainingUiState,
    onSelect: (String) -> Unit,
    onDemo: (String) -> Unit,
    onDeleteSet: (Long) -> Unit,
    onAddExercise: () -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf<String?>(null) }
    val names = sessionExerciseNames(state)
    val planned = state.session?.plannedList().orEmpty()
    val library = state.exercises.associateBy { it.name }
    val current = state.selectedExercise?.name

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("本场动作", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
        Text(
            "点击动作可切换为当前录入项；展开可查看逐组记录并删除。",
            fontSize = 11.sp,
            color = SubText,
        )

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = PageBg,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(modifier = Modifier.padding(vertical = 12.dp)) {
                listOf(
                    names.size.toString() to "本场动作",
                    state.logs.size.toString() to "已记录组",
                    fmt1(state.totalVolume) to "容量 kg",
                ).forEach { (value, label) ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Text(label, fontSize = 11.sp, color = SubText)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(names) { name ->
                val logs = state.logs.filter { it.exerciseName == name }
                val meta = library[name]
                val stat = state.stats[name]
                val active = name == current
                val open = expanded == name
                SurfaceCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            expanded = if (open) null else name
                        },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .background(if (active) Blue else BlueSoft, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "${names.indexOf(name) + 1}",
                                fontSize = 11.sp,
                                color = if (active) Color.White else Blue,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
                                if (active) {
                                    Spacer(Modifier.width(6.dp))
                                    Text("当前", fontSize = 10.sp, color = Blue)
                                }
                                if (planned.contains(name)) {
                                    Spacer(Modifier.width(6.dp))
                                    Text("计划内", fontSize = 10.sp, color = SubText)
                                }
                            }
                            Text(
                                (meta?.let { "${it.bodyPart} · ${it.equipment}" } ?: "自建动作") +
                                    " · ${logs.size} 组 · ${fmt1(stat?.volume ?: 0.0)} kg",
                                fontSize = 11.sp,
                                color = SubText,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                        Icon(
                            if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = SubText,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                        OutlinedButton(onClick = { onSelect(name) }, modifier = Modifier.weight(1f)) {
                            Text(if (active) "录入中" else "设为当前", fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = { onDemo(name) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.AutoMirrored.Filled.DirectionsRun, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("示范", fontSize = 12.sp)
                        }
                    }
                    if (open) {
                        HorizontalDivider(color = Line, modifier = Modifier.padding(vertical = 10.dp))
                        if (logs.isEmpty()) {
                            Text("还没有记录组", fontSize = 12.sp, color = FaintText)
                        }
                        logs.forEach { log ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                                Box(
                                    modifier = Modifier.size(22.dp).background(BlueSoft, RoundedCornerShape(7.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("${log.setNumber}", fontSize = 10.sp, color = Blue, fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "${fmt1(log.weightKg)} kg × ${log.reps}",
                                    fontSize = 13.sp,
                                    color = Ink,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(onClick = { onDeleteSet(log.id) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Filled.Close, contentDescription = "删除这组", tint = FaintText, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        Button(onClick = onAddExercise, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("添加动作到本场", fontSize = 13.sp)
        }
    }
}

@Composable
private fun ExercisePickerSheet(
    exercises: List<ExerciseLibrary>,
    selectedName: String?,
    onSelect: (ExerciseLibrary) -> Unit,
    onDemo: (String) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val matches = exercises.filter { ExerciseGuideCatalog.matches(it.name, query) }
    val order = BodyPart.primaryParts
    val filtered = matches.groupBy { it.bodyPart }
        .toList()
        .sortedBy { (part, _) -> order.indexOf(part).let { i -> if (i < 0) 999 else i } }

    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("选择动作", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.weight(1f))
            Text("${matches.size} / ${exercises.size}", fontSize = 11.sp, color = SubText)
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("搜动作名 / 英文名 / 肌群 / 器械") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        )
        Column(
            Modifier
                .fillMaxWidth()
                .height(480.dp)
                .verticalScroll(rememberScrollState())
                .padding(top = 8.dp),
        ) {
            filtered.forEach { (part, items) ->
                Text(
                    "$part · ${items.size}",
                    fontSize = 12.sp,
                    color = SubText,
                    modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
                )
                items.forEach { exercise ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        EquipmentGlyph(exercise.equipment, Modifier.size(22.dp), color = SubText)
                        Spacer(Modifier.width(10.dp))
                        Text(exercise.name, fontSize = 14.sp, color = Ink, modifier = Modifier.weight(1f))
                        TextButton(onClick = { onDemo(exercise.name) }) {
                            Text("示范", fontSize = 11.sp, color = SubText)
                        }
                        if (exercise.name == selectedName) {
                            Text("当前", fontSize = 11.sp, color = Blue)
                        } else {
                            TextButton(onClick = { onSelect(exercise) }) { Text("选择", fontSize = 12.sp) }
                        }
                    }
                    HorizontalDivider(color = Line)
                }
            }
            if (filtered.isEmpty()) {
                Text("没有匹配的动作", fontSize = 13.sp, color = FaintText, modifier = Modifier.padding(vertical = 20.dp))
            }
        }
    }
}
