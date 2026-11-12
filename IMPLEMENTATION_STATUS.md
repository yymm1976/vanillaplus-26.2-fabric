# 当前实现状态（2026-10-08）

已按正式蓝图及 v0.12 知识发展线继续审查主要系统。本次修复成就条件累计、终章要求、整体纪念、六支布局、分享按钮、结构计数、末影龙完成归属和操作说明，并修正权限重复推导、熔岩之血远程点燃及末影人概率单位。

同日继续全面审查后，修复破损文字透明、稀有羊角吹奏、电链伤害结算、第一人称格挡、凋灵冲锋发射与无主箭反射、成就底部按钮遮挡、狼甲生命周期、重铸材料和陶片消耗、损坏盾重盾配方，以及数字键熔炼记录。结构仪式改为确认后跨 tick 等待完整结构加载，并在执行前复核原目标和全部条件。

当前说明：[当前项目审查与修复](docs/当前项目审查与修复-2026-10-08.md) 与 [v0.12 实现说明](docs/VanillaPlus-v0.12-实现说明.md)。成就及中英文资源已重新生成，主端和客户端编译及 JAR 打包完成，格挡动画运行库随产物嵌入；完整游戏表现不能据此认定全部完成。

以下为旧日期历史记录，当前状态以以上两份文档为准。

---
# VanillaPlus 实现状态

> 最后更新：2026-09-01 第十三轮：第十二轮审查 25 项发现全部修复 + 第十三轮核验通过（含 3 项新发现当日修复）。版本控制已建立（`86860bb`）。
> - `JAVA_HOME='D:\运行环境\jdk-zulu25' ./gradlew build --no-daemon`：✅ `BUILD SUCCESSFUL`（含 `verifyResources` → `RESOURCE_VERIFY_OK`，32 个 Mixin，jar 258 条目）
> - `JAVA_HOME='D:\运行环境\jdk-zulu25' ./gradlew runServer --no-daemon -PselfTest`：✅ **42 passed / 0 failed**，日志 0 error / 0 exception / 0 Mixin 错误
> - `JAVA_HOME='D:\运行环境\jdk-zulu25' ./gradlew runClient --no-daemon`：✅ 启动到 `Sound engine started`，0 Mixin 错误（第十一轮取证；本轮客户端仅 `ItemInHandRendererMixin` 注解加 `require=0`，无行为变更，未重跑）

## 第十二轮审查 + 修复（2026-08-31 审查 / 2026-09-01 修复）

第十二轮全量审查（已归档 `docs/归档审查/全量代码审查报告-2026-08-31-第十二轮.md`）确认前轮 22 项发现全部仍开放，并对 v0.10 增量提出 3 项新发现。25 项全部修复，要点：

- **止血批次**：git 建仓（基线 `d9df6c4`）；`ModEffects.HOLDER_CACHE` → ConcurrentHashMap；`CombatManager` 裸强转改 instanceof；4 处 DISCONNECT 判空（含审查漏记的 `ExtremeLuckHandler`）；炼药锅无返还物时 PASS（不再销毁无附魔装备）；共鸣判断廉价门前置；`server.properties` management secret 已轮换。
- **v0.10 功能缺陷两项**：抗性降低「部分抵消」分支失效——`LivingEntityMixin` 改为易伤在场时一律返回净等级合成实例，接线决策抽成纯函数 `ResistanceBudget.resolvedAmplifier` 并入自检；蓝头危机度增伤被无敌帧吞——改 `@ModifyConstant` 折叠进 `onHitEntity` 的 8.0f 常量单击结算，增伤按 `witherBlueSkullMaxBonusDamage`（默认 8.0）封顶。
- **结构性修复**：护卫生成加净空扫描回退链；虚空斗篷每秒大盒扫描删除、改 `MobTargetMixin` 写入点拦截；蠹虫冷却改实体 `@Unique` 字段；纹饰属性变更先 `removeAll` 再重建（顺带修掉方向反转残留 bug）；幸运产出 `luckMaxOutputFactor`（默认 8.0）封顶；自检检测真实游玩状态即整体拒绝；verify_resources 缺失原版包索引硬失败、版本号由 gradle 注入。
- **Mixin 分级熔断（P0-5，策略性关闭）**：引入 MixinExtras，`AnvilMenuMixin` Redirect → WrapOperation；7 处装饰性注入显式 `require=0`，承重注入保留 fail-fast。
- **P2-2 带证撤销**：字节码再取证证明 26.2 蛛网减速不走 `getBlockSpeedFactor`，原发现基于错误假设，HEAD 拦截是唯一正确织入点。
- **P1-2 炼金门**：新增 `MenuClickMixin` + `MenuClickCapture`，门禁改判 `doClick` 捕获的真实点击者，漏斗路径按设计拒绝。

## 第十三轮核验 + 修复（2026-09-01）

以基线提交为锚全量复核第十二轮修复 diff（32 文件），确认 25 项全部关闭；新发现 3 项当日修完（报告 `docs/全量代码审查报告-2026-09-01-第十三轮.md`，含修复回执）：

- **P2-新1**：`MenuClickCapture` ThreadLocal 在 `doClick` 异常时泄漏，可让漏斗读到陈旧点击者绕过进度门禁——门禁拆分为 `allowsOminousBottleFromClick` / `allowsOminousBottleFromAutomation` 两入口，自动化永不读 capture。
- **P3-新1**：蓝头增伤上限与幸运产出上限两个硬编码常量迁入配置 SPEC（`witherBlueSkullMaxBonusDamage` / `luckMaxOutputFactor`）。
- **P3-新2**：`MenuClickMixin` javadoc 错误理由更正。
- 自检 41 → **42**（`ominous_bottle_gate_split`，接线类断言单列条目）；Mixin 31 → **32**（`MenuClickMixin`）；全部变更提交 `86860bb`。

