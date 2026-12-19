# 捣乱的工具箱 — Agent 协作说明

## 一、工作流程（硬性要求）

1. **纯原生 Android**：Kotlin + Jetpack Compose，不引入 Flutter / React Native / uni-app 等跨平台框架。
2. **UI 要精致**：风格参考 OpenAI / ChatGPT 的干净极简（白底、近黑文字、浅灰卡片、克制的绿色强调色、细腻动效），避免"AI 味"（不要紫色渐变、玻璃拟态、满屏聊天输入框）。全局统一，支持深色模式。
3. **构建验证在远程环境做**：用户明确要求不要在本机跑 Gradle / 构建。使用用户提供的 Instabox SSH 沙箱（SSH 入口由用户当次提供，凭据不要写进仓库）。远程有 JDK 21、Android SDK（platforms;android-35、build-tools;35.0.0）。
4. **测试通过后才提交**：远程 `assembleDebug` 构建通过，并跑完单元测试（`testDebugUnitTest`），确认没问题才 commit。
5. **提交后自动发布**：提交后由 GitHub Actions 工作流构建，构建完成后自动发布到 Release；**Release 说明从 `CHANGELOG.md` 对应版本中提取**，不要手写别的内容。每次改动要同步更新 `CHANGELOG.md`。

## 二、产品需求（已和用户确认）

学习工具箱 App，所有数据存本地。模块如下：

### 1. 听写模块（语文 / 数学 / 英语）
- **拍照建词库**：拍照或选图 → 上传 AI（视觉模型）识别 → 自动生成词库条目（词条 term + 释义/答案 meaning）→ 用户命名 → 保存本地。支持多个词库，可增删改、编辑词条。
- 数学按"听算"处理：App 读算式，写答案。
- **作答方式**：
  - **本子上写（推荐）**：App 语音朗读题目 → 在本子上写 → 自己核对答案批改「对 / 错」→ 结果保存到词库（统计对错、可把错词加入错题本）。
  - **屏幕手写（实验性）**：手写画板，横屏、竖屏都支持。先本地识别/对比（ML Kit 数字墨水识别），不像则把笔迹图发给 AI 视觉判断；AI 不可用时回退自评。手写很难判定，UI 上标注"实验性"。

### 2. 检验模块
- AI 出题：内置几种出题方式/题型模板（看词选义、看义选词、看词写义、看义写词、听音写词、判断正误等），**由 AI 按词库和全局记忆改造生成题目**；每题作答方式可以是「选择」或「输入」（输入题支持语音作答）。
- 全部答完后，AI 根据错题生成**详细分析报告**（需要一点等待时间）。
- 报告存入**全局记忆**；下次出题时把全局记忆带给 AI，做针对性出题。
- 答错的题全部做完后，由用户自己选择加入哪个**错题本**（内置英语/语文/数学错题本，可新建其他错题本）。

### 3. 背诵 / 间隔复习 / 打卡
- 词库背诵（翻卡 + 朗读）。
- **艾宾浩斯间隔复习**调度（按遗忘曲线安排复习时间，今日到期提醒）。
- 打卡：学习行为自动记录（听写/检验/背诵/番茄/待办）+ 手动打卡，展示连续天数与月历。

### 4. 自律模块
- 番茄时钟（圆形进度 + 小动画，专注/短休/长休，完成记录）。
- To-Do List：添加任务，做完划掉（划线动画）。

### 5. 设置与数据
- **AI 模型可自定义**：文本模型、视觉模型、语音识别、语音朗读都可单独配置；内置预设 OpenAI、阿里云百炼、DeepSeek、智谱 GLM、自定义（OpenAI 兼容接口）。
- **语音识别**：云端支持 OpenAI 格式和阿里云百炼格式；本地使用阿里开源的 **SenseVoice** 离线模型（sherpa-onnx）。
- **语音朗读**：支持 OpenAI 格式、阿里云百炼格式，另有系统 TTS 兜底。
- **Token 用量**：设置里查看用量统计（按日/月/累计、按能力/模型）。
- **全局记忆**：查看、删除分析报告。
- **导出 / 导入**：全部数据（词库、错题本、学习记录、自律数据、设置等）打包成一个 ZIP，换手机可导入恢复。

## 三、技术方案

