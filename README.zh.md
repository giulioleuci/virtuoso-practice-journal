# Virtuoso Practice Journal

Virtuoso 是一款面向音乐学习者的本地优先练习日志。它帮助你规划每天的练习，记录每次练习的情况，并让课程笔记与正在学习的内容放在一起。

## 其他语言版本

- [English](README.md)
- [Italiano](README.it.md)
- [Español](README.es.md)
- [Português](README.pt.md)
- [Deutsch](README.de.md)

## 截图

手机布局，使用英文示例数据。

<table>
  <tr>
    <td align="center"><img src="landing-page/shots/en/today.webp" alt="今日日志" width="160"></td>
    <td align="center"><img src="landing-page/shots/en/library.webp" alt="曲库" width="160"></td>
    <td align="center"><img src="landing-page/shots/en/routine.webp" alt="练习方案编辑器" width="160"></td>
    <td align="center"><img src="landing-page/shots/en/practice.webp" alt="练习模式" width="160"></td>
    <td align="center"><img src="landing-page/shots/en/metronome.webp" alt="独立节拍器" width="160"></td>
  </tr>
  <tr>
    <td align="center"><sub>今日日志</sub></td>
    <td align="center"><sub>曲库</sub></td>
    <td align="center"><sub>练习方案编辑器</sub></td>
    <td align="center"><sub>练习模式</sub></td>
    <td align="center"><sub>独立节拍器</sub></td>
  </tr>
</table>

学习方法与子任务合并。

<table>
  <tr>
    <td align="center"><img src="landing-page/shots/en/methods-hint.webp" alt="今日日志提示将上次的学习方法设为默认" width="160"></td>
    <td align="center"><img src="landing-page/shots/en/methods-practice.webp" alt="练习模式中的学习方法，以及“使用/未用方法”的选择" width="160"></td>
    <td align="center"><img src="landing-page/shots/en/recent-sessions.webp" alt="某个段落最近三次练习" width="160"></td>
    <td align="center"><img src="landing-page/shots/en/merge-hint.webp" alt="提示将已达标的段落合在一起练习" width="160"></td>
    <td align="center"><img src="landing-page/shots/en/merge-done.webp" alt="多个段落作为一个子任务练习" width="160"></td>
  </tr>
  <tr>
    <td align="center"><sub>上次使用的方法</sub></td>
    <td align="center"><sub>练习中的方法</sub></td>
    <td align="center"><sub>段落的最近练习</sub></td>
    <td align="center"><sub>合并提示</sub></td>
    <td align="center"><sub>段落已合并</sub></td>
  </tr>
</table>

曲库、给老师的问题、保留曲目与演出活动。

<table>
  <tr>
    <td align="center"><img src="landing-page/shots/en/library-editor.webp" alt="曲库内容编辑器及其段落" width="160"></td>
    <td align="center"><img src="landing-page/shots/en/teacher-questions.webp" alt="某首曲目的“问老师”面板" width="160"></td>
    <td align="center"><img src="landing-page/shots/en/teacher-answers.webp" alt="某首曲目已记录的老师回答" width="160"></td>
    <td align="center"><img src="landing-page/shots/en/repertoire.webp" alt="保留曲目列表" width="160"></td>
    <td align="center"><img src="landing-page/shots/en/events.webp" alt="演出活动列表" width="160"></td>
  </tr>
  <tr>
    <td align="center"><sub>曲库内容编辑器</sub></td>
    <td align="center"><sub>给老师的问题</sub></td>
    <td align="center"><sub>老师的回答</sub></td>
    <td align="center"><sub>保留曲目</sub></td>
    <td align="center"><sub>演出活动</sub></td>
  </tr>
</table>

### Maestro AI

这是一个可选功能，使用你自己的 API 密钥（Google、OpenRouter 或兼容的服务器）向语言模型征求建议，默认关闭。它会读取今天尚未完成的任务以及你最近的练习情况，建议从哪里开始、使用什么练习方法、什么速度，或向老师提出什么问题。它还能根据作业或你写的几行文字，准备曲库条目、任务、系列、练习方案和演出；由你选择它可以建议哪些内容，以及能否修改已有内容。