## 第十一轮：v0.10 凋灵危机与抗性攻防（2026-08-31，设计文档 `docs/设计蓝图增补-v0.10-凋灵危机与抗性攻防.md`）

**新状态效果「抗性降低」（id `vanillaplus:vulnerability`，用户命名）**
- 与抗性提升共用原版 25 点伤害预算，每级 ±20%，同级抵消；上限 IV（=+80%），为设计常量。`LivingEntityMixin` 两个 `@Redirect` 注入 `getDamageAfterMagicAbsorb` 的 `hasEffect`/`getEffect` 调用点，把"抗性等级−抗性降低等级"的净等级喂回原版公式——预算算式、`max(0)`、`BYPASSES_*` 门控、统计全部保留原码；两者皆无时重定向原样返回，普通实体路径零改变。负 amplifier 只存在于合成实例（匿名子类覆写 `getAmplifier`——构造器会把负值夹到 [0,255]，直接 new 会静默归零），绝不挂上实体。纯函数 `ResistanceBudget` 供自检直断。
- 26.2 取证：抗性 V 即免疫（原版封顶 IV），蓝头/黑头实体伤害相同（8.0），蓝头差异只在弹道与破块。

**碎裂药水（Potion of Sundering，神龟镜像三级链，用户裁定"与原版一致"）**
- 神龟 + 发酵蜘蛛眼 → 碎裂（抗性降低 III + 迅捷 II，0:20）；+红石 → 长效（0:40）；+荧石 → 强效（抗性降低 IV）。红石/荧石为显式 mix（26.2 原版无通用升级路径，33 条 long/strong 全是写死的配对）。喷溅/滞留走原版通用容器转换。不进不祥池（池封闭为 5）、不进附魔/交易。

**凋灵危机行为（`WitherCrisisHandler` + `WitherBossMixin`/`WitherSkullMixin`/`AbstractArrowMixin` 扩展）**
- **冲锋碾压**：`customServerAiStep` TAIL 驱动的状态机；距离带 [4,28]、冷却 10s 随危机度加速（下限 1s）；路径破方块复用原版 `WitherBoss.canDestroy` 白名单（基岩/屏障/门框免拆），无掉落；接触伤害 6.0 + 击退。自检 `wither_charge_geometry` 锁白名单行为。
- **半血护卫小队**：首次 ≤50% 血一次性触发（与原版装甲相位同刻）；3 只（危机度 >70 为 4 只）凋灵骷髅，全部走 `forceMakeLeader`（纹饰+光环+必掉纹饰盔，羊角超载小队同款）。
- **蓝头危机度曲线**：概率 `0.05 + 0.005×危机度`（封顶 0.60）替换原版硬编码 `0.001f`（`@ModifyConstant`，注入点 `performRangedAttack(int,LivingEntity)`——字节码取证该常量只控制对目标的攻击，空转随机炮不受影响）；蓝头命中附加危机度加成伤害与抗性降低 I（5s，可配 0 关闭）。
- **装甲箭矢反射**：原版半血免箭的基础上，被吞的箭反向弹回射手（速度原速镜像，不脑补 ×1.4；owner 改写为凋灵防二次触发）。

**配置 12 键**入 `SPEC`（蓝头概率基值/增量/上限/增伤/易伤时长 + 冲锋冷却/加速/速度/时长/伤害/距离带）。自检 37 → **41**（`vulnerability_budget`、`wither_blue_skull_curve`、`wither_charge_geometry`、`brewing_sundering_path`）。

## 第十轮：用户裁定三项待决缺口并实现（2026-08-31）

用户对 G-2 / G-6 / G-3 作出裁定（见文末决策记录新增三条），本轮全部实现并验证：

- **G-3 横扫破网（补实现）**：`ArthropodHandler.onSweepHit` 在 `PlayerMixin` 注入的 `doSweepAttack` TAIL 触发，清空横扫判定范围内的蛛网。判定盒与原版横扫受害盒一致（`getBoundingBox().inflate(1, 0.25, 1)`，26.2 字节码取证），保证"破的网"和"打到的怪"同一范围。自检 `sweep_web_breaking` 在真实 overworld 验证近网清除、远网保留。
- **G-6 铁砧封顶扩展（按裁定改语义）**：旧实现只在 `repairItemCountCost > 0` 时于 `createResult` 返回后封顶，重命名与附魔合并不受控；且字节码显示原版的 `cost >= 40` "Too expensive" 判定发生在方法中途并清空结果槽，返回后封顶救不回结果。新实现 `@Redirect` 拦截 createResult 内全部 7 处 cost 槽 `DataSlot.set`（字节码确认接收者均为 cost 字段），写入点统一夹到 ≤5——三条路径一次覆盖，`mayPickup`/`onTake`/客户端同步读同一份夹取值。自检 `anvil_cost_cap` 锁 40→5、3→3、MAX_VALUE→5 与同步标志。
- **G-2 手持放大地图（转正 D-2）**：`LeyLineMapItem` 继承 `MapItem`，首次手持时惰性挂 `MAP_ID`（scale 3，约 1024 格宽），由此整套原版管线自动生效——`ItemInHandRenderer` 的大地图渲染（26.2 触发条件是 `MAP_ID` 组件而非物品类，字节码取证）、`ServerPlayer#synchronizeSpecialItemUpdates` 的地图像素同步、`inventoryTick` 地形着色。客户端 `ItemInHandRendererMixin` 以 `@Redirect` 将 renderMap 的地图平面缩放（第一个 `PoseStack.scale`，0.38f）对地脉地图 ×1.5，实现用户描述的"手持、类似原版、占比更大"。标点经 `addTargetDecoration(RED_MARKER)` 直接标记在地图面上；HUD 面板移到屏幕左侧边缘（中央留给放大地图），补足跨维度距离与操作提示。
- 自检 35 → **37**（`sweep_web_breaking`、`anvil_cost_cap`）；Mixin 28 → **29**（首个客户端 Mixin，`vanillaplus.client.mixins.json` 由空列表启用）。
- 蓝图验收矩阵 4.3 / 5.2 / 6.2 三行与缺口表（G-2/G-3/G-6 → ✅ 已收口）、D-2 决策记录同步更新。G-1 真人冒烟新增观察点：手持地脉地图看放大地图与红标、节肢杀手剑横扫清网、铁砧合并/重命名封顶。

