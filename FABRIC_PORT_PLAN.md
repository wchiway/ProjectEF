# ProjectEF Neo — Fabric 移植状态

> 本文件是移植决策、阶段状态和待办的唯一事实来源。
> 2026-11-29：`mc26.1` 分支开始从 1.21.1 移植到 Minecraft 26.1，目前处于工程初始化阶段，尚未通过 26.1 编译或运行验收。
> 原有 Fabric 架构与行为记录继承自 2026-09-30 的 1.21.1 基线，不代表新版兼容性已验证。
> 早期调查与技术映射保存在 [2026 年 7 月移植记录](docs/migration/archive/2026-07-fabric-port-plan.md)，历史记录不再作为当前执行清单。

## 已确认决策

| 主题 | 决策 |
|---|---|
| 目标平台 | `mc26.1` 分支目标 Minecraft 26.1，Fabric 单加载器；1.21.1 维护分支不改动 |
| 映射 | 26.1 原版不再混淆，使用内置官方名称与无重映射 Loom；移除 Parchment |
| Java 与构建 | Java / JBR 25、Gradle 9.4.0；依赖版本经官方发布元数据实时核验 |
| 注册 | 通过现有注册包装层适配 Fabric，保持注册表类及调用点的接口 |
| 配置 | 保留配置格式，使用 Forge Config API Port；不将其兼容命名空间误判为待删代码 |
| 配方查看器 | 保留共用抽象层；本分支移植 JEI / REI，EMI 暂停编译与加载，保留源码 |
| 方块信息与饰品 | 移植 Jade / WTHIT；Trinkets 暂停编译与加载，保留源码与原有物品，不替换饰品体系 |
| 暂未支持的集成 | The One Probe、CraftTweaker；后者可另行评估 |
| 数据生成与测试 | 保留源码，单独安排迁移；生成资源继续随主 JAR 发布 |

依赖版本以 [gradle.properties](gradle.properties) 为准，不在状态文档中维护第二份版本表。升级依赖或修改第三方 API 调用前仍需查证对应版本文档。

## 阶段状态

以下“已接入”描述当前工程结构，不替代功能验收。

| 阶段 | 当前状态 | 依据或限制 |
|---|---|---|
| 构建系统 | 26.1 工程配置与资源处理已通过 | `help` / `processResources` 成功；不代表源码编译或游戏可运行 |
| 核心适配层 | 待迁移到 26.1 | 继承 1.21.1 的注册包装、能力访问、附件、网络和配置实现 |
| 主体与客户端 | 待迁移到 26.1 | 入口为 `PECore` 与 `PECoreClient`；不得仅凭元数据升级宣称兼容 |
| 资源 | 待校验 26.1 格式与目标 | access widener 已改 `official` 命名空间，内部目标仍需逐条核对；旧 AT 仅为参考 |
| 可选集成 | 部分暂停，其余待迁移 | EMI / Trinkets 已排除编译和加载；JEI / REI / Jade / WTHIT 仅更新依赖，尚未验证 API |
| 数据生成 | 待迁移 | `src/datagen/java` 不在当前编译源集中，也未配置 `runData` 运行项 |
| 自动化测试 | 待迁移 | `test` 的 Java 与资源目录被清空；任务成功不能证明旧测试执行过 |
| 运行验收 | 待复核并补充记录 | 本次未启动客户端或专用服务端，不因目录整理将此项标为完成 |

**不得删除 `src/datagen/generated`。** 它仍被加入 `main` 资源，包含正式发布需要的配方、模型、标签等内容。源集说明见 [DEV.md](DEV.md)。

## 本次校对修正的旧记录

- Trinkets 装备 tick 已由 `ProjectETrinket` 转发到物品 `inventoryTick`，并在服务端检测物品变化后请求同步。旧记录中的“佩戴不触发 tick”不再作为当前缺口。
- `IExposesCurioAttributes` 已不在当前源码中，不能继续作为现行集成接口说明。
- README 已提供 Fabric 安装与兼容性说明，开发内容集中到 DEV.md。
- 旧计划中的文件数量、NeoForge 导入数量和早期阶段备注属于历史调查，不代表当前代码规模或状态。

这些结论来自源码与文档核对，不表示本次重新验证了全部饰品效果。

## Minecraft 26.1 移植

### 范围与约束

- 2026-11-29 已创建并切换到 `mc26.1`，起点为 `add18e32`；不推送、不修改 1.21.1 分支。
- 用户已确认暂时停用尚无 26.1 兼容发布版的 EMI / Trinkets。相关源码与饰品数据保留；开发查看器仅接受 `jei`、`rei`、`none`。
- Java 编译工具链和运行 Gradle 的 JVM 都需要 25；仅将 `toolchain` 设为 25 不能使 Java 21 的 Gradle JVM 满足 Minecraft 要求。
- 保留公开 API 包名、mod ID、资源标识和配置目录。旧存档、物品组件、玩家附件兼容性仍须验证，不能默认成立。
- 移植期间未配置 26.1 发布更新源，更新检查不再退回 1.21.1 分支，避免误报其他游戏版本的更新。

