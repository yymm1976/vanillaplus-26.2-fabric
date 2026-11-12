package com.vanillaplus.datagen;

import com.vanillaplus.knowledge.KnowledgeGraph;
import com.vanillaplus.knowledge.KnowledgeNode;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Player-facing text for every knowledge node, Chinese first (design 2.2:
 * "中文以正式设计为准").
 *
 * <p>Each node carries three texts on purpose: the clue shown before completion
 * gives a direction without the answer, and the done text lists the exact
 * operation, recipe, cost and limit — design 2.1.3 forbids hiding a cost once
 * the player already owns the ability, and 2.1.4 forbids repeating a clue in
 * chat, the action bar, item tooltips or a written book.
 */
public final class KnowledgeTexts {
	private KnowledgeTexts() {
	}

	public record Text(String zhTitle, String zhClue, String zhDone,
			String enTitle, String enClue, String enDone) {
	}

	private static final Map<String, Text> TEXTS = build();

	public static Map<String, Text> all() {
		return TEXTS;
	}

	private static Map<String, Text> build() {
		Map<String, Text> map = new LinkedHashMap<>();

		map.put(KnowledgeGraph.ROOT, new Text("世界知识与探索", "经历会留下知识。",
				"世界知识的分支入口：附魔、工艺、聚落、不祥、声学、深渊。",
				"World Knowledge", "Experience leaves knowledge behind.",
				"Entry to the six branches: Enchanting, Crafting, Settlement, Ominous, Acoustics, Abyss."));

		map.put(KnowledgeGraph.BRANCH_ENCHANT, new Text("附魔", "书页上的字，能被读出来。",
				"附魔分支：直读分组、三类转化见证与无限免耗。",
				"Enchanting", "The words on a page can be read aloud.",
				"Enchanting branch: casting groups, the three conversion witnesses and the infinity waiver."));
		map.put(KnowledgeGraph.BRANCH_CRAFT, new Text("工艺", "炉火与水能改变材料。",
				"工艺分支：退火、熔毁、精准剥离与诅咒洗涤。",
				"Crafting", "Fire and water change what a material is.",
				"Crafting branch: annealing, melting, precise stripping and curse washing."));
		map.put(KnowledgeGraph.BRANCH_SETTLEMENT, new Text("聚落", "村庄里也有手艺和生意。",
				"聚落分支：交易、大师联系、地脉地图与牧师笔记。",
				"Settlement", "A village keeps its trades and its crafts.",
				"Settlement branch: trade, master contacts, the ley line map and the priest's notes."));
		map.put(KnowledgeGraph.BRANCH_OMEN, new Text("不祥", "不祥之物也有另一面。",
				"不祥分支：不祥炼金、不祥药剂与末影龙之后的权限。",
				"Ominous", "The ominous has another side.",
				"Ominous branch: unkind alchemy, unkind brews and what the dragon leaves behind."));
		map.put(KnowledgeGraph.BRANCH_ACOUSTICS, new Text("声学", "角声与试炼留下回声。",
				"声学分支：普通试炼、羊角重置与重盾。",
				"Acoustics", "Horns and trials leave an echo.",
				"Acoustics branch: the normal trial, the horn reset and the bulwark shield."));
		map.put(KnowledgeGraph.BRANCH_ABYSS, new Text("深渊", "水下的东西也有尽头。",
				"深渊分支：随身潮涌、神殿仪式与灵魂收集装置。",
				"Abyss", "What lives underwater has an end too.",
				"Abyss branch: the personal conduit, the temple rite and the soul collector."));

		map.put("conversion/cold", new Text("寒中异变", "严寒里待得太久，生物的模样也会改变。",
				"亲眼见证一次寒冷造成的成功转化：32 格内、视线无遮挡、目标处于视野中。",
				"Changed by Cold", "Stay in the cold long enough and a creature changes.",
				"Witness one successful cold conversion within 32 blocks, unobstructed and in view."));
		map.put("conversion/drown", new Text("没入水后", "水下的僵尸还在活动，却渐渐变了模样。",
				"亲眼见证一次溺水造成的成功转化：32 格内、视线无遮挡、目标处于视野中。",
				"After the Water", "A zombie underwater still moves - and slowly changes.",
				"Witness one successful drowning conversion within 32 blocks, unobstructed and in view."));
		map.put("conversion/lightning", new Text("雷击之后", "闪电过后，眼前的生物已不再一样。",
				"亲眼见证一次雷击造成的成功转化：32 格内、视线无遮挡、目标处于视野中。",
				"After the Bolt", "After the lightning, the creature before you is no longer the same.",
				"Witness one successful lightning conversion within 32 blocks, unobstructed and in view."));

		map.put("enchant/book", new Text("书上的附魔", "有些附魔留在书上，还没有落到装备上。",
				"获得任意附魔书。附魔书可拾取、交易或接受赠送。",
				"Enchantments on Paper", "Some enchantments stay on the page instead of the gear.",
				"Obtain any enchanted book; it may be picked up, traded for or given to you."));
		map.put("enchant/read", new Text("读出力量", "附魔台让文字有了用处，书页也保留着它的力量。",
				"获得过附魔书，并亲自在附魔台完成一次附魔，开放基础直读：击退、横扫之刃、火矢、多重射击、穿透。"
						+ "手持对应附魔书右键释放，不消耗书。",
				"Read Aloud", "The table puts the words to use; the page keeps the power.",
				"Obtain an enchanted book and personally finish one enchantment at an enchanting table to open the "
						+ "basic group: Knockback, Sweeping Edge, Flame, Multishot, Piercing. Use the corresponding "
						+ "enchanted book in either hand; the book is not consumed."));
		map.put("enchant/element", new Text("环境留下的变化", "寒冷、水和雷电，有时会改变生物的模样。",
				"完成寒冷、溺水或雷击三类转化见证中的任意一种，开放元素直读：火焰附加、冰霜行者、引雷、水下呼吸。",
				"Changed by the World", "Cold, water and lightning sometimes change what a creature is.",
				"Finish any one of the three conversion witnesses to open the elemental group: Fire Aspect, "
						+ "Frost Walker, Channeling, Respiration."));
		map.put("enchant/motion", new Text("借风而行", "试炼里的风，会把站稳的人也掀离地面。",
				"完成普通试炼刷怪笼的一轮实际挑战，开放位移直读：激流、风爆。",
				"Ride the Wind", "The wind inside a trial lifts even a steady stance.",
				"Finish one real round of a normal trial spawner to open the motion group: Riptide, Wind Burst."));
		map.put("enchant/soul", new Text("留在书里", "装备会失去形体，附魔却能留下。",
				"首次精准剥离成功后开放灵魂直读：抢夺、亡灵杀手、节肢杀手、荆棘。装备被销毁，首个附魔转入书。"
						+ "首次完成赠 1 本普通书。",
				"Left on the Page", "The gear loses its shape; the enchantment stays.",
				"Finish one precise strip to open the soul group: Looting, Smite, Bane of Arthropods, Thorns. "
						+ "The gear is destroyed and its first enchantment moves to a book. The first one also grants "
						+ "1 plain book."));
		map.put("enchant/infinity", new Text("箭无虚耗", "弓上的无限，也许不只认得弓弦。",
				"掌握元素、位移、灵魂三组中的任意两组，并取得过无限附魔书，即掌握此知识。"
						+ "施放时仍须在物品栏中携带无限书，火矢、多重射击、穿透才免箭矢与经验；冷却照常。",
				"A Missless Quiver", "The infinity on a bow may not only know bowstrings.",
				"Master any two advanced groups and obtain an Infinity book to learn this ability. Carry an Infinity "
						+ "book when casting to waive arrows and experience for Flame, Multishot and Piercing. Cooldowns still apply."));
		map.put("enchant/finale", new Text("附魔之径", "书页上的力量，已经被你走完一遍。",
				"掌握基础、元素、位移、灵魂四组直读并取得无限免耗。附魔分支的纪念节点。",
				"Path of Enchantment", "You have walked the whole length of the page.",
				"Own all four casting groups and the infinity waiver. Memorial node of the Enchanting branch."));

		map.put("craft/forge_water", new Text("炉火与水", "铁在炉里成形，出炉后还要冷却。",
				"亲自从普通熔炼中取出铁锭，并亲手给炼药锅装过一次水，两项经历可先行累计，"
						+ "不消耗铁锭。完成后同时解锁退火与熔毁。",
				"Fire and Water", "Iron takes shape in the furnace and still has to cool afterwards.",
				"Personally take an iron ingot out of an ordinary smelt and personally fill a cauldron with water. "
						+ "Both may be gathered in any order and neither consumes the ingot. Together they open "
						+ "annealing and melting."));
		map.put("craft/anneal", new Text("修旧如初", "炉边的旧工具，还没有到丢弃的时候。",
				"把受损装备放进装有水的炼药锅、下方点燃营火，消耗 1 级经验与一层水，恢复 50 点耐久。"
						+ "损坏装备先按原有重塑处理。首次完成赠 1 铁锭。",
				"Good as New", "The old tool by the fire is not ready to be thrown away.",
				"Put damaged gear in a water cauldron over a lit campfire: 1 experience level and one water layer "
						+ "restore 50 durability. Broken gear is reforged first, as before. The first one also grants "
						+ "1 iron ingot."));
		map.put("craft/melt", new Text("物尽其用", "用不上的装备，也留着当初打造它的材料。",
				"把装备放进装有水的炼药锅、下方点燃普通火，消耗装备与一层水；按核心材料原配方用量 N 与剩余"
						+ "耐久比例 r 返还 floor(N×(0.25＋0.25r))，最多一半。头盔、胸甲、护腿、靴子的 N 为 "
						+ "5、8、7、4，剑 2，镐斧 3，锹 1，锄 2；有粒状单位的材料按粒向下取整。不返还模板、木棍、"
						+ "沉重核心或下界合金升级材料，下界合金装备按钻石底材结算。普通附魔每级返 2 点经验，"
						+ "诅咒不计；没有任何可回收产物时不销毁物品也不耗水。",
				"Nothing Wasted", "Gear you no longer need still holds the material it was made of.",
				"Put gear in a water cauldron over ordinary fire: the item and one water layer are consumed, and the "
						+ "core material is returned as floor(N x (0.25 + 0.25r)) where N is the recipe amount and r the "
						+ "remaining durability ratio, capped at half. N is 5/8/7/4 for helmet/chest/legs/boots, 2 for a "
						+ "sword, 3 for pickaxe and axe, 1 for a shovel, 2 for a hoe; materials with a nugget unit round "
						+ "down to nuggets. Templates, sticks, heavy cores and netherite upgrade material are never "
						+ "returned; netherite gear settles on its diamond base. Ordinary enchantments return 2 experience "
						+ "points per level, curses none. With nothing recoverable the item is not destroyed and no water "
						+ "is spent."));
		map.put("craft/strip", new Text("剑与书", "陶片上的剑与书，指向了同一门手艺。",
				"取得剑与书纹样陶片，在成就界面主动研究。研究检查整组凭证、不消耗、不收取经验，"
						+ "开放砂轮精准剥离：把附魔装备与普通书放入两格输入槽，在结果区选择个人 10 级或一口六面相邻经验锅的 160 点。"
						+ "取出成品时装备销毁、首个附魔转书；费用不足不处理、不混付、不自动换源。",
				"Sword and Book", "The sword and the book on the sherd point at one craft.",
				"Hold the Sword & Book sherd and study it in the advancement screen. Studying checks the whole set, "
						+ "consumes nothing and costs no experience; it opens precise grindstone stripping, which "
						+ "takes enchanted gear and a plain book in the input slots. Select 10 personal levels or 160 points from "
						+ "one face-adjacent XP cauldron beside the result. Taking the result destroys the gear and transfers its "
						+ "first enchantment. Insufficient funds consume nothing; sources never mix or change automatically."));
		map.put("craft/wash", new Text("洗去束缚", "火下的锅与装备上的束缚，曾被刻在一起。",
				"取得炼药锅火焰纹样陶片，在成就界面主动研究。研究检查整组凭证、不消耗、不收取经验，"
						+ "开放诅咒洗涤。",
				"Washed Free", "The cauldron over fire and the binding on gear were once carved together.",
				"Hold the Cauldron Flame sherd and study it in the advancement screen. Studying checks the whole set, "
						+ "consumes nothing and costs no experience; it opens curse washing."));
		map.put("craft/wash_done", new Text("附魔仍在", "去掉束缚，不一定要抹去装备的一切。",
				"首次洗涤成功：灵魂火下的水锅消耗一层水与 15 级个人经验，或一口相邻经验锅的 315 点，"
						+ "清除诅咒并保留其余附魔。完成前不扣费。",
				"Still Enchanted", "Removing a binding does not have to erase everything else.",
				"First successful wash: a water cauldron over soul fire spends one water layer and 15 personal levels, "
						+ "or 315 points from one adjacent experience cauldron, removing curses while keeping the rest. "
						+ "Nothing is charged before the operation actually runs."));
		map.put("craft/finale", new Text("匠人之道", "炉火、砂轮与水，都是同一双手的活计。",
				"完成退火、熔毁、精准剥离与诅咒洗涤的实际操作。工艺分支的纪念节点。",
				"Way of the Artisan", "Fire, grindstone and water are all the work of one pair of hands.",
				"Perform annealing, melting, precise stripping and curse washing. Memorial node of the Crafting branch."));


		map.put("settlement/trade", new Text("做笔生意", "一次交易，能认得一位邻居。",
				"与普通村民完成一次交易，预览大师联系与聚落相关实践。",
				"A Bit of Business", "One trade is enough to know a neighbour.",
				"Finish one ordinary trade with a villager to preview the master contacts and the settlement practices."));
		map.put("settlement/master", new Text("行家的生意", "有些生意，要等对方真正熟悉自己的手艺。",
				"与某职业的大师村民完成一笔普通交易，开放该职业的大师委托；每位职业分别记录，"
						+ "普通商品成交即可，不要求先购买尚未开放的地图或笔记。潜行使用该大师并选择工作站旁的一口木桶，"
						+ "桶内投入 1 绿宝石块，工作时接单，下一工作日向原桶交付 64 建材；装满时保留订单。",
				"A Master's Business", "Some trade waits until the other side truly knows their craft.",
				"Finish one ordinary trade with a master of a profession to open that profession's commissions. Each "
						+ "profession is recorded separately, and any ordinary sale counts - you never have to buy the "
						+ "not-yet-open map or notes first. Sneak-use the master and choose one job-site barrel. Deposit "
						+ "one emerald block there; acceptance happens during work and 64 building blocks arrive next working day. "
						+ "A full barrel keeps its paid order."));
		map.put("settlement/map", new Text("走过的地方", "制图师画下的路，也需要有人走过。",
				"与大师制图师交易，并亲自进入过三种不同种类的真实结构。重复进入同类的不同建筑只算一种，"
						+ "不能以查看地图或他人分享的坐标替代。完成后开放地脉地图交易与传送。",
				"Where You Have Been", "The roads a cartographer draws still need someone to walk them.",
				"Trade with a master cartographer and personally enter three different kinds of real structure. "
						+ "Entering another building of the same kind counts once, and reading a map or someone else's "
						+ "coordinates does not count at all. This opens ley line map trading and teleporting."));
		map.put("settlement/priest", new Text("牧师的收藏", "牧师的收藏中，也有不再常见的做法。",
				"与大师牧师完成一次普通交易，开放失传炼金笔记的交易。笔记只提供相关成就的预览资格，"
						+ "不直接授予知识。",
				"The Priest's Collection", "A priest keeps recipes that are no longer common.",
				"Finish one ordinary trade with a master cleric to open trading for the lost alchemy notes. The notes "
						+ "only grant preview rights to the related nodes, never the knowledge itself."));
		map.put("settlement/village", new Text("熟悉的村庄", "钟、炉火与货物，见证着村庄的一天。",
				"实际受过钟楼祈福、使用过工匠修补，并完成过一次大师交付。分支纪念，不新增增益。",
				"A Village You Know", "Bell, forge and cargo mark out a village day.",
				"Receive a bell blessing, use an artisan repair and complete one master delivery. A branch memorial "
						+ "with no added bonus."));

		map.put("omen/raid", new Text("劫后余物", "劫掠留下的瓶子，还能送到酿造台旁。",
				"完成一次击退劫掠（沿用原版进度），开放不祥炼金：不祥之瓶可以进入酿造台。",
				"What the Raid Leaves", "The bottle a raid leaves behind still belongs beside a brewing stand.",
				"Finish one raid victory, using the original advancement. This opens unkind alchemy: an ominous "
						+ "bottle may be placed in a brewing stand."));
		map.put("omen/brew", new Text("另一种药效", "同一瓶药，经过不祥之物会有另一面。",
				"实际酿成一种不祥药剂。",
				"The Other Effect", "The same potion has another face once the ominous touches it.",
				"Actually brew one unkind potion."));
		map.put("omen/dragon", new Text("结束之后", "龙倒下以后，还有地方能回应更响的角声。",
				"沿用末影龙完成进度，开放附魔金苹果合成与超载结构重置。",
				"After the End", "Once the dragon is down, somewhere still answers a louder horn.",
				"Using the original dragon advancement, this opens enchanted golden apple crafting and the overload "
						+ "structure reset."));
		map.put("omen/finale", new Text("劫后的日子", "瓶子、药水与那条龙，连成了同一条路。",
				"完成不祥分支的三项记录。不祥分支的纪念节点。",
				"The Days After", "The bottle, the brew and the dragon form one road.",
				"Finish the three records of the Ominous branch. Memorial node of the Ominous branch."));

		map.put("acoustics/trial", new Text("试炼归来", "试炼留下的收获，也能用在别处。",
				"完成普通试炼刷怪笼的一轮实际挑战，不以靠近刷怪笼或进入大厅替代。一次记录同时开放"
						+ "位移直读与制箭台上的四种特殊箭装配。",
				"Back from the Trial", "What a trial leaves behind is useful elsewhere too.",
				"Finish one real round of a normal trial spawner - standing near the spawner or entering the hall "
						+ "does not count. One record opens both the motion casting group and the four special arrows "
						+ "at the fletching table."));
		map.put("acoustics/horn", new Text("角声再起", "空下来的地牢，未必会一直安静。",
				"完成普通试炼并取得羊角，开放常规结构重置。每座结构只能重置一次，常规与超载共用该限制，"
						+ "仍需站在结构外并满足原有条件。",
				"The Horn Again", "An emptied dungeon does not have to stay quiet.",
				"Finish a normal trial and obtain a goat horn to open the regular structure reset. Each structure "
						+ "resets once, that limit is shared with the overload reset, and the original requirements "
						+ "still apply."));
		map.put("acoustics/bulwark", new Text("沉重之盾", "这份重量，也能用来守住身前。",
				"取得沉重核心，开放重盾锻造，不追加试炼次数要求。锻造台模板槽留空，盾牌与沉重核心各 1 个；"
						+ "保留盾牌数据。举盾时不能水平移动或上升，正面挡住劫掠兽使其停顿 2 秒，免疫斧头禁盾。",
				"The Heavy Shield", "That weight can guard what stands in front of you.",
				"Obtain a heavy core. Smith with an empty template slot, 1 shield and 1 heavy core, preserving shield data. "
						+ "Raising it stops horizontal movement and ascent; blocking a ravager staggers it for 2 seconds. Axes cannot disable it."));
		map.put("acoustics/finale", new Text("角与回声", "角声、试炼与那一面盾，都已经在你手上。",
				"完成声学分支的三项记录。声学分支的纪念节点。",
				"Horn and Echo", "Horn, trial and shield are all in your hands.",
				"Finish the three records of the Acoustics branch. Memorial node of the Acoustics branch."));

		map.put("abyss/conduit", new Text("水中之眼", "核心照顾的，不只是放下它的那片水。",
				"亲自使潮涌核心从未激活进入激活状态后，副手持核心使自身与 8 格内实体获得隐性潮湿，"
						+ "不等同于原版潮涌能量药效；收起后最多约半秒失效。",
				"Eye in the Water", "The core looks after more than the water it was placed in.",
				"Personally activate a conduit, then hold a core in the offhand to make yourself and entities within "
						+ "8 blocks implicitly wet. This does not grant vanilla Conduit Power. It expires within about half a second after putting it away."));
		map.put("abyss/temple", new Text("神殿回声", "海绵留在神殿深处，水中的声音也在那里停留。",
				"激活过潮涌核心，并在真实神殿内击败远古守卫者，开放神殿声学仪式。每座神殿唤醒一次，"
						+ "不消耗核心与角。",
				"Echo of the Temple", "The sponge stays deep in the monument, and so does the sound in the water.",
				"Have activated a conduit and defeat an elder guardian inside a real ocean monument to open the "
						+ "temple rite. Each monument awakens once and spends neither core nor horn."));
		map.put("abyss/soul", new Text("留住余息", "催发体周围的幽匿，总在生物死去后蔓延。",
				"到过远古城市、取得催发体，并亲眼见证它吸收一次死亡经验。目击需 32 格内、无遮挡且处于视野中。"
						+ "在催发体正上方放空炼药锅，持空玻璃瓶潜行使用空锅启用，不耗瓶。普通右键用空瓶灌装；"
						+ "任何玩家均可取用。拆换关键方块须重新启用，满锅或未启用时仍按原版扩散幽匿。",
				"Keep the Last Breath", "The sculk around a catalyst always spreads after something dies.",
				"Visit an ancient city, obtain a catalyst and witness it absorb death experience within 32 blocks, "
						+ "unobstructed and in view. Put an empty cauldron directly above a catalyst, then sneak-use it with "
						+ "an empty glass bottle to enable without consuming the bottle. Anyone may bottle with normal use. "
						+ "Replacing either block requires enabling again; a full or disabled collector leaves vanilla sculk spread intact."));
		map.put("abyss/bottling", new Text("瓶中的积累", "锅里留下的东西，可以分装带走。",
				"首次从经验锅灌装附魔之瓶。经验锅容量 448 点，每瓶 7 点。首次完成赠 1 个空玻璃瓶。",
				"Bottled Accumulation", "What the cauldron keeps can be taken away in portions.",
				"Fill an experience bottle from the cauldron for the first time. The cauldron holds 448 points and "
						+ "each bottle takes 7. The first one also grants 1 empty glass bottle."));
		map.put("abyss/finale", new Text("深海之底", "水下的东西，也有它们的尽头。",
				"完成深渊分支的四项记录。深渊分支的纪念节点。",
				"The Floor of the Deep", "What lives underwater has its end too.",
				"Finish the four records of the Abyss branch. Memorial node of the Abyss branch."));

		map.put("finale", new Text("走遍六条路", "六条路上留下的经历，也能连在一起。",
				"完成附魔、工艺、聚落、不祥、声学与深渊的全部主线节点及分支纪念；三类转化见证不要求全部完成。只记录发展，不增加永久属性或物资奖励。",
				"Six Paths Travelled", "The experiences along six paths can meet.",
				"Complete every main-line node and branch memorial across all six branches; all three alternative conversion witnesses are not required. This records development and grants no permanent attributes or materials."));
		appendCasting(map, "enchant/read", com.vanillaplus.knowledge.KnowledgeIds.PERM_CAST_BASIC,
				"横扫之刃要求另一手为空或持盾。", "Sweeping Edge requires an empty other hand or a shield.");
		appendCasting(map, "enchant/element", com.vanillaplus.knowledge.KnowledgeIds.PERM_CAST_ELEMENTAL,
				"引雷仅限雷雨；水下呼吸要求在水下且氧气未满。", "Channeling requires thunder; Respiration requires being underwater with air missing.");
		appendCasting(map, "enchant/motion", com.vanillaplus.knowledge.KnowledgeIds.PERM_CAST_MOTION,
				"激流不要求水或雷雨。", "Riptide does not require water or rain.");
		appendCasting(map, "enchant/soul", com.vanillaplus.knowledge.KnowledgeIds.PERM_CAST_SOUL, "", "");
		return Map.copyOf(map);
	}

