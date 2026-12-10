package com.fitness.agent.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitness.agent.data.MealType
import com.fitness.agent.data.MeasureType
import com.fitness.agent.data.entity.ExerciseLibrary
import com.fitness.agent.data.entity.FoodLibrary
import com.fitness.agent.ui.components.fmt0
import com.fitness.agent.ui.components.fmt1
import com.fitness.agent.ui.theme.Blue
import com.fitness.agent.ui.theme.BlueSoft
import com.fitness.agent.ui.theme.FaintText
import com.fitness.agent.ui.theme.Ink
import com.fitness.agent.ui.theme.Line
import com.fitness.agent.ui.theme.SubText

private fun basisLabel(food: FoodLibrary): String =
    if (food.measureType == MeasureType.COUNT) "每${food.unitName}" else "每100g"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MealSheet(
    mealType: String,
    state: HomeUiState,
    onDismiss: () -> Unit,
    onAdd: (foodName: String, quantity: String) -> Unit,
    onDelete: (Long) -> Unit,
) {
    var query by rememberSaveable(mealType) { mutableStateOf("") }
    var selectedName by rememberSaveable(mealType) { mutableStateOf<String?>(null) }
    var amount by rememberSaveable(mealType) { mutableStateOf("100") }

    val filtered = state.foods.filter {
        query.isBlank() || it.name.contains(query.trim(), ignoreCase = true)
    }
    val selected = state.foods.find { it.name == selectedName } ?: filtered.firstOrNull()
    val mealLogs = state.foodLogs.filter { it.mealType == mealType }
    val amountLabel = if (selected?.measureType == MeasureType.COUNT) {
        "数量（${selected.unitName}）"
    } else {
        "克数 g"
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = androidx.compose.ui.graphics.Color.White) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${MealType.label(mealType)}记录", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "关闭") }
            }

            if (mealLogs.isNotEmpty()) {
                Text(
                    "已记录 ${fmt0(mealLogs.sumOf { it.calories() })} kcal",
                    fontSize = 12.sp,
                    color = SubText,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
                Column(Modifier.heightIn(max = 84.dp).verticalScroll(rememberScrollState())) {
                    mealLogs.forEach { log ->
                        val amountText = if (log.measureType == MeasureType.COUNT) {
                            "${fmt1(log.quantity)}${log.unitName}"
                        } else {
                            "${fmt0(log.quantity)}g"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(log.foodName, fontSize = 14.sp, color = Ink, modifier = Modifier.weight(1f))
                            Text("$amountText · ${fmt0(log.calories())} kcal", fontSize = 12.sp, color = SubText)
                            IconButton(onClick = { onDelete(log.id) }, modifier = Modifier.size(28.dp)) {
                                Icon(
                                    Icons.Filled.DeleteOutline,
                                    contentDescription = "删除",
                                    tint = FaintText,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        HorizontalDivider(color = Line)
                    }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("搜索食物") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            )

            Column(Modifier.fillMaxWidth().height(132.dp).verticalScroll(rememberScrollState()).padding(top = 6.dp)) {
                if (filtered.isEmpty()) {
                    Text("没有匹配的食物", fontSize = 13.sp, color = FaintText, modifier = Modifier.padding(vertical = 16.dp))
                }
                filtered.forEach { food ->
                    val isSelected = food.name == selected?.name
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedName = food.name }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(food.name, fontSize = 14.sp, color = Ink)
                            Text(
                                "${basisLabel(food)} · ${fmt0(food.caloriesPerBasis)} kcal · 蛋白 ${fmt1(food.proteinPerBasis)}g",
                                fontSize = 11.sp,
                                color = SubText,
                            )
                        }
                        if (isSelected) {
                            Text("已选", fontSize = 11.sp, color = Blue, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text(amountLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        val food = selected ?: return@Button
                        onAdd(food.name, amount)
                    },
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("记入")
                }
            }
            if (selected != null) {
                val factor = if (selected.measureType == MeasureType.COUNT) {
                    amount.toDoubleOrNull() ?: 0.0
                } else {
                    (amount.toDoubleOrNull() ?: 0.0) / 100.0
                }
                Text(
                    "本次约 ${fmt0(factor * selected.caloriesPerBasis)} kcal",
                    fontSize = 11.sp,
                    color = FaintText,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WaterSheet(
    state: HomeUiState,
    onDismiss: () -> Unit,
    onAdd: (Int) -> Unit,
) {
    var custom by rememberSaveable { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = androidx.compose.ui.graphics.Color.White) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("饮水记录", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "关闭") }
            }
            Text(
                "今日 ${state.waterMl} / ${state.goal.waterTargetMl?.toString() ?: "--"} ml",
                fontSize = 13.sp,
                color = SubText,
                modifier = Modifier.padding(top = 4.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                listOf(250, 500, 750).forEach { ml ->
                    OutlinedButton(
                        onClick = { onAdd(ml); onDismiss() },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    ) { Text("+$ml ml", fontSize = 13.sp) }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = custom,
                    onValueChange = { custom = it },
                    label = { Text("自定义 ml") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        custom.toIntOrNull()?.let { onAdd(it) }
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                ) { Text("记录") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeightSheet(
    state: HomeUiState,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var weight by rememberSaveable { mutableStateOf(state.weightKg?.let { fmt1(it) } ?: "") }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = androidx.compose.ui.graphics.Color.White) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("记录体重", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "关闭") }
            }
            Text(
                state.weightKg?.let { "最近体重 ${fmt1(it)} kg" } ?: "还没有体重记录",
                fontSize = 13.sp,
                color = SubText,
                modifier = Modifier.padding(top = 4.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = weight,
                    onValueChange = { weight = it },
                    label = { Text("体重 kg") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = { onSave(weight); onDismiss() },
                    shape = RoundedCornerShape(14.dp),
                ) { Text("保存") }
            }
        }
    }
}

@Composable
fun FolderDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("新增文件夹") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("文件夹名称，如「推拉腿」") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            )
        },
        confirmButton = {
            TextButton(onClick = { onCreate(name); onDismiss() }) { Text("创建") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
fun TemplateDialog(
    folderName: String,
    exercises: List<ExerciseLibrary>,
    onDismiss: () -> Unit,
    onCreate: (name: String, exerciseNames: List<String>) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var query by rememberSaveable { mutableStateOf("") }
    var selected by remember { mutableStateOf(emptyList<String>()) }
    val focusManager = LocalFocusManager.current

    val shown = exercises.filter { query.isBlank() || it.name.contains(query.trim(), ignoreCase = true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("新建模版") },
        text = {
            Column {
                Text("保存到「$folderName」", fontSize = 12.sp, color = SubText)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("模版名称") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("搜索动作") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
                Text(
                    "选择预设动作（${selected.size}）",
                    fontSize = 12.sp,
                    color = SubText,
                    modifier = Modifier.padding(top = 10.dp),
                )
                Column(Modifier.height(220.dp).verticalScroll(rememberScrollState())) {
                    shown.forEach { exercise ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selected = if (selected.contains(exercise.name)) {
                                        selected - exercise.name
                                    } else {
                                        selected + exercise.name
                                    }
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = selected.contains(exercise.name),
                                onCheckedChange = { checked ->
                                    selected = if (checked) selected + exercise.name else selected - exercise.name
                                },
                            )
                            Column {
                                Text(exercise.name, fontSize = 14.sp, color = Ink)
                                Text(
                                    "${exercise.bodyPart} · ${exercise.equipment}",
                                    fontSize = 11.sp,
                                    color = SubText,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onCreate(name, selected); onDismiss() }) { Text("创建") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