### 检查清单

- [x] 核验 26.1 构建与主要依赖发布元数据。
- [x] 更新构建声明、Java 最低要求、访问配置命名空间和 Mixin Java 兼容级别。
- [x] 从编译与加载路径隔离 EMI / Trinkets，保留源码。
- [x] 验证 Gradle 工程配置与资源处理；完整编译依赖仍随源码编译验证。
- [ ] 编译公开 API；迁移原版类型、Codec 和 NBT 接口。
- [ ] 校验全部 access widener 与 Mixin 目标。
- [ ] 迁移注册、物品属性、配置、附件和双端网络。
- [ ] 迁移配方查询、EMC 映射、方块实体及游戏行为。
- [ ] 迁移客户端渲染、GUI 与保留的可选集成。
- [ ] 验证生成资源在 26.1 的数据包和资源包格式。
- [ ] 构建正式 JAR 并检查嵌套依赖及元数据。
- [ ] 客户端、专用服务端和多人同步验收。

### 验证记录

- 已执行：`git diff --check`、`jq empty` 校验模组元数据与 mixin JSON；通过。
- `gradlew --version`：通过，Gradle 9.4.0 已下载；该次命令报告 Gradle JVM 为 Oracle Java 25。
- 首次 `gradlew help`：失败，旧 Foojay 0.9.0 引用 Gradle 9 已移除的 `JvmVendorSpec.IBM_SEMERU`。已实时查证并升级解析器到 1.0.0，正在重新验证。
- 第二次 `gradlew help`：失败，Loom 报 `Unsupported class tweaker format: v2`。已依据官方 Class Tweakers 文档将原资源文件头更新为 `classTweaker v1 official`，保留文件路径，正在重新验证。
- 格式头修正后再次 `gradlew help` 仍失败。堆栈定位到依赖 class tweaker 读取路径，Loom 1.15.5 自带的 Class Tweaker 0.1.1 不能读取依赖的 v2 格式。已核验 Loom 1.16.3 的发布模块元数据：要求 Gradle 9.4.0，依赖 Class Tweaker 0.3.0-beta.2；构建改用该版本并重新验证。
- `gradlew help`（Loom 1.16.3）：通过，`BUILD SUCCESSFUL`。
- `gradlew processResources`：通过；实际展开的元数据已核对为 Minecraft 26.1、Java 25、Loader >=0.20.1，访问配置为 `classTweaker v1 official`。
- `gradlew validateAccessWidener`：失败，确认 8 条旧声明目标不再存在（烟花配方内部字段、锻造模板/添加物字段、Item 旧余留物品字段），将在关联配方和物品逻辑迁移时同步处理。
- 本地 JBR25 首次下载失败：`curl (56) schannel: server closed abruptly (missing close_notify)`，正在从官方直链续传。系统 Oracle Java 25 已确认可运行 Gradle，JBR25 编译工具链仍待准备；尚未执行 26.1 源码编译、测试或游戏启动。

## 后续待办

### 工程与验证

- [ ] 将数据生成源码迁移到 Fabric 数据生成流程，建立可重复的生成和差异检查。
- [ ] 将测试源码脱离 NeoForge 测试框架，恢复实际执行的自动化测试。
- [ ] 记录客户端、专用服务端及多人同步的验收环境、步骤和结果。
- [ ] 校验正式发布时的版本、更新检测元数据和更新日志，独立于目录整理实施。

### 历史行为差异待复核

下列条目继承自旧计划，本次未逐项检查源码或运行验证。它们是复核清单，**不是已确认仍然存在的缺陷列表**：

- [ ] 卡塔尔剪切产出、锄头范围耕地对模组方块的覆盖。
- [ ] 原可取消事件钩子的替代方案与外部互操作能力。
- [ ] 宝石护腿的跳跃检测、工具能力体系差异。
- [ ] JEI 切屏状态、REI 物品子类型比较。
- [ ] Trinkets 佩戴物品的玩家模型渲染。
- [ ] CraftTweaker 集成的可行性和范围。

## 维护边界

- 保留 mod ID `projecte`、公开 API 包名、资源标识和配置目录 `ProjectE`，不要为统一品牌而改写兼容性标识。
- 改动注册机制时优先调整包装层，不批量重写各注册表和调用点。
- 不引入新的 NeoForge 专属行为依赖；配置兼容库现有用法不在目录清理范围内。
- 当前架构见 [docs/architecture.md](docs/architecture.md)，不要把计划中的重构布局写成已经完成的结构。
- 更新状态时记录实际执行的验证；没有执行的构建、测试或运行项保持明确标注。
