package com.fitness.agent.ui.library

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fitness.agent.data.BodyPart
import com.fitness.agent.data.Equipment
import com.fitness.agent.data.ExerciseGuideCatalog
import com.fitness.agent.data.entity.ExerciseLibrary
import com.fitness.agent.ui.components.PillChip
import com.fitness.agent.ui.theme.Blue
import com.fitness.agent.ui.theme.BlueSoft
import com.fitness.agent.ui.theme.CardBg
import com.fitness.agent.ui.theme.FaintText
import com.fitness.agent.ui.theme.FatColor
import com.fitness.agent.ui.theme.Ink
import com.fitness.agent.ui.theme.PageBg
import com.fitness.agent.ui.theme.SubText

@Composable
fun ExerciseLibraryScreen(
    onStartExercise: (String) -> Unit,
    onOpenDemo: (String) -> Unit,
) {
    val vm: ExerciseLibraryViewModel = viewModel()
    val state by vm.uiState.collectAsState()
    val context = LocalContext.current

    var addDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.reload() }

    Column(Modifier.fillMaxSize().background(PageBg)) {
        SearchRow(
            query = state.query,
            onQuery = vm::setQuery,
            onRandom = {
                vm.randomExercise()?.let(onOpenDemo)
                    ?: Toast.makeText(context, "动作库为空", Toast.LENGTH_SHORT).show()
            },
            onAdd = { addDialog = true },
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "动作库 ${state.allCount} 个 · 当前 ${state.total} 个",
                fontSize = 11.sp,
                color = SubText,
            )
            Spacer(Modifier.weight(1f))
            Text(
                if (state.searching) "全局搜索结果" else "点击动作查看分步示范",
                fontSize = 11.sp,
                color = FaintText,
            )
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                PillChip(
                    text = "置顶 ${state.favorites.size}",
                    selected = state.favoritesOnly,
                    onClick = vm::selectFavorites,
                )
            }
            item {
                PillChip(
                    text = "全部",
                    selected = state.equipment == null && !state.favoritesOnly,
                    onClick = { vm.selectEquipment(null) },
                )
            }
            items(Equipment.ordered) { equipment ->
                PillChip(
                    text = equipment,
                    selected = state.equipment == equipment,
                    onClick = { vm.selectEquipment(equipment) },
                )
            }
        }

        Row(Modifier.fillMaxSize()) {
            LazyColumn(Modifier.width(80.dp).fillMaxHeight()) {
                itemsIndexed(state.groups) { index, group ->
                    val selected = state.groupIndex == index
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .background(
                                color = if (selected) CardBg else Color.Transparent,
                                shape = RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp),
                            )
                            .clickable { vm.selectGroup(index) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .width(3.dp)
                                .height(if (selected) 20.dp else 0.dp)
                                .background(Blue, RoundedCornerShape(2.dp)),
                        )
                        Text(
                            group.label,
                            fontSize = if (group.subPart != null) 12.sp else 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) Blue else SubText,
                            modifier = Modifier.padding(start = if (group.subPart != null) 14.dp else 10.dp),
                            maxLines = 1,
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LibraryTab.entries.forEach { tab ->
                            LibraryTabLabel(
                                text = tab.label,
                                selected = state.tab == tab,
                                onClick = { vm.selectTab(tab) },
                            )
                            Spacer(Modifier.width(14.dp))
                        }
                    }
                }
                item {
                    Text(
                        if (state.searching) "搜索「${state.query}」· ${state.total} 个结果"
                        else "${state.group.label} · ${state.total} 个动作",
                        fontSize = 12.sp,
                        color = SubText,
                    )
                }

                if (state.tab == LibraryTab.FEATURED && state.featured.isNotEmpty()) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(state.featured, key = { "featured-${it.id}" }) { exercise ->
                                FeaturedExerciseCard(
                                    exercise = exercise,
                                    favorite = state.favorites.contains(exercise.name),
                                    onFavorite = { vm.toggleFavorite(exercise.name) },
                                    onClick = { onOpenDemo(exercise.name) },
                                )
                            }
                        }
                    }
                }

                if (state.sections.all { it.items.isEmpty() }) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                if (state.searching) "没有匹配的动作，试试英文名、肌群或器械" else "这里还没有动作，可用右上角 + 新建",
                                fontSize = 13.sp,
                                color = FaintText,
                            )
                            if (state.searching) {
                                TextButton(onClick = { vm.setQuery("") }) { Text("清除搜索", fontSize = 12.sp) }
                            }
                        }
                    }
                }

                state.sections.forEach { section ->
                    if (section.items.isEmpty()) return@forEach
                    item(key = "section-${section.title}") {
                        Text(
                            "${section.title} · ${section.items.size}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Ink,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    items(
                        section.items.chunked(2),
                        key = { row -> "row-${section.title}-${row.first().id}" },
                    ) { rowItems ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            rowItems.forEach { exercise ->
                                ExerciseCard(
                                    exercise = exercise,
                                    uses = state.usage[exercise.name] ?: 0,
                                    favorite = state.favorites.contains(exercise.name),
                                    onFavorite = { vm.toggleFavorite(exercise.name) },
                                    onClick = { onOpenDemo(exercise.name) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    if (addDialog) {
        AddExerciseDialog(
            defaultBodyPart = if (state.group.part == BodyPart.ALL) BodyPart.CHEST else state.group.part,
            onDismiss = { addDialog = false },
            onSave = { name, bodyPart, equipment, rest ->
                vm.addExercise(name, bodyPart, equipment, rest)
                addDialog = false
            },
        )
    }
}

@Composable
private fun SearchRow(
    query: String,
    onQuery: (String) -> Unit,
    onRandom: () -> Unit,
    onAdd: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(shape = RoundedCornerShape(50), color = CardBg, modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 11.dp, bottom = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = SubText, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) {
                    BasicTextField(
                        value = query,
                        onValueChange = onQuery,
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 13.sp, color = Ink),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (query.isEmpty()) {
                        Text("搜动作 / 英文名 / 肌群 / 器械", fontSize = 13.sp, color = FaintText)
                    }
                }
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQuery("") }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "清除", tint = SubText, modifier = Modifier.size(16.dp))
                    }
                } else {
                    IconButton(onClick = onRandom, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Filled.Refresh, contentDescription = "随机看一个动作", tint = SubText, modifier = Modifier.size(17.dp))
                    }
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Surface(onClick = onAdd, shape = CircleShape, color = Blue, modifier = Modifier.size(42.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Add, contentDescription = "新建动作", tint = Color.White)
            }
        }
    }
}

