# VanillaPlus v0.12 实现说明

> 2026-10-08 更新：本文按正式设计《世界知识与探索发展线 v0.12》记录当前实现。最新修复说明见《当前项目审查与修复-2026-10-08》。
> 每节给出已接入功能、关键代码入口与真实兼容处理；文末列出已知偏差与未完成项。

## 0. 交付与构建

- 构建命令（项目现有 Java 25 与 Wrapper，离线）：

  ```powershell
  Set-Location -LiteralPath 'C:\Users\杨铭\Desktop\MC模组开发\26.2fabric'
  $env:JAVA_HOME = 'D:\运行环境\jdk-zulu25'
  .\gradlew.bat compileJava compileClientJava jar --offline --console=plain
  ```

- 结果：成就及中英文资源已重新生成，`compileJava`、`compileClientJava`、`jar` 均 BUILD SUCCESSFUL。格挡动画所需的仓库现有 Player Animation Library 随 JAR 嵌入交付。
- 产物：`build/libs/vanillaplus-1.0.0.jar`（实际绝对路径见文末）。
- 编译成功只说明主端／客户端与打包通过，不等同于所有游戏内表现已被证明。

## 1. 总体结构（设计 §1）

- 沿用原版成就入口：新增单一 VanillaPlus 页签，根节点 `vanillaplus:root` 下挂六个分支入口（附魔／工艺／聚落／不祥／声学／深渊）。不增加实体手册。
- 所有节点由 `KnowledgeGraph` 一张表驱动，JSON 与运行时规则同源。
- 未新增铭文台、仪式座、科技点、任务货币、材料等级等系统。
- 基础战斗、装备损坏与重塑、铁砧封顶、功能纹饰、普通箭减负等旧核心规则与参数继续沿用；当前实现准确性修复见《当前项目审查与修复-2026-10-08》。
- 危机度仍是全服机制：查看／完成／领取新成就本身不加危机度，实际事件仍按旧蓝图计入。

关键入口：`knowledge/KnowledgeGraph.java`、`datagen/VanillaPlusAdvancementProvider.java`、`knowledge/KnowledgeManager.java`。

## 2. 成就界面、预览与文字（设计 §2）

| 设计条目 | 实现 |
|---|---|
| 2.1.1 分支入口可见、相邻下一层显示、更远层隐藏 | `mixin/AdvancementVisibilityEvaluatorMixin` 替换 `vanillaplus:*` 树的可见性判定；可见 = 已完成 ∨ 已获预览 ∨ 任一相邻前置已完成。原版页签仍走原算法。 |
| 2.1.2 多前置／任选 | 节点自带 `previewParents`（揭示）与 `requirements`（完成，AND/OR 组），与 `parent`（仅绘制）分离；`enchant/infinity` 用 `AnyNodesDone(三组高级直读, 2)` 表达"任意两组"。 |
| 条件累计与布局 | `KnowledgeCriteria` 将必要条件和计数阈值映射为原版进度，保留旧 `knowledge` 完成标记；服务器成就加载后按 `KnowledgeGraph` 的坐标排列六支。 |
| 2.1.3 已完成节点显示操作、消耗与限制 | 客户端 `client/mixin/AdvancementWidgetMixin` 在悬停时按本地完成状态，把 JSON 里的线索替换为 `advancements.vanillaplus.<path>.done`（操作、配方、消耗、限制）。 |
| 2.1.4 线索只在悬停出现 | 线索写在 advancement `description`；未在任何聊天、动作栏、HUD、物品说明或成书正文重复投放。 |
| 2.1.5 过长内容在界面内分段 | 完成文案按提示框宽度换行；过长时在原版成就提示框内分页，悬停节点并滚动鼠标滚轮翻页。 |
| 2.1.6 完成提示沿用原版 | 完成由服务器调用原版 `PlayerAdvancements.award`，由原版按 `show_toast`/`announce_to_chat` 与服务端设置提示；未新增通知系统。 |
| 2.1.7 禁止任务追踪 HUD | 未实现任何追踪 HUD，也未提供开关。 |
| 2.1.8 未解锁不提示原因 | 所有未解锁路径返回 `InteractionResult.PASS` 或空结果槽：不扣资源、不写聊天／动作栏／HUD／物品说明／弹窗。 |
| 2.1.9 既有信息保留 | 地图坐标与费用、村民交付、仪式确认与消耗、危机度 40/70 通知均保留。 |

