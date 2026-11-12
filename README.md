# VanillaPlus for Minecraft 26.2

Minecraft 26.2 Vanilla+ 整合包 Fabric 模组。

## 环境要求

- Minecraft 26.2
- Fabric Loader 0.19.3
- Fabric API 0.158.0+26.2
- Java 25
- Gradle 约 9.5.1（当前仓库使用 wrapper）

## 编译与打包

```powershell
$env:JAVA_HOME = 'D:\运行环境\jdk-zulu25'
.\gradlew.bat compileJava compileClientJava jar --offline --console=plain
```

其他电脑请使用自己的 JDK 25 路径。产物为 `build/libs/vanillaplus-1.0.0.jar`，包含主端、客户端、生成资源及仓库现有格挡动画运行库，无需另装 Player Animation Library。

## 运行客户端

```bash
JAVA_HOME='D:/运行环境/jdk-zulu25' ./gradlew runClient --no-daemon
```

## 运行服务端

```bash
JAVA_HOME='D:/运行环境/jdk-zulu25' ./gradlew runServer --no-daemon
```

## 数据生成

```bash
JAVA_HOME='D:/运行环境/jdk-zulu25' ./gradlew runDatagen --no-daemon
```

生成内容写入 `src/main/generated`，随 `processResources` 进入最终 jar（`.cache` 已排除）；
入口为 `com.vanillaplus.datagen.VanillaPlusDataGenerator`。

## 配置

首次运行会在 `config/vanillaplus.json` 生成默认配置，所有可调数值改完后重启生效。

每个键都在 `VanillaPlusConfig.SPEC` 里声明了区间与默认值，解析遵循固定契约：整份文件先解析、再一次性落字段；
越界取边界值、非数字或非有限回退默认；实际发生的修正合并成一条启动日志。未知键（含已删除的键）只会被提示并忽略，
不会让文件后半部分的值失效。

## 当前实现

- [当前项目审查与修复（2026-10-08）](docs/当前项目审查与修复-2026-10-08.md)：当前完成度、修复内容及实现边界。
- [v0.12 实现说明](docs/VanillaPlus-v0.12-实现说明.md)：知识线、物资领取、加工、合作项目与多人归属。
- [正式设计蓝图](docs/Minecraft-26.2-VanillaPlus-设计蓝图.md)：完整设计依据。

知识由实际条件自动解锁，成就显示条件累计进度，补助须在 VanillaPlus 成就页签点击“领取补助”。长操作说明可在悬停节点时滚轮翻页；全部主线完成后授予整体纪念节点。

## License

本项目基于官方 Fabric 模板，模板部分为 CC0；新增代码按项目 LICENSE 管理。


## 聚落与深渊生态扩展（2026-09-04）

已加入聚落罢工与钟楼祈福、工匠修补优惠、大师村民木桶订单、副手潮涌核心、潮湿穿刺与电链、神殿强化守卫者、壁垒重盾、液态经验、诅咒洗净、防水火把及战术雪球/潜影贝飞弹弹反。

- 壁垒重盾：锻造台留空模板槽，放入盾牌 + 沉重核心。
- 防水火把：蜜脾 + 火把无序合成，可在水下墙壁放置。
- 地脉代办：与该职业大师成交后，潜行使用大师并选择工作站旁的木桶。桶内投入 1 绿宝石块，工作时接单，下一工作日交付 64 建材。
- 液态经验：有相应知识者持空瓶潜行使用催发体正上方的空锅以启用，再收魂并用空瓶批量取出；合作项目须主动创建或加入并实际提交材料。
- 洗净诅咒：完成炼药锅考古，在灵魂火上方水锅中浸洗，消耗 15 级经验，保留普通附魔。

触发条件、数值与实现默认映射见 [设计蓝图 7.5–7.10](docs/Minecraft-26.2-VanillaPlus-设计蓝图.md)。

精准剥离：在原版砂轮输入槽放附魔装备与普通书，结果区选择个人 10 级或指定相邻经验锅的 160 点，取出时结算。
