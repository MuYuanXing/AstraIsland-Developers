# 星河岛 SDK 0.2.0 接口说明

本文列出星河岛 SDK 0.2.0（通信版本 8）的公开接口、取值范围、异常与回调。

## 1. 概述

| 项目 | 内容 |
|---|---|
| 名称 | 星河岛 SDK |
| 版本 | 0.2.0 |
| 通信版本 | 8 |
| 工具包文件 | `astraisland-sdk-0.2.0.aar` |
| 公开接口所在包 | `com.astraisland.sdk` |
| 接入应用最低系统版本 | Android 8.0（API 26） |
| 宿主 | Android 15（API 35）及以上，已启用星流 `com.astraflow.tool` 和星河岛。外部卡片使用通信版本 8。ColorOS 15–17 系统流体云与 vivo / iQOO OriginOS 5 及以上原子岛已内置于星流。 |
| 编译要求 | compileSdk 26 及以上；Java 17；Kotlin 工程需 Kotlin 2.1 及以上 |
| 依赖 | 仅 Kotlin 标准库。Kotlin 工程已自带；纯 Java 工程需添加 `implementation("org.jetbrains.kotlin:kotlin-stdlib:2.1.20")` |
| 混淆 | 无需额外混淆规则 |

星河岛 SDK 用于将应用的实时内容显示在星河岛上。一条内容（`IslandActivity`）由一个**胶囊**（收起时显示在屏幕顶部的一条）和一张**展开卡片**（用户点开胶囊后显示）组成；内容不在主岛时以**副岛**（小圆点）显示。展开卡片共九套，与宿主模板 1:1 统一：通用、进度、强调、明细、状态、大图、音乐、消息、对称。

`com.astraisland.protocol` 包是工具包与星流之间的通信定义，由 SDK 内部使用，接入应用无需直接调用，其内容随通信版本变化。

## 2. 接入步骤

1. 将 `astraisland-sdk-0.2.0.aar` 放入应用模块的 `libs` 目录。
2. 在应用模块的 `build.gradle.kts` 中添加依赖：

```kotlin
dependencies {
    implementation(files("libs/astraisland-sdk-0.2.0.aar"))
}
```

3. 清单无需手动修改。构建时自动合并以下声明（投送权限为普通权限，安装即授予，不弹出授权窗口）：

```xml
<uses-permission android:name="com.astraflow.tool.island.permission.PUBLISH_ACTIVITY" />
<queries>
    <package android:name="com.astraflow.tool" />
</queries>
```

4. 创建 `IslandClient`，设置回调，调用 `connect()`；状态变为 `READY` 后调用 `start()` 显示内容。

## 3. 基本流程与线程

```kotlin
val client = IslandClient(context)
client.setCallback(object : IslandCallback() {
    override fun onStateChanged(state: IslandClient.State) { /* READY 后可以显示内容 */ }
    override fun onAction(activityId: String, actionId: String) { /* 处理按钮 */ }
})
client.connect()
// 在后台线程：
val result = client.start(activity)
client.end("order-1", Outro(true, "已送达"))
client.disconnect()
```

- `connect()`、`disconnect()`、`setCallback()` 可在任意线程调用。
- `start()`、`update()`、`end()`、`endAll()`、`listMine()` 会等待星河岛处理完毕后返回，请在后台线程调用。
- 所有回调都在主线程执行。
- 星河岛重新启动后，客户端自动重新连接，状态依次变为 `WAITING`、`READY`；重新连接后请调用 `listMine()` 核对仍在显示的内容，并重新提交需要的内容。
- 同一内容编号再次 `start()` 是整份替换，不是增量更新。

## 4. 接口参考

以下签名以 Kotlin 书写；Java 中属性对应 `getXxx()` / `isXxx()`，带默认值的参数提供多个重载，工厂方法为静态方法。

### 4.1 IslandClient

```kotlin
class IslandClient(context: Context)
```

星河岛客户端。`context` 可为任意上下文，客户端只保留其应用上下文。

| 成员 | 说明 |
|---|---|
| `enum class State { NOT_INSTALLED, WAITING, REJECTED, READY }` | 连接状态，见下表 |
| `val state: State` | 当前连接状态。创建后为 `WAITING` |
| `val isReady: Boolean` | 是否已连接，可以显示内容 |
| `fun setCallback(callback: IslandCallback?)` | 设置回调；为 `null` 时不再接收回调 |
| `fun isHostInstalled(): Boolean` | 设备上是否安装了可用的星流（通信版本 8） |
| `fun connect()` | 连接星河岛。未安装可用的星流时状态变为 `NOT_INSTALLED`；否则为 `WAITING`，星河岛响应后变为 `READY`。已连接时再次调用会重新连接 |
| `fun disconnect()` | 断开连接，并结束本应用在星河岛上的全部内容 |
| `fun start(activity: IslandActivity): IslandResult` | 显示一条内容；同一内容编号已在显示时整份替换。未连接时返回 `NOT_CONNECTED` |
| `fun update(activity: IslandActivity): IslandResult` | 与 `start` 相同 |
| `fun end(id: String, outro: Outro? = null): IslandResult` | 结束一条内容，可带收尾 |
| `fun endAll(): IslandResult` | 结束本应用在星河岛上的全部内容；未连接时返回 `NOT_CONNECTED` |
| `fun listMine(): List<String>` | 本应用仍在星河岛上的内容编号（含暂未显示、排在后面的内容）；未连接时为空列表 |
| `const val SDK_VERSION: String = "0.2.0"` | 伴生常量 |
| `const val PROTOCOL_VERSION: Int = 8` | 伴生常量 |

| `State` 取值 | 含义 |
|---|---|
| `NOT_INSTALLED` | 未安装星流，或已安装的星流不支持通信版本 8 |
| `WAITING` | 等待星河岛响应。请检查星河岛是否启用、系统界面作用域是否已经加载。 |
| `REJECTED` | 星河岛拒绝了连接（例如身份核对未通过） |
| `READY` | 已连接，可以显示内容 |

### 4.2 IslandCallback

```kotlin
abstract class IslandCallback
```

按需重写，所有方法默认不做任何处理，都在主线程调用。事件尽力送达，不作为业务依据。

| 方法 | 触发时机 |
|---|---|
| `open fun onStateChanged(state: IslandClient.State)` | 连接状态变化 |
| `open fun onAction(activityId: String, actionId: String)` | 用户点击了卡片上的按钮。`actionId` 为应用设置的按钮编号，或 `MediaControl.actionId`、`StatusCard.ACTION_STOP` |
| `open fun onReply(activityId: String, text: String)` | 用户在消息卡片的回复输入框中发送了文字。星河岛交出文字后卡片提示「已交给应用发送」；实际发送由应用负责，发送后可用同一内容编号更新卡片 |
| `open fun onSeek(activityId: String, positionMs: Long)` | 用户在音乐卡片上拖动进度条并松手，`positionMs` 为毫秒。跳到该位置后，请用同一内容编号更新播放进度 |
| `open fun onDismissed(activityId: String)` | 用户沿主岛长边滑动，把这条内容从星河岛上收起。内容并未结束：有真实的新消息或新的重要提醒、用户进出一次本应用，或用户点击摄像头区域召回时，它会重新显示；普通进度刷新、换歌词等重复更新不视为新的提醒。用户开启「长时间未操作时隐藏主岛内容」或「停留期满后隐藏通知」后，星河岛也会在设定时间内没有操作时自动隐藏内容，此情形不调用本方法。不再需要时请调用 `end()` |
| `open fun onExpanded(activityId: String)` | 这条内容的卡片展开（包括用户操作与自动提醒） |
| `open fun onCollapsed(activityId: String)` | 这条内容的卡片收起 |
| `open fun onEnded(activityId: String, reason: EndReason)` | 这条内容被星河岛结束 |