@Composable
private fun LibraryTabLabel(text: String, selected: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick)) {
        Text(
            text,
            fontSize = if (selected) 17.sp else 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Ink else SubText,
        )
        Box(
            Modifier
                .padding(top = 4.dp)
                .width(if (selected) 20.dp else 0.dp)
                .height(3.dp)
                .background(if (selected) Blue else Color.Transparent, RoundedCornerShape(2.dp)),
        )
    }
}

private val artBrush = Brush.verticalGradient(listOf(Color(0xFFF6F9FD), Color(0xFFE9F0F8)))

@Composable
private fun FavoriteButton(favorite: Boolean, onFavorite: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onFavorite,
        shape = CircleShape,
        color = CardBg.copy(alpha = 0.85f),
        modifier = modifier.size(26.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                if (favorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = if (favorite) "取消置顶" else "置顶",
                tint = if (favorite) FatColor else SubText,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

@Composable
private fun ExerciseCard(
    exercise: ExerciseLibrary,
    uses: Int,
    favorite: Boolean,
    onFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pose = remember(exercise.name) { ExerciseGuideCatalog.guide(exercise.name).pose }
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = CardBg,
    ) {
        Column(Modifier.padding(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(108.dp)
                    .background(artBrush, RoundedCornerShape(12.dp)),
            ) {
                PoseThumbnail(
                    poseKey = pose,
                    equipment = exercise.equipment,
                    modifier = Modifier.align(Alignment.Center).size(94.dp),
                )
                Surface(
                    shape = RoundedCornerShape(topStart = 12.dp, bottomEnd = 8.dp),
                    color = Blue,
                    modifier = Modifier.align(Alignment.TopStart),
                ) {
                    Text(
                        "示范",
                        fontSize = 10.sp,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
                FavoriteButton(
                    favorite = favorite,
                    onFavorite = onFavorite,
                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
                )
                if (uses > 0) {
                    Text(
                        "${uses}组",
                        fontSize = 10.sp,
                        color = SubText,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp),
                    )
                }
            }
            Text(
                exercise.name,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp),
            )
            Text(
                "${exercise.bodyPart} · ${exercise.equipment}",
                fontSize = 10.sp,
                color = FaintText,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun FeaturedExerciseCard(
    exercise: ExerciseLibrary,
    favorite: Boolean,
    onFavorite: () -> Unit,
    onClick: () -> Unit,
) {
    val pose = remember(exercise.name) { ExerciseGuideCatalog.guide(exercise.name).pose }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = CardBg,
        modifier = Modifier.width(136.dp),
    ) {
        Column(Modifier.padding(8.dp)) {
            Box(
                modifier = Modifier.fillMaxWidth().height(68.dp).background(artBrush, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                PoseThumbnail(pose, exercise.equipment, Modifier.size(58.dp))
                FavoriteButton(
                    favorite = favorite,
                    onFavorite = onFavorite,
                    modifier = Modifier.align(Alignment.TopEnd).padding(3.dp),
                )
            }
            Text(
                exercise.name,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp),
            )
            Text(exercise.equipment, fontSize = 10.sp, color = SubText)
        }
    }
}

@Composable
private fun AddExerciseDialog(
    defaultBodyPart: String,
    onDismiss: () -> Unit,
    onSave: (name: String, bodyPart: String, equipment: String, rest: String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var bodyPart by rememberSaveable { mutableStateOf(defaultBodyPart.ifBlank { BodyPart.CHEST }) }
    var equipment by rememberSaveable { mutableStateOf(Equipment.BARBELL) }
    var rest by rememberSaveable { mutableStateOf("90") }
    var bodyMenu by remember { mutableStateOf(false) }
    var equipMenu by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("新建动作") },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("动作名称") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Box {
                    OutlinedButton(onClick = { bodyMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("部位：$bodyPart", modifier = Modifier.weight(1f))
                    }
                    DropdownMenu(expanded = bodyMenu, onDismissRequest = { bodyMenu = false }) {
                        BodyPart.primaryParts.forEach { part ->
                            DropdownMenuItem(
                                text = { Text(part) },
                                onClick = { bodyPart = part; bodyMenu = false },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Box {
                    OutlinedButton(onClick = { equipMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("器械：$equipment", modifier = Modifier.weight(1f))
                    }
                    DropdownMenu(expanded = equipMenu, onDismissRequest = { equipMenu = false }) {
                        Equipment.ordered.forEach { eq ->
                            DropdownMenuItem(
                                text = { Text(eq) },
                                onClick = { equipment = eq; equipMenu = false },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = rest,
                    onValueChange = { rest = it },
                    label = { Text("目标组间歇（秒）") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "自建动作会按「${bodyPart}」的动作模式生成通用示范内容。",
                    fontSize = 11.sp,
                    color = FaintText,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name, bodyPart, equipment, rest) },
                enabled = name.isNotBlank(),
            ) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
