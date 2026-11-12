package com.vanillaplus.datagen;

import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider.TranslationBuilder;

/** Operation labels shared by generated language assets. */
final class KnowledgeUiTexts {
	private KnowledgeUiTexts() {}
	static void add(TranslationBuilder builder, boolean chinese) {
		String[][] entries = {
			{"vanillaplus.xp_source.named", "%s · %s 点", "%s · %s XP"},
			{"vanillaplus.advancement.pages", "%s/%s 页 · 滚轮翻页", "%s/%s · scroll for more"},
			{"vanillaplus.strip.levels", "10 级 ↻", "10 lv ↻"},
			{"vanillaplus.strip.points", "160 点 ↻", "160 XP ↻"},
			{"vanillaplus.strip.source", "费用来源：%s（点击切换）", "Pay from: %s (click to cycle)"},
			{"vanillaplus.strip.personal", "个人等级", "personal levels"},
			{"vanillaplus.strip.down", "下方经验锅", "cauldron below"},
			{"vanillaplus.strip.up", "上方经验锅", "cauldron above"},
			{"vanillaplus.strip.north", "北侧经验锅", "north cauldron"},
			{"vanillaplus.strip.south", "南侧经验锅", "south cauldron"},
			{"vanillaplus.strip.west", "西侧经验锅", "west cauldron"},
			{"vanillaplus.strip.east", "东侧经验锅", "east cauldron"},
			{"vanillaplus.advancement.claim", "领取补助", "Claim materials"},
			{"vanillaplus.advancement.project", "合作项目", "Cooperative project"},
			{"vanillaplus.coop.title", "灵魂装置共同实践", "Soul collector project"},
			{"vanillaplus.coop.create", "建立自己的项目", "Create a project"},
			{"vanillaplus.coop.join", "加入 %s 的项目", "Join %s's project"},
			{"vanillaplus.coop.contribute", "提交 1 个%s", "Submit 1 %s"},
			{"vanillaplus.coop.submitted", "%s已提交", "%s submitted"},
			{"vanillaplus.coop.collector", "指定 %s 领取材料与首批产出", "Designate %s as recipient"},
			{"vanillaplus.coop.designated", "当前领取人：%s", "Recipient: %s"},
			{"vanillaplus.coop.materials", "领取已提交的三份原材料", "Collect the three submitted inputs"},
			{"vanillaplus.coop.build", "领取人搭建装置，知情者启用后灌瓶", "Recipient builds; enable and bottle"},
			{"vanillaplus.coop.completed", "共同实践已完成，首批产出归指定领取人", "Completed; first batch belongs to recipient"},
			{"vanillaplus.coop.input.catalyst", "幽匿催发体", "sculk catalyst"},
			{"vanillaplus.coop.input.cauldron", "炼药锅", "cauldron"},
			{"vanillaplus.coop.input.bottle", "空玻璃瓶", "glass bottle"},
			{"vanillaplus.commission.title", "地脉代办 · 木桶付款后工作时接单", "Commission: pay barrel, accepted at work"},
			{"vanillaplus.commission.barrel", "接入木桶 %s, %s, %s · 1 绿宝石块", "Use barrel %s, %s, %s - 1 emerald block"}
		};
		for (String[] entry : entries) builder.add(entry[0], entry[chinese ? 1 : 2]);
	}
}
