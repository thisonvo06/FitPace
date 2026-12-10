package com.fitness.agent.ui.library

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitness.agent.data.ExerciseGuideCatalog
import com.fitness.agent.data.ExerciseGuide
import com.fitness.agent.ui.components.MutedTag
import com.fitness.agent.ui.theme.Blue
import com.fitness.agent.ui.theme.BlueSoft
import com.fitness.agent.ui.theme.FigureStageTop
import com.fitness.agent.ui.theme.CardBg
import com.fitness.agent.ui.theme.FaintText
import com.fitness.agent.ui.theme.FatColor
import com.fitness.agent.ui.theme.Ink
import com.fitness.agent.ui.theme.Line
import com.fitness.agent.ui.theme.PageBg
import com.fitness.agent.ui.theme.SubText

/** 用户收藏（置顶）动作。用 SharedPreferences 持久化，避免为偏好污染 Room schema。 */
object FavoritesStore {
    private const val PREF = "fitness_agent_prefs"
    private const val KEY = "favorite_exercises"

    fun names(context: Context): Set<String> =
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getStringSet(KEY, emptySet()).orEmpty().toSet()

    fun isFavorite(context: Context, name: String): Boolean = names(context).contains(name)

    /** 返回切换后的状态。 */
    fun toggle(context: Context, name: String): Boolean {
        val prefs = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val current = names(context).toMutableSet()
        val added = if (!current.add(name)) {
            current.remove(name)
            false
        } else {
            true
        }
        prefs.edit().putStringSet(KEY, current).apply()
        return added
    }
}

/**
 * 健身动作示范页：全屏浏览动作的两帧矢量示范动画、分步教学、要点、
 * 常见错误、呼吸与安全提示、训练建议与同类动作。全部内容本地离线可用。
 */