同一事件不重复提示：`enchant/element`（环境留下的变化）与 `enchant/motion`（借风而行）在 JSON 中 `show_toast=false`，把提示留给同一事件里必须可见的见证成就与 `acoustics/trial`。

## 3. 知识节点（设计 §3）

节点定义与文案全部落在：
`knowledge/KnowledgeGraph.java`（结构、前置、权限、补助）、`datagen/KnowledgeTexts.java`（中英标题／线索／完成文）。

**附魔**：书上的附魔、读出力量、环境留下的变化、借风而行、留在书里、箭无虚耗。
**转化见证**：寒中异变、没入水后、雷击之后（三类独立可见节点，原版完成提示）。
**工艺**：炉火与水、修旧如初、物尽其用、剑与书、洗去束缚、附魔仍在。
**聚落**：做笔生意、行家的生意、走过的地方、牧师的收藏、熟悉的村庄。
**不祥**：劫后余物、另一种药效、结束之后。
**声学**：试炼归来、角声再起、沉重之盾。
**深渊**：水中之眼、神殿回声、留住余息、瓶中的积累。
六支另有可选终段纪念节点（聚落以"熟悉的村庄"承担）。

附魔终段要求基础、三组高级直读及无限全部完成；工艺终段要求实际退火、熔毁、精准剥离和洗涤。整体“走遍六条路”要求六支全部主线及分支纪念完成，包括地图与牧师路线；不强制完成全部三类转化见证，不授予永久属性或物资。

## 4. 加工、经验锅与公式（设计 §4）

| 条目 | 实现 |
|---|---|
| 4.1 蜜脾批量 | `cauldron/CauldronHandler#processTorch`：主手普通火把、副手蜜脾，热锅（普通／灵魂火、点燃的普通／灵魂营火）。`n = min(主手火把数, 16, 副手蜜脾×4)`，消耗 `ceil(n/4)` 蜜脾与一层水，免经验，无知识门槛；保留原工作台一对一配方。 |
| 4.2 液态经验支付 | 洗涤用 `XpPaymentMenu` 选择个人 15 级或某一侧锅的 315 点；精准剥离在原版砂轮结果区选择个人 10 级或某一侧锅的 160 点。六面相邻锅按方位区分，不混付、不补差、不预扣、不自动换源。 | 
| 4.3 退火与熔毁 | 退火：1 级经验 + 一层水 + 恢复 50 耐久，新增"炉火与水"知识前置。熔毁按核心材料 `N`、耐久比例 `r` 计算 `floor(N×(0.25＋0.25r))`（上限一半），有粒状单位的材料按粒向下取整；下界合金只按钻石底材结算；普通附魔每级返 2 点经验、诅咒不计；无可回收产物时不销毁、不耗水。表见 `CauldronHandler#buildCoreMaterials`。 |
| 4.4 持续装置 | `expansion/SoulFission`：有知识者持空瓶潜行使用空锅启用（不耗瓶），普通右键仍为瓶装；拆换关键方块清除启用状态，区块卸载保留；未启用／已满／结构不正确时回到催发体原有处理。 |
| 共用储量 | `cauldron/LiquidXp`：支付与瓶装共用同一份实际储量（448 点容量、每瓶 7 点），不建平行余额。 |
| 特殊箭 | 迁移到制箭台菜单（`fletching/FletchingRecipes#craft` + 客户端 `FletchingScreen`）；`knowledge/CraftGates` 与 `CrafterBlockMixin` 封住工作台与合成器两条装配绕行路线，并在 `mixin/RecipeSyncGateMixin` 里对配方书／配方查看器隐藏。 |
| 一般装备与重铸 | 狼甲纳入装备损坏与加工，破损后保留堆叠但不再吸收伤害。海龟壳、狼甲与鞘翅的修理材料进入锻造台，仍按各自 `REPAIRABLE` 配对。常规重铸不需要模板，兼容两类陶片且不消耗陶片；只消耗基础件与一份材料。空模板的非重铸操作交回真实配方，包括损坏盾与沉重核心锻造重盾，知识门控仍由服务端决定。 |
| 熔炼归属 | 亲自取出铁锭覆盖普通点击、shift 移取、数字键交换与抛出；仅持有铁锭、浏览或自动化不制造这项个人经历。 |

