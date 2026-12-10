package com.fitness.agent

import android.app.Application
import com.fitness.agent.data.AppDatabase
import com.fitness.agent.data.RemoteConfig
import com.fitness.agent.data.repository.DietRepository
import com.fitness.agent.data.repository.NutritionRepository
import com.fitness.agent.data.repository.TemplateRepository
import com.fitness.agent.data.repository.TrainingRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class FitPaceApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // 先用缓存的远程配置生效，再后台拉取最新；失败静默回退到内置值。
        RemoteConfig.restore(this)
        CoroutineScope(Dispatchers.IO).launch {
            RemoteConfig.refresh(this@FitPaceApp)
        }
        container = AppContainer(this)
    }
}

class AppContainer(app: Application) {
    val database = AppDatabase.build(app)
    val trainingRepository = TrainingRepository(
        database.exerciseLogDao(),
        database.exerciseLibraryDao(),
        database.workoutSessionDao(),
    )
    val dietRepository = DietRepository(database.foodLogDao(), database.foodLibraryDao())
    val nutritionRepository = NutritionRepository(database.nutritionDao())
    val templateRepository = TemplateRepository(database.workoutTemplateDao())
}
