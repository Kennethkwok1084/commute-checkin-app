# 通勤打卡 App（V1）需求文档与技术方案

## 1. 项目概述

### 1.1 项目名称
通勤打卡 App

### 1.2 项目定位
这是一个面向个人使用的早晨通勤智能提醒 App，围绕固定打卡时间、固定上班路线、定位信息、高德地图 ETA 与用户历史通勤行为，对每日上班通勤过程进行阶段化提醒、迟到预警与时间学习优化。

### 1.3 项目目标
本项目的核心目标有三点：

1. 在每天上班前和通勤途中，于合适的节点发送提醒，降低迟到风险。
2. 结合定位、路线阶段与高德 ETA，对用户当前进度进行判断，必要时进行异常提醒与迟到预警。
3. 通过记录用户每次真实通勤的完成时间，逐步学习并修正提醒时机，使后续提醒更贴近用户的真实节奏。

### 1.4 项目边界
V1 版本仅聚焦个人上班通勤场景，不考虑多人使用与复杂商业化需求。

V1 范围内：
- 单用户
- 单条固定上班路线
- 仅早晨上班提醒
- Android 原生前端
- 前后端分离架构
- 后端 Flask + PostgreSQL
- 高德地图定位与 ETA 接入
- 法定节假日内置与年度更新

V1 暂不考虑：
- 下班通勤提醒
- 多路线切换
- 云端账号体系
- 地图大屏实时导航
- 复杂机器学习模型
- 会员功能或分级付费能力

---

## 2. 用户与使用场景

### 2.1 目标用户
当前仅服务于单个用户本人使用。

### 2.2 核心使用场景
用户每天固定时间上班，通勤路线较稳定，希望在早晨由 App 自动开始通勤流程，并在不同阶段提醒下一步动作，例如准备出门、到达地铁站、上某条地铁线、换乘、下地铁、前往公司以及距离打卡还有多久。

### 2.3 核心痛点
- 早晨容易错过关键出门节点，导致整体节奏后移。
- 通勤流程存在多个阶段，仅靠一个闹钟无法精准覆盖。
- 地铁、换乘、步行等环节实际耗时会有波动，单纯固定提醒不够智能。
- 需要一个既能提醒、又能根据历史逐渐修正时间的工具。

---

## 3. 产品需求

## 3.1 业务规则总览

### 3.1.1 打卡时间
- 打卡时间由用户在 App 内配置。
- 所有提醒、启动时间、迟到预警与 ETA 判断均以打卡时间为核心。

### 3.1.2 启动方式
- 每天自动启动。
- 启动时间通过打卡时间、历史平均通勤耗时、当前高德 ETA 共同反推。
- 不依赖用户手动点击开始。

### 3.1.3 生效日期规则
- 默认内置中国法定节假日数据。
- 支持每年更新节假日数据。
- 需要支持调休工作日场景。
- 用户可在特殊情况下手动开启或关闭某天提醒。

### 3.1.4 提醒策略
- 每个节点只提醒一次。
- 同一节点不进行重复提醒轰炸。
- 若节点提醒后用户未确认，也不会再次发送同节点提醒。
- 若根据时间、定位、ETA 判断进度异常，则触发异常提醒或迟到预警，而不是重复原提醒。

### 3.1.5 交互按钮
通知中仅保留一个操作：
- 已完成

点击后：
- 打开今日通勤页
- 记录该节点确认时间
- 作为后续学习样本

### 3.1.6 推进逻辑
- 到达某个节点对应的定位区域后，自动进入下一阶段。
- 若按时间与 ETA 推算应已进入下一阶段，但实际定位或进度不匹配，则触发异常提醒或迟到预警。

### 3.1.7 智能判断依据
系统判断必须同时结合以下因素：
- 当前时间
- 当前定位
- 高德地图 ETA
- 历史通勤样本
- 用户确认行为

### 3.1.8 学习策略
- 默认自动学习。
- 支持用户标记异常样本。
- 异常样本不纳入学习。
- 若未标记异常或迟到，默认本次通勤记录可作为有效样本。

---

## 3.2 路线与节点配置

### 3.2.1 路线数量
- V1 仅支持一条固定上班路线。

### 3.2.2 默认节点模板
默认提供如下通勤模板：
1. 准备出门
2. 到达地铁站
3. 准备上 X 号线
4. 准备换乘 X 号线
5. 准备下地铁
6. 前往公司
7. 距离打卡还有 X 分钟

### 3.2.3 节点可维护能力
虽然系统有默认模板，但需支持节点 CRUD：
- 新增节点
- 编辑节点
- 删除节点
- 调整顺序

### 3.2.4 节点字段设计
每个节点至少包含以下信息：
- 节点 ID
- 节点名称
- 显示顺序
- 预计耗时
- 地点名称
- 经纬度
- 地理围栏半径
- 地铁线路信息
- 是否换乘
- 备注
- 提醒文案
- 是否需要确认
- 历史平均耗时
- 当前通勤中的计划提醒时间
- 当前通勤中的实际提醒时间
- 当前通勤中的实际完成时间

### 3.2.5 地铁与换乘信息
- 支持在节点中配置所需搭乘线路，如 3 号线、5 号线等。
- 换乘逻辑由用户配置的节点决定，不做硬编码限制。
- 节点备注需支持记录站点说明、进站口提示、换乘注意事项等内容。

---

## 3.3 今日通勤逻辑

### 3.3.1 自动启动
当系统判断已到达适合启动的时间点时，自动创建当日通勤任务，并初始化所有节点的计划时间。

### 3.3.2 节点提醒
当某节点满足提醒条件时，发送一次通知。提醒条件可能包括：
- 已达到计划提醒时间
- 当前 ETA 与历史节奏表明应尽快准备下一步
- 当前用户进度落后于正常节奏

### 3.3.3 已完成确认
用户点击通知或进入今日通勤页后点击已完成，系统记录该节点的完成时间，并推进到下一阶段。

### 3.3.4 自动推进
若用户未手动确认，但已进入某节点地理围栏区域，可自动判定节点已完成并推进。

### 3.3.5 异常检测
以下情况可判定为异常：
- 预计已进入下一阶段，但长时间未移动或定位未到达
- 高德 ETA 明显晚于历史节奏
- 距打卡时间缓冲过小
- 节点长时间停留

### 3.3.6 迟到预警分级
采用三级预警：
- 轻度预警：预计剩余缓冲时间 ≤ 15 分钟
- 中度预警：预计剩余缓冲时间 ≤ 8 分钟
- 重度预警：预计到达时间晚于打卡时间，或仅剩 ≤ 3 分钟

### 3.3.7 距离打卡提醒
“距离打卡还有 X 分钟”需要支持个性化设置，用户可自行决定提前多久提醒，不写死固定值。

---

## 3.4 历史记录与学习训练

### 3.4.1 记录内容
系统需保存：
- 每日是否启动
- 每日是否完成通勤
- 是否迟到
- 最高预警等级
- 当日总通勤耗时
- 各节点计划时间
- 各节点提醒时间
- 各节点完成时间
- 是否由定位自动推进
- 是否由用户手动确认
- ETA 与实际偏差
- 是否标记为异常样本

### 3.4.2 学习内容
系统根据有效样本计算：
- 节点平均耗时
- 总平均通勤时长
- 各节点偏差范围
- 推荐启动时间
- 推荐提醒提前量

### 3.4.3 异常样本处理
- 用户可在历史记录详情页将某次通勤标记为异常样本。
- 被标记数据不参与平均值计算与时间推荐。

---

## 4. 页面与交互设计

## 4.1 页面清单
V1 版本建议包含以下页面：

1. 启动页 / 权限引导页
2. 今日通勤页
3. 路线配置页
4. 节点编辑页
5. 打卡与提醒设置页
6. 历史记录页
7. 通勤记录详情页
8. 节假日规则页

---

## 4.2 页面说明

### 4.2.1 启动页 / 权限引导页
作用：
- 首次安装后引导用户完成通知权限、定位权限、后台运行权限等设置。

主要内容：
- 通知权限说明
- 精确定位权限说明
- 后台定位与保活说明
- 电池优化白名单引导
- 节假日数据更新说明

### 4.2.2 今日通勤页
这是 App 的核心主页面。

主要展示：
- 今日通勤状态（未开始 / 通勤中 / 已完成 / 异常）
- 当前阶段
- 下一阶段
- 距离打卡剩余时间
- 当前 ETA
- 当前预警等级
- 节点进度列表
- 当前节点备注
- 已完成按钮

设计原则：
- 不强依赖地图展示
- 以状态卡片和阶段信息为主
- 地图模块可作为后续增强项，不作为 V1 核心

### 4.2.3 路线配置页
主要功能：
- 查看当前路线节点
- 调整节点顺序
- 添加、编辑、删除节点
- 查看节点备注、地点、线路、时间

### 4.2.4 节点编辑页
主要字段：
- 节点名称
- 节点类型
- 提醒文案
- 节点备注
- 预计耗时
- 地点选择
- 围栏半径
- 线路信息
- 是否需要确认

