# 通勤管理 APP 前端开发文档（Android 16 / HyperOS）

## 1. 文档说明

本文档用于指导“通勤管理 APP”Android 前端的架构设计、页面开发、系统能力接入与 HyperOS 适配实现，覆盖页面结构、模块划分、状态流、通知体系、小组件体系、定时唤醒策略、超级岛预埋策略、权限设计、开发优先级与测试方案。

本文档面向 Android 前端开发阶段，默认前端为原生 Android 实现，后端为 Flask + PostgreSQL，前后端通过 REST API 通信。

---

## 2. 项目定位与产品目标

### 2.1 产品定位

本项目是一个围绕“上下班通勤 + 打卡提醒 + 路线管理 + 异常记录”构建的工具型应用，目标不是做内容消费型 App，而是做成接近系统工具体验的轻量高频应用。

### 2.2 前端目标

前端需达成以下体验目标：

1. 用户无需频繁进入 App，也能在桌面、小组件、通知中一眼看到当天通勤状态
2. 关键时刻能被系统准确唤醒，完成提醒、倒计时与状态跳转
3. 用户开始通勤后，能够以实时通知持续感知当前通勤进度
4. 在 HyperOS 上具备较强系统融入感，包括小组件适配与超级岛通知预埋能力
5. 不依赖后台常驻保活，通过合规的 Android 系统能力实现稳定运行

### 2.3 设计原则

- 信息前置：核心信息优先展示在首页、小组件和通知
- 状态驱动：页面、小组件、通知统一由通勤状态驱动
- 操作最短：点击通知、小组件、桌面快捷入口，均应直达关键页面
- 不做伪保活：不使用 1px Activity、无意义前台服务、异常自启动方案
- 兼容 Android 与 HyperOS：先保证 Android 主链路成立，再叠加 HyperOS 专项能力

---

## 3. 平台基线与技术选型

### 3.1 平台基线

- 开发语言：Kotlin
- UI 实现：原生 Android View
- 最低版本：minSdk 26
- 目标版本：targetSdk 34 或以上
- 编译版本：compileSdk 使用当前稳定版本
- 构建工具：Android Studio + Gradle Kotlin DSL

### 3.2 为什么优先使用原生 View

当前项目涉及：

- App Widget（RemoteViews）
- 通知与实时通知
- AlarmManager / BroadcastReceiver
- HyperOS 超级岛扩展参数
- 前台服务与系统权限处理

这些能力均以原生 Android API 为核心，原生 View 实现路径更直接，调试成本更低，后续如需迁移 Compose，可优先保留系统能力接入层不变，只重构 UI 层。

### 3.3 推荐依赖

- androidx.core
- androidx.appcompat
- androidx.lifecycle
- androidx.activity
- androidx.navigation
- androidx.work:work-runtime-ktx
- androidx.room:room-runtime / room-ktx
- retrofit2
- okhttp3
- kotlinx.serialization 或 Gson

---

## 4. 前端总体架构

### 4.1 架构模式

建议采用 MVVM + 单 Activity / 多 Fragment 架构。

原因：

1. 首页、今日通勤页、路线页、设置页均适合在同一宿主 Activity 下进行导航管理
2. 通勤状态、小组件刷新、通知内容更新均可由 ViewModel + Repository 层统一驱动
3. 更利于后续接入深链接、通知跳转与桌面快捷入口

### 4.2 推荐目录结构

```text
app/
├── ui/
│   ├── activity/
│   │   └── MainActivity.kt
│   ├── fragment/
│   │   ├── HomeFragment.kt
│   │   ├── TodayCommuteFragment.kt
│   │   ├── RouteManageFragment.kt
│   │   ├── ExceptionMarkFragment.kt
│   │   └── SettingsFragment.kt
│   ├── adapter/
│   └── widget/
│       ├── TodayCommuteWidgetProvider.kt
│       ├── CountdownWidgetProvider.kt
│       └── WidgetUpdater.kt
│
├── service/
│   ├── notification/
│   │   ├── CommuteNotificationManager.kt
│   │   ├── CommuteLiveUpdateBuilder.kt
│   │   └── HyperFocusParamBuilder.kt
│   ├── alarm/
│   │   ├── CommuteAlarmScheduler.kt
│   │   └── AlarmRescheduleManager.kt
│   ├── worker/
│   │   ├── WidgetRefreshWorker.kt
│   │   ├── HolidaySyncWorker.kt
│   │   └── RouteCacheRefreshWorker.kt
│   └── foreground/
│       └── CommuteTrackingService.kt
│
├── receiver/
│   ├── CommuteAlarmReceiver.kt
│   ├── BootCompletedReceiver.kt
│   └── WidgetActionReceiver.kt
│
├── data/
│   ├── api/
│   ├── db/
│   ├── repository/
│   └── store/
│
├── domain/
│   ├── model/
│   ├── state/
│   └── usecase/
│
├── shortcut/
│   └── ShortcutRegistrar.kt
│
└── utils/
    ├── time/
    ├── holiday/
    ├── permission/
    └── deeplink/
```