@Composable
fun ExerciseDemoScreen(
    name: String,
    onBack: () -> Unit,
    onStart: (String) -> Unit,
    onRelated: (String) -> Unit,
) {
    val context = LocalContext.current
    val guide: ExerciseGuide = remember(name) { ExerciseGuideCatalog.guide(name) }
    var playing by remember(name) { mutableStateOf(true) }
    var favorite by remember(name) { mutableStateOf(FavoritesStore.isFavorite(context, name)) }
    // 与 web 一致：每次进入动作示范页都弹出「谭师」提示，点空白处关闭
    var showTanShi by remember(name) { mutableStateOf(true) }
    val related = remember(name) { ExerciseGuideCatalog.related(name) }

    Scaffold(
        containerColor = PageBg,
        bottomBar = {
            Surface(color = CardBg, shadowElevation = 10.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = { favorite = FavoritesStore.toggle(context, name) },
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(
                            if (favorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = null,
                            tint = if (favorite) FatColor else SubText,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (favorite) "已置顶" else "置顶", fontSize = 13.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Button(
                        onClick = { onStart(name) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("用此动作开始训练", fontSize = 14.sp)
                    }
                }
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = Ink)
                    }
                    Text("动作示范", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(Modifier.weight(1f))
                    Text(
                        "${ExerciseGuideCatalog.totalCount} 个动作库",
                        fontSize = 11.sp,
                        color = SubText,
                    )
                }
            }

            item {
                Column {
                    Text(name, fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Ink)
                    if (guide.englishName != name) {
                        Text(
                            guide.englishName,
                            fontSize = 13.sp,
                            color = SubText,
                            modifier = Modifier.padding(top = 3.dp),
                        )
                    }
                    if (guide.aliases.isNotEmpty()) {
                        Text(
                            "又称：" + guide.aliases.joinToString(" · "),
                            fontSize = 11.sp,
                            color = FaintText,
                            modifier = Modifier.padding(top = 3.dp),
                        )
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { MutedTag(guide.part) }
                    item { MutedTag(guide.equipment) }
                    item { MutedTag(guide.pattern) }
                    item { MutedTag(guide.level) }
                    item { MutedTag(if (guide.compound) "复合动作" else "孤立动作") }
                }
            }

            item {
                Surface(shape = RoundedCornerShape(20.dp), color = CardBg, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("动作示范", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
                            Spacer(Modifier.weight(1f))
                            Text("灰黑解剖示意 · 离线可用", fontSize = 10.sp, color = FaintText)
                            IconButton(onClick = { playing = !playing }, modifier = Modifier.size(34.dp)) {
                                Icon(
                                    if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (playing) "暂停" else "播放",
                                    tint = Blue,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(238.dp)
                                .background(FigureStageTop, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            ExercisePoseAnimation(
                                poseKey = guide.pose,
                                equipment = guide.equipment,
                                playing = playing,
                                modifier = Modifier.fillMaxSize().padding(10.dp),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            LegendDot(FaintText, "淡色 = 起始姿势")
                            LegendDot(Blue, "实色 = 发力姿势")
                            Text("建议间歇 ${guide.restSeconds}s", fontSize = 11.sp, color = SubText)
                        }
                    }
                }
            }

            item {
                GuideCard("动作简介") {
                    Text(guide.summary, fontSize = 13.sp, color = Ink, lineHeight = 20.sp)
                    if (guide.note.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Surface(color = BlueSoft, shape = RoundedCornerShape(10.dp)) {
                            Text(
                                "变式要点：${guide.note}",
                                fontSize = 12.sp,
                                color = Blue,
                                modifier = Modifier.padding(10.dp),
                                lineHeight = 18.sp,
                            )
                        }
                    }
                }
            }

            item {
                GuideCard("目标肌群") {
                    Text("主动作肌", fontSize = 11.sp, color = SubText)
                    Spacer(Modifier.height(6.dp))
                    ChipRow(guide.primary, Blue)
                    if (guide.secondary.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text("协同肌", fontSize = 11.sp, color = SubText)
                        Spacer(Modifier.height(6.dp))
                        ChipRow(guide.secondary, SubText)
                    }
                }
            }

            item {
                GuideCard("动作步骤") {
                    guide.steps.forEachIndexed { index, step ->
                        Row(Modifier.padding(vertical = 6.dp)) {
                            Box(
                                modifier = Modifier.size(24.dp).background(Blue, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("${index + 1}", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(step, fontSize = 13.sp, color = Ink, lineHeight = 19.sp, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            item {
                GuideCard("关键要领") { BulletRows(guide.cues, Blue, "✓") }
            }

            item {
                GuideCard("常见错误") { BulletRows(guide.mistakes, FatColor, "!") }
            }

            item {
                GuideCard("呼吸 · 安全 · 训练建议") {
                    InfoLine("呼吸节奏", guide.breathing)
                    InfoLine("安全提示", guide.safety)
                    InfoLine("组次建议", guide.prescription)
                    InfoLine("进退阶", guide.progress)
                }
            }

            if (related.isNotEmpty()) {
                item {
                    GuideCard("同类动作") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(related) { rel ->
                                Surface(
                                    onClick = { onRelated(rel) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = BlueSoft,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        PoseThumbnail(
                                            poseKey = ExerciseGuideCatalog.guide(rel).pose,
                                            equipment = ExerciseGuideCatalog.guide(rel).equipment,
                                            modifier = Modifier.size(26.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(rel, fontSize = 12.sp, color = Blue, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    "示范为程序化矢量示意，用于理解动作轨迹与发力方向；" +
                        "热量与消耗均为可解释近似，内容仅供训练参考，如有伤痛请咨询专业人士。",
                    fontSize = 10.sp,
                    color = FaintText,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
        }
    }

    if (showTanShi) {
        TanShiPromo(onDismiss = { showTanShi = false })
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(color, RoundedCornerShape(4.dp)))
        Spacer(Modifier.width(5.dp))
        Text(label, fontSize = 10.sp, color = SubText)
    }
}

@Composable
private fun GuideCard(title: String, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(20.dp), color = CardBg, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(3.dp).height(16.dp).background(Blue, RoundedCornerShape(2.dp)))
                Spacer(Modifier.width(8.dp))
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun ChipRow(items: List<String>, color: Color) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(items) { text ->
            Surface(shape = RoundedCornerShape(8.dp), color = color.copy(alpha = 0.10f)) {
                Text(
                    text,
                    fontSize = 12.sp,
                    color = color,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}

/** 「去看谭师」提示：点卡片以外区域关闭，与 web 的 data-bg 点击委托行为一致。 */
@Composable
private fun TanShiPromo(onDismiss: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x66000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = CardBg,
            shadowElevation = 12.dp,
            modifier = Modifier
                .padding(horizontal = 40.dp)
                .clickable(enabled = false, onClick = {}),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Blue,
                ) {
                    Text(
                        "推荐",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp),
                    )
                }
                Text(
                    "去看谭师（谭成义）",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                    modifier = Modifier.padding(top = 14.dp),
                )
                Text(
                    "点击空白处关闭",
                    fontSize = 12.sp,
                    color = FaintText,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun BulletRows(items: List<String>, color: Color, mark: String) {
    items.forEach { text ->
        Row(Modifier.padding(vertical = 5.dp)) {
            Text(mark, fontSize = 13.sp, color = color, fontWeight = FontWeight.Bold, modifier = Modifier.width(20.dp))
            Text(text, fontSize = 13.sp, color = Ink, lineHeight = 19.sp, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Column(Modifier.padding(vertical = 6.dp)) {
        Text(label, fontSize = 11.sp, color = SubText, fontWeight = FontWeight.Medium)
        Text(value, fontSize = 13.sp, color = Ink, lineHeight = 19.sp, modifier = Modifier.padding(top = 2.dp))
    }
}
