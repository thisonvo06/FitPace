# FitPace 启动指南

个人力量训练信息助手（Android / Kotlin + Jetpack Compose + Room，另有同界面同功能的网页端 web/）。产品定位与范围见 [需求.md](需求.md)，架构与数据模型见 [技术文档.md](技术文档.md)。本文只讲怎么把它跑起来。

**当前版本 0.2.3（versionCode 5，Room v5）**：407 个动作、407 套完整动作示范、33 组矢量姿势动画、84 种核心食物、13 套官方计划；两端数据由 `scripts/catalog_data.py` 统一生成。交付的 release 签名包见第 2 节。

## 1. 环境要求

| 项 | 要求 | 本机实际 |
|---|---|---|
| JDK | 17 及以上 | Java 21 |
| Gradle | 8.11.1（wrapper 自动下载） | 同 |
| Android Gradle Plugin | 8.7.3 | 同 |
| Android SDK | Platform 35 + Build-Tools 35.0.0 | `E:\Develop\Android\Sdk` |
| 设备系统 | Android 8.0（API 26）及以上 | — |

> 仓库不含 `local.properties`（已 gitignore）。首次打开项目需要写入本机 SDK 路径，形如 `sdk.dir=E\:\\Develop\\Android\\Sdk`；用 Android Studio 打开会自动生成。

## 2. 构建 Debug APK

cmd 中执行（PowerShell 需把 `gradlew.bat` 写成 `.\gradlew.bat`）：

```cmd
cd /d E:\project\PersonalProject\FitnessAI\FitPace && gradlew.bat assembleDebug
```

产物：`app\build\outputs\apk\debug\app-debug.apk`（debug 签名，仅供自用）。

## 2.1 构建可直接安装的 Release APK（推荐交付物）

根目录已有 `keystore.properties` 与 `keystore/fitness-agent.jks`（两者均已 gitignore，勿提交）。升级版本或首次在新机器构建时，需自行生成 keystore 并写好 `keystore.properties`。

```cmd
cd /d E:\project\PersonalProject\FitnessAI\FitPace && gradlew.bat assembleRelease
```

产物：`app\build\outputs\apk\release\app-release.apk`（约 11 MB，APK Signature Scheme v2 已签名）。仓库同时把它复制到更易取用的位置：

```
dist\FitPace-0.2.3-release.apk
```

把这个文件传到手机直接点击安装即可（需允许「安装未知来源应用」），无需电脑、无需 debug 签名、无需 Google Play。也可命令行安装：

```cmd
E:\Develop\Android\Sdk\platform-tools\adb.exe install -r "E:\project\PersonalProject\FitnessAI\FitPace\dist\FitPace-0.2.3-release.apk"
```

校验签名：

```cmd
E:\Develop\Android\Sdk\build-tools\35.0.0\apksigner.bat verify --verbose --print-certs dist\FitPace-0.2.3-release.apk
```

> 若本机 wrapper 下载 Gradle 超时，可直接使用本机已安装的 Gradle：`E:\Develop\Gradle\gradle-8.11.1\bin\gradle.bat -p . assembleRelease`。

## 2.2 发布新版本与更新入口

「我的 → 数据与算法」里的版本号直接读 `BuildConfig`，改版本时不用再动界面代码；「获取最新版」按钮打开 `BuildConfig.LATEST_APK_URL`。

1. 在本机的 `local.properties`（已 gitignore）追加一行：`latestApkUrl=https://你的域名/latest.apk`。未配置时按钮只弹提示、不跳转。
2. 发版时递增 `app/build.gradle.kts` 的 `versionCode` 与 `versionName`（当前 5 / 0.2.3），用**同一个 keystore** 构建 release，把新 APK 上传到上面的地址。
3. 用户点「获取最新版」→ 浏览器下载 → 点安装覆盖。同签名、同包名、versionCode 递增时，本地 `fitness_agent.db` 的训练与饮食数据完整保留。

> 这是渐进方案第一步：只提供下载入口，不做自动检查与应用内下载。地址建议固定为 `latest.apk`，以后发版覆盖该文件即可，用户不用换链接。

## 2.3 远程配置（消耗系数与官方计划）

「我的」页显示的消耗系数、首页与模版中心的官方计划，可以从一个 JSON 读取 —— 改这些不用重新发版。

- 生成：`python scripts/gen_remote_config.py` → `data/remote_config.json`（13 套计划 + 当前系数，源头仍是 `scripts/catalog_data.py`）。
- 配置：在本机 `local.properties` 写 `remoteConfigUrl=https://你的域名/remote_config.json`，把该文件上传到该地址后重新构建 APK。
- 行为：App 启动先用上次缓存生效，再后台拉取最新；未配置、网络失败或 JSON 非法时静默回退到内置值，离线使用完全不受影响。
- 范围：只覆盖消耗系数与官方计划。**动作库与完整示范内容仍随包内置**，改那些仍需发版；这是刻意控制体积与复杂度的取舍。