## 5. 羊角与环境仪式（设计 §5）

- 普通使用羊角只吹奏（处理器返回 `PASS`，原版照常演奏），不消费、不重置。稀有羊角注册为 `InstrumentItem` 并提供默认尖叫音色，保留既有 ID 和雷击来源。
- 潜行使用打开 `world/RitualMenu` + `client/world/RitualScreen`，只列出服务器判定为知识合法且环境合法的目标：常规重置、超载重置、神殿唤醒。
- 菜单显示目标坐标；确认绑定开启时的具体目标、维度、交互手及羊角组件。`world/GoatHornHandler#performRitual` 重新读取结构、清怪、空间与次数条件；目标改变或条件失效不消费、不提示原因。
- 结构重置确认后显示“准备仪式”，分批请求完整结构的区块并跨 tick 等待区块、实体就绪，再复核目标及原执行条件；最多等待 600 tick。关闭窗口、移离目标、手中羊角变化或超时取消等待，不消费；多个玩家的临时加载按区块共享计数，分别释放。神殿唤醒沿用原确认路径。
- 常规与超载共用 `world/StructureResetData` 的"该结构只能重置一次"记录；神殿唤醒沿用海绵房＋潮涌核心＋尖叫角，每神殿一次、不消耗核心与角，其记录（`EcologyData` 的 `relic_*`）与重置记录互相独立。

## 6. 成就奖励、合作项目与大师委托（设计 §6）

- 知识按真实条件自动生效；物资进入一次性补助队列，在成就界面点击“领取补助”后发放。背包放不下就保留待领取，不掉落。
- 补助表：首次退火 1 铁锭、首次蜜脾批量 1 蜜脾、首次特殊箭装配 4 普通箭、首次灵魂瓶装 1 空玻璃瓶、首次精准剥离 1 普通书。
- 合作项目 `expansion/CoopProject`：通过成就界面的“合作项目”主动创建或加入；实际提交各 1 个催发体／炼药锅／空瓶后，由创建者指定成员领取原材料。分别记录领取人搭建的两件方块，只有同维度且锅在催发体正上方才绑定；实际启用装置的首次成功灌瓶完成项目，成员各记纪念，原批次的经验瓶按预定领取人交付（离线或背包满则保留待领取）。不共享知识、不复制材料、退出重进不重置。
- 委托仍归大师村民与工作站相邻木桶：`expansion/SettlementEcology#acceptOrder` 只受理有该职业联系者明确接入的订单：潜行使用大师村民，选择工作站旁的木桶，再把 1 绿宝石块放入该桶。工作时接单，下一工作日实际交付时才记录首次交付；离线归属保留，不按附近玩家推断。

## 7. 多人归属与既有存档（设计 §7）

- `knowledge/KnowledgeManager` + `knowledge/KnowledgeData`（世界级 `SavedData`）：事件、预览资格、旧权限、旧法术、已领取与待领取、合作纪念全部按玩家持久化，重登／跨维度／重启有效。
- 稳定 ID 与显示标题解耦：权限与事件都是固定字符串（`knowledge/KnowledgeIds`），改中文文案不会失联。
- 伤害归属（`knowledge/KnowledgeProgress#afterDamage`）：直接造成伤害、玩家控制投射物、驯服生物均计给所属玩家；完成时仍须在线、同维度、位于事件区域内。
- 末影龙补充贡献在战斗正式完成、死亡动画结束后结算；可靠原版末影龙完成记录仍独立保留。原版沉船变体归为一种结构，模组结构保留完整命名空间。
- 试炼与劫掠参与者随世界保存；试炼只记录 ACTIVE 当前轮生物，转换为不祥或刷怪笼替换会清理该轮记录。劫掠致命贡献在成员死亡移除关联前记录，胜利结算后或失败、停止时清理。
- 旧存档迁移（`knowledge/KnowledgeMigration`）：只把与旧分组**完全重合**的组映射为新组（灵魂、位移），部分重合的旧组只保留玩家当时真正能用的单本书；旧地图／笔记资格按旧交易进度保留；旧无限免耗只给确实用过旧系统的玩家。旧版不区分原因的转化记录只作为可读标记保留，不伪造成三类新的亲眼见证。
- 旧装置与储量：`LiquidXp` 读旧数据；只有缺失显式启用记录的旧经验锅，才由正储量恢复启用状态；显式禁用记录优先。