### 4.3 核心层说明

#### UI 层
负责页面展示、用户操作响应、导航与状态观察

#### Domain 层
负责通勤状态计算、下一提醒时间计算、节假日规则判断、今日路线选择等业务逻辑

#### Data 层
负责本地数据库、接口访问、配置缓存、节假日规则缓存

#### System 层
负责小组件、通知、闹钟、前台服务、快捷入口、系统广播等能力接入

---

## 5. 业务模型与状态驱动设计

### 5.1 通勤状态模型

通勤状态必须成为全应用统一状态源，页面、小组件、通知、快捷入口文案都基于该状态进行渲染。

```kotlin
enum class CommuteState {
    PENDING,      // 今日待开始
    REMINDING,    // 已到提醒阶段
    COMMUTING,    // 用户已开始通勤
    ARRIVING,     // 即将到达
    CHECKIN_READY,// 已到达，可打卡
    DONE,         // 今日完成
    EXCEPTION     // 异常状态
}
```

### 5.2 今日通勤数据模型

```kotlin
data class TodayCommuteUiModel(
    val date: String,
    val isWorkday: Boolean,
    val isHoliday: Boolean,
    val onDutyTime: String,
    val offDutyTime: String,
    val selectedRouteName: String,
    val suggestedDepartTime: String?,
    val countdownMinutes: Int?,
    val state: CommuteState,
    val exceptionPendingCount: Int
)
```

### 5.3 状态流转规则

#### 今日待开始
用户进入当天页面后，显示当天是否工作日、上下班时间、当前选中路线与建议出发时间

#### 提醒中
当闹钟触发或提醒时间到达时，进入提醒态，显示“距离打卡还有 X 分钟”

#### 通勤中
仅在用户点击“开始通勤”后进入该状态，同时开启持续通知或前台服务链路

#### 即将到达
当预计到达时间接近打卡点或时间阈值接近时进入

#### 可打卡
在打卡节点附近触发，用于引导快速完成操作

#### 已完成
完成当天一段或全部通勤流程后进入

#### 异常状态
当路线异常、迟到风险、打卡失败、需要补记时进入

### 5.4 状态驱动范围

以下模块必须观察并响应状态变化：

- 首页
- 今日通勤页
- 小组件
- 提醒通知
- 持续通知
- 超级岛参数构建器
- 桌面快捷入口文案

---

## 6. 页面与导航设计

### 6.1 页面清单

#### 1）首页 / 今日页（核心首页）
核心目标：一眼看到今天的通勤任务

展示内容：
- 今日日期
- 工作日 / 节假日状态
- 上班时间 / 下班时间
- 当前默认路线
- 建议出发时间
- 当前状态
- 今日已完成情况
- 异常待处理条目

主按钮：
- 开始通勤
- 查看路线
- 标记异常
- 切换路线

#### 2）今日通勤详情页
核心目标：通勤过程中的实时查看页

展示内容：
- 当前阶段
- 路线名称
- 当前倒计时
- 预计到达时间
- 当前提醒状态
- 最近一次状态变化时间

操作按钮：
- 打开导航
- 标记异常
- 结束通勤

#### 3）路线管理页
展示内容：
- 常用路线列表
- 默认路线
- 备用路线
- 路线时长
- 通勤方式

操作：
- 新增路线
- 编辑路线
- 设为默认
- 临时切换今日路线

#### 4）异常标记页
展示内容：
- 异常类型
- 时间
- 备注
- 是否补记

#### 5）设置页
展示内容：
- 固定打卡时间配置
- 提醒时间偏移配置
- 节假日启用规则
- 小组件说明
- 精确闹钟权限说明
- 通知权限说明

### 6.2 导航规则

#### 常规启动
冷启动默认进入首页（今日页）

#### 通知点击
点击提醒通知、持续通知、小组件，应优先跳转至今日通勤详情页