```kotlin
enum class EndReason { EXPIRED, REMOVED }
```

| `EndReason` 取值 | 含义 |
|---|---|
| `EXPIRED` | 到达自动消失时间，或显示满 8 小时 |
| `REMOVED` | 用户在星流中关闭了本应用的内容或音乐内容，或星河岛停止运行 |

### 4.3 IslandResult

```kotlin
enum class IslandResult { OK, IMAGE_REJECTED, NO_PERMISSION, SOURCE_DISABLED, KIND_DISABLED, QUOTA_EXCEEDED, RATE_LIMITED, INVALID, BUSY, NOT_CONNECTED }
```

| 取值 | 含义 |
|---|---|
| `OK` | 已受理 |
| `IMAGE_REJECTED` | 已受理，但有图片不符合要求而未显示，其余内容照常显示 |
| `NO_PERMISSION` | 没有投送权限：清单中缺少 SDK 自带的权限声明 |
| `SOURCE_DISABLED` | 用户在星流中关闭了本应用的内容 |
| `KIND_DISABLED` | 用户在星流「音乐与歌词」中关闭了音乐显示开关，音乐卡片不予显示 |
| `QUOTA_EXCEEDED` | 本应用通过 SDK 提交且尚未结束的内容已达 3 条，排队内容也计入；请先结束旧内容 |
| `RATE_LIMITED` | 提交过于频繁（新建/更新每秒超过 10 次，或单条结束每秒超过 10 次），本次未受理 |
| `INVALID` | 内容无效（例如数值不是有限数、按钮越界），或连接尚未就绪；原有内容保持不变 |
| `BUSY` | 星河岛暂时繁忙，本次未处理，请稍后重试 |
| `NOT_CONNECTED` | 尚未连接到星河岛，或连接已断开 |

`val accepted: Boolean`：是否已受理（`OK` 或 `IMAGE_REJECTED`）。受理不等于已显示，例如本应用在前台、排位靠后时内容暂不显示。

### 4.4 IslandActivity

```kotlin
class IslandActivity   // 通过 IslandActivity.Builder 生成
class IslandActivity.Builder(id: String, capsule: Capsule, card: IslandCard)
```

放上星河岛的一条内容。`id` 为内容编号，本应用内唯一，1 至 128 个字符（不能为空白）。

| Builder 方法 | 默认值 | 说明 |
|---|---|---|
| `setPriority(priority: Priority)` | `DEFAULT` | 排位参考。消息卡片不使用此项，按新消息排位 |
| `setAlertOnStart(alert: Boolean)` | `false` | 首次显示时自动展开卡片片刻。同一应用 10 秒内最多自动展开一次 |
| `setAlertOnUpdate(alert: Boolean)` | `false` | 更新（且内容有变化）时自动展开卡片片刻。同一应用 10 秒内最多自动展开一次；连续更新显示最新内容，期间提出的展开要求保留一次 |
| `setLockScreenVisibility(visibility: LockScreenVisibility)` | `PUBLIC` | 锁屏时显示多少 |
| `setOpenIntent(intent: PendingIntent?)` | `null` | 点击卡片时执行的操作 |
| `setOwnNotification(id: Int, tag: String? = null)` | 未设置 | 说明这条内容对应本应用自己的哪一条通知（`NotificationManager.notify` 的编号与标签）。这条内容在星河岛上时，那条通知不再单独显示在星河岛上；内容显示在主岛或副岛上，且用户开启「屏蔽系统横幅」时，那条通知也不再弹出系统横幅。仅可关联星河岛所在用户中本应用自己的通知；内容结束后不重新显示旧通知，待通知下次更新时按通知规则处理 |
| `setPostedAt(timeMillis: Long)` | 未设置 | 发送时间（`System.currentTimeMillis()` 口径，大于 0）。设置后在通用、进度、强调、明细、大图与消息卡片的标题行右侧（通用卡片带右上数值牌或进度卡片带右上百分比/计时时并入副标题行）克制显示「刚刚」「N 分钟前」或具体时刻；状态、音乐与对称卡片不显示。消息卡片同时以发送时间区分新消息 |
| `setStaleAt(timeMillis: Long)` | 未设置 | 过时时间（大于 0）。过了这个时间卡片注明「信息可能已过时」，内容仍保留 |
| `setDismissPolicy(policy: DismissPolicy)` | `untilEnded()` | 消失方式 |
| `setLandscapeText(text: String?)` | `null` | 横屏胶囊的完整短文字，最多 32 个字符，数字与英文按组竖排后须在四行以内；未设置或无法完整显示时，星河岛保留完整数值或短状态，不截取卡片标题。消息显示应用名称；音乐优先显示波形；空白及非文字的右侧内容保持原有形式 |
| `setAccentColor(color: Int?)` | `null` | 强调色（ARGB），用于状态卡片整卡液态波浪充能光幕、进度/音乐 4 dp 锥形光进度条、开关激活态微光及内置符号着色；主要文字按钮统一采用柔白实底墨黑字。过暗的颜色会被自动提亮 |
| `setContentDescription(text: String?)` | `null` | 无障碍读屏说明，最多 256 个字符 |
| `build(): IslandActivity` | | 生成内容 |

异常：`Builder(...)` 在编号为空白或超过 128 个字符时抛出 `IllegalArgumentException`；`setPostedAt`、`setStaleAt` 在时间不大于 0 时抛出；`setLandscapeText`、`setContentDescription` 在文字为空白或超长时抛出；`build()` 在全部文字合计超过 8192 字节（UTF-8）时抛出。

只读属性：`id`、`capsule`、`card`、`priority`、`alertOnStart`、`alertOnUpdate`、`lockScreenVisibility`、`openIntent`、`notificationId: Int?`、`notificationTag: String?`、`postedAtMillis: Long?`、`staleAtMillis: Long?`、`dismissPolicy`、`landscapeText`、`accentColor`、`contentDescription`。

```kotlin
enum class Priority { LOW, DEFAULT, HIGH }
```

| 取值 | 含义 |
|---|---|
| `LOW` | 低：排在正在播放的音乐之后 |
| `DEFAULT` | 默认：按卡片种类（进度、音乐、消息等）的默认排位 |
| `HIGH` | 高：外部应用内容的最高档，与未到点的计时同档 |

```kotlin
enum class LockScreenVisibility { PUBLIC, TITLE_ONLY, HIDDEN }
```

| 取值 | 含义 |
|---|---|
| `PUBLIC` | 完整显示。设置了 `requiresUnlock` 的按钮仍在锁屏时隐藏，回复输入框锁屏时不显示 |
| `TITLE_ONLY` | 只显示标题与头像等图片：说明、正文、码、明细、比分、数值、标签、进度两端文字、按钮与大图均不显示（状态卡片百分比与纯百分比进度数值照留） |
| `HIDDEN` | 锁屏时不显示 |