## 第九轮修复（2026-08-31）

按第九轮独立全量审查报告逐项修复（1 Critical + 1 Minor，第八轮各项修复经抽查在位、无回归）：

- **解锁系统命名空间错配（C1，Critical）**：`UnlockManager.hasUnlock` 把模组件进度 id（`vanillaplus:unlock/*`，datagen 实际注册命名空间）经 `id.getPath()` + `Identifier.withDefaultNamespace` 重建为 `minecraft:unlock/*` 查进度注册表 → 恒查无 → 恒返回 false。后果：附魔书直读全部 15 个法术、不祥炼金门（4.2/7.1）、炼药锅洗涤/熔毁/退火（7.3）、砂轮精准剥离（5.3）整体静默失效（第八轮之前的所有轮次同样如此——该门控自接入起从未生效）。修复：`hasUnlock` 直接按完整 id 查注册表，不再经 path 重解析；`hasVanillaAdvancement` 保留给蓝图明文的 vanilla 进度（`end/kill_dragon`，两个调用方不受影响）。
- **自检盲区收口（M1，Minor）**：`unlock_advancements` 检查原先用自检自己拼的 `VanillaPlusMod.id("unlock/"+path)` 直查注册表——正确命名空间下恒通过，而运行时 `hasUnlock` 走另一条（错误的）解析路径，这正是 C1 逃过 35 项自检的原因。修复：改为遍历 `UnlockManager.unlockAdvancements()`（与 `hasUnlock` 同一份 id 事实源）断言"运行时解析的 id 必须已加载且可由玩法达成"，接线错位从此 fail-fast。自检数量仍 35，无新增检查项。

## 第八轮修复（2026-08-31）

按第八轮审查报告逐项修复（详见回执）：

- **【结束了。】金苹果门补自动化半边（I1，Important）**：原版红石合成器 `dispenseFrom` 无玩家、无进度检查，第七轮的菜单门控可被绕过。新增 `CrafterBlockMixin` 拦截 `CrafterBlock.getPotentialResults`——装配结果为附魔金苹果的配方在自动化路径一律拒绝解析；修正第七轮回执"唯一结果计算点"的错误表述。自检 34 → **35**（`enchanted_golden_apple_crafter_gate`）。
- **金苹果门客户端确定性同步（M1）**：原版在 `slotChangedCraftingGrid` 尾部直接向客户端发送组装结果，门控命中后显式 `menu.broadcastChanges()` 同批发出空槽纠正；刻意不取消原版发送（客户端本地预测合成结果，取消会让幻影苹果失去纠正依据）。
- **极运标记热路径去 NBT 拷贝（M2）**：26.2 `CustomData` 无免拷贝只读视图，`ExtremeLuckHandler.tick` 改读内存 `MARKED` 镜像（UUID set），持久化标记仅在转变与 JOIN/RESPAWN/DISCONNECT 事件读写；重启后挂账霉运仍照付、死亡搬运语义不变。
> - `JAVA_HOME='D:\运行环境\jdk-zulu25' ./gradlew runDatagen --no-daemon`：✅ 46 个生成文件（第七轮取证，本轮无 datagen 改动）
> - `JAVA_HOME='D:\运行环境\jdk-zulu25' ./gradlew runClient --no-daemon`：✅ 启动到 `Sound engine started`，13 个图集全部烘焙完成，0 Mixin 错误、0 模型烘焙失败、0 图集冲突（第七轮取证，本轮无客户端代码改动）
> 验收结论以 `docs/蓝图验收矩阵.md`（含缺口→Phase 映射与偏差记录）与 `docs/归档审查/`（九轮审查原件与轮次索引）为准。

## 第七轮修复（2026-08-30，继第六轮）

按第七轮审查报告逐项修复（详见回执）：