- 语言/构建：Kotlin 2.0.21，AGP 8.9.0，Gradle 8.11.1，compileSdk/targetSdk 35，minSdk 28。
- UI：Jetpack Compose（Material3，BOM 2024.12.01）+ Navigation Compose + material-icons-extended。
- 数据：Room 2.6.1（KSP）+ DataStore Preferences。
- 网络：OkHttp + kotlinx.serialization；AI 接口全部走 OpenAI 兼容的 `chat/completions`（文本/视觉）、`audio/transcriptions`（OpenAI ASR）、`audio/speech`（OpenAI TTS）、百炼兼容模式 `input_audio`（ASR）、百炼原生 `multimodal-generation`（qwen-tts）。
- 本地 ASR：JitPack `com.github.k2-fsa:sherpa-onnx:v2.0.4` 的 JVM API + 官方 Android 原生库（`libsherpa-onnx-jni.so`、`libonnxruntime.so`，arm64-v8a）放 `app/src/main/jniLibs/`；SenseVoice 模型在设置里下载（默认 hf-mirror，可改下载源）。
- 手写识别：`com.google.mlkit:digital-ink-recognition`（本地识别，模型下载失败时回退 AI 视觉）。
- 录音：AudioRecord 16kHz 单声道 PCM16 → WAV（云端 ASR 与本地 SenseVoice 共用）。
- 图片：系统拍照（TakePicture + FileProvider）/ Photo Picker，压缩后 base64 传给视觉模型。

### 包结构（`xyz.doaluan`）
- `ToolboxApp`、`MainActivity`、`di/AppContainer`
- `data/model`、`data/db`（Room）、`data/prefs`（设置）、`data/repo`、`data/backup`（ZIP 导入导出）
- `ai/`（AiClient、AiService、Prompts）
- `speech/`（WavRecorder、CloudAsr、LocalAsr、SpeechService、TtsManager）
- `handwriting/`（ML Kit 手写识别与文本对比）
- `ui/theme`、`ui/components`、`ui/navigation`、`ui/home`、`ui/banks`、`ui/dictation`、`ui/quiz`、`ui/recite`、`ui/discipline`、`ui/checkin`、`ui/settings`
- `util/`（文本对比、日期、图片处理）

### 核心数据表
- `books`（词库/错题本：name, subject, kind=WORD_BANK|MISTAKE_BOOK）
- `items`（term, meaning, hint, 听写/检验对错统计, 最近结果）
- `review_states`（艾宾浩斯：stage, dueAt, reps, lapses；间隔 5分/30分/12时/1/2/4/7/15/30天）
- `dictation_sessions` / `dictation_results`
- `quiz_sessions` / `quiz_questions`（type=choice|input, template, stem, options, answer, explanation, speak, userAnswer, correct）
- `memory_entries`（全局记忆：分析报告）
- `token_usage`（capability, provider, model, prompt/completion/total tokens）
- `checkins`（日期 → 活动集合）、`focus_sessions`、`todos`

## 四、开发计划单

- [x] 1. 需求确认 + 方案/计划写入 agent.md
- [x] 2. 工程骨架：Gradle 依赖、Compose、Room、主题（ChatGPT 风格明暗两套）
- [x] 3. 数据层：Room 实体/DAO、仓库、设置存储、新建默认错题本
- [x] 4. AI 层：OpenAI/百炼/DeepSeek/GLM/自定义配置、对话+视觉、ASR（OpenAI/百炼/本地 SenseVoice）、TTS（OpenAI/百炼/系统）、Token 统计
- [x] 5. 词库：列表/详情/编辑、拍照 AI 识别建词库、错题本
- [x] 6. 听写：本子自评模式、屏幕手写实验模式（横竖屏）、结果与错词入库
- [x] 7. 检验：AI 出题、选择/输入作答（语音输入）、AI 判分、分析报告、全局记忆、错题加入错题本
- [x] 8. 背诵 + 艾宾浩斯间隔复习 + 打卡（月历/连续天数）
- [x] 9. 自律：番茄时钟（动画）、To-Do（划线动画）
- [x] 10. 设置：AI 配置、Token 用量、全局记忆、ZIP 导出/导入
- [x] 11. 远程构建 + 单元测试 + 修错
- [x] 12. 提交 + CI 工作流（构建自动发布 Release，说明取自 CHANGELOG.md）