### 4.2.5 打卡与提醒设置页
主要字段：
- 打卡时间
- 距离打卡提醒提前量
- 迟到预警阈值
- 自动提醒开关
- 工作日生效规则
- 节假日启用规则

### 4.2.6 节假日规则页
主要功能：
- 查看当前年度中国法定节假日与调休数据
- 手动刷新年度节假日数据
- 手动设置某天是否启用提醒

### 4.2.7 历史记录页
主要内容：
- 每日通勤列表
- 是否迟到
- 总耗时
- 最高预警等级
- 是否异常样本

### 4.2.8 通勤记录详情页
主要内容：
- 当日节点时间线
- 每个节点实际时间
- 计划与实际偏差
- ETA 与实际差异
- 异常说明
- 标记异常样本开关

---

## 5. 技术架构方案

## 5.1 架构模式
采用前后端分离架构：

- 前端：Android 原生开发
- 后端：Flask
- 数据库：PostgreSQL
- 地图服务：高德地图开放平台

说明：
前端负责页面展示、权限申请、通知触发、定位采集、通勤状态展示与交互；后端负责业务配置管理、历史记录存储、节假日数据更新、学习统计与规则计算接口；数据库负责存储配置、路线、节点、记录与学习结果。

---

## 5.2 前端方案（Android 原生）

### 5.2.1 推荐技术栈
- 开发语言：Kotlin
- UI：Jetpack Compose 或 XML + ViewBinding（二选一，建议 Jetpack Compose）
- 架构模式：MVVM
- 本地存储：Room / DataStore
- 网络请求：Retrofit + OkHttp
- 异步处理：Coroutines + Flow
- 依赖注入：Hilt
- 通知：NotificationManager + Foreground Service
- 定位：高德地图 Android SDK

### 5.2.2 前端职责
- 展示页面与交互逻辑
- 配置通勤路线
- 接收并展示通知
- 收集定位信息
- 管理本地临时缓存
- 执行定时与前台服务保活
- 调用后端接口获取配置、节假日数据、学习结果

### 5.2.3 关键实现点
1. **实时通知与保活**
   - 使用前台服务维护通勤过程中的状态追踪。
   - 对于每日自动启动，可结合 WorkManager 做定时任务调度。
   - 在通勤进行中，前台服务负责位置更新、节点判断、通知发送。

2. **定位与围栏判断**
   - 使用高德定位能力获取当前位置。
   - 对关键节点做围栏范围判断。
   - 当进入设定半径内时，判定节点完成。

3. **电池优化与后台限制处理**
   - 首次安装时需引导用户关闭电池优化限制。
   - 需提醒用户允许后台定位与通知弹出。

4. **离线兜底能力**
   - 关键配置需本地缓存。
   - 若网络暂时不可用，应保证今日通勤基础提醒仍能运行。

---

## 5.3 后端方案（Flask + PostgreSQL）

### 5.3.1 推荐技术栈
- Web 框架：Flask
- ORM：SQLAlchemy
- 数据迁移：Alembic
- 参数校验：Pydantic 或 Marshmallow
- 接口风格：RESTful API
- 定时任务：APScheduler 或 Celery（V1 可优先 APScheduler）
- 数据库：PostgreSQL

### 5.3.2 后端职责
- 提供用户配置、路线、节点、历史记录接口
- 提供节假日数据接口与年度更新接口
- 提供学习结果计算接口
- 提供 ETA 辅助判断结果接口
- 提供异常样本处理接口
- 存储历史数据并输出统计结果

### 5.3.3 后端模块划分
1. 配置管理模块
2. 路线管理模块
3. 节点管理模块
4. 通勤记录模块
5. 学习统计模块
6. 节假日管理模块
7. 地图服务适配模块

---

## 5.4 数据库设计

### 5.4.1 commute_settings（全局设置表）
字段建议：
- id
- check_in_time
- workday_enabled
- holiday_rule_enabled
- check_in_reminder_minutes
- mild_warning_threshold
- medium_warning_threshold
- severe_warning_threshold
- auto_start_enabled
- created_at
- updated_at

### 5.4.2 route_nodes（路线节点表）
字段建议：
- id
- node_name
- node_order
- node_type
- estimated_minutes
- location_name
- latitude
- longitude
- geofence_radius
- metro_line
- is_transfer
- note
- custom_message
- requires_confirm
- is_enabled
- created_at
- updated_at

### 5.4.3 daily_commutes（每日通勤记录表）
字段建议：
- id
- commute_date
- status
- is_late
- max_warning_level
- total_minutes
- eta_minutes
- actual_arrival_time
- is_abnormal_sample
- created_at
- updated_at

### 5.4.4 daily_commute_nodes（每日节点记录表）
字段建议：
- id
- daily_commute_id
- route_node_id
- planned_time
- reminded_time
- completed_time
- completed_by
- deviation_minutes
- eta_at_remind
- created_at
- updated_at

其中 completed_by 可取值：
- manual
- auto_location
- system

### 5.4.5 holiday_calendar（节假日表）
字段建议：
- id
- holiday_date
- holiday_type
- is_workday_override
- source_year
- created_at
- updated_at

### 5.4.6 learning_stats（学习统计表）
字段建议：
- id
- route_node_id
- avg_minutes
- recent_avg_minutes
- valid_sample_count
- abnormal_sample_count
- recommended_lead_time
- updated_at

---

## 6. 接口设计建议

## 6.1 设置相关接口
- GET /api/settings
- PUT /api/settings

## 6.2 路线相关接口
- GET /api/route/nodes
- POST /api/route/nodes
- PUT /api/route/nodes/{id}
- DELETE /api/route/nodes/{id}
- PUT /api/route/nodes/sort

## 6.3 通勤记录相关接口
- GET /api/commutes
- GET /api/commutes/{id}
- POST /api/commutes/start
- POST /api/commutes/{id}/complete-node
- POST /api/commutes/{id}/abnormal

## 6.4 节假日相关接口
- GET /api/holidays?year=2026
- POST /api/holidays/update
- PUT /api/holidays/manual-override

## 6.5 学习与统计接口
- GET /api/stats/learning
- POST /api/stats/recalculate

---

## 7. 高德地图接入方案

## 7.1 使用能力
V1 中建议使用高德以下能力：
- 定位 SDK
- 路径规划 / ETA 能力
- 地理围栏辅助判断

## 7.2 使用场景
1. 获取用户当前位置。
2. 结合公司位置或下一节点位置估算剩余时间。
3. 辅助判断当前是否可能迟到。
4. 动态修正节点推进判断。
5. 在部分节点中参考公共交通时间估计地铁到达和换乘耗时。

## 7.3 说明
V1 阶段无需做复杂地图可视化，但需重点做好定位、ETA 与节点推进逻辑的结合。

---

## 8. 非功能需求

## 8.1 性能要求
- 通勤状态页打开速度应尽量控制在 1 秒内。
- 日常节点提醒延迟需尽量低于 10 秒。
- 定位轮询与 ETA 请求频率需在准确性与耗电之间平衡。

## 8.2 可用性要求
- 首次配置流程需简单明确。
- 节点编辑表单应尽量直观。
- 通勤中页面信息不应过多堆叠，避免用户晨间操作负担过重。

## 8.3 稳定性要求
- 网络波动下，基础提醒仍应可用。
- 若后端不可达，前端本地缓存的路线与提醒配置应继续工作。
- 通勤进行中若 ETA 获取失败，应回退到历史平均耗时作为兜底。

## 8.4 隐私与安全
- 用户定位数据仅用于通勤判断。
- 敏感数据需通过 HTTPS 传输。
- 数据库存储需做基础访问控制。

---

## 9. V1 开发建议

## 9.1 迭代顺序
第一阶段建议先完成：
1. 路线配置
2. 打卡时间与节假日设置
3. 今日通勤页
4. 本地节点提醒
5. 高德定位接入
6. 历史记录

第二阶段再补充：
1. ETA 联合判断
2. 异常提醒与迟到预警
3. 学习统计
4. 节假日年度更新
5. 前后端完整联调

## 9.2 风险点
- Android 后台保活与定时能力受系统限制，需重点验证。
- 精确定位权限与电池优化设置会影响提醒稳定性。
- 高德 ETA 结果与真实地铁通勤并不总是完全一致，需引入历史样本修正。
- 节假日数据更新需考虑稳定来源。

## 9.3 推荐实现策略
V1 不追求复杂算法，优先采用“规则引擎 + 历史均值学习”的模式。先确保提醒链路跑通，再逐步增加智能化程度。

---

## 10. 验收标准

当 V1 满足以下条件时，可视为达到可用状态：

1. 用户可以设置打卡时间与路线节点。
2. 系统可以在工作日自动启动当日通勤流程。
3. 每个节点可以触发一次提醒通知。
4. 用户可以点击已完成推进节点。
5. 系统可以根据定位自动推进阶段。
6. 系统可以结合 ETA 与时间判断迟到风险并给出分级预警。
7. 历史记录可查看每日节点数据。
8. 用户可将异常通勤标记为异常样本。
9. 节假日数据可内置并支持年度更新。
10. 前后端联通后，配置、记录与学习统计可正常读写。