```kotlin
class DismissPolicy
  companion object {
    fun untilEnded(): DismissPolicy          // 一直显示，直到应用调用 end()；最长 8 小时
    fun afterMillis(millis: Long): DismissPolicy  // 显示后经过给定时长（大于 0，否则抛出 IllegalArgumentException）自动消失
  }
```

```kotlin
class Outro(val success: Boolean, val text: String)
```

结束内容时可选的收尾：胶囊上显示对勾（`success = true`）或叉号和一句话，约 1.6 秒后消失；只在这条内容仍在星河岛上时显示。`text` 为空白或超过 128 个字符时抛出 `IllegalArgumentException`。

### 4.5 Capsule

```kotlin
class Capsule   // 通过 Capsule.Builder 生成
class Capsule.Builder(leading: IslandImage)
```

胶囊：左侧一张图片（必填），可跟一段小标题；右侧一项信息；最右端可再固定一个小图或进度环。

| Builder 方法 | 默认值 | 说明 |
|---|---|---|
| `setLabel(label: String?)` | `null` | 左侧图片右边的小标题，最多 32 个字符 |
| `setTrailing(trailing: CapsuleTrailing?)` | `null` | 右侧信息；为 `null` 时右侧留空 |
| `setTail(tail: CapsuleTail?)` | `null` | 固定在胶囊最右端的小图或进度环；横屏时不显示 |
| `setBreathing(breathing: Boolean)` | `false` | 左侧图标做明暗呼吸变化（3 秒一轮），表示正在进行中。照片类图片不支持 |
| `setLeadingTint(color: Int?)` | `null` | 左侧内置符号的颜色（ARGB），仅对 `IslandImage.symbol` 生效 |
| `setSatellite(satellite: Satellite?)` | `null` | 副岛内容；为 `null` 时显示左侧图片 |
| `build(): Capsule` | | 照片类图片设置了呼吸变化，或非内置符号设置了颜色时抛出 `IllegalArgumentException` |

只读属性：`leading`、`leadingTint`、`breathing`、`label`、`trailing`、`tail`、`satellite`。

**CapsuleTrailing**（胶囊右侧信息，静态工厂方法；颜色为 ARGB，`null` 时使用胶囊文字颜色或强调色，过暗的颜色会被提亮）：

| 方法 | 说明 |
|---|---|
| `text(text: String, color: Int? = null)` | 文字，放不下时滚动显示，最多 512 个字符 |
| `number(text: String, color: Int? = null)` | 数字等宽显示，适合频繁变化的数值（例如「12 km」「45%」），最多 512 个字符 |
| `countdown(endAtMillis: Long, color: Int? = null)` | 倒计时，由星河岛逐秒走动，到点停在 00:00。`endAtMillis` 为结束时刻（大于 0） |
| `stopwatch(startedAtMillis: Long, color: Int? = null)` | 正计时，由星河岛逐秒走动。`startedAtMillis` 为开始时刻（大于 0） |
| `progress(fraction: Float, color: Int? = null)` | 进度环，`fraction` 为 0 至 1 |
| `busy(color: Int? = null)` | 忙碌指示：转圈的亮弧，用于没有具体进度的进行中状态 |
| `waveform(active: Boolean = true, color: Int? = null)` | 跳动线条，用于声音等持续进行的活动；`active = false` 时静止 |

**CapsuleTail**（胶囊最右端，静态工厂方法）：`image(image: IslandImage)`；`progress(fraction: Float, color: Int? = null)`（`fraction` 为 0 至 1）。

**Satellite**（副岛内容，静态工厂方法）：`image(image: IslandImage)`；`progress(fraction: Float, image: IslandImage? = null, color: Int? = null)`（进度环，环中间可放一张图片）。

以上工厂方法在文字为空白或超长、时间不大于 0、比例不在 0 至 1 之间（含非有限数）时抛出 `IllegalArgumentException`。

### 4.6 IslandImage 与 BuiltinSymbol

```kotlin
class IslandImage
  companion object {
    fun picture(bitmap: Bitmap): IslandImage   // 照片类图片：头像、封面、商品图、截图，按原图显示
    fun glyph(bitmap: Bitmap): IslandImage     // 单色/线条图标：按无框符号样式纯净呈现（不强加圆形浅色底，胶囊中不加描边与实底）
    fun symbol(symbol: BuiltinSymbol): IslandImage  // 星河岛内置符号
    fun appIcon(): IslandImage                 // 本应用的桌面图标，仅用于胶囊与副岛
  }
  val isAppIcon: Boolean
  val isPicture: Boolean
```

位图须满足：未被回收；宽和高均在 1 至 2048 像素之间；占用内存（`Bitmap.getAllocationByteCount()`）不超过 8 MB（8388608 字节）。不满足时 `picture`、`glyph` 抛出 `IllegalArgumentException`。

卡片上的图片（卡片左图、头像、标题小图、对称标志）不接受 `appIcon()`：展开卡片左侧只放内容自身的图片（头像、封面、符号等）。

`enum class BuiltinSymbol`：`MUSIC`（音乐）、`TIMER`（计时器）、`ALARM`（闹钟）、`BATTERY`（电池）、`BOLT`（闪电）、`HEADPHONES`（耳机）、`BLUETOOTH`（蓝牙）、`MESSAGE`（消息）、`CHECK`（对勾）、`CLOSE`（叉号）、`PLAY`（播放）、`PAUSE`（暂停）、`SKIP_NEXT`（下一首）、`SKIP_PREV`（上一首）、`NAVIGATION`（方向箭头）、`HOURGLASS`（沙漏）、`INFO`（提示）、`DOWNLOAD`（下载）。

### 4.7 IslandCard（展开卡片）

```kotlin
sealed class IslandCard { abstract val title: String }
```

九种子类与宿主模板 1:1 统一：`GenericCard`、`ProgressCard`、`EmphasisCard`、`DetailsCard`、`StatusCard`、`PictureCard`、`MediaCard`、`MessageCard`、`MirrorCard`，均通过各自的 `Builder` 生成。

所有卡片的共同规则：

- 展开卡片全局不显示顶部应用来源栏；设置 `IslandActivity.Builder.setPostedAt` 时，在通用、进度、强调、明细、大图与消息卡片的标题行右侧（通用卡片带右上数值牌或进度卡片带右上百分比/计时时并入副标题行）克制显示相对时间；状态、音乐与对称卡片不显示。
- 卡片左侧的图片只放内容自己的图片（头像、封面、商品图、符号），不接受应用图标。
- 文字长度按 UTF-16 字符计：标题最多 128 个字符，说明最多 256 个字符，正文最多 4096 个字符，其余短文字最多 32 个字符。必填文字不能为空白。
- 所有 `setXxx` 方法传入 `null` 表示不显示该项。
- 文字不合规时，对应的 `Builder` 构造方法或 `setXxx` 方法立即抛出 `IllegalArgumentException`；组合规则（按钮数量、必填项等）在 `build()` 时检查。

#### GenericCard（通用）

左上标题与柔绿微点状态标签、右上无边柔雾立式数值牌、副标题与相对时间、正文（最多两行）以及底部按钮。未设 `buttonLayout` 且混排短文字按钮与开关/底部图标按钮时自动启用单行分权底栏。

`GenericCard.Builder(title: String)`