- **附魔环境共鸣补全（蓝图 3.3，I1）**：新增 `resonance/EnchantmentResonance`——火焰附加每 10 tick 融化持有者周围雪层/雪块、掉落物在 3 格内免疫灼烧（新 `ItemEntityMixin` 注入 `fireImmune()`，字节码取证其为全部烧毁路径的短路点）；引雷雷雨中尖端电花 + 0.5 格触及距离修饰符（非雷雨自动移除）。
- **【结束了。】解锁落地（蓝图 4.2，I2）**：datagen 生成附魔金苹果配方（8 金块 + 金苹果）；`CraftingMenuMixin` 按原版 `end/kill_dragon` 进度拦截合成结果；山羊角超载重置同一进度门控；`UnlockManager` 新增 `hasVanillaAdvancement`。
- **末影人落井下石（蓝图 6.1，I3）**：危机度 >70 时每秒对残血玩家（默认 0.3 血线）扫描 32 格闲置末影人，按可配置概率唤醒仇恨；新增 `crisisEndermanHealthFraction` / `crisisEndermanProvokeChance` 两个配置键。
- **紫水晶箭震动 15 级（I4）**：26.2 频率表 `BLOCK_ACTIVATE`=10、`EXPLODE`=15（字节码），改用 `explode` 并以自检锁定频率值。
- **首领类型特质补齐（M5）**：黄金首领自身击退抗性 +1.0、绿宝石首领最大生命 +40（自检 `leader_trait_modifiers` 锁定）。
- **击退法术范围对表 1 格（M7）**；**试炼/要塞怪物 50% 概率附加功能性纹饰（M8）**；**地脉地图标点 3 格可达门（M9，D-14）**。
- **Standards**：删除无调用者的 `ModBlocks`/`ModBlockIds`/`ModBlockItemIds`；`ModEffects.holder()` 改为永久缓存，热路径不再重复注册表查找。
- **证伪**：审查报告“穿透箭无视盾牌未实现”不成立——26.2 原版 `applyItemBlocking` 对穿透等级 >0 的箭直接不格挡（字节码取证），不改代码。
- 自检 31 → **34**（`enchanted_golden_apple_recipe`、`amethyst_arrow_vibration_frequency`、`leader_trait_modifiers`）。

## 用户已确认的决策记录

## 已实现（代码骨架/基础）

### 1. 基础工程
- 项目改名：`vanillaplus` / `com.vanillaplus`
- `splitEnvironmentSourceSets()` 已启用
- `fabric.mod.json`、Mixin 配置、入口点已改为 VanillaPlus
- 客户端/服务端源码目录已拆分

### 2. 数据层与注册框架
- `ModItemIds`、`ModBlockIds`、`ModBlockItemIds`、`ModItems`、`ModBlocks`
- 新内容 ID 常量：特殊箭、地脉地图、失传炼金笔记、新增陶片
- 新状态效果 ID：狂化、熔岩之血、虚空潜行、重力震荡、深层冰冻
- Datagen 入口占位 `VanillaPlusDataGenerator`

### 3. 玩家横向构筑
- 功能性纹饰读取：基于原版 `DataComponents.TRIM`
- 纹饰属性加成：铜 Reach、红石攻速、铁/下界合金击退抗性、绿宝石幸运
- 服务端玩家 Tick 增量重算属性修饰符
- 幸运公式：平滑软上限（已确认），`LuckCalculator` + `LuckManager`
- 幸运战利品 Mixin：按 `vanillaplus:luck_basic_loot` Tag 乘算数量/堆叠

### 4. 核心战斗
- 剑格挡状态窗口（4 tick）
- 正面 ±60° 判定
- 成功减免 75%，失败减免 30% + 武器 2 倍耐久损耗
- 近战攻击者硬直 / 非近战击退保底
- 盾牌持续耐久消耗（每 10 tick 1 点）与举盾 -50% 移速

### 5. 附魔书直读框架
- `EnchantmentCastingRegistry`、`EnchantmentCastManager`
- 所有附魔书共享 `Items.ENCHANTED_BOOK` 物品冷却
- XP 消耗、隐藏解锁分类检查
- 已接入部分效果：火焰附加、冰霜行者、引雷、激流、风爆、击退、横扫、抢夺、水下呼吸、亡灵/节肢杀手、荆棘（占位）

### 6. 不祥炼金（部分）
- 新增 5 个状态效果类并注册
- 新增 5 个自定义药水并注册
- 酿造配方已接入 `BrewingRecipeRegistry`（平凡药水+兔子脚=幸运药水；力量/抗火/隐身/跳跃 + 不祥之瓶=对应禁忌药水；幸运+不祥=极运药水）
- 极运药水结束后切换霉运（服务端 Tick 检测）

### 7. 生态与动态危机度（部分）
- 全服共享危机度：击杀/事件增加、玩家死亡减 1/3
- 40/70 聊天栏提示（不显示数值）
- 首领生成概率：线性 + 40 点小跳跃
- 敌对生物生成时概率成为红石/黄金/绿宝石首领（基础光环 + 纹饰装备）
- 蠹虫附身：附近敌对生物获得 Infested，蠹虫消失
- 节肢生态：持节肢杀手剑被动破网、清除 Infested
- 禁忌药水行为：狂化禁盾/剑挡、熔岩之血免疫火焰/点燃/水弱化、虚空潜行丢仇恨+锁 5 心、重力震荡免摔落+落地 AoE
- 荆棘反伤：5 秒内近战攻击者受到等量伤害

### 8. 炼药锅与制箭台
- 炼药锅：灵魂火=洗涤、火焰=熔毁、营火=退火（已按确认表接入）
- 特殊箭矢物品已注册：紫水晶箭、黏液箭、火把箭、风爆箭
- 特殊箭矢命中行为已接入：震动、反弹、插火把、风爆击退
- 制箭台材料减半：`VanillaPlusRecipeOverrideProvider` 直接覆盖原版 `data/minecraft/recipe/arrow.json`
  与 `spectral_arrow.json`（同网格，产出 8 / 2），不再引入并行廉价配方