---

## 11. 后续可扩展方向
- 下班通勤模式
- 多路线切换
- 地图可视化轨迹
- 更智能的出门时间推荐
- 小组件与桌面快捷状态
- 手表提醒联动
- 语音播报
- 更细的个性化统计图表

---

## 12. 结论
本项目适合以个人工具型应用的方式推进，V1 最关键的不是把功能堆得很满，而是把“自动启动、节点提醒、定位推进、迟到预警、历史学习”这条主链路做稳定。只要这条链路稳定可用，后续无论是继续扩展界面、加入地图可视化还是增强智能判断，都会比较顺。

---

## 13. 页面原型与页面结构说明文档

本章节用于描述 V1 各页面的结构、信息层级、交互逻辑与推荐组件布局，便于后续进行 Android 原生页面设计与开发拆分。

## 13.1 信息架构

V1 建议采用底部导航 + 二级详情页的结构。

一级页面建议为：
1. 今日通勤
2. 路线配置
3. 历史记录
4. 设置

二级页面建议为：
- 节点编辑页
- 通勤记录详情页
- 节假日规则页
- 打卡与提醒设置页
- 权限引导页

推荐导航关系如下：
- 今日通勤页：作为默认首页
- 路线配置页：进入节点列表、节点编辑
- 历史记录页：进入通勤记录详情
- 设置页：进入打卡设置、节假日设置、权限设置

---

## 13.2 页面原型说明

## 13.2.1 启动页 / 权限引导页

### 页面目标
引导用户首次完成必要权限与初始化配置，确保提醒、定位与自动启动能力可用。

### 页面结构
1. 顶部区域
   - App 名称
   - 简短说明文案

2. 权限状态卡片区
   - 通知权限
   - 精确定位权限
   - 后台定位权限
   - 电池优化白名单
   - 开机自启动建议

3. 底部操作区
   - 一键去设置
   - 稍后处理
   - 完成初始化

### 交互说明
- 每张权限卡片需展示当前状态：未开启 / 已开启。
- 点击卡片可跳转系统对应设置页。
- 若关键权限未开启，首页需保留提醒入口。

---

## 13.2.2 今日通勤页

### 页面目标
作为 App 核心主页面，提供当天通勤的实时状态与主要操作。

### 页面结构建议

#### 顶部状态区
- 今日日期
- 当前通勤状态：未开始 / 通勤中 / 已完成 / 异常
- 当前预警等级标签

#### 打卡信息区
- 打卡时间
- 距离打卡剩余时间
- 当前 ETA
- 预计是否准时到达

#### 当前阶段卡片
- 当前阶段名称
- 当前阶段说明
- 当前阶段备注
- 当前阶段预计耗时
- 当前阶段完成按钮

#### 下一阶段预览卡片
- 下一阶段名称
- 预计触发时间
- 线路信息 / 换乘说明

#### 通勤进度时间线
按时间线形式展示所有节点：
- 已完成节点
- 当前节点
- 未开始节点

每个节点展示：
- 节点名称
- 计划时间
- 实际时间（若已有）
- 状态标记

#### 底部快捷区
- 已完成按钮
- 查看路线详情
- 查看今日记录详情

### 交互说明
- 点击“已完成”后，记录当前节点完成时间并尝试推进下一阶段。
- 若系统检测到当前位置已满足下阶段条件，可自动刷新当前阶段。
- 当发生预警时，页面顶部状态区需以更明显的样式展示风险信息。

### 页面状态说明
1. 未开始：显示今日预计启动时间与基础信息
2. 通勤中：显示当前阶段、进度和倒计时
3. 已完成：显示今日完成总结
4. 异常：显示异常原因与建议处理

---

## 13.2.3 路线配置页

### 页面目标
管理整条固定通勤路线与所有节点。

### 页面结构建议

#### 顶部说明区
- 路线名称（默认可为“上班路线”）
- 总预计耗时
- 节点数量

#### 节点列表区
使用可排序列表展示节点，每个节点卡片包含：
- 节点名称
- 节点顺序
- 地点名称
- 预计耗时
- 线路信息
- 节点备注摘要

#### 页面底部操作区
- 新增节点按钮
- 恢复默认模板按钮

### 交互说明
- 节点支持拖拽排序。
- 点击节点进入节点编辑页。
- 长按节点可唤起删除确认。
- 新增节点时可基于模板快速创建。

---

## 13.2.4 节点编辑页

### 页面目标
编辑某个节点的详细配置。

### 页面结构建议

#### 基础信息区
- 节点名称输入框
- 节点类型选择
- 顺序编号展示

#### 时间配置区
- 预计耗时输入
- 是否参与自动倒推
- 是否需要用户确认

#### 地点配置区
- 地点名称
- 地图选点入口
- 经纬度展示
- 围栏半径设置

#### 通勤信息区
- 地铁线路输入
- 是否换乘开关
- 换乘说明

#### 提醒配置区
- 提醒文案输入框
- 备注输入框

#### 底部操作区
- 保存
- 删除
- 取消

### 交互说明
- 地点建议支持地图选点 + 手输地址两种方式。
- 围栏半径建议提供预设值：100m / 200m / 300m / 自定义。
- 删除操作需二次确认。

---

## 13.2.5 历史记录页

### 页面目标
查看过往每日通勤记录与迟到情况。

### 页面结构建议

#### 顶部筛选区
- 日期范围选择
- 是否迟到筛选
- 是否异常样本筛选

#### 记录列表区
每条记录展示：
- 日期
- 是否迟到
- 总耗时
- 最高预警等级
- 异常样本标记
- 到达时间

### 交互说明
- 点击某条记录进入详情页。
- 长按记录可快速标记/取消异常样本。

---

## 13.2.6 通勤记录详情页

### 页面目标
查看某一天的完整通勤过程与偏差情况。

### 页面结构建议

#### 顶部总结区
- 日期
- 是否迟到
- 总耗时
- 最高预警等级
- 是否异常样本

#### ETA 对比区
- 启动时 ETA
- 实际通勤时长
- 偏差时长

#### 节点时间线区
每个节点展示：
- 节点名称
- 计划提醒时间
- 实际提醒时间
- 实际完成时间
- 完成方式（手动 / 自动）
- 偏差分钟数

#### 底部操作区
- 标记为异常样本
- 取消异常样本

### 交互说明
- 若当天未完整通勤，也要能展示已发生的节点数据。
- 偏差较大的节点可高亮展示。

---

## 13.2.7 设置页

### 页面目标
集中放置系统级配置与入口。

### 页面结构建议
- 打卡与提醒设置入口
- 节假日规则入口
- 权限与系统设置入口
- 数据同步 / 刷新入口
- 关于页面入口

---

## 13.2.8 打卡与提醒设置页

### 页面目标
管理全局提醒规则与打卡规则。

### 页面结构建议
- 打卡时间
- 距离打卡提醒提前量
- 轻度/中度/重度预警阈值
- 自动启动开关
- 工作日提醒开关
- 异常样本默认处理说明

---

## 13.2.9 节假日规则页

### 页面目标
管理法定节假日和调休工作日的自动提醒规则。

### 页面结构建议
- 当前年份展示
- 节假日列表
- 调休工作日列表
- 手动刷新按钮
- 某日手动覆盖开关

### 交互说明
- 节假日和调休日需分别展示状态。
- 某天手动覆盖后，应优先于系统内置规则。

---

## 13.3 页面跳转关系说明

推荐跳转关系如下：
- 启动页 → 今日通勤页
- 今日通勤页 → 路线配置页 / 历史记录详情页 / 设置页
- 路线配置页 → 节点编辑页
- 历史记录页 → 通勤记录详情页
- 设置页 → 打卡与提醒设置页 / 节假日规则页 / 权限引导页

---

## 13.4 页面组件建议

为保证 Android 原生开发效率，页面建议以如下组件为主：
- 顶部 AppBar
- 状态卡片 Card
- 节点列表 LazyColumn / RecyclerView
- 时间线组件
- Switch 开关
- 日期时间选择器
- 地点选择弹窗
- 底部确认按钮

---

## 13.5 设计原则

1. 首页优先展示当前最重要的信息，不堆过多设置项。
2. 配置页优先保证可编辑性与清晰度。
3. 历史记录优先突出是否迟到、偏差与异常样本。
4. 通知交互必须足够轻量，避免早晨操作负担。
5. V1 不强依赖地图视觉呈现，重点放在状态和流程的清晰表达。

---

## 14. 后端接口文档与数据库字段详细设计

本章节用于补充 Flask 后端的接口拆分、请求响应结构建议，以及 PostgreSQL 数据库的字段级详细设计。

## 14.1 接口设计原则

1. 接口采用 RESTful 风格。
2. 响应格式统一为 JSON。
3. 时间字段统一使用 ISO 8601 格式。
4. 状态类字段尽量使用明确枚举值。
5. V1 默认为单用户模式，但接口结构应预留未来扩展空间。