> AI 服务由其他公司提供，并非 Virtuoso 提供。它们需要联网且不作任何保证：随时可能在不另行通知的情况下变更或停止，这些功能也会随之失效。

每条建议都可以保存、先编辑再保存或放弃。修改会显示前后的值。首次请求之前，应用会列出将要发送的内容。 图中的回答仅为示例。

<table>
  <tr>
    <td align="center"><img src="landing-page/shots/en/maestro-advice.webp" alt="今日建议" width="160"></td>
    <td align="center"><img src="landing-page/shots/en/maestro-text.webp" alt="可以建议的内容" width="160"></td>
    <td align="center"><img src="landing-page/shots/en/maestro-changes.webp" alt="修改前后对比" width="160"></td>
  </tr>
  <tr>
    <td align="center"><sub>今日建议</sub></td>
    <td align="center"><sub>可以建议的内容</sub></td>
    <td align="center"><sub>修改前后对比</sub></td>
  </tr>
</table>

### 小部件

在主屏幕上查看今天的任务，并直接使用正在练习的任务的节拍器、计时和评分。小部件与应用共用同一次练习：在一处开始，可在另一处保存。节拍器也可以通过通知控制。

<img src="landing-page/shots/en/widget.webp" alt="主屏幕上的练习小部件" width="240">

### 平板

在平板上，菜单固定在侧边，页面使用整个宽度，可以放在谱架上使用。

<img src="landing-page/shots/en/tablet.webp" alt="平板上的今日页面" width="480">

## 应用功能

- **每日日志与任务。** 为某一天安排练习任务，按科目分组、调整顺序、把未完成的任务顺延，并标记完成。任务可以是自由文本，也可以关联到曲库内容及其具体段落。
- **练习模式。** 使用内置节拍器进行计时练习，记录 BPM、音符时值、评分、笔记和每个段落的结果。可以从任务开始，也可以直接从曲库中的曲目开始；笔记、录音和给老师的问题都触手可及。没有任务也可以记录练习。
- **学习方法。** 练习时勾选你使用的辅助方法（分手练习、节奏变化、重音……），在任务、练习方案和重复任务中提前规划，并记录每个结果是否借助了这些方法。准备情况只统计未用方法取得的结果。临时添加的方法会在下次提示设为默认；点击上次速度标签，可查看该段落最近三次练习。
- **背谱。** 记录某个段落是否背谱演奏，并查看一首曲目或一份曲目单已经背下多少。
- **练习方案与系列。** 方案从内容分组中抽取任务；系列让任务重复到某一天或重复若干次。外出时可以暂停，之后再恢复：中间的日子不算错过。
- **曲库。** 把曲目、练习曲、技巧、基本练习和乐理内容集中在一处。每项内容都可以设置段落、目标速度、标签、技巧、收藏和保留曲目状态。
- **合集与保留曲目。** 将学习内容整理成合集，并把可演出的内容标记为保留曲目。
- **演出。** 在专门的页面中管理音乐会、考试和试演，曲目单可包含任何内容，练习方案可跟随它直到演出前一天。
- **课程。** 安排定期课程，并在一个页面中准备每次课：练习过的内容、作业和你的问题都在其中。上课时记录笔记和回答，把作业关联到相应的曲目，再变成练习任务。
- **工具。** 包含调音器、独立节拍器页面、练习历史、分析，以及可打印的每周总结。
- **每天一次提醒。** 在你选择的时间，告诉你当时的实际情况：未完成的任务、没有安排的一天，或你错过的日子。
- **备份与迁移。** 导出和导入 JSON 备份。应用还支持导出 CSV。录音不包含在任何备份中：想保留的录音请自行分享保存。
- **Maestro AI（可选）。** 使用你自己的 API 密钥，由语言模型建议当天可以调整的内容，并把作业或你写的文字转成素材、任务、系列、练习方案和演出。它还能根据乐谱的照片或 PDF 填写曲目及其带小节号的段落。修改会显示前后对比，未经你点按不会保存任何内容。它还能回答关于你练习的问题，并在你允许时到 IMSLP 和维基百科查找作品。
- **默认本地优先。** 数据保存在设备上（SQLite）。本仓库中没有账号，也没有服务器端数据库。
- **Android。** 适用于手机和平板的原生应用。