### 9. 高阶系统（部分）
- 地脉地图：服务端标点与传送逻辑已实现；客户端为手持地图式 HUD（非全屏）
- 考古解锁：新增陶片已注册；炼药锅剥离/砂轮精准剥离已接入解锁检查
- 山羊角结构重置：基础结构外检测与清怪已实现；稀有尖叫羊角超载会额外生成首领小队
- 稀有尖叫羊角：雷击山羊掉落已实现
- 怪物装备映射：按沙漠/雪原/矿井/试炼大厅等环境概率装备
- 转化瞬间隐藏进度：Mob 转化时附近玩家获得隐藏进度（无奖励）
- 末影龙重战：龙息 5 格范围 + 强力缓慢 II；巨大矿脉：铁/铜矿脉 2.5 倍覆盖

### 10. 客户端
- 客户端入口已建立
- 地脉地图已改为“手持地图式 HUD”：屏幕中央浮动地图面板，不捕获鼠标、不随视角乱动（已按你的确认实现）
- 自定义 HUD/粒子/音效：地脉地图 HUD、附魔书释放/特殊箭矢音效与粒子已实现（使用原版资源）

## 最近修复（P0/P1/性能）

- 剑格挡改为独立状态机：右键剑后 4 tick 成功窗口 + 10 tick 失败减伤窗口，不再依赖 `isUsingItem()`
- 狂化禁盾：Mixin `LivingEntity.isBlocking()` 强制返回 false
- 山羊角结构重置：新增附近结构扫描、超载清怪前置、每结构一次持久化（`StructureResetData` SavedData）
- 生存获取链：特殊箭矢配方、考古战利品（陶片）、制图师/牧师 5 级交易、语言文件、Creative Tab
- 附魔书直读：新增 `arrowCost`；无限被动免 XP/免箭矢；无无限时扣除箭矢
- 冰霜行者：真正应用 DeepFrost 效果
- 光谱箭：修正为 2 荧石粉 + 1 箭 = 2 支（真正材料减半）
- 炼药锅：灵魂营火不再同时命中洗涤/退火；消耗一格液体
- 首领：黄金首领改为黄金纹饰；新增光环扩散；首领死亡必掉纹饰头盔
- 危机度：>70 高概率虫蚀；装备概率随危机度每 10 点提升
- 虚空潜行：每 20 tick 清除附近怪物已有仇恨
- 铁砧 XP 封顶 5 级：`AnvilMenuMixin`
- 地脉地图：潜行右键循环选择标点
- Datagen：接入 Tag + Recipe + Model Provider，生成文件进入最终 jar
- 性能：纹饰属性只在变化时重算、附魔查询缓存、蠹虫冷却改内存、熔岩之血效果不重复添加、排除 `.cache`

## 仍可选的后续增强（非阻塞）

- 巨大矿脉 2.5x 尚无新区块抽样统计（缺口 G-5）
- 需要真人客户端驱动的交互冒烟仍未执行（缺口 G-1，详见 `docs/冒烟测试记录.md`；第十轮新增观察点见文末真人实测指南说明）
- ~~地脉地图全屏 UI（G-2）~~、~~横扫破网（G-3）~~、~~铁砧封顶口径（G-6）~~：2026-08-31 用户裁定后已全部实现，见「第十轮」

## 复核收口（2026-08-28）

- 新增 `VanillaPlusSelfTest` 运行时只读自检：`./gradlew runServer -PselfTest` 启动服务端，世界加载后逐项断言 18 项，
  打印 `SELFTEST PASS/FAIL` 后自动 `halt`。当前 **18 passed / 0 failed**，日志无 error/exception。
- `scripts/verify_resources.py` 升级为构建门禁：对照 Loom 缓存中真实 26.2 原版包解析引用，校验物品↔模型↔中英文案、
  模型互异性、配方/模型/纹理/纹饰 id 可解析、进度条件真实性、Mixin 声明与源码双向一致、jar 结构（`.cache` 不入包）。
  已挂在 `build` 上（`verifyResources`），`./gradlew build` 自动执行。
- 本轮修掉两处“代码在、功能死”的失效：
  1. **P0** 重塑配方引用 26.2 已移除的 `minecraft:blade` 纹饰 → 配方文件解析失败 → 锻造台三槽拒收 → 5.1 重塑整体不可用；
  2. **P1** `torch_arrow` 模型把 `minecraft:block/torch` 当作 layer1 → `Unable to bake item model`（物品 atlas 与方块 atlas 混用），
     火把箭无法渲染；改用 `minecraft:item/fire_charge`，并新增 `ATLAS_MISMATCH` 静态规则防复发。
- 其余收口：`SpellDefinition` 补 `Predicate` 重载（3 处编译错误）；危机度掉落与 `Mob#setItemSlot` API 修正；
  转化瞬间改用 `minecraft:impossible`；删除空的 `VanillaPlusMixin`；砂轮 10 级消耗迁入 `VanillaPlusConfig`；
  节肢杀手去除每 tick 实体遍历；9 个新物品全部获得可区分模型与中英文案。

## 全量审查修复轮（2026-08-28 → 08-29）

上一节的 18 项自检已被本轮扩展到 **24 项**；`docs/归档审查/审查结论核实与修复回执-2026-08-28.md`（已归档）记录了审查报告中每条结论的核实过程（含判定为不成立或已过时者）。本轮实际改动：