统一响应建议：

成功响应：
- code
- message
- data

失败响应：
- code
- message
- error

示例：
```json
{
  "code": 0,
  "message": "ok",
  "data": {}
}
```

---

## 14.2 接口模块划分

后端接口建议划分为以下模块：
1. 设置模块
2. 路线节点模块
3. 当日通勤模块
4. 历史记录模块
5. 节假日模块
6. 学习统计模块
7. 系统辅助模块

---

## 14.3 设置模块接口

## 14.3.1 获取全局设置
**GET /api/settings**

### 返回字段建议
- check_in_time
- auto_start_enabled
- workday_enabled
- holiday_rule_enabled
- reminder_lead_minutes
- mild_warning_threshold
- medium_warning_threshold
- severe_warning_threshold
- holiday_year
- updated_at

### 返回示例
```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "check_in_time": "09:00:00",
    "auto_start_enabled": true,
    "workday_enabled": true,
    "holiday_rule_enabled": true,
    "reminder_lead_minutes": 15,
    "mild_warning_threshold": 15,
    "medium_warning_threshold": 8,
    "severe_warning_threshold": 3,
    "holiday_year": 2026,
    "updated_at": "2026-04-17T09:00:00+08:00"
  }
}
```

## 14.3.2 更新全局设置
**PUT /api/settings**

### 请求体建议
```json
{
  "check_in_time": "09:00:00",
  "auto_start_enabled": true,
  "workday_enabled": true,
  "holiday_rule_enabled": true,
  "reminder_lead_minutes": 20,
  "mild_warning_threshold": 15,
  "medium_warning_threshold": 8,
  "severe_warning_threshold": 3
}
```

### 校验规则
- reminder_lead_minutes > 0
- mild_warning_threshold >= medium_warning_threshold >= severe_warning_threshold
- check_in_time 必填

---

## 14.4 路线节点模块接口

## 14.4.1 获取节点列表
**GET /api/route/nodes**

### 查询参数
- enabled（可选）

### 返回字段建议
节点列表按 node_order 升序返回。

每项字段包含：
- id
- node_name
- node_type
- node_order
- estimated_minutes
- location_name
- latitude
- longitude
- geofence_radius
- metro_line
- is_transfer
- note
- custom_message
- requires_confirm
- is_enabled
- created_at
- updated_at

## 14.4.2 新增节点
**POST /api/route/nodes**

### 请求体建议
```json
{
  "node_name": "准备上3号线",
  "node_type": "metro_board",
  "node_order": 3,
  "estimated_minutes": 8,
  "location_name": "XX地铁站",
  "latitude": 23.123,
  "longitude": 113.321,
  "geofence_radius": 200,
  "metro_line": "3号线",
  "is_transfer": false,
  "note": "从A口进站",
  "custom_message": "准备上3号线啦",
  "requires_confirm": true,
  "is_enabled": true
}
```

## 14.4.3 更新节点
**PUT /api/route/nodes/{id}**

### 说明
允许更新除 id、created_at 之外的大多数字段。

## 14.4.4 删除节点
**DELETE /api/route/nodes/{id}**

### 说明
V1 可采用逻辑删除或物理删除，推荐逻辑删除，字段为 is_enabled 或 deleted_at。

## 14.4.5 节点排序
**PUT /api/route/nodes/sort**

### 请求体建议
```json
{
  "node_orders": [
    {"id": 1, "node_order": 1},
    {"id": 3, "node_order": 2},
    {"id": 2, "node_order": 3}
  ]
}
```

---

## 14.5 当日通勤模块接口

## 14.5.1 获取今日通勤状态
**GET /api/commutes/today**

### 返回字段建议
- commute_id
- commute_date
- status
- current_node
- next_node
- check_in_time
- remaining_minutes
- current_eta_minutes
- warning_level
- started_at
- finished_at
- nodes

其中 nodes 为当日节点进度列表。

## 14.5.2 启动今日通勤
**POST /api/commutes/start**

### 说明
由前端或调度器触发，用于生成当日通勤记录和节点快照。

### 请求体建议
```json
{
  "commute_date": "2026-04-17",
  "start_source": "system_auto"
}
```

## 14.5.3 完成节点
**POST /api/commutes/{id}/complete-node**

### 请求体建议
```json
{
  "route_node_id": 3,
  "completed_at": "2026-04-17T08:21:00+08:00",
  "completed_by": "manual",
  "latitude": 23.123,
  "longitude": 113.321
}
```

### 逻辑说明
- 更新 daily_commute_nodes.completed_time
- 更新 completed_by
- 计算 deviation_minutes
- 视情况推进当前阶段

## 14.5.4 自动推进节点
**POST /api/commutes/{id}/auto-progress**

### 请求体建议
```json
{
  "route_node_id": 4,
  "completed_at": "2026-04-17T08:35:00+08:00",
  "completed_by": "auto_location",
  "latitude": 23.12,
  "longitude": 113.32
}
```

### 说明
由定位判断触发，接口可与 complete-node 共用，也可单独保留便于日志区分。

## 14.5.5 获取进度评估结果
**POST /api/commutes/{id}/evaluate**

### 请求体建议
```json
{
  "current_time": "2026-04-17T08:40:00+08:00",
  "latitude": 23.12,
  "longitude": 113.32,
  "current_eta_minutes": 22
}
```

### 返回字段建议
- suggested_status
- warning_level
- should_trigger_alert
- current_node_id
- next_node_id
- reason

### 说明
用于前端实时轮询或关键节点判断，决定是否触发异常提醒或预警。

---

## 14.6 历史记录模块接口

## 14.6.1 获取通勤历史列表
**GET /api/commutes**

### 查询参数建议
- start_date
- end_date
- is_late
- is_abnormal_sample
- page
- page_size

### 返回字段建议
- total
- list

list 中每项包含：
- id
- commute_date
- status
- is_late
- total_minutes
- max_warning_level
- actual_arrival_time
- is_abnormal_sample

## 14.6.2 获取通勤详情
**GET /api/commutes/{id}**

### 返回字段建议
- 基础信息
- ETA 对比信息
- 节点时间线
- 异常样本状态

## 14.6.3 标记异常样本
**POST /api/commutes/{id}/abnormal**

### 请求体建议
```json
{
  "is_abnormal_sample": true,
  "reason": "今天临时买早餐，路线耗时异常"
}
```

---

## 14.7 节假日模块接口

## 14.7.1 获取节假日数据
**GET /api/holidays?year=2026**

### 返回字段建议
- year
- holidays
- workday_overrides
- updated_at

其中：
- holidays：放假日期列表
- workday_overrides：调休上班日期列表

## 14.7.2 更新年度节假日数据
**POST /api/holidays/update**

### 请求体建议
```json
{
  "year": 2026,
  "source": "manual_refresh"
}
```

### 说明
该接口由后台任务或管理入口触发，用于导入新年度中国法定节假日与调休数据。

## 14.7.3 手动覆盖某日规则
**PUT /api/holidays/manual-override**

### 请求体建议
```json
{
  "target_date": "2026-04-26",
  "is_enabled": true,
  "reason": "用户手动要求今天启用提醒"
}
```

---

## 14.8 学习统计模块接口

## 14.8.1 获取学习统计
**GET /api/stats/learning**

### 返回字段建议
- total_valid_samples
- total_abnormal_samples
- avg_total_minutes
- node_stats

其中 node_stats 每项包含：
- route_node_id
- node_name
- avg_minutes
- recent_avg_minutes
- valid_sample_count
- abnormal_sample_count
- recommended_lead_time

## 14.8.2 重新计算学习结果
**POST /api/stats/recalculate**

### 说明
在用户修改异常样本后，可手动或自动触发重算。

---

## 14.9 数据库字段详细设计

以下字段设计基于 PostgreSQL，类型名称以 PostgreSQL 常用类型为准。

## 14.9.1 commute_settings

| 字段名 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGSERIAL | PK | 主键 |
| check_in_time | TIME | NOT NULL | 打卡时间 |
| auto_start_enabled | BOOLEAN | NOT NULL DEFAULT TRUE | 是否自动启动 |
| workday_enabled | BOOLEAN | NOT NULL DEFAULT TRUE | 是否工作日启用 |
| holiday_rule_enabled | BOOLEAN | NOT NULL DEFAULT TRUE | 是否启用节假日规则 |
| reminder_lead_minutes | INTEGER | NOT NULL DEFAULT 15 | 距离打卡提醒提前量 |
| mild_warning_threshold | INTEGER | NOT NULL DEFAULT 15 | 轻度预警阈值 |
| medium_warning_threshold | INTEGER | NOT NULL DEFAULT 8 | 中度预警阈值 |
| severe_warning_threshold | INTEGER | NOT NULL DEFAULT 3 | 重度预警阈值 |
| holiday_year | INTEGER | NULL | 当前节假日数据年份 |
| created_at | TIMESTAMPTZ | NOT NULL | 创建时间 |
| updated_at | TIMESTAMPTZ | NOT NULL | 更新时间 |