## 五、构建、测试与发布说明

- **远程构建**：在用户提供的 Instabox 沙箱里执行（授权后可安装工具、同步代码、跑构建）：
  - 环境：`JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64`，Android SDK 在 `~/android-sdk`（platforms;android-35、build-tools;35.0.0）
  - 命令：`./gradlew assembleDebug assembleRelease testDebugUnitTest --console=plain`
  - 同步代码时排除 `.gradle`、`.idea`、`build`、`app/build`、`local.properties`、`app/src/main/jniLibs`
- **原生语音库**：`app/src/main/jniLibs/` 不提交进 git（约 30MB）。构建前需放入 sherpa-onnx v2.0.4 官方 Android 包（`sherpa-onnx-v2.0.4-android.tar.bz2`）里的 `arm64-v8a/libsherpa-onnx-jni.so` 与 `arm64-v8a/libonnxruntime.so`。CI 工作流已包含自动下载步骤；缺少时 App 仍可构建运行，只是本地 SenseVoice 不可用。
- **CI 发布**：`.github/workflows/release.yml` 在 push 到 `main/master`（或手动触发）时运行：下载原生库 → 单元测试 → `assembleRelease`（Release 包使用 debug 签名以便直接安装）→ 读取 `app/build.gradle.kts` 的 `versionName` → 从 `CHANGELOG.md` 提取 `## [版本号]` 段落作为 Release 说明 → 发布 Release 并上传 `daoluan-toolbox-v版本.apk`。
- **发版约定**：每次发版要同步改 `app/build.gradle.kts` 的 `versionCode` / `versionName` 与 `CHANGELOG.md` 对应版本段落，否则工作流会因找不到 changelog 段落而失败。
- **本地语音模型**：SenseVoiceSmall int8 模型在 App 内「设置 → 语音识别 → 本地 SenseVoice」下载（默认 hf-mirror 镜像），不打进 APK / 备份包。

## 六、1.1.0 迭代需求（用户确认）

1. **增加放松 / 有趣 / 有成就感的小功能**：成长等级与经验、成就徽章、解锁庆祝动画、番茄钟完成彩带、放松小站（舒缓呼吸 4-4-6、解压捏泡泡、今日小纸条）。
2. **图标自己画**：使用自绘 ImageVector 线性图标（`ui/icons/ToolIcons.kt`），不使用 emoji；成就徽章、等级圆章、彩带均为 Canvas 自绘。
3. **两套风格 + 白天黑夜**：保留 OpenAI 极简（ChatGPT 风）作为默认；新增 DeepSeek 深蓝风格，沿用同一套布局与组件，仅替换为蓝白配色与大圆角（不使用 `design/svg-kit` 素材库，该库仅保留在仓库中备用）。两套风格各含白天 / 黑夜 / 跟随系统，在设置中实时切换。
4. **AI 配置简化并支持自动获取模型**：合并文本 / 视觉 / 语音配置到一个页面；选择供应商填 Key 后「自动获取模型」（GET {Base URL}/models）并挑选模型；内置百炼 Token Plan 预设（`https://token-plan.cn-beijing.maas.aliyuncs.com/compatible-mode/v1`，Key 以 `sk-sp-` 开头）、DeepSeek、Kimi、硅基流动等预设。
   - DeepSeek 官方能力（2026-12 核实）：`deepseek-flash`（V4.1-Flash）原生支持图像理解（视觉）；语音识别 `POST /v1/tools/asr`（multipart `file`，16 位 PCM WAV，≤120 秒，自动识别语种，返回 `text`）；语音合成 `POST /v1/tools/tts`（JSON `{text, voice_id, format:"wav"}`，音色 `stella` 海星 / `tide` 暗潮，返回 audio/wav）；与对话共用同一把 API Key。App 已新增「云端 DeepSeek 格式」的识别 / 朗读引擎。
5. **界面风格**：ChatGPT 风格保持原样不变；DeepSeek 主题按 ChatGPT 风格的布局来做，只换成 DeepSeek 的蓝白配色与图标配色思路，不做额外布局改造。
6. 记录：1.1.0 版本（versionCode 2），CHANGELOG 同步更新。