- **酿造台玩家路径门控（真 P0）**：不祥炼金解锁门原先只作用在 `brew` 上，玩家仍可把不祥之瓶放进槽位开酿。补 `BrewingStandIngredientsSlotMixin#mayPlace`，在原版槽位接受判定处拦截。首版误用 `@Shadow Container container`（该字段属于父类 `Slot`），启动期在 `MenuType.<clinit>` 直接崩溃；改为读继承来的 public 字段后 datagen / 服务端 / 客户端三类启动全部 0 Mixin 错误。
- **配置系统重写**：`SPEC`（键 → 下界/默认/上界）成为唯一事实源，整份 JSON 先解析后一次性落字段，越界夹取、非数字/非有限回退默认、修正项合并成一条日志；删除 `luckMaxSources`、`enchantmentCastCooldownTicks` 两个无人读取的死键，新增 `crisisInfestedChance`（[0,1]）供 `MobMixin` 使用。
- **持久化与一次性发放**：极运标记由静态 map 改为实体自定义数据并在 `AFTER_RESPAWN` 搬运；超载双倍改为 `OverloadResetData` 逐容器记账（打开即消耗、集合有界）；袭击/试炼危机度奖励经 `CrisisReportData` 走真实存档，重启不再重复发放；结构重置键改为“结构类型 + 起点区块”。
- **首领不可刷**：`LeaderHelper` 只接受 `NATURAL`/`CHUNK_GENERATION`/`PATROL`；`forceMakeLeader` 自写标记，使羊角超载首领小队同样必掉纹饰并计入 `LEADER_KILL`。
- **施法不再静默**：法术效果异常按具体附魔 id 记 `error`，已付的经验/箭矢/冷却不退还（避免部分生效后退还构成复制）。
- **性能与读路径**：节肢杀手每 tick 路径在未持附魔武器时早退；`EntityDataHelper.has` 改为只读判断，不再为读一个布尔值 `copyTag()` 整个组件。
- **资源与文案**：5 个自定义药水补齐 20 条物品名键（4 形态 × 5），6 个效果补 18×18 图标（脚本生成，符合原版 `textures/mob_effect/` 约定），两类覆盖都并入 `verifyResources` 门禁；`ArthropodHandler`、`TrimCounts`、`DragonFireballMixin`、`RaidMixin`/`TrialSpawnerMixin` 等处的硬编码与 26.2 命名（`ResourceKey#identifier`、`Entity#get`、`Projectile#getOwner` 返回 `Entity`）已对齐。
- **新增 6 项自检**：战利品倍率不变量（含 NaN 原样放行与不超限拆分）、超载标记往返、危机度一次性发放、结构重置逐实例、首领标记与生成原因门、配置边界与幸运曲线。首跑即抓出两处**测试自身**的错误（写反的断言、按 1.21 常识硬编码的 `clay_ball`=16），修正后 24/24 通过。

仍未闭合的缺口没有变化：需要真人客户端驱动的交互冒烟（G-1/G-4）、矿脉抽样（G-5）、全屏地图 UI（G-2/D-2）、横扫破网（G-3）、铁砧封顶口径（G-6）。

## 全量审查修复轮（2026-08-30 · 第三轮独立复核 + 复审合并）

输入为两份独立报告：`docs/归档审查/全量代码审查报告-2026-08-30-第三轮独立复核.md`（已归档）（1C/2I/6M/2 证伪）与 `docs/归档审查/全量代码审查报告-2026-08-30-复审.md`（已归档）（1I/1M，含对 08-30 早轮 8 项修复的逐条独立复核，全部在位）。两轮互为盲审、findings 无重叠。逐条处置见 `docs/归档审查/审查结论核实与修复回执-2026-08-30.md`（已归档），要点：

- **山羊角重置不再丢玩家物品（C1）**：`StructureChestRefresher` 只刷新"空 + 未改名 + 在清怪 64 格裁剪区内"的容器，且跳过仍持有 lootTable 的箱子；非空容器一律推定玩家财产。代价是部分拾取后的结构箱不再刷新（无法与玩家容器区分，宁少刷不丢物）。
- **荆棘反伤移到 `hurtServer` TAIL**：按返回值门控，无敌帧/无敌目标/濒死不再反伤；格挡因"取消+减免重派发"语义保留在 HEAD。
- **烈焰施法跳过施法者碰撞箱**（抬头不再自燃）；**引雷删除死分支并补 `setCause` 击杀归属**。
- **火把箭 `canSurvive` + 墙面 `WALL_TORCH`**：天花板不再放悬空火把，墙面真正可放。
- **纹饰按完整 Identifier 匹配**（数据包同名材料不再白拿加成）；**过载双倍标记只认容器中心 ORIGIN**（死在箱子上的击杀不再吃标记）；**自检策略断言放宽为 `>=`**。
- **黏液箭恢复真双端预测（复审 N6）**：箭类型经 `AbstractArrow` 新增同步槽复制到客户端（同步槽由 Mixin 在目标类 `<clinit>` 内定义，静态 Accessor 读取），服务端逻辑仍读持久化 custom data；弹着点不再"先插墙再弹出"。空中存档重载的箭客户端侧为普通箭（罕见、纯视觉）。
- **霉运不削减模组倍率**以注释固化为产品口径（如需反向请先定义 <1 因子的收缩语义）。
- 自检 25 → **27**（新增 `special_arrow_synced_type`、`structure_chest_refresher_player_property_guard`）。