| 方法 | 说明 |
|---|---|
| `setSubtitle(subtitle: String?)` | 说明，最多 256 个字符 |
| `setBody(body: String?)` | 正文，最多 4096 个字符，卡片上最多显示两行 |
| `setImage(image: IslandImage?)` | 左侧图片（照片/单色位图图标显示在左侧；内置符号不占用左侧占位框） |
| `setValue(value: CardValue?)` | 右上无边柔雾立式数值牌显示的一项；以 `¥`/`￥`/`$`/`€` 开头的金额自动附带「已计费」标签 |
| `setTag(tag: CardTag?)` | 标题右侧的实时状态微光标签（未设图标时呈柔绿发光微点）；设置后不再显示 `titleMark` |
| `setTitleMark(mark: IslandImage?)` | 标题后面的小图（未设 `tag` 时显示） |
| `addButton(button: IslandButton)` / `setButtons(buttons: List<IslandButton>)` | 添加一个按钮 / 替换全部按钮；可用 `TextButton`、`IconButton`、`BarIconButton`、`ToggleButton` |
| `setButtonLayout(layout: ButtonLayout?)` | 文字按钮排法；保持 `null` 时支持混排自动分权单行 |
| `build(): GenericCard` | 按钮种类或数量超出上限、编号重复时抛出 `IllegalArgumentException` |

属性：`title`、`subtitle`、`body`、`image`、`value`、`tag`、`titleMark`。

**CardValue**（静态工厂方法）：`text(text: String, color: Int? = null, icon: IslandImage? = null)`（数值，最多 32 个字符；在通用卡立式数值牌中 `color` 为 `null` 时默认高对比纯白，过暗的自定义颜色会被提亮；`icon` 为数值前的小图）；`countdown(endAtMillis: Long)`；`stopwatch(startedAtMillis: Long)`。

**CardTag**：`CardTag(text: String?, icon: IslandImage? = null)`。文字最多 32 个字符；文字与图标都为 `null` 时抛出 `IllegalArgumentException`。未传 `icon` 时渲染为柔绿呼吸微点加短文字。属性：`text`、`icon`。

#### ProgressCard（进度）

复用音乐岛 4 dp 进度条与持久锥形光束（确定进度大于 0 时全程常亮，含 100% 完成态），搭配纯白大号百分比与底部全圆角胶囊操作键；设置 `setPostedAt` 时在标题行右侧（带右上百分比或计时时并入副标题行）克制显示相对时间。适用于文件下载、上传、导出等通用任务进度。

`ProgressCard.Builder(title: String)`

| 方法 | 说明 |
|---|---|
| `setSubtitle(subtitle: String?)` | 说明，最多 256 个字符 |
| `setBody(body: String?)` | 正文，最多 4096 个字符，卡片上最多显示一行 |
| `setImage(image: IslandImage?)` | 左侧图片（内置符号呈 16 dp 标题内嵌微标，照片/位图显示在左侧） |
| `setProgress(fraction: Float)` | 确定的进度，0 至 1；大于 0 时持续点亮 4 dp 轨道锥形光束 |
| `setIndeterminate()` | 进度不确定：在同款 4 dp 轨道上由一段亮条往返滑行 |
| `setLabels(start: String?, end: String?)` | 进度条下方左端与右端的文字，各最多 32 个字符。均留空时标题右侧由进度自动显示百分比；`start` 以 `%` 结尾时放大显示在标题右侧（不在条下重复），`end` 显示在进度条右端；其他自定义文字显示在进度条下方两端且不额外叠加百分比 |
| `addButton` / `setButtons` / `setButtonLayout` | 可用 `TextButton`、`IconButton`、`BarIconButton`、`ToggleButton` |
| `build(): ProgressCard` | 未调用 `setProgress` 或 `setIndeterminate`，或按钮超出上限时抛出 `IllegalArgumentException` |

属性：`title`、`subtitle`、`body`、`image`、`fraction: Float?`（`null` 表示进度不确定）、`startLabel`、`endLabel`。

#### EmphasisCard（强调）

无框流光焦点码舞台：顶部轻盈微标、标题与相对时间；中段以无框 30 sp 宽字距纯白焦点码放大呈现核心凭证（取件码、取餐号、短信验证码等），单个文字按钮直接对齐焦点码右侧（推荐 `ButtonStyle.PRIMARY` 柔白复制胶囊，文案含「复制」或编号含 `copy` 且未指定图标时自动补配复制符号）；下方水平渐隐光丝分隔全宽说明与正文。

`EmphasisCard.Builder(title: String, value: EmphasisValue)` / `EmphasisCard.Builder(title: String, code: String)`

| 方法 | 说明 |
|---|---|
| `setSubtitle(subtitle: String?)` | 说明，最多 256 个字符 |
| `setBody(body: String?)` | 正文，最多 4096 个字符，卡片上最多显示两行 |
| `setImage(image: IslandImage?)` | 顶行微标图片（内置符号 16 dp，照片/位图 20 dp） |
| `addButton` / `setButtons` / `setButtonLayout` | 可用 `TextButton`、`IconButton`、`BarIconButton`、`ToggleButton` |
| `build(): EmphasisCard` | 按钮超出上限时抛出 `IllegalArgumentException` |

属性：`title`、`value`、`subtitle`、`body`、`image`。

**EmphasisValue**（静态工厂方法）：`code(text: String)`（最多 32 个字符，用于取件码、取餐号、验证码）。

#### DetailsCard（明细）

无边柔雾数据托盘：未设主图时不留左侧空白缩进；底部并排 1 至 6 格无边柔雾数据块（上方名称、下方等宽数值），2 至 4 格按视觉宽度智能分配列宽防止日期时间截断，5 至 6 格自动换行。

`DetailsCard.Builder(title: String)`

| 方法 | 说明 |
|---|---|
| `setSubtitle` / `setBody` / `setImage` | 说明、正文与可选主图（未设置时不留占位空洞） |
| `addDetail(detail: CardDetail)` / `addDetail(label: String, value: String)` | 添加一格明细 |
| `setTag(tag: CardTag?)` | 说明后面的实时微光标签 |
| `setTitleMark(mark: IslandImage?)` | 标题后面的小图 |
| `addButton` / `setButtons` / `setButtonLayout` | 可用 `TextButton`、`IconButton`、`BarIconButton`、`ToggleButton` |
| `build(): DetailsCard` | 明细不在 1 至 6 格之间，或按钮超出上限时抛出 `IllegalArgumentException` |

属性：`title`、`subtitle`、`body`、`image`、`details: List<CardDetail>`、`tag`、`titleMark`。

**CardDetail**：`CardDetail(label: String, value: String)`，名称与数值各最多 32 个字符。属性：`label`、`value`。

#### StatusCard（状态）

设置充能比例（`setLevel` / `setLevelPercent`）时，整张卡片化作按比例铺开的持续动态双层液态波浪充能光幕（由 `accentColor` 着色），内置符号呈 16 dp 标题内嵌微标，右侧数值升阶为 32 sp 轻盈纯白大百分比；未设置比例时呈现紧凑状态行与 24 sp 数值/正计时。

`StatusCard.Builder(title: String)`

