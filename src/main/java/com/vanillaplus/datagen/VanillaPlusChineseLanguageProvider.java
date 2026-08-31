package com.vanillaplus.datagen;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import net.minecraft.core.HolderLookup;

import java.util.concurrent.CompletableFuture;

public class VanillaPlusChineseLanguageProvider extends FabricLanguageProvider {
	public VanillaPlusChineseLanguageProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
		super(output, "zh_cn", registriesFuture);
	}

	@Override
	public void generateTranslations(HolderLookup.Provider registryLookup, TranslationBuilder builder) {
		builder.add("itemGroup.vanillaplus", "VanillaPlus");
		builder.add("item.vanillaplus.amethyst_arrow", "紫水晶箭");
		builder.add("item.vanillaplus.slime_arrow", "黏液箭");
		builder.add("item.vanillaplus.torch_arrow", "火把箭");
		builder.add("item.vanillaplus.wind_burst_arrow", "风爆箭");
		builder.add("item.vanillaplus.ley_line_map", "地脉地图");
		builder.add("item.vanillaplus.lost_alchemy_notes", "失传炼金笔记");
		builder.add("item.vanillaplus.cauldron_flame_sherd", "炼药锅火焰纹样陶片");
		builder.add("item.vanillaplus.sword_book_sherd", "剑与书纹样陶片");
		builder.add("item.vanillaplus.rare_goat_horn", "稀有尖叫羊角");
		builder.add("effect.vanillaplus.frenzy", "狂化");
		builder.add("effect.vanillaplus.lava_blood", "熔岩之血");
		builder.add("effect.vanillaplus.void_cloak", "虚空潜行");
		builder.add("effect.vanillaplus.gravity_shift", "重力震荡");
		builder.add("effect.vanillaplus.deep_frost", "深层冰冻");
		builder.add("effect.vanillaplus.thorns_aura", "荆棘反伤");
		builder.add("effect.vanillaplus.vulnerability", "抗性降低");

		addPotionForms(builder, "frenzy", "狂化");
		addPotionForms(builder, "lava_blood", "熔岩之血");
		addPotionForms(builder, "void_cloak", "虚空潜行");
		addPotionForms(builder, "gravity_shift", "重力震荡");
		addPotionForms(builder, "extreme_luck", "极运");
		addPotionForms(builder, "sundering", "碎裂");
		addPotionForms(builder, "long_sundering", "长效碎裂");
		addPotionForms(builder, "strong_sundering", "强效碎裂");

		builder.add("vanillaplus.hud.broken", "损坏");
		builder.add("vanillaplus.hud.ley_line_map.title", "地脉地图");
		builder.add("vanillaplus.hud.ley_line_map.waypoints", "标点：%s");
		builder.add("vanillaplus.hud.ley_line_map.selected", "当前：%s");
		builder.add("vanillaplus.hud.ley_line_map.dimension", "维度：%s");
		builder.add("vanillaplus.hud.ley_line_map.distance", "距离：%s");
		builder.add("vanillaplus.hud.ley_line_map.other_dimension", "距离：另一个维度");
		builder.add("vanillaplus.hud.ley_line_map.mark_hint", "右键地面标点");
		builder.add("vanillaplus.hud.ley_line_map.cycle_hint", "潜行右键切换标点");
		builder.add("vanillaplus.book.alchemy_notes.page1",
				"平凡的药水，加一只新鲜的兔子脚——运气要的从来就这么点。\n\n"
						+ "不祥之瓶也不全是灾祸。活过一场袭击之后，它还能继续酿：\n"
						+ "· 力量 → 狂化\n· 抗火 → 熔岩之血\n· 隐身 → 虚空潜行\n· 跳跃 → 重力震荡\n· 幸运 → 极运");
		builder.add("vanillaplus.book.alchemy_notes.page2",
				"这笔交易的每一页，背面都写着代价。\n\n"
						+ "狂化烧的是挥剑的那条手臂；熔岩之血喝掉它替你护住的那层皮；"
						+ "虚空潜行在你被看见的一瞬结束；重力震荡会向落地的地面讨要回响；"
						+ "极运之后无缝接上的，是五分钟这辈子最坏的运气。");
		builder.add("vanillaplus.crisis.warning.40", "空气中弥漫着危险的气息……");
		builder.add("vanillaplus.crisis.warning.70", "世界正在变得异常狂躁……");
		builder.add("tag.item.vanillaplus.luck_basic_loot", "幸运基础物资");
		builder.add("tag.item.vanillaplus.equipment", "装备");
		builder.add("tag.item.vanillaplus.reforge_materials", "重塑材料");
	}

	/**
	 * 原版按 {@code <物品 id>.effect.<药水名>} 组装药水显示名，
	 * 因此每种形态都要单独给一把键。
	 */
	private static void addPotionForms(TranslationBuilder builder, String potion, String name) {
		builder.add("item.minecraft.potion.effect." + potion, name + "药水");
		builder.add("item.minecraft.splash_potion.effect." + potion, "喷溅型" + name + "药水");
		builder.add("item.minecraft.lingering_potion.effect." + potion, "滞留型" + name + "药水");
		builder.add("item.minecraft.tipped_arrow.effect." + potion, name + "之箭");
	}
}