#### 异常通知点击
优先跳转至异常标记页

### 6.3 深链接建议

建议统一定义以下 deep link：

- app://commute/today
- app://commute/start
- app://commute/exception
- app://commute/routes

通知、快捷入口、小组件统一使用深链接进行跳转，降低页面耦合度。

---

## 7. 首页与通勤页详细交互设计

### 7.1 首页目标

首页不做功能宫格，不做信息分散布局，应以“今日通勤任务卡片”作为主视觉。

### 7.2 首页布局建议

从上到下：

1. 顶部状态区
   - 今天是否工作日
   - 今日是否启用提醒

2. 今日任务卡
   - 上班打卡时间
   - 下班打卡时间
   - 当前路线
   - 建议出门时间
   - 距离下次关键节点倒计时

3. 操作区
   - 开始通勤
   - 切换路线
   - 标记异常

4. 底部辅助信息
   - 本周异常记录
   - 最近完成记录

### 7.3 通勤详情页布局建议

从上到下：

1. 状态标题
   - 正在前往公司 / 即将到达 / 已完成

2. 进度信息
   - 距离打卡还有 X 分钟
   - 预计到达时间
   - 当前路线

3. 实时操作
   - 打开导航
   - 标记异常
   - 结束通勤

4. 历史节点
   - 已开始通勤
   - 已接近打卡点
   - 已完成打卡

---

## 8. 小组件开发方案（最高优先级）

### 8.1 设计目标

小组件是当前项目最重要的系统入口，优先级高于超级岛与后台常驻。

小组件必须承担两类职责：

1. 在桌面/负一屏提前展示当天通勤核心信息
2. 作为进入 App 的极速入口

### 8.2 小组件类型规划

#### A. 今日通勤组件（优先做）
尺寸建议：4x2

展示内容：
- 今日状态（工作日 / 节假日）
- 上下班打卡时间
- 当前路线
- 当前通勤状态

点击行为：
- 点击整体：打开今日通勤页
- 点击主按钮：开始通勤

#### B. 倒计时组件（第二个）
尺寸建议：2x2 或 4x2

展示内容：
- 距离下次打卡还有多久
- 建议几点出门

点击行为：
- 打开今日页

### 8.3 技术方案

使用系统原生 App Widget 实现：

- AppWidgetProvider
- RemoteViews
- PendingIntent
- AppWidgetManager

### 8.4 更新策略

#### 主动更新触发点
- 通勤状态变化
- 用户切换路线
- 完成打卡
- 重新配置提醒时间

#### 被动更新触发点
- 开机后恢复
- 定时刷新
- WorkManager 周期刷新

### 8.5 HyperOS 适配要求

若需要享受 HyperOS 小米 Widget 能力，应额外在 receiver 中添加小米标识，并做好指定尺寸适配。

Manifest 示例要求：

- 配置 provider
- 添加 `miuiWidget=true`
- 指定 minWidth / minHeight

### 8.6 组件命名建议

遵循“应用名·组件名”格式，例如：

- 通勤助手·今日通勤
- 通勤助手·打卡倒计时

### 8.7 小组件 UI 原则

- 一屏内只展示最重要信息
- 不塞进过多按钮
- 不做信息列表型布局
- 默认优先垂直阅读路径
- 数字信息要足够显眼

---

## 9. 通知系统设计

### 9.1 通知分类

#### 1）普通提醒通知
使用场景：
- 距离打卡还有 30 分钟
- 距离建议出门时间还有 10 分钟
- 今日节假日不提醒

目标：准确唤醒用户

#### 2）持续状态通知
使用场景：
- 用户点击“开始通勤”后
- 通勤进行中

目标：作为通勤过程主入口与实时状态承载体

#### 3）异常通知
使用场景：
- 迟到风险
- 打卡失败
- 异常样本待补记

#### 4）完成通知
使用场景：
- 今日上班通勤完成
- 今日全部通勤完成

### 9.2 通知通道建议

建议拆分如下：

- channel_commute_reminder
- channel_commute_live
- channel_commute_exception

### 9.3 点击行为

#### 提醒通知点击
跳转今日通勤页

#### 持续通知点击
跳转通勤详情页

#### 异常通知点击
跳转异常标记页

### 9.4 通知 Action 按钮建议

#### 通勤中通知
- 打开今日通勤
- 标记异常
- 结束通勤

#### 异常通知
- 立即处理
- 稍后提醒