## 3. 在模拟器上运行

```cmd
E:\Develop\Android\Sdk\emulator\emulator.exe -avd fitness_api35
```

等启动完成后：

```cmd
E:\Develop\Android\Sdk\platform-tools\adb.exe install -r "E:\project\PersonalProject\FitnessAI\FitPace\dist\FitPace-0.2.3-release.apk"
```

```cmd
E:\Develop\Android\Sdk\platform-tools\adb.exe shell am start -n com.fitness.agent/.MainActivity
```

无窗口跑（脚本化测试用，配合截图验证）：加参数 `-no-window -no-audio -no-boot-anim -gpu swiftshader_indirect`。

## 4. 在真机上运行

1. 手机打开「开发者选项 → USB 调试」，数据线连接后选「传输文件」。
2. 确认设备并在手机上点「允许调试」：

```cmd
E:\Develop\Android\Sdk\platform-tools\adb.exe devices
```

3. 安装并启动，命令同第 3 节的 install / am start 两行。

不想连电脑：把 `dist\FitPace-0.2.3-release.apk` 传到手机直接点击安装，需允许「安装未知来源应用」。桌面图标名 **FitPace**。

**注意**：纯血鸿蒙 NEXT 不支持 APK；鸿蒙 4.x 及以下和普通安卓机可以。

## 5. 网页端（web/）

浏览器里跑的同界面同功能版本：FastAPI + SQLite 后端，免构建的原生 HTML/CSS/JS 前端。底部导航为四页：训练 / 动作 / 历史 / 我的（挑战页已于 2026-12-08 下线），另有**动作示范页**与训练进行中页，含饮食弹层、组间歇倒计时、删除确认等全部交互，并同样支持全局动作搜索、收藏置顶、趋势图与数据导出。

```cmd
cd /d E:\project\PersonalProject\FitnessAI\FitPace\web && python run.py
```

启动后浏览器打开 http://127.0.0.1:8000 。要让手机在同一局域网访问，用 `python run.py --host 0.0.0.0`，再开 `http://<电脑IP>:8000`。

- 依赖：Python 3.10+ 与 `fastapi`、`uvicorn`（`pip install fastapi uvicorn`；本机若配了不可达的镜像，可用 `--index-url https://pypi.org/simple`）。
- 数据文件：`web/data/fitness_agent.db`。表结构、列名、默认值、索引与 App 的 Room v5 完全一致，并且会写入 `user_version=5`、`room_master_table` 的 identityHash 与 `android_metadata`，**两端的库文件可直接互换**：把手机导出的 `fitness_agent.db` 拷到该路径即可在网页上查看手机数据，反过来把 Web 生成的库推进 App 也能被 Room 直接打开（2026-12-07 模拟器实测通过）。
- 指定别的库：先 `set FITNESS_DB=D:\path\to\x.db` 再启动。
- 清空重来：停掉服务后删除 `web/data/fitness_agent.db`，下次启动自动重建并灌入 407 个动作 / 84 种食物 / 13 套计划预置。
- 新增接口：`/api/guide-catalog`（407 条轻量索引 + 33 组姿势）、`/api/guide`（完整示范）、`/api/trend`（30 日趋势）、`/api/export`（CSV / 完整 .db 下载）。
- 组间歇到点提醒走浏览器 Notification（首次开始计时时请求授权）。息屏/后台行为与 App 的系统闹钟不同，这是 Web 端的已知差异。

## 6. 首次启动的必要授权

| 权限 | 不授权的影响 |
|---|---|
| 通知（Android 13+ 运行时弹窗） | 组间歇到点提醒被系统静默丢弃 |
| 精确闹钟（`SCHEDULE_EXACT_ALARM`） | 自动降级为不精确闹钟，息屏时提醒可能延后数分钟，界面会给出提示 |

组间歇提醒走 `AlarmManager` 系统闹钟 + 广播投递，因此**息屏/后台也能准点到达**；应用内协程只负责刷新倒计时 UI。

## 7. 测试

单元测试（纯 JVM，计算引擎、组间歇状态机、**动作目录完整性**），当前 **18/18 通过**：

```cmd
cd /d E:\project\PersonalProject\FitnessAI\FitPace && gradlew.bat testDebugUnitTest
```

`CatalogIntegrityTest` 保证 407 个动作全部有完整示范内容（步骤/要领/错误/呼吸/安全/组次/进退阶）、动作族与姿势引用有效、动作名无重复。

端到端冒烟测试（需一台已连接的模拟器或真机，脚本自行安装 APK 并 `pm clear`）：

```cmd
cd /d E:\project\PersonalProject\FitnessAI\FitPace && python scripts\e2e_smoke.py --skip-emulator
```