## 语言支持

界面提供英语（美国和英国）、意大利语、西班牙语（西班牙和拉丁美洲）、葡萄牙语（巴西和葡萄牙）、德语和中文。

## 技术栈

- Kotlin 与 Jetpack Compose
- 使用 SQLite（`androidx.sqlite`）存储数据，界面随数据变化而更新
- Navigation 3 与 kotlinx.serialization
- JUnit、Robolectric 与 Compose UI 测试
- 图标使用 Google 的 Material Symbols

## 从 React 或 React Native 版本迁移

早期版本，即网页版/Capacitor（React）和 React Native 版，均已弃用。本应用 v0.4.0 及更早的发布版本也一样。请通过备份把日志迁移到本应用：

1. 在旧应用中打开设置，选择**导出数据备份**。本应用与旧应用并存安装：日志迁移完成后再卸载旧应用。
2. 安装本应用，首次启动时在询问姓名的页面点按**导入备份**。之后也可以在设置中找到同一按钮，在那里导入会替换已有的日志。

姓名、科目、曲库、任务和练习记录都会一并迁移。备份不包含录音。

## 本地开发

环境要求：JDK 21 或更高版本以及 Android SDK（设备需为 Android 8.0 或更高版本），并连接一台模拟器或手机。

```bash
# 构建并安装调试版应用，与正式版并存
./gradlew installDebug

# Lint 与测试
./gradlew lintRelease testDebugUnitTest

# 在已连接的设备上运行测试
./gradlew connectedDebugAndroidTest

# 调试版 APK，复制到 ./virtuoso-debug.apk
./build-apk.sh

# 正式版 APK（app/build/outputs/apk/release）
./gradlew assembleRelease
```

## 发布与 Android 更新

- 版本号是 `gradle.properties` 中的 `versionName`。推送 `v*` 标签后，GitHub Actions 会测试并构建 Android APK，然后发布为 GitHub Release（`virtuoso.apk`）。
- **签名：** 正式版 APK 使用作者自己的密钥签名，密钥保存在仓库之外的 `~/.chiavi/virtuoso.jks`，密码写在 Gradle 属性 `virtuosoKeyPassword` (`~/.gradle/gradle.properties`) 中。发布工作流需要密钥 `RELEASE_KEYSTORE_B64` 和 `RELEASE_KEY_PASSWORD`。一旦丢失该密钥，所有用户都必须重新安装。

**发布新版本**（其余步骤均自动完成）：

1. 提交你的工作并推送到 `main`。
2. 在 `gradle.properties` 中设置 `versionName`，提交并打标签：`git tag -a v1.2.3 -m v1.2.3`。
3. `git push --follow-tags`：GitHub Actions 构建 APK 并发布新版本。

## 项目说明

- 除非你主动导出或连接 Maestro AI，练习数据始终保存在设备上。这一可选功能默认关闭，需由你开启并填入自己的 API 密钥；之后它会向你选择的提供商发送练习内容的名称，以及速度、评分和日期。只有在你允许时才会发送笔记。如果你开启在线搜索，搜索的词语会发送给 IMSLP、维基百科，使用付费模型时还会发送给网络搜索。

## 许可证

Copyright (C) 2026 Giulio Leuci

本项目采用 GNU 通用公共许可证第 3 版（GNU General Public License v3.0）授权。全文见 [LICENSE](LICENSE)。
