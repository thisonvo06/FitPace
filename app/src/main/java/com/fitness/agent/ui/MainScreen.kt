package com.fitness.agent.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fitness.agent.data.UpdateInfo
import com.fitness.agent.data.UpdateManager
import com.fitness.agent.ui.history.HistoryScreen
import com.fitness.agent.ui.home.HomeScreen
import com.fitness.agent.ui.home.TemplateHubScreen
import com.fitness.agent.ui.library.ExerciseDemoScreen
import com.fitness.agent.ui.library.ExerciseLibraryScreen
import com.fitness.agent.ui.profile.ProfileScreen
import com.fitness.agent.ui.theme.Blue
import com.fitness.agent.ui.theme.CardBg
import com.fitness.agent.ui.theme.Ink
import com.fitness.agent.ui.theme.PageBg
import com.fitness.agent.ui.theme.SubText
import com.fitness.agent.ui.training.SessionScreen
import com.fitness.agent.ui.training.TrainingViewModel

private data class Tab(val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("训练", Icons.AutoMirrored.Filled.EventNote),
    Tab("动作", Icons.AutoMirrored.Filled.DirectionsRun),
    Tab("历史", Icons.Filled.Schedule),
    Tab("我的", Icons.Filled.Person),
)

@Composable
fun MainScreen() {
    val context = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var sessionOpen by rememberSaveable { mutableStateOf(false) }
    var demoName by rememberSaveable { mutableStateOf<String?>(null) }
    var demoFromSession by rememberSaveable { mutableStateOf(false) }
    var templatesOpen by rememberSaveable { mutableStateOf(false) }
    var updateInfo: UpdateInfo? by remember { mutableStateOf<UpdateInfo?>(null) }
    val trainingVm: TrainingViewModel = viewModel()

    LaunchedEffect(Unit) {
        updateInfo = UpdateManager.checkIfNeeded(context)
    }

    if (templatesOpen) {
        TemplateHubScreen(
            onBack = { templatesOpen = false },
            onStartPlan = { name, exercises ->
                trainingVm.startFromPlan(name, exercises)
                templatesOpen = false
                sessionOpen = true
            },
            onStartTemplate = { name, exercises ->
                trainingVm.startFromTemplate(name, exercises)
                templatesOpen = false
                sessionOpen = true
            },
        )
        return
    }

    if (sessionOpen) {
        SessionScreen(
            vm = trainingVm,
            onClose = { sessionOpen = false },
            onOpenDemo = { name ->
                sessionOpen = false
                demoFromSession = true
                demoName = name
            },
        )
        return
    }

    demoName?.let { current ->
        ExerciseDemoScreen(
            name = current,
            onBack = {
                val backToSession = demoFromSession
                demoName = null
                demoFromSession = false
                if (backToSession) sessionOpen = true
            },
            onStart = { name ->
                demoFromSession = false
                trainingVm.ensureSession { trainingVm.selectExercise(name) }
                demoName = null
                sessionOpen = true
            },
            onRelated = { demoName = it },
        )
        return
    }

    Scaffold(
        containerColor = PageBg,
        bottomBar = {
            AppBottomBar(
                selected = tab,
                onSelect = { tab = it },
                onTraining = {
                    trainingVm.ensureSession()
                    sessionOpen = true
                },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize().background(PageBg)) {
            when (tab) {
                0 -> HomeScreen(
                    onOpenSession = { sessionOpen = true },
                    onStartTraining = {
                        trainingVm.ensureSession()
                        sessionOpen = true
                    },
                    onStartPlan = { name, exercises ->
                        trainingVm.startFromPlan(name, exercises)
                        sessionOpen = true
                    },
                    onStartTemplate = { name, exercises ->
                        trainingVm.startFromTemplate(name, exercises)
                        sessionOpen = true
                    },
                    onOpenProfile = { tab = 3 },
                    onOpenLibrary = { tab = 1 },
                    onOpenTemplates = { templatesOpen = true },
                    onSessionsChanged = { trainingVm.refresh() },
                )

                1 -> ExerciseLibraryScreen(
                    onStartExercise = { name ->
                        trainingVm.ensureSession { trainingVm.selectExercise(name) }
                        sessionOpen = true
                    },
                    onOpenDemo = { demoName = it },
                )

                2 -> HistoryScreen()
                else -> ProfileScreen()
            }
        }
    }

    updateInfo?.let { info ->
        UpdatePromptDialog(
            info = info,
            onUpdate = {
                UpdateManager.startDownload(context, info)
                updateInfo = null
                Toast.makeText(context, "已开始下载 ${info.versionName}", Toast.LENGTH_SHORT).show()
            },
            onLater = { updateInfo = null },
        )
    }
}

/** 发现新版本时的提示弹窗：显示版本号与更新说明，可选立即更新或稍后。 */
@Composable
private fun UpdatePromptDialog(
    info: UpdateInfo,
    onUpdate: () -> Unit,
    onLater: () -> Unit,
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onLater,
        shape = RoundedCornerShape(20.dp),
        title = { Text("发现新版本 ${info.versionName}", color = Ink, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("当前版本 ${com.fitness.agent.BuildConfig.VERSION_NAME}，更新后本地数据会完整保留。", fontSize = 13.sp, color = SubText)
                Text(info.notes, fontSize = 13.sp, color = Ink, modifier = Modifier.padding(top = 10.dp))
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onUpdate) { Text("立即更新") }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onLater) { Text("稍后") }
        },
    )
}

@Composable
private fun AppBottomBar(
    selected: Int,
    onSelect: (Int) -> Unit,
    onTraining: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(PageBg)
            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = CardBg,
            shadowElevation = 8.dp,
            modifier = Modifier.weight(1f).height(64.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEachIndexed { index, tab ->
                    val active = index == selected
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clickable { onSelect(index) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                    ) {
                        Icon(
                            tab.icon,
                            contentDescription = tab.label,
                            tint = if (active) Blue else SubText,
                            modifier = Modifier.size(21.dp),
                        )
                        Text(
                            tab.label,
                            fontSize = 10.sp,
                            color = if (active) Blue else SubText,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.padding(top = 3.dp),
                        )
                    }
                }
            }
        }
        Box(Modifier.padding(start = 10.dp)) {
            Surface(
                onClick = onTraining,
                shape = CircleShape,
                color = Blue,
                shadowElevation = 8.dp,
                modifier = Modifier.size(64.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        "训练",
                        fontSize = 15.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