脚本驱动「动作库 → 一组录入 → 组间歇 → 结束会话 → 早餐/饮水/体重/目标 → 新建模版文件夹 → 历史 → 删除训练记录」，每步直接读 `fitness_agent.db` 校验落库，失败时输出截图路径。不带 `--skip-emulator` 时脚本会自行启动模拟器（AVD 名可用 `--avd` 指定）。

网页端没有独立测试脚本：启动服务后按第 5 节的地址打开，照上面同一条链路点一遍即可，落库结果同样在 `web/data/fitness_agent.db` 里核对。

## 8. 数据位置与重置

- 全部数据在设备本地单文件 SQLite：`/data/data/com.fitness.agent/databases/fitness_agent.db`，零服务器、零网络依赖。
- 预置数据（407 个动作、84 种食物、13 套官方计划）只在**首次建库**时写入；覆盖安装不会重置。**v3 → v4 迁移**只删除并重灌 `source='preset'` 的预置条目，用户自建动作/食物与全部训练、饮食、体重、饮水历史完整保留。
- App 内「我的 → 数据导出与备份」可直接导出完整 `.db` 单文件以及训练 / 饮食 / 体重饮水 CSV 到系统「下载」目录（Android 10+ 走 MediaStore.Downloads），无需 root / adb。
- 清空重来：

```cmd
E:\Develop\Android\Sdk\platform-tools\adb.exe shell pm clear com.fitness.agent
```

- 命令行导出（debug 包）：`adb exec-out run-as com.fitness.agent cat databases/fitness_agent.db > backup.db`。

## 9. 目录结构

```
app/src/main/java/com/fitness/agent/
  data/        Room v5 数据库、实体、DAO、仓库、预置数据（PresetCatalog）
               ExerciseFamilies.kt / ExerciseGuideCatalog.kt（生成的动作族与示范内容）
               BackupManager.kt（数据库与 CSV 导出）
  domain/      纯计算：TrainingCalculator（容量/消耗）、RestTimer（组间歇状态机）
  notify/      组间歇提醒投递：闹钟调度、广播、通知
  ui/
    home/      训练首页（饮食四环 + 快捷记录 + 今日训练 + 13 套官方计划/模版）
    library/   PoseAnimation.kt（矢量示范动画）、ExerciseDemoScreen.kt（动作示范页）、
               ExerciseLibraryScreen.kt（全局搜索 / 全部动作 / 收藏置顶）
    training/  训练会话（逐组录入、实时统计、倒计时环、训练中直达示范页）
    history/   历史 + TrendChart.kt（7/14/30 天自绘趋势图）
    challenge/ 可配置目标    profile/ 导出与数据说明
    components/ theme/  共用组件与设计系统
web/
  run.py       网页端启动入口（uvicorn）
  server/      FastAPI：db（Room v5 同构建库）、catalog（生成）、calc、repos、api
  static/      免构建前端：index.html + styles.css + app.js
  data/        fitness_agent.db（与 App 同构，可互换）
scripts/
  catalog_data.py   唯一数据源：动作 / 动作族 / 姿势 / 食物 / 官方计划
  gen_catalog.py    生成器 → Android Kotlin、Web Python、data/exercise_catalog.json
  e2e_smoke.py      端到端冒烟测试
data/exercise_catalog.json   可审阅的完整动作目录（含全部示范内容）
app/schemas/…/5.json        Room v5 导出 schema
dist/FitPace-0.2.3-release.apk   可直接侧载安装的签名包
keystore/ + keystore.properties       本地 release 签名凭据（已 gitignore）
docs/          需求.md、技术文档.md、README.md
```

## 10. 常见问题

- **安装报 `INSTALL_FAILED_UPDATE_INCOMPATIBLE`**：设备上已有不同签名的同包名应用（例如旧的 debug 包与本次 release 包签名不同），系统不允许覆盖安装，**必须先卸载**。卸载会清空旧数据，所以升级前请先用旧版导出：debug 包可用 `adb exec-out run-as com.fitness.agent cat databases/fitness_agent.db > backup.db`；0.2.0 起可直接用「我的 → 数据导出与备份」。导出的 `.db` 放到新装的 App 里（或 `web/data/`）即可继续查看。2026-12-07 已在模拟器上实测：先卸载旧 debug 包 → 安装 release 包 → 推入旧 v3 库，Room 自动迁移到 v4，407 个动作 / 84 种食物补齐，原有 1 条饮食、1 场训练、3 条体重、1 条饮水记录与营养目标全部保留。
- **`adb devices` 显示 unauthorized**：在手机上点「允许 USB 调试」。
- **同时连着模拟器和真机**：adb 命令需加 `-s <serial>` 指定设备，否则报 `more than one device`。
- **路径含空格**：整条路径用英文双引号包住。
- **改了 Room 实体**：需要升 `version` 并补 `Migration`，否则运行时崩溃；已导出 schema 在 `app/schemas/`。