| 方法 | 说明 |
|---|---|
| `setSubtitle` / `setBody` / `setImage` | 说明、正文与图片（含 `level` 时内置符号呈 16 dp 标题内嵌微标） |
| `setValue(value: StatusValue?)` | 右侧放大显示的一项（含 `level` 时以 32 sp 纯白轻盈大字呈现） |
| `setLevel(level: Float?)` | 整卡液态波浪充能比例，0 至 1；为 `null` 时走常规紧凑状态模式 |
| `setLevelPercent(percent: Int)` | 便捷设置整卡液态波浪充能比例与右侧 32 sp 百分比文字（0 至 100），等价于同时调用 `setLevel(percent / 100f)` 与 `setValue(StatusValue.text("$percent%"))` |
| `setStopButton(show: Boolean)` | 显示 40 dp 珊瑚红实底停止圆钮；点击后 `onAction` 收到按钮编号 `StatusCard.ACTION_STOP`（`"stop"`） |
| `addButton` / `setButtons` / `setButtonLayout` | 可用 `TextButton`、`IconButton`、`BarIconButton`、`ToggleButton` |
| `build(): StatusCard` | 按钮超出上限时抛出 `IllegalArgumentException`（停止圆钮计入圆形按钮） |

属性：`title`、`subtitle`、`body`、`image`、`value`、`level: Float?`、`stopButton: Boolean`。伴生常量：`const val ACTION_STOP: String = "stop"`。

**StatusValue**（静态工厂方法）：`text(text: String)`（最多 32 个字符，例如「73%」「已连接」）；`stopwatch(startedAtMillis: Long)`。

#### PictureCard（大图）

标题（右侧支持相对时间）与一行正文，下方一张无硬灰边框的纯净大圆角画布（铺满卡片宽度，圆角 14 dp，最高约 140 dp，超出部分居中裁切，顶沿带丝缎微高光）。只有一个文字按钮时，按钮显示在标题右侧。锁屏只显示标题时不显示大图。

`PictureCard.Builder(title: String, picture: IslandImage)`：`picture` 须为 `IslandImage.picture`，否则抛出 `IllegalArgumentException`。

| 方法 | 说明 |
|---|---|
| `setBody(body: String?)` | 正文，最多 4096 个字符，卡片上最多显示一行 |
| `addButton` / `setButtons` / `setButtonLayout` | 可用 `TextButton`、`BarIconButton`、`ToggleButton` |
| `build(): PictureCard` | 使用了圆形图标按钮，或按钮超出上限时抛出 `IllegalArgumentException` |

属性：`title`、`picture`、`body`。

#### MediaCard（音乐）

左侧封面，歌名/歌手与当前歌词双排恒高排版，4 dp 锥形光进度条与三键播放控制。进度由星河岛按播放状态与速度自行推进；按键居下（默认）或无框按键居右由用户在星流「音乐与歌词」页选择的「音乐卡片样式」决定，应用无需处理。

`MediaCard.Builder(title: String)`：`title` 为歌名，最多 128 个字符。

| 方法 | 说明 |
|---|---|
| `setArtist(artist: String?)` | 歌手，最多 256 个字符 |
| `setCover(cover: IslandImage?)` | 封面，须为 `IslandImage.picture`；为 `null` 时显示音符占位 |
| `setPlaying(playing: Boolean)` | 是否正在播放：决定播放键的图形与进度是否走动。默认 `false` |
| `setProgress(durationMillis: Long, positionMillis: Long, atMillis: Long = System.currentTimeMillis(), speed: Float = 1f)` | 播放进度：总时长大于 0；位置在 0 至总时长之间；`atMillis` 为取得位置的时刻（大于 0）；速度在 -16 至 16 之间 |
| `setLyric(lyric: String?)` | 当前一句歌词，最多 512 个字符；为 `null` 时歌词行留空 |
| `addControl(control: MediaControl)` | 仅加入应用实际支持的播放操作；未加入的按键不可操作 |
| `setSeekable(seekable: Boolean)` | 进度条可拖动，松手位置由 `onSeek` 交给应用。须先设置播放进度 |
| `build(): MediaCard` | 可拖动但未设置播放进度时抛出 `IllegalArgumentException` |

属性：`title`、`artist`、`cover`、`playing`、`durationMillis: Long?`、`positionMillis: Long?`、`positionAtMillis: Long?`、`playbackSpeed: Float`、`lyric`、`controls: Set<MediaControl>`、`seekable`。音乐卡片不接受其他按钮。

#### MessageCard（消息）

左侧头像，发送者与标题行右侧相对时间，最新一条消息（最多两行），可带紧凑一行快捷回复栏与按钮。消息卡片按新消息排位：刚送达时优先显示在主岛，停留一段时间后让位；设置了发送时间时，发送时间变化才算新的一条，未设置时标题或消息内容变化才算。

`MessageCard.Builder(sender: String, text: String)`：发送者最多 128 个字符；消息内容最多 4096 个字符，卡片上最多显示两行。

| 方法 | 说明 |
|---|---|
| `setAvatar(avatar: IslandImage?)` | 头像 |
| `setReplyEnabled(enabled: Boolean)` | 显示紧凑回复栏，用户发送的文字由 `onReply` 交给应用；锁屏时不显示。常态下至多 1 个 `TextButton` 与 1 个 `BarIconButton`（内嵌至输入条右端）自动合并为等高单行；编辑或发送期间新消息不替换当前回复卡片，未交出文字保留草稿 |
| `addButton` / `setButtons` / `setButtonLayout` | 可用 `TextButton`、`BarIconButton`、`ToggleButton` |
| `build(): MessageCard` | 使用了圆形图标按钮，或按钮超出上限时抛出 `IllegalArgumentException` |

属性：`title`（发送者）、`text`、`avatar`、`replyEnabled`。

#### MirrorCard（对称）

左右两侧各写一个名称（可带圆形标志与小字），中间放大显示两侧的比分，下方一行写比赛信息。尚无比分时，中间放大显示 `setCenterText` 设置的文字（例如「19:30 开赛」）。卡片不显示按钮。

`MirrorCard.Builder(title: String, left: MirrorSide, right: MirrorSide)`：`title` 不单独显示在卡片上，用于无障碍读屏与锁屏仅显示标题兜底。

| 方法 | 说明 |
|---|---|
| `setCenterText(text: String?)` | 尚无比分时中间放大显示的文字，最多 32 个字符；设置后不显示比分 |
| `setDetail(detail: String?)` | 下方一行小字（例如赛事与比赛阶段），最多 128 个字符 |
| `build(): MirrorCard` | 未设置中间文字时两侧缺少比分，抛出 `IllegalArgumentException` |

属性：`title`、`left`、`right`、`centerText`、`detail`。

**MirrorSide**：`MirrorSide(name: String, score: String? = null, logo: IslandImage? = null, note: String? = null)`。名称、比分、小字各最多 32 个字符；`logo` 为名称上方的标志。属性：`name`、`score`、`logo`、`note`。

### 4.8 按钮

```kotlin
sealed class IslandButton(val id: String, val requiresUnlock: Boolean)
```

用户点击后，`onAction` 收到内容编号与按钮编号。`requiresUnlock = true` 时，锁屏状态下隐藏此按钮。

按钮编号：非空白，最多 64 个字符，同一张卡片内不得重复；不得使用 SDK 保留的编号 `stop`、`toggle`、`prev`、`play_pause`、`next`。违反时构造方法或 `build()` 抛出 `IllegalArgumentException`。