仍未闭合的缺口没有变化：需要真人客户端驱动的交互冒烟（G-1，新增黏液箭反弹/墙面火把/抬头施法三个建议观察点）、矿脉抽样（G-5）、全屏地图 UI（G-2）、横扫破网（G-3）、铁砧封顶口径（G-6）。

## 用户裁定追加实现（2026-08-30，同日第二轮）

用户对两处口径作出裁定（详见回执第六节），实现并验证（build + 27 项自检 + 客户端启动全绿）：

- **霉运削减宝藏倍率、至多一半**：UNLUCK 按负等级进入 `LuckManager` 幸运等级；`LuckCalculator` 夹取下限新配置键 `luckBadLuckFloor`（默认 0.5）；`LootLuckScaler` 新增缩减路径（确定性下取整 + 分数部分概率保留），仅作用于幸运白名单物品。
- **结构箱刷新 = 结构内已开箱全部刷新（未取空也刷）**：放弃空/改名启发式，改为 `OpenedChestData` 开箱追踪（接口 Mixin 注入 `unpackLootTable`，loot 表被真实消耗的瞬间记录坐标——玩家容器从不掷表、零误伤）；`StructureChestRefresher` 按结构包围盒重臂追踪集内已加载区块中的容器，刷新后出集、下次开箱再入集。

## 全量审查修复轮（2026-08-30 · 第四轮）

输入为 `docs/归档审查/全量代码审查报告-2026-08-30-第四轮.md`（已归档）（1 Important + 1 Minor，含对前三轮全部历史 finding 的逐条核验：全部闭环、无回归）。用户指令「全修了」，两项当轮修完，自检 27 → **30**：

- **黏液箭反弹死循环（I1，Important）**：反弹保留 60% 速度而原版重力每 tick 0.05，弹跳衰减到极限环后箭每 2-3 tick 重新命中地面——每次命中服务端都播音效粒子，且箭永不进入 inGround（`tickDespawn` 只在 inGround 分支计数，字节码取证）→ 永不消失。修复：`SpecialArrowHandler.shouldBounce` 速度阈值（撞击速度 × 0.6 < 0.15 时交还原版钉地路径），箭最终钉地、可拾取、正常 despawn。回归锁 `slime_arrow_bounce_terminates`。
- **结构箱刷新表映射缺口（M1，Minor）**：映射缺 `shipwreck_beached`（沙滩沉船永不刷新，静默空转）；重置随机选表可把 27 格箱子表配给丛林神庙 9 格发射器（原版 fill 超量丢弃，战利品缩水）。修复：补 `shipwreck_beached`；新增 `pickTableFor`——发射器固定从 `*dispenser` 表选，其余容器保持随机。回归锁 `horn_refresh_picks_size_compatible_table` + `horn_refresh_loot_tables_resolve`（27 个映射战利品表全部经 `reloadableRegistries()` 解析成功）。

仍未闭合的缺口没有变化：需要真人客户端驱动的交互冒烟（G-1，新增建议观察点：黏液箭多次弹跳后最终钉地可拾取、吹号角后沙滩沉船箱子可刷新）、矿脉抽样（G-5）、全屏地图 UI（G-2）、横扫破网（G-3）、铁砧封顶口径（G-6）。

## 全量审查修复轮（2026-08-30 · 第五轮）

输入为 `docs/归档审查/全量代码审查报告-2026-08-30-第五轮.md`（已归档）（候选 2 Important + 6 Minor + 2 证伪；历史五份报告全部核验闭环、无过时未决项）。逐条处置：

- **荆棘反伤在格挡路径永不触发（I1，Important）**：格挡命中在 `hurtServer` HEAD 被 `cir.setReturnValue` 取消，外层 TAIL（反伤）永远到不了，内层又被 `handlingHurt` 守卫跳过——凡被 `CombatManager.handleDamage` 削减的命中反伤次数为 0，与注释和第三轮回执声称的"按外层原始伤害反伤一次"相反。修复：反伤逻辑提取为 `@Unique` 方法，HEAD 重派发分支在守卫复位后按**外层原始伤害**显式反伤一次（仍以原版接受该次伤害为前提），TAIL 保持原语义覆盖未修改命中。每条被接受的命中恰好反伤一次。
- **无限书免箭矢系施法 XP（原候选 I2，经蓝图核对撤回）**：蓝图规则 13 与「无限」被动小节明文规定"对这些附魔书释放的箭矢效果，同时免 XP 消耗"——行为本就是 Spec 裁定，仅补代码注释引用蓝图条款防复发，不改逻辑。
- **Minor 5 项**：`SpellContext.enchantmentLevel` 死组件删除（蓝图施法表为固定数值，无等级缩放）；蠹虫侵占按 `addEffect` 返回值决定自毁（免疫目标如凋灵不再白耗蠹虫且落入重试冷却）；删除无调用者的 `shouldIgnoreAsTarget`；`verify_resources.py` 门禁 fail-closed 化（jar 改 glob 并排除 `-sources` 分类器、注册工厂正则解析 0 条即 `REGISTRY_PATTERN_DRIFT` 报错）；`WorldEventHandler` javadoc 漂移修正（矿脉/龙重战已实现）；自检 `loot_chest_open_tracking` 收尾清理真实 SavedData 写入并修正"只读"措辞。