建议约束：
- CHECK(reminder_lead_minutes > 0)
- CHECK(mild_warning_threshold >= medium_warning_threshold)
- CHECK(medium_warning_threshold >= severe_warning_threshold)

---

## 14.9.2 route_nodes

| 字段名 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGSERIAL | PK | 主键 |
| node_name | VARCHAR(100) | NOT NULL | 节点名称 |
| node_type | VARCHAR(50) | NOT NULL | 节点类型 |
| node_order | INTEGER | NOT NULL | 顺序 |
| estimated_minutes | INTEGER | NOT NULL DEFAULT 0 | 预计耗时 |
| location_name | VARCHAR(200) | NULL | 地点名称 |
| latitude | NUMERIC(10,7) | NULL | 纬度 |
| longitude | NUMERIC(10,7) | NULL | 经度 |
| geofence_radius | INTEGER | NULL | 围栏半径，单位米 |
| metro_line | VARCHAR(50) | NULL | 地铁线路信息 |
| is_transfer | BOOLEAN | NOT NULL DEFAULT FALSE | 是否换乘 |
| note | TEXT | NULL | 节点备注 |
| custom_message | TEXT | NULL | 自定义提醒文案 |
| requires_confirm | BOOLEAN | NOT NULL DEFAULT TRUE | 是否需要确认 |
| is_enabled | BOOLEAN | NOT NULL DEFAULT TRUE | 是否启用 |
| created_at | TIMESTAMPTZ | NOT NULL | 创建时间 |
| updated_at | TIMESTAMPTZ | NOT NULL | 更新时间 |

建议约束：
- UNIQUE(node_order) WHERE is_enabled = TRUE
- CHECK(estimated_minutes >= 0)
- CHECK(geofence_radius IS NULL OR geofence_radius > 0)

建议 node_type 枚举候选值：
- prepare_leave
- arrive_station
- metro_board
- transfer
- metro_alight
- go_company
- before_check_in
- custom

---

## 14.9.3 daily_commutes

| 字段名 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGSERIAL | PK | 主键 |
| commute_date | DATE | NOT NULL UNIQUE | 通勤日期 |
| status | VARCHAR(30) | NOT NULL | 通勤状态 |
| is_late | BOOLEAN | NOT NULL DEFAULT FALSE | 是否迟到 |
| max_warning_level | VARCHAR(20) | NULL | 最高预警级别 |
| total_minutes | INTEGER | NULL | 总耗时 |
| eta_minutes | INTEGER | NULL | 启动或关键时刻 ETA |
| started_at | TIMESTAMPTZ | NULL | 启动时间 |
| actual_arrival_time | TIMESTAMPTZ | NULL | 实际到达时间 |
| finished_at | TIMESTAMPTZ | NULL | 结束时间 |
| is_abnormal_sample | BOOLEAN | NOT NULL DEFAULT FALSE | 是否异常样本 |
| abnormal_reason | TEXT | NULL | 异常原因 |
| created_at | TIMESTAMPTZ | NOT NULL | 创建时间 |
| updated_at | TIMESTAMPTZ | NOT NULL | 更新时间 |

建议 status 值：
- pending
- active
- completed
- abnormal
- cancelled

建议 max_warning_level 值：
- none
- mild
- medium
- severe

---

## 14.9.4 daily_commute_nodes

| 字段名 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGSERIAL | PK | 主键 |
| daily_commute_id | BIGINT | FK | 所属通勤记录 |
| route_node_id | BIGINT | FK | 对应路线节点 |
| node_name_snapshot | VARCHAR(100) | NOT NULL | 节点名称快照 |
| node_order_snapshot | INTEGER | NOT NULL | 节点顺序快照 |
| planned_time | TIMESTAMPTZ | NULL | 计划时间 |
| reminded_time | TIMESTAMPTZ | NULL | 实际提醒时间 |
| completed_time | TIMESTAMPTZ | NULL | 实际完成时间 |
| completed_by | VARCHAR(20) | NULL | 完成方式 |
| eta_at_remind | INTEGER | NULL | 提醒时 ETA |
| deviation_minutes | INTEGER | NULL | 偏差分钟 |
| latitude_snapshot | NUMERIC(10,7) | NULL | 节点纬度快照 |
| longitude_snapshot | NUMERIC(10,7) | NULL | 节点经度快照 |
| geofence_radius_snapshot | INTEGER | NULL | 围栏快照 |
| created_at | TIMESTAMPTZ | NOT NULL | 创建时间 |
| updated_at | TIMESTAMPTZ | NOT NULL | 更新时间 |

建议 completed_by 值：
- manual
- auto_location
- system

说明：
为避免路线节点后续修改影响历史数据，建议在 daily_commute_nodes 中保存必要快照字段。

---

## 14.9.5 holiday_calendar

| 字段名 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGSERIAL | PK | 主键 |
| holiday_date | DATE | NOT NULL | 日期 |
| holiday_type | VARCHAR(30) | NOT NULL | 节假日类型 |
| is_workday_override | BOOLEAN | NOT NULL DEFAULT FALSE | 是否调休工作日 |
| is_manual_override | BOOLEAN | NOT NULL DEFAULT FALSE | 是否手动覆盖 |
| is_enabled | BOOLEAN | NOT NULL DEFAULT TRUE | 当日是否启用提醒 |
| source_year | INTEGER | NOT NULL | 所属年份 |
| note | TEXT | NULL | 备注 |
| created_at | TIMESTAMPTZ | NOT NULL | 创建时间 |
| updated_at | TIMESTAMPTZ | NOT NULL | 更新时间 |

建议约束：
- UNIQUE(holiday_date)

建议 holiday_type 值：
- legal_holiday
- adjusted_workday
- manual_override

---

## 14.9.6 learning_stats

| 字段名 | 类型 | 约束 | 说明 |
|---|---|---|---|
| id | BIGSERIAL | PK | 主键 |
| route_node_id | BIGINT | FK UNIQUE | 路线节点 |
| avg_minutes | NUMERIC(6,2) | NULL | 平均耗时 |
| recent_avg_minutes | NUMERIC(6,2) | NULL | 最近样本平均耗时 |
| valid_sample_count | INTEGER | NOT NULL DEFAULT 0 | 有效样本数 |
| abnormal_sample_count | INTEGER | NOT NULL DEFAULT 0 | 异常样本数 |
| recommended_lead_time | INTEGER | NULL | 推荐提前量 |
| updated_at | TIMESTAMPTZ | NOT NULL | 更新时间 |

建议约束：
- CHECK(valid_sample_count >= 0)
- CHECK(abnormal_sample_count >= 0)

---

## 14.10 推荐索引设计

建议建立以下索引：

1. route_nodes(node_order)
2. daily_commutes(commute_date)
3. daily_commutes(status)
4. daily_commutes(is_abnormal_sample)
5. daily_commute_nodes(daily_commute_id)
6. daily_commute_nodes(route_node_id)
7. holiday_calendar(holiday_date)
8. holiday_calendar(source_year)

---

## 14.11 后端开发顺序建议

推荐开发顺序：
1. commute_settings
2. route_nodes
3. daily_commutes + daily_commute_nodes
4. holiday_calendar
5. learning_stats
6. 通勤评估接口
7. 节假日更新接口
8. 学习重算接口

这样可以先把基础配置、路线和记录链路跑通，再逐步补智能判断与学习逻辑。

---

## 14.12 实现建议

1. 路线节点与每日节点快照应分开存储，避免历史数据被覆盖。
2. 节假日数据建议通过独立模块管理，支持年度全量更新。
3. 通勤评估接口建议保持幂等，便于前端轮询调用。
4. 学习统计优先采用定时重算或事件触发重算，不必一开始做过度复杂的实时统计。
5. 对于单用户场景，V1 可不引入认证，但接口结构仍应便于未来扩展 user_id 字段。

---

## 14.13 本阶段产出总结

截至当前，文档已经包含：
- V1 产品需求文档
- 页面原型与页面结构说明
- 前后端分离技术方案
- Flask 接口设计建议
- PostgreSQL 数据库详细字段设计

这些内容已经足以继续往下拆分为：
- Android 前端页面开发任务
- Flask 后端模块开发任务
- 数据库建表脚本设计
- API 联调清单
- 原型设计稿编写

后续可继续补充的内容包括：
1. Android 前端目录结构与模块划分
2. Flask 后端项目目录结构
3. PostgreSQL 建表 SQL
4. OpenAPI/Swagger 规范文档
5. 开发排期文档

---

## 15. Android 前端目录结构与页面开发任务拆分

本章节用于给 Android 原生前端提供一个可直接落地的工程目录建议，以及基于页面和功能的开发任务拆分。

## 15.1 前端技术前提

建议技术栈如下：
- Kotlin
- Jetpack Compose
- MVVM
- Hilt
- Retrofit + OkHttp
- Room / DataStore
- Coroutines + Flow
- WorkManager
- Foreground Service
- 高德地图 Android SDK