## 8. 原版物品的衔接（设计 §8）

- 望远镜：`knowledge/TelescopeObservation` 服务器每 tick 判定 64 格、无遮挡、准星射线命中最近的可选实体，连续达到完整 60 tick；移开或换目标重计。初始对象为红石、黄金、绿宝石首领与强化远古守卫者；分别预览位移直读、沉重之盾、熟悉的村庄与神殿回声，只更新记录与预览。
- 书与讲台：`knowledge/KnowledgeSharing` — 成就界面"分享预览"按钮把选中的下一节点写进手中原版书的 `CUSTOM_DATA`（不消耗、不改正文／作者／名称）；他人使用该成书或使用放有该书的讲台时获得预览资格。无书也能正常使用成就界面。
- 蜜脾、紫水晶碎片、钟、回响碎片、墨囊、鹦鹉螺壳：按设计维持既有用途，未新增能力。
- 箭矢浸渍、信标强化、任务货币、科技点、额外加工方块、新材料等级：未接入。

## 9. 与旧蓝图的衔接（设计 §9）

旧蓝图其余规则与参数继续沿用：幸运上限、危机曲线、原战斗数值、首领与强化守卫者强度、稀有角雷击来源、聚落代办价格、重盾耐久、经验锅容量、巨大矿脉独立生成机会等。本次修正熔岩之血点燃的近战限制，并将末影人五秒触发间隔换算为配置声明的每秒概率。

## 10. 关键代码入口

| 领域 | 入口 |
|---|---|
| 知识图与权限 | `knowledge/KnowledgeGraph.java`、`KnowledgeIds.java`、`KnowledgeCondition.java`、`KnowledgeNode.java` |
| 完成引擎与持久化 | `knowledge/KnowledgeManager.java`、`KnowledgeState.java`、`KnowledgeData.java`、`KnowledgeRuntime.java` |
| 事件捕获 | `knowledge/KnowledgeProgress.java`、`KnowledgeObservers.java`、`world/ConversionHandler.java`、`TelescopeObservation.java` |
| 迁移 | `knowledge/KnowledgeMigration.java` |
| 成就数据与文案 | `datagen/VanillaPlusAdvancementProvider.java`、`datagen/KnowledgeTexts.java`、两份语言生成器 |
| 可见性与界面 | `mixin/AdvancementVisibilityEvaluatorMixin.java`、`mixin/PlayerAdvancementsMixin.java`、`client/mixin/AdvancementsScreenMixin.java`、`client/mixin/AdvancementWidgetMixin.java` |
| 加工 | `cauldron/CauldronHandler.java`、`cauldron/LiquidXp.java`、`cauldron/XpPaymentMenu.java`、`archaeology/GrindstoneHandler.java`、`fletching/*` |
| 装置与仪式 | `expansion/SoulFission.java`、`expansion/CoopProject.java`、`world/GoatHornHandler.java`、`world/RitualMenu.java`、`expansion/OceanRelic.java` |
| 网络 | `net/KnowledgeNetwork.java`、`net/StudySherdsPayload.java`、`net/SharePreviewPayload.java` |
| 门控 | `knowledge/CraftGates.java`、`mixin/CraftingMenuMixin.java`、`CrafterBlockMixin.java`、`SmithingMenuMixin.java`、`MerchantUnlockMixin.java`、`alchemy/UnkindAlchemyGate.java`、`expansion/TacticalCombat.java`、`mapexplorer/LeyLineMapHandler.java` |

## 11. 实现边界

- 原版成就树仍绘制单条 `parent` 连线，多前置与任选关系由服务端条件和悬停说明表达。
- 操作按钮位于原版成就窗口下方，仅显示在 VanillaPlus 页签，小尺寸界面按原版底部布局高度向上调整，底部按钮区域点击交还原版。
- 主端、客户端编译与 JAR 打包完成；编译不执行游戏内 Mixin 注入，也不能证明所有交互、动画及复杂多人世界下的游戏表现。