验证：`build` → `BUILD SUCCESSFUL` + `RESOURCE_VERIFY_OK`；`runServer -PselfTest` → **30 passed / 0 failed**；`runClient` 启动正常 0 Mixin 错误。真人交互冒烟指南见 `docs/真人实测指南.md`（含格挡×荆棘、无限书施法两条新增验证项）。

仍未闭合的缺口没有变化：矿脉抽样（G-5）、全屏地图 UI（G-2）、横扫破网（G-3）、铁砧封顶口径（G-6）、真人交互冒烟（G-1，现可直接按 `docs/真人实测指南.md` 执行）。

## 全量审查修复轮（2026-08-30 · 第六轮）

输入为第六轮独立全量审查（1 Important + 3 Minor，无 Critical；历史五轮闭环声明经抽查属实，唯一例外即下述 I1）。逐条处置见 `docs/归档审查/审查结论核实与修复回执-2026-08-30-第六轮.md`（已归档），要点：

- **火把箭墙面朝向取反（I1，Important）**：`torchFor` 把 `WallTorchBlock.FACING` 设成 `face.getOpposite()`，而原版 `canSurvive` 的支撑检查在 `FACING.getOpposite()` 一侧——朝向指向墙内时，支撑检查落在火把外侧空气格，墙面命中恒不放火把，只有地面命中可用（第三轮回执"墙面真正可放"不成立；该功能属静默失效）。修复：`FACING = face`（命中面法线正是"背离墙指向空气格"的方向）；`torchFor` 开放为 public，新增自检 `torch_arrow_wall_facing` 锁定符号（自检 30 → **31**）。
- **多重射击角度口径统一（M1，Minor）**：实现 ±10°（总 20°）与决策记录"总夹角 30°"、实测指南 30° 冲突，验收矩阵却记 ±10°，三处互相矛盾。按决策记录统一为总夹角 30°：`SpellEffects` 提取 `MULTISHOT_HALF_SPREAD_DEGREES = 15`，`docs/蓝图验收矩阵.md` 同步改为"总夹角 30°（±15°）"。
- **山羊角刷新映射补齐（M2，Minor）**：补 `igloo` 与 7 个废墟门结构 id（`ruined_portal` 本体即 plains 变体 + 6 变体）。26.2 实际命名经原版 jar 核实：`chests/igloo_chest`（非 igloo）、所有废墟门变体共用 `chests/ruined_portal` 一张表；首跑自检 `horn_refresh_loot_tables_resolve` 即抓出 igloo 错名并拦截，修正后 29 张映射表全部解析成功。映射表现覆盖全部带宝箱的原版结构。
- **CI 门禁解释器（M3，Minor）**：`build.yml` 增加 `actions/setup-python@v5`，`verifyResources` 不再依赖 runner 预装 `python` 别名；另将状态文档中失效的 `JAVA_HOME='D:/'` 记录修正为实际可用路径 `D:\运行环境\jdk-zulu25`。

验证：`build` → `BUILD SUCCESSFUL` + `RESOURCE_VERIFY_OK`；`runServer -PselfTest` → **31 passed / 0 failed**（新增 `torch_arrow_wall_facing` PASS）。真人交互冒烟（G-1）仍待执行，新增建议观察点：火把箭墙面命中放墙火把且朝向背离墙、多重射击 3 支箭总夹角约 30°。

## 用户已确认的决策记录

- mod id / 包名：`vanillaplus` / `com.vanillaplus`
- 幸运公式：平滑软上限
- 新内容命名：英文 snake_case
- 纹饰实现：基于原版纹饰数据组件
- 纹饰属性应用：服务端玩家 Tick 增量重算
- 幸运介入战利品：Mixin 生成后乘算数量
- 幸运作用范围：自定义 Tag 白名单
- 剑格挡正面：±60°
- 盾牌耐久：每 10 tick 1 点
- 举盾移速：-50%
- 火焰附加燃烧：4 秒
- 冰冻：使用原版细雪冻结行为
- 激流冲刺：约 10 格
- 风爆升空：向上速度 1.2
- 击退附魔：强度 2.0
- 多重射击：3 支总夹角 30°
- 亡灵/节肢杀手伤害：8 点
- 荆棘反伤：100%
- 附魔书权限：全局隐藏解锁系统，按分类解锁（当前使用占位进度）
- 稀有尖叫羊角：雷击转变山羊获得（不限定避雷针）
- 转化瞬间：仅记录隐藏进度，不给奖励
- 炼药锅组合表：灵魂火=洗涤，火焰=熔毁，营火=退火
- 首领生成概率：线性 + 40 点小跳跃（例如 base 1% + 危机度×0.1%，≥40 额外 +3%）
- 霉运削减宝藏倍率：所有霉运来源叠加至多削弱一半（`luckBadLuckFloor` 默认 0.5，2026-08-30 裁定）
- 山羊角重置刷新对象：玩家在结构中打开过的所有宝藏箱子（未取空也刷新，开箱时记录，2026-08-30 裁定）
- 地脉地图 UI（G-2 裁定，2026-08-31）："体现出来手持、与原版地图类似、但占比要大"——手持放大地图走原版管线，地图平面 ×1.5，HUD 面板移左侧补足跨维度信息
- 铁砧封顶口径（G-6 裁定，2026-08-31）：5 级封顶扩展到所有合并路径（材料修补、附魔合并、重命名），"废除指数级累加"为最高意图
- 横扫破网（G-3 裁定，2026-08-31）：补实现；横扫判定范围与原版横扫受害范围（inflate 1, 0.25, 1）一致