说明：
V1 适合优先采用单模块 App 架构，但代码层面要按 feature 和 core 分层，方便后续扩展。

---

## 15.2 推荐目录结构

```text
app/
├── src/main/java/com/example/commuteapp/
│   ├── App.kt
│   ├── MainActivity.kt
│   ├── navigation/
│   │   ├── AppNavGraph.kt
│   │   ├── Destinations.kt
│   │   └── NavActions.kt
│   ├── core/
│   │   ├── common/
│   │   │   ├── Constants.kt
│   │   │   ├── Result.kt
│   │   │   └── Extensions.kt
│   │   ├── ui/
│   │   │   ├── theme/
│   │   │   ├── components/
│   │   │   └── state/
│   │   ├── network/
│   │   │   ├── ApiService.kt
│   │   │   ├── ApiClient.kt
│   │   │   ├── interceptors/
│   │   │   └── dto/
│   │   ├── database/
│   │   │   ├── AppDatabase.kt
│   │   │   ├── dao/
│   │   │   ├── entity/
│   │   │   └── converters/
│   │   ├── datastore/
│   │   │   ├── PreferenceStore.kt
│   │   │   └── PreferenceKeys.kt
│   │   ├── location/
│   │   │   ├── LocationTracker.kt
│   │   │   ├── GeofenceEvaluator.kt
│   │   │   └── AmapManager.kt
│   │   ├── notification/
│   │   │   ├── NotificationHelper.kt
│   │   │   ├── NotificationActionReceiver.kt
│   │   │   └── ChannelManager.kt
│   │   ├── worker/
│   │   │   ├── DailyStartupWorker.kt
│   │   │   ├── HolidaySyncWorker.kt
│   │   │   └── LearningSyncWorker.kt
│   │   ├── service/
│   │   │   └── CommuteForegroundService.kt
│   │   └── utils/
│   │       ├── TimeUtils.kt
│   │       ├── DateUtils.kt
│   │       └── PermissionUtils.kt
│   ├── data/
│   │   ├── repository/
│   │   │   ├── SettingsRepository.kt
│   │   │   ├── RouteRepository.kt
│   │   │   ├── CommuteRepository.kt
│   │   │   ├── HolidayRepository.kt
│   │   │   └── StatsRepository.kt
│   │   ├── mapper/
│   │   └── model/
│   ├── domain/
│   │   ├── model/
│   │   └── usecase/
│   │       ├── GetTodayCommuteUseCase.kt
│   │       ├── CompleteNodeUseCase.kt
│   │       ├── EvaluateProgressUseCase.kt
│   │       ├── SaveRouteNodeUseCase.kt
│   │       ├── SyncHolidayDataUseCase.kt
│   │       └── RecalculateLearningUseCase.kt
│   ├── feature/
│   │   ├── onboarding/
│   │   │   ├── OnboardingScreen.kt
│   │   │   ├── OnboardingViewModel.kt
│   │   │   └── components/
│   │   ├── today/
│   │   │   ├── TodayCommuteScreen.kt
│   │   │   ├── TodayCommuteViewModel.kt
│   │   │   ├── TodayUiState.kt
│   │   │   └── components/
│   │   ├── route/
│   │   │   ├── RouteConfigScreen.kt
│   │   │   ├── RouteConfigViewModel.kt
│   │   │   ├── NodeEditScreen.kt
│   │   │   ├── NodeEditViewModel.kt
│   │   │   └── components/
│   │   ├── history/
│   │   │   ├── HistoryScreen.kt
│   │   │   ├── HistoryViewModel.kt
│   │   │   ├── CommuteDetailScreen.kt
│   │   │   ├── CommuteDetailViewModel.kt
│   │   │   └── components/
│   │   ├── settings/
│   │   │   ├── SettingsScreen.kt
│   │   │   ├── SettingsViewModel.kt
│   │   │   ├── ReminderSettingsScreen.kt
│   │   │   ├── ReminderSettingsViewModel.kt
│   │   │   ├── HolidayRuleScreen.kt
│   │   │   ├── HolidayRuleViewModel.kt
│   │   │   └── components/
│   │   └── shared/
│   │       └── components/
│   └── di/
│       ├── NetworkModule.kt
│       ├── DatabaseModule.kt
│       ├── RepositoryModule.kt
│       ├── UseCaseModule.kt
│       └── SystemServiceModule.kt
└── src/main/res/
    ├── drawable/
    ├── mipmap/
    ├── values/
    └── xml/
```

---

## 15.3 分层职责说明

### 15.3.1 core 层
放置全局可复用能力，例如：
- 网络请求
- 数据库
- 通知
- 定位
- Worker
- 前台服务
- 通用工具类

### 15.3.2 data 层
负责：
- Repository 实现
- 本地与远程数据源整合
- DTO 与 domain model 的映射

### 15.3.3 domain 层
负责：
- 业务实体
- 用例封装
- 页面无关的业务逻辑编排

### 15.3.4 feature 层
按业务页面拆分：
- onboarding
- today
- route
- history
- settings

这种拆法有利于边开发边测试，不会把所有 UI 和逻辑堆在一起。

---

## 15.4 页面开发任务拆分

以下拆分方式适合用于开发排期或任务看板。

## 15.4.1 第一阶段：工程初始化与基础能力

### 任务 1：初始化 Android 工程
内容：
- 创建 Compose 工程
- 集成 Hilt
- 集成 Retrofit
- 集成 Room
- 集成 DataStore
- 集成 Navigation

交付物：
- 可运行空壳工程
- 基础依赖已接入

### 任务 2：主题与通用组件搭建
内容：
- 定义颜色、字体、间距
- 封装按钮、卡片、状态标签、列表项、空状态页

交付物：
- theme 包
- common components 包

### 任务 3：全局导航搭建
内容：
- 配置底部导航
- 配置一级页面与详情页跳转

交付物：
- AppNavGraph
- Destinations

---

## 15.4.2 第二阶段：权限与系统能力

### 任务 4：权限引导页开发
内容：
- 通知权限检测
- 定位权限检测
- 后台权限说明
- 电池优化引导

交付物：
- OnboardingScreen
- OnboardingViewModel

### 任务 5：通知能力开发
内容：
- 创建通知渠道
- 实现普通提醒通知
- 实现“已完成”通知动作
- 通知点击打开今日通勤页

交付物：
- NotificationHelper
- NotificationActionReceiver

### 任务 6：前台服务与 Worker 开发
内容：
- DailyStartupWorker
- CommuteForegroundService
- 节假日同步 Worker

交付物：
- 自动启动基础能力
- 通勤中服务框架

---

## 15.4.3 第三阶段：核心页面开发

### 任务 7：今日通勤页开发
内容：
- 通勤状态展示
- 当前阶段卡片
- 下一阶段预览
- 通勤进度时间线
- 已完成按钮

交付物：
- TodayCommuteScreen
- TodayCommuteViewModel

### 任务 8：路线配置页开发
内容：
- 节点列表展示
- 节点拖拽排序
- 新增节点入口
- 删除节点入口

交付物：
- RouteConfigScreen
- RouteConfigViewModel

### 任务 9：节点编辑页开发
内容：
- 编辑名称、地点、线路、围栏、预计耗时、备注、提醒文案

交付物：
- NodeEditScreen
- NodeEditViewModel

### 任务 10：设置页开发
内容：
- 打卡时间设置
- 提醒阈值设置
- 自动启动设置
- 节假日入口

交付物：
- SettingsScreen
- ReminderSettingsScreen

### 任务 11：历史记录页与详情页开发
内容：
- 历史列表
- 详情页时间线
- 异常样本标记

交付物：
- HistoryScreen
- CommuteDetailScreen

---

## 15.4.4 第四阶段：定位与智能判断

### 任务 12：定位能力接入
内容：
- 接入高德定位 SDK
- 获取当前位置
- 定位状态回传页面

交付物：
- AmapManager
- LocationTracker

### 任务 13：地理围栏与阶段推进
内容：
- 判断当前位置是否进入节点区域
- 自动推进节点

交付物：
- GeofenceEvaluator
- 自动推进逻辑

### 任务 14：ETA 评估能力接入
内容：
- 获取当前 ETA
- 将 ETA 展示到今日通勤页
- 与预警逻辑联动

交付物：
- ETA 相关调用链路

---

## 15.4.5 第五阶段：前后端联调

### 任务 15：设置与路线联调
### 任务 16：今日通勤状态联调
### 任务 17：历史记录联调
### 任务 18：节假日数据联调
### 任务 19：学习统计联调

交付物：
- 全链路接口对接完成
- 页面真实数据可运行

---

## 15.5 推荐前端开发顺序

建议按如下顺序推进：
1. 工程初始化
2. 导航与主题
3. 权限页
4. 今日通勤页静态版
5. 设置页
6. 路线配置页
7. 节点编辑页
8. 历史记录页
9. 通知功能
10. 定位功能
11. 前台服务与 Worker
12. 联调与优化

---

## 15.6 页面级验收要点