---

## 10. Android 16 实时通知方案

### 10.1 适用阶段

实时通知只在“用户已经主动开始通勤”后启用。

不建议在尚未开始通勤、仅处于未来提醒阶段时就使用实时通知。

### 10.2 启用条件

满足以下条件时使用：

- 用户主动开始通勤
- 当前处于 start-to-end 的过程型状态
- 需要持续感知进度

### 10.3 展示内容建议

- 当前状态：正在前往公司
- 预计到达时间
- 距离打卡还有多少分钟
- 当前路线名

### 10.4 Android 16 实现建议

使用 Notification 的实时更新能力构建“持续可更新”的通知，通知保持同一个 notificationId，使用 update 方式刷新内容，不重复发新通知。

### 10.5 实时通知状态更新节点

- 开始通勤
- 距离打卡还有 15 分钟
- 距离打卡还有 5 分钟
- 即将到达
- 完成通勤

---

## 11. HyperOS 超级岛适配方案

### 11.1 目标定位

HyperOS 超级岛在本项目中不作为第一阶段主功能，而作为对持续通知的增强展示层。

也就是说：

- 业务逻辑先基于标准 Android 通知建立
- 再通过 `miui.focus.param` 扩展参数预埋 HyperOS 焦点通知能力

### 11.2 适配原则

#### 原则一：先建立标准通知，再做岛参数扩展
超级岛参数挂在原生通知 extras 中，而不是替代原生通知

#### 原则二：只在通勤中状态使用
未开始阶段不建议使用超级岛

#### 原则三：固定 notificationId 持续更新
避免一段通勤过程多条岛通知并发出现

### 11.3 参数接入结构

前端需封装 `HyperFocusParamBuilder`，统一按状态生成 JSON 字符串，并挂载到：

`notification.extras.putString("miui.focus.param", json)`

### 11.4 推荐参数策略

#### 通勤中
- business = commute
- updatable = true
- islandFirstFloat = true
- enableFloat = false
- islandProperty = 1

#### 即将到达
- 更新 baseInfo 与 bigIslandArea / smallIslandArea 内容

#### 已完成
- 原生 cancel 通知

### 11.5 参数构建职责分离

建议将超级岛参数构建与普通通知构建解耦：

- `CommuteNotificationManager`：生成原生通知
- `HyperFocusParamBuilder`：根据状态生成焦点参数 JSON
- `CommuteLiveUpdateBuilder`：负责标准实时通知文本与视觉逻辑

### 11.6 不建议的做法

- 业务状态散落在多个通知构建器内
- 每次状态变化重建不同 id 通知
- 为了上岛而强行常驻后台

### 11.7 开发阶段建议

#### 第一阶段
先完成普通持续通知

#### 第二阶段
在普通持续通知基础上挂入超级岛参数

#### 第三阶段
如后续具备小米开发者账号与调试条件，再完成正式调测

---

## 12. 定时唤醒与后台任务设计

### 12.1 总体策略

本项目不以“后台保活”为目标，而以“关键节点准时唤醒”为目标。

系统能力分工如下：

- AlarmManager：用于关键时间点提醒
- WorkManager：用于可延迟的后台刷新
- 前台服务：用于用户主动开始后短期持续任务

### 12.2 AlarmManager 适用场景

- 上班前提醒
- 建议出门提醒
- 下班前提醒
- 节假日当日提醒抑制触发点

### 12.3 精确闹钟策略

若业务要求提醒精确到分钟，则申请精确闹钟权限。

仅将精确闹钟用于真正依赖精准触发的场景，不用于普通数据刷新。

### 12.4 WorkManager 适用场景

- 小组件内容兜底刷新
- 节假日数据同步
- 路线缓存刷新
- 异常记录上传重试

### 12.5 开机恢复策略

设备重启后，已注册闹钟会丢失，因此必须实现 BootCompletedReceiver，在开机后重建当天提醒。

### 12.6 为什么不做后台常驻保活

原因如下：

1. Android 高版本对后台运行限制严格
2. 前台服务不能在后台任意拉起
3. 项目真正需要的是准时提醒而非持续驻留
4. 保活方案会增加功耗、复杂度与兼容性风险

---

## 13. 前台服务设计

### 13.1 使用范围

前台服务只允许在以下场景使用：

- 用户点击“开始通勤”后
- 当前需要持续更新通勤状态
- 当前通知必须保持前台可感知

### 13.2 启动时机