| 类 | 构造方法 | 说明 |
|---|---|---|
| `TextButton` | `TextButton(id: String, label: String, style: ButtonStyle = NORMAL, icon: IslandImage? = null, fillColor: Int? = null, requiresUnlock: Boolean = false)` | 全圆角胶囊文字按钮（高 36 dp，行内 35 dp），可在文字前带小图标。`label` 最多 32 个字符。`fillColor` 为自定义底色（ARGB），仅 `NORMAL` 样式可用：不透明度过半为实心底，否则为浅色柔雾底；白色、完全透明或在深色卡片上看不清的深色按普通柔雾底显示 |
| `IconButton` | `IconButton(id: String, icon: IslandImage, description: String, requiresUnlock: Boolean = false)` | 圆形图标按钮（直径 40 dp 正圆），显示在卡片第一行右侧，柔雾灰底。`description` 为读屏说明，最多 32 个字符 |
| `BarIconButton` | `BarIconButton(id: String, icon: IslandImage, description: String, requiresUnlock: Boolean = false)` | 底部图标按钮（无文字）。在消息回复卡自动内嵌至输入条右端（28 dp 圆键）；在其他卡片混合底栏（未设 `buttonLayout`）中自动收口到右侧 36×36 圆键；其余在底部另起一排并列显示。`description` 最多 32 个字符 |
| `ToggleButton` | `ToggleButton(id: String, label: String, checked: Boolean, icon: IslandImage? = null, requiresUnlock: Boolean = false)` | 开关按钮：开启态呈强调色柔光雾底与高对比字/图标。在混合底栏（未设 `buttonLayout`）中自动收口至右侧 36×36 圆键（含提醒/通知/静音语义且未设图标时自动画铃铛）；其余在底部单独成排。点击后请在 `onAction` 中用同一内容编号更新 `checked` |

各类属性与构造参数同名。

```kotlin
enum class ButtonStyle { NORMAL, PRIMARY, DESTRUCTIVE }
```

`NORMAL`：无边柔雾玻璃底 + 亮白字；`PRIMARY`：纯净柔白实底 + 墨黑字，用于最主要的操作；`DESTRUCTIVE`：通透绯红柔雾底 + 柔和珊瑚字，用于删除、取消等破坏性操作。

```kotlin
enum class MediaControl(val actionId: String) { PREVIOUS("prev"), PLAY_PAUSE("play_pause"), NEXT("next") }
```

音乐卡片的播放按键：上一首、播放或暂停（图形随播放状态切换）、下一首。

**数量上限（每张卡片）**：

| 种类 | 上限 |
|---|---|
| 文字按钮 `TextButton` | 4 |
| 圆形按钮（`IconButton` 与状态卡片停止圆钮） | 3 |
| 底部图标按钮 `BarIconButton` | 4 |
| 以上三类合计 | 4 |
| 开关按钮 `ToggleButton` | 3（另计） |

**各卡片可用的按钮**：

| 卡片 | TextButton | IconButton | BarIconButton | ToggleButton | 固定按钮 |
|---|---|---|---|---|---|
| 通用、进度、强调、明细 | 可用 | 可用 | 可用 | 可用 | 无 |
| 状态 | 可用 | 可用 | 可用 | 可用 | 停止圆钮（`ACTION_STOP`） |
| 大图、消息 | 可用 | 不可用 | 可用 | 可用 | 无 |
| 音乐 | 不可用 | 不可用 | 不可用 | 不可用 | `MediaControl` |
| 对称 | 不可用 | 不可用 | 不可用 | 不可用 | 无 |

按钮的具体位置由星河岛按卡片排布决定：例如只有一个文字按钮且第一行右侧空闲时显示为行内胶囊；强调码卡的单个文字按钮直接对齐焦点码右侧；底部文字按钮的排法可用 `setButtonLayout` 调整，见「按钮排法」。

### 4.9 按钮排法

不调用 `setButtonLayout`（保持 `null`）时：若底部混排 1 至 3 个短文字按钮（总字数不超过 10 字）与 1 至 2 个 `ToggleButton`/`BarIconButton`，自动收拢为「左文字胶囊 + 右 36×36 圆键」单行分权底栏；其余按默认每排 3 个、等分、4 个时平均分两排、单出 1 个时占半排居中排列。显式传入 `ButtonLayout` 时严格按设定分排，不再触发自动分权单行。

```kotlin
class ButtonLayout @JvmOverloads constructor(
    val perRow: Int = 3,
    val rowFill: RowFill = RowFill.EQUAL,
    val loneFill: LoneFill = LoneFill.HALF,
    val loneAlign: LoneAlign = LoneAlign.CENTER,
)
```

| 参数 | 取值 | 说明 |
|---|---|---|
| `perRow` | 1 至 4 | 一排最多几个文字按钮；超出范围时构造方法抛出 `IllegalArgumentException` |
| `rowFill` | `EQUAL`（默认）、`WEIGHT`、`CONTENT` | 一排里按钮的宽度怎么分：等分；强调按钮（`PRIMARY` 或设置了 `fillColor` 的文字按钮）占两份宽，其余平分剩下的宽度；按文字长短排 |
| `loneFill` | `HALF`（默认）、`FULL`、`CONTENT` | 一排里只剩一个按钮时占多宽：半排、整排、按文字长短 |
| `loneAlign` | `START`、`CENTER`（默认）、`END` | 只剩一个按钮时靠左、居中、靠右；`loneFill = FULL` 时不生效 |

```kotlin
GenericCard.Builder("停车计费")
    .addButton(TextButton("pay", "缴费", ButtonStyle.PRIMARY))
    .addButton(TextButton("later", "稍后"))
    .addButton(TextButton("detail", "详情"))
    .setButtonLayout(ButtonLayout(perRow = 3))
    .build()
```

- 有底部文字按钮的卡片（通用、进度、强调、明细、状态、大图、消息）都可以设置；音乐与对称卡片没有文字按钮。
- 只影响底部排开的文字按钮。圆形按钮、底部图标按钮（一排最多 4 个）与开关（单独一排）不按这套排法。
- 四个是文字按钮的总数上限；每排个数大于按钮总数时按实际数量排。

### 4.10 IslandSong（播放器与歌词插件）

`com.astraisland.sdk.IslandSong` 自 0.1.3 起提供并完整保留于 0.2.0。播放器开发者和插件作者在实际播放器进程中取得歌曲数据，将其写入正在播放的 Android `MediaSession`。用户打开星流的音乐显示、歌词与系统歌词来源后，星河岛跟随这个会话切歌、暂停和拖动。该入口沿用音乐与歌词的星尘资格。

| 接口 | 填写方式 |
| --- | --- |
| `IslandSong.Builder(id, title)` | 必填稳定歌曲编号和歌名。同一录音保持相同编号，切换不同录音时更换编号。 |
| `setArtist`、`setAlbum`、`setSongMid` | 歌手、专辑，以及播放器拥有的歌曲 mid。 |
| `setDurationMs`、`setArtwork`、`setArtworkUri` | 时长用毫秒，封面可传 Bitmap 或系统界面可读取的 URI。原会话已有封面和时长时可以沿用。 |
| `setLyrics(originalLrc, translatedLrc)` | 整首逐行 LRC，译文可省略。两条时间轴均使用从曲首起算的绝对时间。 |
| `setEnhancedLyrics`、`setRomanization` | 提供增强逐字原文和罗马音。当前星河岛展示逐行原文与翻译。 |
| `setNoLyrics()` | 已确认本曲没有歌词。歌词还在加载时，用新歌的身份构建并发布，歌词到达后再更新。 |
| `build().applyTo(current)` | 复制当前 `MediaMetadata` 并补入歌曲字段和 `lyricInfo`。保留已有媒体编号与其他元数据。歌词 JSON 的 UTF-8 上限为 256 KiB。 |