	/** Fees come from the casting registry that actually charges the player. */
	private static void appendCasting(Map<String, Text> map, String node, String group, String zhLimit, String enLimit) {
		StringBuilder zh = new StringBuilder(" 手持对应附魔书右键释放。各法术个人等级／冷却：");
		StringBuilder en = new StringBuilder(" Use the corresponding enchanted book in either hand. Personal levels / cooldown: ");
		for (var id : com.vanillaplus.casting.EnchantmentCastingRegistry.ids().stream().sorted().toList()) {
			var spell = com.vanillaplus.casting.EnchantmentCastingRegistry.get(id).orElseThrow();
			if (!spell.group().equals(group)) continue;
			String name = switch (id.getPath()) {
				case "fire_aspect" -> "火焰附加"; case "flame" -> "火矢"; case "frost_walker" -> "冰霜行者";
				case "channeling" -> "引雷"; case "riptide" -> "激流"; case "wind_burst" -> "风爆";
				case "knockback" -> "击退"; case "sweeping_edge" -> "横扫之刃"; case "looting" -> "抢夺";
				case "multishot" -> "多重射击"; case "piercing" -> "穿透"; case "respiration" -> "水下呼吸";
				case "smite" -> "亡灵杀手"; case "bane_of_arthropods" -> "节肢杀手"; case "thorns" -> "荆棘";
				default -> id.getPath();
			};
			zh.append(name).append(' ').append(spell.xpCost()).append(" 级／").append(spell.cooldownTicks() / 20).append(" 秒");
			en.append(id.getPath().replace('_', ' ')).append(' ').append(spell.xpCost()).append(" levels / ").append(spell.cooldownTicks() / 20).append(" s");
			if (spell.arrowCost() > 0) {
				zh.append("，另耗 ").append(spell.arrowCost()).append(" 根普通箭");
				en.append(" + ").append(spell.arrowCost()).append(" plain arrows");
			}
			zh.append('；'); en.append("; ");
		}
		zh.append("书不消耗，所有直读共享冷却；双手各持一本可同时释放，两次分别付费，冷却取较长者。").append(zhLimit);
		en.append("Books are not consumed. Casting shares a cooldown. Two held books can cast together, paying separately and using the longer cooldown. ").append(enLimit);
		Text text = map.get(node);
		map.put(node, new Text(text.zhTitle(), text.zhClue(), text.zhDone() + zh, text.enTitle(), text.enClue(), text.enDone() + en));
	}

	/** Text for a node, falling back to the node id so a gap is obvious. */
	public static Text of(KnowledgeNode node) {
		Text text = TEXTS.get(node.id());
		return text == null ? new Text(node.id(), node.id(), node.id(), node.id(), node.id(), node.id()) : text;
	}
}