### 今日通勤页
- 状态切换正确
- 倒计时展示正确
- 已完成按钮可用
- 预警信息展示准确

### 路线配置页
- 节点可增删改查
- 节点排序生效
- 数据刷新正常

### 历史记录页
- 数据分页或列表展示正常
- 异常样本标记可用
- 详情页节点时间线清晰

---

## 16. Flask 后端目录结构与模块划分

本章节用于定义 Flask 后端项目的工程结构、模块职责与推荐开发方式。

## 16.1 后端技术前提

建议后端技术栈：
- Flask
- SQLAlchemy
- Alembic
- Marshmallow 或 Pydantic
- APScheduler
- psycopg / asyncpg（二选一，V1 优先传统同步栈更稳）

V1 不强制引入复杂微服务结构，建议采用单体模块化工程。

---

## 16.2 推荐目录结构

```text
backend/
├── app/
│   ├── __init__.py
│   ├── config.py
│   ├── extensions.py
│   ├── api/
│   │   ├── __init__.py
│   │   ├── settings.py
│   │   ├── route_nodes.py
│   │   ├── commutes.py
│   │   ├── holidays.py
│   │   ├── stats.py
│   │   └── system.py
│   ├── models/
│   │   ├── __init__.py
│   │   ├── commute_settings.py
│   │   ├── route_node.py
│   │   ├── daily_commute.py
│   │   ├── daily_commute_node.py
│   │   ├── holiday_calendar.py
│   │   └── learning_stat.py
│   ├── schemas/
│   │   ├── __init__.py
│   │   ├── settings_schema.py
│   │   ├── route_node_schema.py
│   │   ├── commute_schema.py
│   │   ├── holiday_schema.py
│   │   └── stats_schema.py
│   ├── services/
│   │   ├── __init__.py
│   │   ├── settings_service.py
│   │   ├── route_service.py
│   │   ├── commute_service.py
│   │   ├── progress_service.py
│   │   ├── holiday_service.py
│   │   ├── learning_service.py
│   │   └── amap_service.py
│   ├── repositories/
│   │   ├── __init__.py
│   │   ├── settings_repository.py
│   │   ├── route_repository.py
│   │   ├── commute_repository.py
│   │   ├── holiday_repository.py
│   │   └── stats_repository.py
│   ├── tasks/
│   │   ├── __init__.py
│   │   ├── scheduler.py
│   │   ├── holiday_sync_task.py
│   │   └── learning_recalculate_task.py
│   ├── utils/
│   │   ├── response.py
│   │   ├── enums.py
│   │   ├── datetime_helper.py
│   │   └── validators.py
│   └── errors/
│       ├── __init__.py
│       ├── exceptions.py
│       └── handlers.py
├── migrations/
├── scripts/
│   ├── init_db.py
│   ├── seed_holidays.py
│   └── seed_default_route.py
├── tests/
│   ├── api/
│   ├── services/
│   └── repositories/
├── run.py
├── requirements.txt
└── .env.example
```

---

## 16.3 分层职责说明

## 16.3.1 api 层
负责：
- 路由注册
- 参数接收
- 调用 service
- 输出统一响应

不建议在 api 层写复杂业务逻辑。

## 16.3.2 models 层
负责：
- SQLAlchemy 模型定义
- 表结构与关系映射

## 16.3.3 schemas 层
负责：
- 请求体校验
- 响应结构序列化

## 16.3.4 services 层
负责：
- 核心业务逻辑
- 跨模块流程编排
- 通勤评估、学习计算、节假日规则判断等

## 16.3.5 repositories 层
负责：
- 对数据库的直接查询和写入
- 避免 service 层直接写原始 SQL 或复杂 ORM 查询

## 16.3.6 tasks 层
负责：
- 定时任务
- 年度节假日同步
- 学习结果重算

---

## 16.4 模块划分说明

## 16.4.1 settings 模块
职责：
- 读取和更新全局设置
- 校验预警阈值
- 管理打卡时间与自动启动开关

核心文件：
- api/settings.py
- services/settings_service.py
- repositories/settings_repository.py

## 16.4.2 route 模块
职责：
- 节点增删改查
- 节点排序
- 恢复默认路线模板
- 获取有效节点列表

核心文件：
- api/route_nodes.py
- services/route_service.py
- repositories/route_repository.py

## 16.4.3 commute 模块
职责：
- 启动当日通勤
- 获取今日通勤状态
- 完成节点
- 自动推进节点
- 获取历史记录与详情
- 标记异常样本

核心文件：
- api/commutes.py
- services/commute_service.py
- services/progress_service.py
- repositories/commute_repository.py

## 16.4.4 holiday 模块
职责：
- 提供法定节假日数据
- 管理调休工作日
- 手动覆盖某日规则
- 更新年度数据

核心文件：
- api/holidays.py
- services/holiday_service.py
- repositories/holiday_repository.py
- tasks/holiday_sync_task.py

## 16.4.5 stats / learning 模块
职责：
- 统计有效样本与异常样本
- 计算各节点平均耗时
- 输出推荐提前量
- 标记异常样本后重算学习结果

核心文件：
- api/stats.py
- services/learning_service.py
- repositories/stats_repository.py
- tasks/learning_recalculate_task.py

## 16.4.6 amap 模块
职责：
- 对高德接口做统一封装
- 获取 ETA
- 解析路径规划结果
- 为 progress_service 提供地理能力支持

核心文件：
- services/amap_service.py

---

## 16.5 推荐初始化流程

推荐在 app/__init__.py 中完成：
- 创建 Flask app
- 加载配置
- 初始化 db、migrate、scheduler
- 注册蓝图
- 注册全局错误处理

推荐蓝图拆分：
- /api/settings
- /api/route/nodes
- /api/commutes
- /api/holidays
- /api/stats

---

## 16.6 推荐开发顺序

1. config + extensions
2. models
3. migrations
4. settings 模块
5. route 模块
6. commute 模块
7. holiday 模块
8. learning 模块
9. tasks
10. tests

---

## 16.7 后端任务拆分

### 第一阶段：基础框架
- 初始化 Flask 工程
- 配置 PostgreSQL
- 配置 Alembic
- 搭建统一响应与异常处理

### 第二阶段：基础业务模块
- 完成 settings 接口
- 完成 route_nodes 接口
- 完成 holiday 接口

### 第三阶段：通勤主链路
- 创建 daily_commutes
- 创建 daily_commute_nodes
- 完成今日通勤状态接口
- 完成节点完成与自动推进接口

### 第四阶段：学习与统计
- 完成历史列表与详情
- 完成异常样本标记
- 完成学习重算逻辑

### 第五阶段：系统增强
- 定时同步节假日
- 统一日志
- 接口测试
- 联调

---

## 16.8 后端验收要点

- 所有主接口均返回统一 JSON 结构
- 设置、路线、通勤、节假日、学习统计均可正常读写
- 历史记录快照不受路线后续修改影响
- 异常样本重算后统计结果正确更新

---

## 17. PostgreSQL 建表 SQL 与初始数据脚本

本章节给出可作为 V1 起步版本的 PostgreSQL 建表脚本与初始化数据示例。字段设计与前文保持一致，可根据实际工程再做迁移调整。

## 17.1 建表 SQL