```kotlin
val song = IslandSong.Builder("studio-001", "沿河散步")
    .setArtist("示例乐队")
    .setAlbum("星期六")
    .setDurationMs(183000)
    .setLyrics("[00:03.500]河岸亮起第一盏灯\n[00:08.000]脚步跟着晚风")
    .build()
session.setMetadata(song.applyTo(currentMetadata))
```

作者负责在播放器真实换曲和取词完成时发布。异步结果发布前请核对当前歌曲编号。播放、暂停、倍速、定位和停止沿用播放器已有的 `PlaybackState`、会话回调及控制按钮。普通进度变化只更新播放状态。插件已经挂接元数据写入点时，应提交 `applyTo` 的返回值，避免在同一回调中递归调用 `setMetadata`。

插件可以在自己清单的 `<application>` 中声明 `<meta-data android:name="com.astraisland.sdk.SONG_PROVIDER" android:value="true" />`，供星流设置列出已安装的提供者。歌曲归属取自真实播放会话及 Android 用户。选择同一播放器的一个写入插件即可。

## 5. 限制汇总

| 项目 | 上限 |
|---|---|
| 内容编号 | 1 至 128 个字符 |
| 按钮编号 | 1 至 64 个字符，不得使用保留编号 |
| 卡片标题、发送者、歌名 | 128 个字符 |
| 说明、歌手 | 256 个字符 |
| 正文、消息内容 | 4096 个字符 |
| 歌词、胶囊右侧文字 | 512 个字符 |
| 胶囊小标题、横屏短文字 | 32 个字符 |
| 按钮文字、图标按钮说明 | 32 个字符 |
| 数值、码、明细名称与数值、标签文字、对称名称 / 比分 / 小字 / 中间文字、进度两端文字 | 32 个字符 |
| 对称下方小字 | 128 个字符 |
| 读屏说明 | 256 个字符 |
| 收尾文字 | 128 个字符 |
| 回复输入 | 2000 个字符，输入区域最多显示三行 |
| 一条内容全部文字合计 | 8192 字节（UTF-8） |
| 明细 | 1 至 6 格 |
| 位图 | 宽高 1 至 2048 像素，占用内存不超过 8 MB |
| 播放速度 | -16 至 16 |
| SDK 内容数量 | 每个应用 3 条，排队内容也计入；星河岛自行读取的同应用通知与音乐不占用此名额 |
| 提交频率 | 每个应用新建/更新合计每秒 10 次，单条结束每秒另计 10 次，重连不清零 |
| 自动展开 | 每个应用 10 秒内 1 次 |
| 显示时长 | 由应用结束的内容最长 8 小时 |

字符数按 UTF-16 计。

## 6. 显示规则

- **通信版本**：接入库和星流必须使用通信版本 8；低于或高于 8 的版本均不建立连接。
- **按钮排法**：未设置 `buttonLayout` 时，1 至 3 个短文字按钮（总字数不超过 10 字）与 1 至 2 个开关/底部图标按钮自动组成「左胶囊 + 右 36×36 圆键」单行分权底栏；其余默认每排三个、各占三分之一，四个平均分两排，单出一个占半排居中。应用可用 `setButtonLayout` 按卡指定每排 1 至 4 个、分宽方式与落单对齐。
- **内容名额**：每个应用最多保留 3 条通过 SDK 提交的内容，包括暂未显示的排队内容；星河岛自行读取的同应用通知与音乐不占用此名额。
- **连续更新**：同一事项连续更新时显示最新内容，期间提出的自动展开要求保留一次，仍受每个应用 10 秒内最多一次的限制。
- **回复保护**：编辑或发送回复期间，新消息不替换正在回复的卡片。回复只交给对应内容的发送应用；未交出的文字保留为草稿。
- **前台**：用户开启「进入对应应用时隐藏」（默认开启）时，本应用在前台期间，它的内容不在主岛和副岛上显示，离开应用后立即恢复；用户关闭此项后，内容在本应用内照常显示。应用不能更改此行为。
- **排位**：外部应用的内容最高与未到点的计时同档，排在来电、通话、刚到的新消息和导航之后。消息卡片按新消息排位，刚送达时优先显示在主岛，停留一段时间后让位。
- **内容种类**：音乐卡片属于「音乐」，消息卡片属于「消息」，进度卡片属于「实时活动」，通用/强调/明细/状态/大图/对称六类卡片属于「自定义」。用户在星流「音乐与歌词」中关闭音乐显示开关后，音乐卡片的提交返回 `KIND_DISABLED`；其余种类不受星流的内容开关影响，只由「外部应用接入」页按应用管理。
- **歌词行**：歌词行随「音乐与歌词」功能提供；该功能未开通时，音乐卡片照常显示，歌词行不显示。
- **外部应用**：用户可在星流「外部应用接入」页关闭某个应用的内容；关闭后提交返回 `SOURCE_DISABLED`，已显示的内容被结束（`onEnded` 原因为 `REMOVED`）。
- **标题行相对时间**：展开卡片全局不显示顶部应用来源栏；应用设置 `setPostedAt` 后，在通用、进度、强调、明细、大图与消息卡片的标题行右侧（通用卡片带右上数值牌或进度卡片带右上百分比/计时时并入副标题行）克制显示相对时间；状态、音乐与对称卡片不显示。
- **收起与召回**：用户沿主岛长边滑动可把内容从星河岛上隐藏，应用收到 `onDismissed`，内容仍然保留，见 4.2。用户开启「长时间未操作时隐藏主岛内容」或「停留期满后隐藏通知」时，星河岛也会在设定时间内没有操作时自动隐藏内容；此情形不调用 `onDismissed`。
- **锁屏**：见 `LockScreenVisibility`。
- **自己的通知**：仅关联当前用户中本应用自己的通知；对应内容保留期间，该通知不单独上岛。只有内容显示在主岛或副岛且开启「屏蔽系统横幅」时才屏蔽横幅。内容结束后，通知下次更新时再按通知规则处理。
- **横屏**：胶囊纵向显示，数字与英文按组排列，保留完整数值、单位或短状态，不截取卡片标题。应用可用 `setLandscapeText` 提供可在四行内完整显示的短文字；消息显示来源应用名称，音乐优先显示波形。空白、图像、计时与进度环不由该文字替换，胶囊最右端的附加图像或进度环在横屏隐藏。
- **消息更新**：设置了 `setPostedAt` 时，发送时间变化才视为新消息；未设置时，发送人或消息正文变化才视为新消息。同一消息的按钮、图片等更新不重新计算「消息主岛停留时长」。
- **音乐去重**：同一应用同时存在 SDK 音乐卡片与星河岛自行读取的音乐时，只显示 SDK 音乐卡片，另一份进入等待队列。SDK 音乐卡片的排位最高仍与未到点的计时同档。
- **内容隔离**：SDK 内容与星河岛自行读取的通知、音乐分别管理；即使内容编号相同，也不会互相替换。应用只能更新、结束自己通过 SDK 提交的内容。
- **文字长度**：SDK 按各字段上限检查文字，超长时抛出异常。星河岛接收端截短文字时保留完整字符与组合表情，不拆开肤色表情、国旗或组合表情。
- **收尾显示**：收尾仅在原内容仍保留时出现，约 1.6 秒后消失；排位最高与未到点的计时同档，并遵守原内容的锁屏可见范围与内容开关。