只能在用户主动操作后启动，不允许应用在后台无感知启动前台服务。

### 13.3 服务职责

- 保持通勤过程状态更新
- 刷新实时通知
- 刷新超级岛参数（若启用）
- 在用户结束或完成时主动关闭

### 13.4 停止时机

- 用户主动结束通勤
- 完成打卡
- 路线流程结束
- 通勤状态进入 DONE

### 13.5 注意事项

- targetSdk 34+ 时必须声明前台服务类型
- Android 12+ 起后台启动前台服务有限制
- 若当前功能不满足前台服务必要性，应回退为闹钟或 WorkManager

---

## 14. 桌面快捷入口与深链接设计

### 14.1 快捷入口目标

让用户长按应用图标即可直达关键流程，缩短操作路径。

### 14.2 建议提供的快捷入口

- 今日通勤
- 开始上班通勤
- 开始下班通勤
- 标记异常

### 14.3 快捷入口实现建议

使用 App Shortcuts 实现，并统一跳转至深链接。

### 14.4 与通知、小组件的一致性要求

- 通知点击路径与快捷入口路径一致
- 小组件点击与快捷入口进入同一详情页
- 页面参数统一由 deep link query 或 intent extra 携带

---

## 15. 本地存储与缓存设计

### 15.1 本地存储建议

#### SharedPreferences / DataStore
用于：
- 用户偏好设置
- 是否启用节假日规则
- 默认提醒偏移分钟数
- 上次选中的路线

#### Room
用于：
- 路线列表
- 当天通勤状态快照
- 异常记录
- 提醒计划记录

### 15.2 必要本地表建议

#### RouteEntity
- id
- name
- commuteType
- durationMinutes
- isDefault
- isBackup

#### ReminderPlanEntity
- id
- date
- remindType
- triggerTimeMillis
- exact
- enabled

#### CommuteSnapshotEntity
- date
- state
- routeId
- countdownMinutes
- estimateArrivalTime
- lastUpdatedAt

#### ExceptionRecordEntity
- id
- date
- type
- description
- resolved

---

## 16. 权限设计

### 16.1 必需权限

- POST_NOTIFICATIONS
- RECEIVE_BOOT_COMPLETED

### 16.2 视业务情况申请

- SCHEDULE_EXACT_ALARM
- FOREGROUND_SERVICE
- 可能的前台服务细分权限

### 16.3 权限申请策略

#### 首次安装时
只申请通知权限，不要一次申请所有权限

#### 用户启用精准提醒功能时
再引导说明精确闹钟权限的重要性

#### 用户开始实时通勤时
如涉及前台服务能力，提前说明其用途

---

## 17. Manifest 与系统组件设计要点

### 17.1 需要声明的核心组件

- MainActivity
- AppWidgetProvider（至少两个）
- CommuteAlarmReceiver
- BootCompletedReceiver
- CommuteTrackingService

### 17.2 AppWidgetProvider 声明要求

每个 Widget 需配置：
- appwidget-provider xml
- minWidth / minHeight
- updatePeriodMillis（不建议依赖该字段做高频刷新）
- resizeMode

若需要小米 Widget 能力：
- 在 receiver 中添加 miuiWidget 标识

### 17.3 Receiver 要求

#### Alarm Receiver
负责处理闹钟触发后的提醒通知与小组件刷新

#### Boot Receiver
负责系统重启后恢复全部提醒计划

---

## 18. API 对接边界（前端视角）

### 18.1 前端需要的核心接口

#### 用户与配置类
- 获取用户个人打卡配置
- 更新提醒时间规则
- 更新默认路线

#### 路线类
- 获取路线列表
- 新增/编辑/删除路线
- 设为今日路线

#### 通勤记录类
- 获取今日通勤状态
- 上报开始通勤
- 上报通勤完成
- 上报异常

#### 节假日类
- 获取节假日规则
- 同步年度节假日数据

### 18.2 前端缓存策略

- 首页和小组件依赖的“今日通勤数据”必须本地可用
- 网络不可用时仍能展示最近一次有效数据
- 节假日规则应支持离线判断

---

## 19. 开发优先级与迭代计划

### 19.1 第一阶段：主链路跑通

目标：先完成“能用、稳定、像系统工具”的版本

包含：
- 首页与今日通勤页
- 路线管理页
- 通勤状态机
- 通知权限申请
- AlarmManager 提醒链路
- 提醒通知
- 开机恢复提醒
- 今日通勤小组件
- 快捷入口

