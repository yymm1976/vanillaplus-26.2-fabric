# VanillaPlus for Minecraft 26.2

Minecraft 26.2 Vanilla+ 整合包 Fabric 模组。

## 环境要求

- Minecraft 26.2
- Fabric Loader 0.19.3
- Fabric API 0.158.0+26.2
- Java 25
- Gradle 约 9.5.1（当前仓库使用 wrapper）

## 构建

```bash
JAVA_HOME='D:/' ./gradlew clean build --no-daemon
```

`JAVA_HOME='D:/'` 选择 JDK 25（`D:\bin\java`）。环境变量默认指向 Zulu 21，不带该前缀会构建失败。

`build` 会在 `jar` 之后自动执行 `verifyResources`（`scripts/verify_resources.py`），校验注册物品↔模型↔中英文案、
配方/模型/纹理/纹饰 id 是否能在真实 26.2 原版包中解析、进度条件是否真实可触发、状态效果图标与药水名称键是否齐全、
Mixin 声明与源码是否双向一致、jar 结构是否干净（`.cache` 不得入包）。

## 运行客户端

```bash
JAVA_HOME='D:/' ./gradlew runClient --no-daemon
```

## 运行服务端

```bash
JAVA_HOME='D:/' ./gradlew runServer --no-daemon
```

## 运行时自检

```bash
JAVA_HOME='D:/' ./gradlew runServer --no-daemon -PselfTest
```

`-PselfTest` 注入 `-Dvanillaplus.selftest=true`：世界加载后 `VanillaPlusSelfTest` 对真实注册表执行 41 项只读断言
（物品、标签、配方产出、酿造路径、村民交易、炼药锅 Dispatcher、进度条件、危机度存档、配置值与边界、战利品倍率不变量、
三张 SavedData 的编解码往返、首领标记与生成原因门、横扫破网判定盒、铁砧封顶夹取与同步、抗性降低预算、碎裂药水酿造链、凋灵蓝头曲线与冲锋白名单等），逐项打印 `SELFTEST PASS/FAIL`，随后服务端自行退出。
仅在该属性存在时触发，不影响正常启动，也不会向世界里加入任何实体或改动存档。

## 数据生成

```bash
JAVA_HOME='D:/' ./gradlew runDatagen --no-daemon
```

生成内容写入 `src/main/generated`，随 `processResources` 进入最终 jar（`.cache` 已排除）；
入口为 `com.vanillaplus.datagen.VanillaPlusDataGenerator`。

## 配置

首次运行会在 `config/vanillaplus.json` 生成默认配置，所有可调数值改完后重启生效。

每个键都在 `VanillaPlusConfig.SPEC` 里声明了区间与默认值，解析遵循固定契约：整份文件先解析、再一次性落字段；
越界取边界值、非数字或非有限回退默认；实际发生的修正合并成一条启动日志。未知键（含已删除的键）只会被提示并忽略，
不会让文件后半部分的值失效。

## 已实现 / 未实现

- `docs/蓝图验收矩阵.md`：逐条蓝图要求的实现与运行时证据，末尾含「缺口 → Phase 映射」与「决策点与偏差记录」。
- `docs/冒烟测试记录.md`：实际执行过的命令、退出码与日志原文；需要真人客户端输入的项明确标注“未执行”。
- `IMPLEMENTATION_STATUS.md`：实现清单与本轮复核收口记录。
- `docs/设计蓝图增补-v0.10-凋灵危机与抗性攻防.md`：v0.10 增补（抗性降低效果、碎裂药水、凋灵危机行为）的设计与裁定记录。
- `docs/归档审查/`：九轮全量审查报告与回执原件（已归档，含轮次索引与防复发要点；正文结论收口于上两份文档）。

## License

本项目基于官方 Fabric 模板，模板部分为 CC0；新增代码按项目 LICENSE 管理。