## 7. 示例

以下四个示例与示例工程 `app/src/main/java/com/example/islandsample/ApiExamples.kt` 一致，已编译通过。请在后台线程调用。

### 7.1 下载进度

```kotlin
fun showDownload(client: IslandClient, percent: Int): IslandResult {
    val fraction = percent / 100f
    val capsule = Capsule.Builder(IslandImage.symbol(BuiltinSymbol.DOWNLOAD))
        .setTrailing(CapsuleTrailing.progress(fraction))
        .build()
    val card = ProgressCard.Builder("正在下载离线地图")
        .setSubtitle("剩余约 2 分钟")
        .setImage(IslandImage.symbol(BuiltinSymbol.DOWNLOAD))
        .setProgress(fraction)
        .addButton(TextButton("pause_download", "暂停"))
        .addButton(TextButton("cancel_download", "取消", ButtonStyle.DESTRUCTIVE))
        .build()
    val activity = IslandActivity.Builder("download-map", capsule, card)
        .setAccentColor(0xFF0A84FF.toInt())
        .build()
    return client.start(activity)
}
```

### 7.2 消息、短信回复与标为已读

```kotlin
fun showMessage(client: IslandClient, avatar: Bitmap, notificationId: Int): IslandResult {
    val capsule = Capsule.Builder(IslandImage.picture(avatar))
        .setLabel("小明")
        .setTrailing(CapsuleTrailing.text("晚上一起吃饭吗？"))
        .build()
    val card = MessageCard.Builder("小明", "晚上一起吃饭吗？")
        .setAvatar(IslandImage.picture(avatar))
        .setReplyEnabled(true)
        .addButton(TextButton("mark_read", "标为已读"))
        .addButton(BarIconButton("voice", IslandImage.symbol(BuiltinSymbol.MESSAGE), "语音回复"))
        .build()
    val activity = IslandActivity.Builder("chat-xiaoming", capsule, card)
        .setPostedAt(System.currentTimeMillis())
        .setOwnNotification(notificationId)
        .setLockScreenVisibility(LockScreenVisibility.TITLE_ONLY)
        .build()
    return client.start(activity)
}
```

短信和即时消息均使用 `MessageCard`，无需另找短信模板。回复默认关闭，调用 `setReplyEnabled(true)` 开启后由星河岛显示紧凑一行回复输入条与发送键，常态下至多 1 个 `BarIconButton` 内嵌至输入条右端、1 个 `TextButton` 并排在右侧。「标为已读」是应用自定义的普通文字按钮，`mark_read` 是此示例的编号，不是系统保留编号。

回复内容通过回调取得；在原有 `IslandCallback` 中同时处理回复与已读操作，不要再次设置回调覆盖连接状态处理：

```kotlin
override fun onReply(activityId: String, text: String) {
    if (activityId != "chat-xiaoming") return
    // 在应用自己的后台任务中发送 text，目标为该编号对应的会话。
    // 根据实际发送结果更新会话与卡片；此回调本身不代表发送成功。
}

override fun onAction(activityId: String, actionId: String) {
    if (activityId != "chat-xiaoming" || actionId != "mark_read") return
    // 在应用中将对应会话标为已读，业务处理完成后更新或结束此内容。
    // client.update(...) 或 client.end(activityId) 必须在后台线程调用。
}
```

#### 回复界面与状态

| 状态 | 界面与处理 |
|---|---|
| 未输入 | 显示「回复 收件人」输入入口；可内嵌 1 个底部图标按钮，并与 1 个文字按钮（如「标为已读」）收拢为等高单行 |
| 输入中 | 发送键位于输入条右端；「取消」与应用按钮排列在下方，不移除已读操作 |
| 正在提交 | 显示提交状态，避免重复提交；输入或提交期间不被新消息替换 |
| 已交给应用 | 显示「已交给应用发送」；实际发送及送达状态仍由应用确认 |
| 未能交给应用 | 显示「发送未完成，文字已保留。」；草稿保留，允许继续处理 |
| 锁屏 | 不显示回复输入条；需隐藏已读操作时，为按钮设置 `requiresUnlock = true` |

回复文字最多 2000 个字符，输入区域最多显示三行。空白内容不能发送。取消输入会退出编辑，未提交文字仍保留为草稿。

以下为星河岛消息卡片示例图，联系人与消息内容均为虚构，不是手机截图；具体应用仅在提供相应操作时显示回复与已读按钮。

![消息模板：回复入口与标为已读](images/message-reply.webp)

![输入回复：发送、取消与标为已读](images/message-editing.webp)

![文字提交后的提示](images/message-submitted.webp)

图片素材来源与许可见 [配图说明](images/README.md)。

示例工程只展示卡片与操作回传，不发送真实短信或聊天消息。接入应用必须自行实现发送、会话已读与发送结果处理；星河岛不提供替代短信权限或聊天服务的能力。

### 7.3 取件码（强调卡片）

```kotlin
fun showPickupCode(client: IslandClient, code: String): IslandResult {
    val capsule = Capsule.Builder(IslandImage.symbol(BuiltinSymbol.DOWNLOAD))
        .setTrailing(CapsuleTrailing.number(code))
        .build()
    val card = EmphasisCard.Builder("取件码", code)
        .setSubtitle("菜鸟驿站 · 西溪东门 2 号柜")
        .setBody("营业至 21:00，凭取件码或扫码开柜")
        .setImage(IslandImage.symbol(BuiltinSymbol.DOWNLOAD))
        .addButton(TextButton("copy_code", "复制取件码", ButtonStyle.PRIMARY))
        .build()
    val activity = IslandActivity.Builder("pickup-code", capsule, card)
        .setPostedAt(System.currentTimeMillis())
        .setAlertOnStart(true)
        .build()
    return client.start(activity)
}
```

### 7.4 液态波浪充能（状态卡片）

```kotlin
fun showPowerBank(client: IslandClient, percent: Int): IslandResult {
    val safePercent = percent.coerceIn(0, 100)
    val capsule = Capsule.Builder(IslandImage.symbol(BuiltinSymbol.BATTERY))
        .setLabel("无线快充")
        .setTrailing(CapsuleTrailing.number("$safePercent%"))
        .build()
    val card = StatusCard.Builder("磁吸移动电源 Pro")
        .setSubtitle("无线快充中 · 15W")
        .setImage(IslandImage.symbol(BuiltinSymbol.BATTERY))
        .setLevelPercent(safePercent)
        .setStopButton(true)
        .build()
    val activity = IslandActivity.Builder("powerbank", capsule, card)
        .setAccentColor(0xFF0A84FF.toInt())
        .build()
    return client.start(activity)
}
```

## 8. 示例工程

示例工程包含工具包、九种统一展开卡片及 Java 调用示例。播放器与插件的歌曲发布示例位于 `ApiExamples.publishSong`。