### 19.2 第二阶段：增强体验

包含：
- 倒计时小组件
- 持续状态通知
- 用户开始通勤后的实时更新通知
- 异常通知与异常页
- WorkManager 刷新链路

### 19.3 第三阶段：HyperOS 深度适配

包含：
- 超级岛参数封装
- HyperOS Widget 细化适配
- 焦点通知联调
- 多状态上岛展示方案

---

## 20. 测试方案

### 20.1 功能测试

#### 首页测试
- 工作日/节假日状态是否正确
- 当前路线是否正确显示
- 倒计时是否正确

#### 提醒测试
- 上班提醒是否准时触发
- 出门提醒是否准时触发
- 节假日是否正确抑制提醒

#### 小组件测试
- 点击是否正确跳转
- 状态变化后内容是否刷新
- 重启后是否正常恢复

#### 通知测试
- 点击跳转是否正确
- Action 按钮是否有效
- 持续通知是否仅存在一条

#### 超级岛测试
- 参数挂载是否正确
- 未支持设备是否优雅退化为普通通知
- 更新同一 notificationId 时是否正常刷新

### 20.2 兼容性测试

#### Android 版本
- Android 8+
- Android 12+
- Android 14+
- Android 16

#### HyperOS 设备
- 支持 HyperOS 小组件的机型
- 支持超级岛能力的机型

#### 系统场景
- 锁屏
- 息屏
- 重启
- 低电量模式
- 通知权限关闭

### 20.3 稳定性测试重点

- 闹钟是否丢失
- BootCompleted 后恢复是否成功
- 长时间未打开 App 后提醒是否仍正常
- 用户拒绝精确闹钟权限后是否优雅降级

---

## 21. 风险与规避策略

### 21.1 风险：过度依赖前台服务

规避：
仅在用户开始通勤后使用，其他阶段全部退回闹钟与普通通知

### 21.2 风险：小组件更新不及时

规避：
建立“状态变化主动刷新 + WorkManager 兜底刷新”双机制

### 21.3 风险：超级岛不可用

规避：
先以标准 Android 通知为主，超级岛只做增强层，不影响主流程

### 21.4 风险：精确提醒权限被拒绝

规避：
提供普通提醒兜底方案，并在设置页解释精准提醒开启方式

---

## 22. 建议的核心类清单

### UI
- `HomeFragment`
- `TodayCommuteFragment`
- `RouteManageFragment`
- `ExceptionMarkFragment`
- `SettingsFragment`

### ViewModel
- `HomeViewModel`
- `TodayCommuteViewModel`
- `RouteViewModel`
- `SettingsViewModel`

### System
- `CommuteAlarmScheduler`
- `CommuteAlarmReceiver`
- `CommuteNotificationManager`
- `CommuteLiveUpdateBuilder`
- `HyperFocusParamBuilder`
- `CommuteTrackingService`
- `TodayCommuteWidgetProvider`
- `CountdownWidgetProvider`
- `WidgetUpdater`
- `ShortcutRegistrar`

### Data
- `CommuteRepository`
- `RouteRepository`
- `ReminderRepository`
- `HolidayRepository`

---

## 23. 最终前端技术路线结论

本项目的前端实现路线应明确为：

### 核心链路

首页 / 今日页 + AlarmManager 准时唤醒 + 小组件前置展示 + 通知直达

### 过程链路

用户主动开始通勤后，启用持续通知 / 实时通知，保持同一 notificationId 持续更新

### HyperOS 增强链路

在标准通知基础上预埋超级岛参数，同时完成 HyperOS Widget 适配

### 明确不做

- 后台伪保活
- 无意义前台服务常驻
- 复杂而脆弱的自启动绕系统方案

一句话总结：

**这个 APP 的前端不是靠“活在后台”实现体验，而是靠“在关键时间被系统正确唤醒，并把信息提前放到桌面与通知中”实现体验。**

---

## 24. 下一步建议

前端可按以下顺序继续推进：

1. 先建立数据模型与通勤状态机
2. 完成首页 / 今日页 UI
3. 接入 AlarmManager 与提醒通知
4. 完成第一个小组件
5. 接入开始通勤后的持续通知
6. 预埋超级岛参数构建器
7. 补齐第二个小组件与异常流程

当以上内容完成后，再继续输出：

- Android 前端任务拆分文档
- 页面字段说明文档
- Manifest / 权限配置文档
- Kotlin 类骨架与模块模板