```sql
CREATE TABLE IF NOT EXISTS commute_settings (
    id BIGSERIAL PRIMARY KEY,
    check_in_time TIME NOT NULL,
    auto_start_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    workday_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    holiday_rule_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    reminder_lead_minutes INTEGER NOT NULL DEFAULT 15 CHECK (reminder_lead_minutes > 0),
    mild_warning_threshold INTEGER NOT NULL DEFAULT 15,
    medium_warning_threshold INTEGER NOT NULL DEFAULT 8,
    severe_warning_threshold INTEGER NOT NULL DEFAULT 3,
    holiday_year INTEGER,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CHECK (mild_warning_threshold >= medium_warning_threshold),
    CHECK (medium_warning_threshold >= severe_warning_threshold)
);

CREATE TABLE IF NOT EXISTS route_nodes (
    id BIGSERIAL PRIMARY KEY,
    node_name VARCHAR(100) NOT NULL,
    node_type VARCHAR(50) NOT NULL,
    node_order INTEGER NOT NULL,
    estimated_minutes INTEGER NOT NULL DEFAULT 0 CHECK (estimated_minutes >= 0),
    location_name VARCHAR(200),
    latitude NUMERIC(10,7),
    longitude NUMERIC(10,7),
    geofence_radius INTEGER CHECK (geofence_radius IS NULL OR geofence_radius > 0),
    metro_line VARCHAR(50),
    is_transfer BOOLEAN NOT NULL DEFAULT FALSE,
    note TEXT,
    custom_message TEXT,
    requires_confirm BOOLEAN NOT NULL DEFAULT TRUE,
    is_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX IF NOT EXISTS idx_route_nodes_order_enabled
ON route_nodes(node_order)
WHERE is_enabled = TRUE;

CREATE TABLE IF NOT EXISTS daily_commutes (
    id BIGSERIAL PRIMARY KEY,
    commute_date DATE NOT NULL UNIQUE,
    status VARCHAR(30) NOT NULL,
    is_late BOOLEAN NOT NULL DEFAULT FALSE,
    max_warning_level VARCHAR(20) DEFAULT 'none',
    total_minutes INTEGER,
    eta_minutes INTEGER,
    started_at TIMESTAMPTZ,
    actual_arrival_time TIMESTAMPTZ,
    finished_at TIMESTAMPTZ,
    is_abnormal_sample BOOLEAN NOT NULL DEFAULT FALSE,
    abnormal_reason TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS daily_commute_nodes (
    id BIGSERIAL PRIMARY KEY,
    daily_commute_id BIGINT NOT NULL REFERENCES daily_commutes(id) ON DELETE CASCADE,
    route_node_id BIGINT REFERENCES route_nodes(id) ON DELETE SET NULL,
    node_name_snapshot VARCHAR(100) NOT NULL,
    node_type_snapshot VARCHAR(50),
    node_order_snapshot INTEGER NOT NULL,
    planned_time TIMESTAMPTZ,
    reminded_time TIMESTAMPTZ,
    completed_time TIMESTAMPTZ,
    completed_by VARCHAR(20),
    eta_at_remind INTEGER,
    deviation_minutes INTEGER,
    latitude_snapshot NUMERIC(10,7),
    longitude_snapshot NUMERIC(10,7),
    geofence_radius_snapshot INTEGER,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS holiday_calendar (
    id BIGSERIAL PRIMARY KEY,
    holiday_date DATE NOT NULL UNIQUE,
    holiday_type VARCHAR(30) NOT NULL,
    is_workday_override BOOLEAN NOT NULL DEFAULT FALSE,
    is_manual_override BOOLEAN NOT NULL DEFAULT FALSE,
    is_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    source_year INTEGER NOT NULL,
    note TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS learning_stats (
    id BIGSERIAL PRIMARY KEY,
    route_node_id BIGINT NOT NULL UNIQUE REFERENCES route_nodes(id) ON DELETE CASCADE,
    avg_minutes NUMERIC(6,2),
    recent_avg_minutes NUMERIC(6,2),
    valid_sample_count INTEGER NOT NULL DEFAULT 0 CHECK (valid_sample_count >= 0),
    abnormal_sample_count INTEGER NOT NULL DEFAULT 0 CHECK (abnormal_sample_count >= 0),
    recommended_lead_time INTEGER,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_daily_commutes_date ON daily_commutes(commute_date);
CREATE INDEX IF NOT EXISTS idx_daily_commutes_status ON daily_commutes(status);
CREATE INDEX IF NOT EXISTS idx_daily_commutes_abnormal ON daily_commutes(is_abnormal_sample);
CREATE INDEX IF NOT EXISTS idx_daily_commute_nodes_commute_id ON daily_commute_nodes(daily_commute_id);
CREATE INDEX IF NOT EXISTS idx_daily_commute_nodes_route_node_id ON daily_commute_nodes(route_node_id);
CREATE INDEX IF NOT EXISTS idx_holiday_calendar_date ON holiday_calendar(holiday_date);
CREATE INDEX IF NOT EXISTS idx_holiday_calendar_year ON holiday_calendar(source_year);
```

---

## 17.2 更新时间触发器建议

如果希望 updated_at 自动更新，可补充如下函数与触发器：

```sql
CREATE OR REPLACE FUNCTION set_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_commute_settings_updated_at
BEFORE UPDATE ON commute_settings
FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TRIGGER trg_route_nodes_updated_at
BEFORE UPDATE ON route_nodes
FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TRIGGER trg_daily_commutes_updated_at
BEFORE UPDATE ON daily_commutes
FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TRIGGER trg_daily_commute_nodes_updated_at
BEFORE UPDATE ON daily_commute_nodes
FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TRIGGER trg_holiday_calendar_updated_at
BEFORE UPDATE ON holiday_calendar
FOR EACH ROW EXECUTE FUNCTION set_updated_at();
```

---

## 17.3 初始设置数据脚本

```sql
INSERT INTO commute_settings (
    check_in_time,
    auto_start_enabled,
    workday_enabled,
    holiday_rule_enabled,
    reminder_lead_minutes,
    mild_warning_threshold,
    medium_warning_threshold,
    severe_warning_threshold,
    holiday_year
)
VALUES (
    '09:00:00',
    TRUE,
    TRUE,
    TRUE,
    15,
    15,
    8,
    3,
    2026
)
ON CONFLICT DO NOTHING;
```

---

## 17.4 默认路线模板初始化脚本

以下为默认上班路线模板示例，实际地点和经纬度可在 App 首次配置时由用户再修改。

```sql
INSERT INTO route_nodes (
    node_name, node_type, node_order, estimated_minutes,
    location_name, latitude, longitude, geofence_radius,
    metro_line, is_transfer, note, custom_message, requires_confirm, is_enabled
)
VALUES
(
    '准备出门', 'prepare_leave', 1, 5,
    '家', NULL, NULL, NULL,
    NULL, FALSE, '出门前检查随身物品', '现在准备出门啦', TRUE, TRUE
),
(
    '到达地铁站', 'arrive_station', 2, 10,
    '地铁站', NULL, NULL, 200,
    NULL, FALSE, '接近站点后自动推进', '准备到地铁站啦', TRUE, TRUE
),
(
    '准备上X号线', 'metro_board', 3, 8,
    '进站口', NULL, NULL, 200,
    'X号线', FALSE, '根据你的真实路线修改线路', '准备坐地铁啦', TRUE, TRUE
),
(
    '准备换乘X号线', 'transfer', 4, 6,
    '换乘站', NULL, NULL, 200,
    'X号线', TRUE, '如无需换乘可删除此节点', '准备换乘啦', TRUE, TRUE
),
(
    '准备下地铁', 'metro_alight', 5, 5,
    '出站口', NULL, NULL, 200,
    'X号线', FALSE, '快到站时注意下车', '准备下地铁啦', TRUE, TRUE
),
(
    '前往公司', 'go_company', 6, 10,
    '公司附近', NULL, NULL, 200,
    NULL, FALSE, '最后步行到公司', '快到公司啦', TRUE, TRUE
),
(
    '距离打卡还有X分钟', 'before_check_in', 7, 0,
    '公司', NULL, NULL, 150,
    NULL, FALSE, '提前量以全局设置为准', '距离打卡还有一段时间', TRUE, TRUE
)
ON CONFLICT DO NOTHING;
```

---

## 17.5 默认学习统计初始化脚本

若希望在首次创建默认节点后同步插入学习统计空记录，可执行：

```sql
INSERT INTO learning_stats (route_node_id, avg_minutes, recent_avg_minutes, valid_sample_count, abnormal_sample_count, recommended_lead_time)
SELECT id, NULL, NULL, 0, 0, NULL
FROM route_nodes
ON CONFLICT (route_node_id) DO NOTHING;
```

---

## 17.6 节假日初始化脚本示例

下面仅给出格式示例，真实中国法定节假日建议通过年度脚本或后端同步任务导入。

```sql
INSERT INTO holiday_calendar (
    holiday_date, holiday_type, is_workday_override, is_manual_override, is_enabled, source_year, note
)
VALUES
('2026-01-01', 'legal_holiday', FALSE, FALSE, FALSE, 2026, '元旦'),
('2026-02-17', 'legal_holiday', FALSE, FALSE, FALSE, 2026, '春节假期示例'),
('2026-02-28', 'adjusted_workday', TRUE, FALSE, TRUE, 2026, '春节调休上班示例')
ON CONFLICT (holiday_date) DO NOTHING;
```

说明：
- legal_holiday 一般可设置 is_enabled = FALSE，表示该日默认不启动上班提醒。
- adjusted_workday 可设置 is_enabled = TRUE，表示虽然是周末，但因调休仍启用提醒。

---

## 17.7 推荐初始化顺序

建议数据库初始化顺序如下：
1. 建表 SQL
2. updated_at 触发器
3. commute_settings 初始数据
4. route_nodes 默认模板
5. learning_stats 初始化
6. holiday_calendar 当年数据导入

---

## 17.8 脚本文件建议

建议在 backend/scripts/ 中拆成以下文件：
- 001_schema.sql
- 002_triggers.sql
- 003_seed_settings.sql
- 004_seed_route_nodes.sql
- 005_seed_learning_stats.sql
- 006_seed_holidays.sql

这样后续维护和排错会更清晰。

---

## 17.9 本阶段新增产出总结

截至当前，文档已经进一步补齐：
- Android 前端目录结构
- Android 页面开发任务拆分
- Flask 后端目录结构
- Flask 模块职责划分
- PostgreSQL 建表 SQL
- PostgreSQL 初始化脚本示例

这些内容已经足够继续往下细化为：
1. Android 具体页面代码模板
2. Flask 蓝图与 service 模板代码
3. SQLAlchemy 模型代码
4. Alembic 迁移脚本
5. 项目排期与任务分工文档

