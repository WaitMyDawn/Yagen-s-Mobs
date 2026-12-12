# 游戏机制 / Gameplay

本页记录当前仓库中已实现的玩法，数值以 **NeoForge 1.21.1** 为基准。所有生物均适用于五个构建目标。版本和前置依赖见 [README](README.md)，版本变更见 [更新日志](docs/changelog/)。

This guide documents implemented gameplay in the current source tree, using **NeoForge 1.21.1** for its values. Every creature is available on all five build targets. See the [README](README.md) for versions and dependencies and the [changelog](docs/changelog/) for release history.

打开创造物品栏时，Yagen's Mobs 标签页的图标每秒依次展示一个当前标签页内的物品。在同一次游戏运行中重新打开时，从上次显示的物品继续。

While the creative inventory is open, the Yagen's Mobs tab icon cycles through the items listed in that tab, showing each for one second. Reopening the inventory during the same game session resumes from the last displayed item.

五个平台的模组标签页按生物加入顺序排列。生物图鉴可用时排在第一位，相关物品按生物分组，刷怪蛋按同一生物顺序集中放在末尾。

The mod tab follows the same creature introduction order on all five platforms. The Field Guide appears first when available. Related items are grouped by creature, with all spawn eggs together at the end in the same creature order.

泡囊鲵桶和珊瑚鱼桶也会在原版「工具与实用物品」标签页紧接原版生物桶排列。 / The Bucket of Bubble Salamander and Bucket of Coral Fish also appear together after the vanilla mob buckets in Tools & Utilities.

## 目录 / Contents

- [生物图鉴 / Field Guide](#field-guide)
- [万物作伴 / Among Creatures](#creature-advancements)
- [生成与配置 / Spawning and configuration](#spawning)
- [沙漠鳐鱼 / Desert Skate](#desert-skate)
- [秃鹫 / Condroc](#condroc)
- [吊岩兽与抛索器 / Rock Hanger and Silk Launcher](#rock-hanger)
- [泡囊鲵 / Bubble Salamander](#bubble-salamander)
- [迅敏节虫 / Velocipod](#velocipod)
- [蓄辉蝶 / Lumen Butterfly](#lumen-butterfly)
- [拾遗鳐 / Salvage Ray](#salvage-ray)
- [雪藏鼬 / Snowcache Weasel](#snowcache-weasel)
- [库娃与孵化器 / Kavat and incubator](#kavat)
- [眠菌螺 / Slumber Snail](#slumber-snail)
- [灶钳蟹 / Hearthclaw Crab](#hearthclaw-crab)
- [孔雀与羽扇 / Peacock and Feather Fan](#peacock)
- [织纹蛛 / Weaver Spider](#weaver-spider)
- [Xaero 生物头像 / Xaero entity icons](#xaero-entity-icons)
- [合成与获取 / Crafting and acquisition](#recipes)

<a id="field-guide"></a>
## 生物图鉴 / Field Guide

**帕秋莉手册（Patchouli）联动**：Forge 1.20.1、NeoForge 1.21.1 和 Fabric 1.21.1 使用对应平台的 Patchouli。Fabric 1.21.11 使用社区移植版 [Patchouli: Fabric Edition](https://www.curseforge.com/minecraft/mc-mods/patchouli-fabric-edition)。Fabric 26.3 和 26.4 暂无此图鉴联动。

安装对应手册后，每位玩家首次进入世界时会获得一本生物图鉴。已有存档的玩家也会在安装手册后首次登录时获得图鉴。图鉴遗失后，可用一本书和一根羽毛无序合成。右键翻开双页目录，每页最多展示六张生物模型卡片，按三列两行排列。点击卡片可阅读属性、生成、相关物品、驯服、繁殖及玩法。「相关物品」包含掉落物和其他获取途径。蓄辉蝶的驯服页按体色展示原版植物图标，悬停可查看植物名称。玩法页之后收录变种照片。

使用望远镜瞄准 64 格内无遮挡的生物，即可为自己记录观察结果，无需携带图鉴。记录随玩家保存，死亡后保留。混色泡囊鲵按混色类别收录，图中为示例花纹。

在支持图鉴的四个版本上，各节连续排版。变种页显示「已记录 x/y」和自己见过的变种。服务端使用模组模型和纹理生成静态图，图片由同一存档内的观察者共用。悬停可见自己第一次观察的游戏日，精确到 0.1 日。点击变种首页左上角的图标切换顺序。日间时钟表示从早到晚，夜间时钟表示从晚到早，书本表示字典序。库娃每组完整外观单独收录，共 960 种。客户端配置 `kavatGuideSortOrder` 控制字典序的优先部位，默认为 `breed,coat,ear,tail`。旧图鉴的库娃记录只含单项特征，需要重新观察才能登记组合。旧存档里可明确识别的其他变种仍会显示，首次观察日期标作未知。

**Patchouli integration** — Install Patchouli for Forge 1.20.1, NeoForge 1.21.1 or Fabric 1.21.1. Fabric 1.21.11 uses the community port [Patchouli: Fabric Edition](https://www.curseforge.com/minecraft/mc-mods/patchouli-fabric-edition). The Field Guide is currently unavailable on Fabric 26.3 and 26.4.

Each player receives a Field Guide on their first login with the reader installed, including in existing worlds. Craft a book and a feather together for a replacement. Open the guide to browse up to six live model cards per page. Select a card to read about attributes, habitat, related items, taming, breeding and behavior, then turn to the variant photographs. Related Items covers drops and other ways to obtain items from the creature. The butterfly taming section pairs each color with its vanilla plant icon. Hover over an icon to see the plant name.

Aim a spyglass at an unobstructed creature within 64 blocks to record a sighting, even without carrying the guide. Discoveries belong to the player and survive death. Mixed salamanders share a coat category and use a representative photograph.

On all four platforms with the Field Guide, sections flow across the spread. The gallery counts discovered variants and shows only those you have seen. The server renders a static image from the mod assets and shares that image across the save. Hover over a card to see your own first sighting to the nearest tenth of a game day. Click the icon on the first gallery page to cycle between a daytime clock (oldest first), a nighttime clock (newest first), and a book (alphabetical). Each of the 960 Kavat appearances has its own entry. Set `kavatGuideSortOrder` in the client config to reorder the four traits. It defaults to `breed,coat,ear,tail`. Earlier Kavat notebooks recorded independent traits, so sight the animal again to register its combination. Other unambiguous discoveries from older worlds remain visible with an unknown date.

<a id="creature-advancements"></a>
## 万物作伴 / Among Creatures

五个版本都可以在原版进度页的「万物作伴」标签查看生物互动进度。进度与图鉴分别保存，独立于帕秋莉和 JEI。普通进度只给完成者弹窗，挑战沿用原版进度播报规则。沙漠鳐鱼的「多汁的肉」保留原进度 ID。

All five versions include the Among Creatures tab in the vanilla Advancements screen. It uses vanilla player advancement data and works without Patchouli or JEI. Tasks and goals notify the player who earns them. Challenges use the vanilla chat announcement rules. Juicy Meat keeps its original ID.

| 进度 / Advancement | 条件 / How to earn it |
| --- | --- |
| 多汁的肉 / Juicy Meat | 获得熟沙漠鳐鱼肉。 / Obtain cooked Desert Skate meat. |
| 有信自远方来 / A Letter from Afar | 领回秃鹫送达的邮袋。 / Collect a delivered Mailbag from a Vulture Post. |
| 天上掉下了神仙索 / A Silk Thread from Above | 在吊岩兽进食时剪得岩丝。 / Shear silk from a Rock Hanger while it feeds. |
| 借一口气 / A Breath to Borrow | 戴上自己的成年泡囊鲵。 / Wear your adult Bubble Salamander. |
| 接下来是天空！ / The Sky Is Next! | 骑着已驯服的迅敏节虫在空中冲刺。 / Sprint through the air on a tamed Velocipod. |
| 一翅微光 / A Glimmer on the Wing | 从自己的蓄辉蝶身上取回经验。 / Withdraw XP from your Lumen Butterfly. |
| 岛那边见 / See You Across the Void | 乘拾遗鳐完成巢匣间直线距离超过 64 格的航线。 / Complete a Salvage Ray route with Nest Boxes more than 64 blocks apart. |
| 各归其位 / Everything in Its Place | 雪藏鼬按绒毛标记将匹配物品存进容器。 / Have your Snowcache Weasel deposit a matching item in a fur-labeled container. |
| 从今天起 / From This Day On | 用孵化器培育库娃。 / Hatch a Kavat in an incubator. |
| 礼尚往来 / A Fair Exchange | 捡起收藏者给自己的交易回礼。 / Pick up the gift a Collector tosses to you after a trade. |
| 趁烟未散 / Before the Cloud Clears | 装取眠菌螺喷出的孢子。 / Bottle spores released by a Slumber Snail. |
| 礁石开花 / A Reef in Bloom | 自己接种的育苗床长出珊瑚或珊瑚扇。 / Inoculate a nursery bed that subsequently grows a coral plant or fan. |
| 开饭了 / Dinner Is Served | 从盘子上吃到灶钳蟹直接盛进去的菜。 / Eat a dish directly from a plate served by a Hearthclaw Crab. |
| 见者有份 / A Share for Everyone | 两只或更多跟随蝶吸收同一次库娃击杀的经验。 / Have at least two followers absorb XP from the same Kavat kill. |
| 空邮到家 / Airmail to the Stockroom | 雪藏鼬把从驿站领到的邮袋内容至少存入一件。 / Have your weasel store at least one item from a delivered Mailbag it collected. |
| 后厨有人 / Help in the Kitchen | 灶钳蟹成功使用你的雪藏鼬补进食材柜的食材。 / Have a Hearthclaw Crab finish a dish with an ingredient stocked by your weasel. |
| 好久不见 / Long Time No See | 在孵化器复活一只自己的库娃。 / Revive one of your Kavats in an incubator. |
| 上菜咯 / Coming Right Up | 自己经营的厨房让灶钳蟹把一份现做的菜盛进盘子。 / Have a Hearthclaw Crab serve a fresh dish from your kitchen onto a plate. |
| 我蟹牛才是厨神！ / Now That’s a Master Chef! | 担任同一只灶钳蟹的厨房主理人期间完成至少 32 批，且这只蟹升到阶段 5。 / Steward at least 32 batches by the same crab and have it reach stage 5. |
| 九宫格盛宴 / A Feast in Nine Bites | 由厨房给同一个盘子盛满九种不同的菜。每一份都需要直接由灶钳蟹装盘，进度归最后上菜的厨房主理人。 / Fill a plate with nine different dishes served directly by Hearthclaw Crabs. The kitchen that serves the ninth dish earns credit for its steward. |
| 一条龙服务 / Full Service | 同一批菜用掉雪藏鼬补的食材、受褐色蓄辉蝶加速，并由灶钳蟹装盘。 / Have one crab-plated batch consume weasel stock and receive a brown butterfly’s speed boost. |
| 小心轻放 / Handle with Care | 委托秃鹫送达并卸下一座 54 格都有物品的大箱子，每格有一件即可。 / Dispatch and unload a double chest with all 54 slots occupied, even at one item per slot. |
| 虚空旅游（自力更生版） / Void Tourism (Self-Guided) | 借拾遗鳐架一条超过 64 格的岩丝，连续抓握从一端爬到另一端。 / Rig a line over 64 blocks long with a Salvage Ray, then traverse it in a single grip. |
| 五色成礁 / A Reef in Five Colors | 让育苗床实际长出五种颜色各自的珊瑚块、珊瑚和珊瑚扇，共 15 项。墙挂扇也计入该色的珊瑚扇。 / Grow a block, plant, and fan of each of the five colors using nursery beds. Wall fans count toward their color’s fan. |
| 厨师睡过头 / The Chef Slept In | 自己厨房的灶钳蟹因昏睡错过日出换菜。等它醒来，用闪烁的西瓜片让它换一道菜。 / Have your sleeping chef miss the sunrise menu change, then reroll the dish with glistering melon after it wakes. |
| 还有机会！ / There’s Still a Chance! | 虚空保护生效后，在云雾消失前放好落脚方块，并在云雾消失后站到它上面。 / Place a foothold after Void Protection triggers and stand on it after the clouds vanish. |
| 九色一脉 / Nine Colors in One Line | 让同属自己的蓄辉蝶成功培育出彩蝶。 / Breed a Rainbow Lumen Butterfly from two butterflies you own. |
| 这笔我来还 / This One’s on Me | 用自己的经验还清彩蝶替另一只跟随蝶挡伤欠下的债。 / Repay the XP debt your Rainbow Lumen Butterfly took on to shield a companion. |
| 箭还没低头 / Before the Arrow Dips | 长羽箭发射后两秒内，命中距离发射点超过 64 格的生物。 / Hit a living target more than 64 blocks away in the first two seconds of a Long Feather Arrow’s flight. |
| 沼泽托儿所 / Swamp Nursery | 驯服的迅敏节虫猎杀最大体型的史莱姆后成功育幼，幼体捕猎小型史莱姆并加快成长时发给亲本主人。 / Have a tamed Velocipod kill a full-sized slime and produce a juvenile that hastens its growth by hunting a small slime. |
| 海底换气站 / Underwater Breathing Station | 从水里进入至少八格相连的泡囊，在里面补满空气，再从另一端游回水中。 / Swim from water through at least eight connected Air Bladders, refill your air, and exit into water at the far end. |

新放置的厨房以放置者为主理人。尚无主理人的旧厨房，以首次手动开业的玩家为主理人。主理人身份用于厨房进度归属。厨神按同一只蟹分别累计各主理人的批次，在这只蟹晋升阶段 5 时结算。共同开席时，厨房主理人、提供被使用食材的雪藏鼬主人和参与加速的蓄辉蝶主人均可获奖。玩家离线时，下次上线补发。

The player who places a kitchen becomes its steward. The first player to switch an unassigned old kitchen to open manually becomes its steward. Stewardship assigns advancement credit. The master chef challenge counts each steward’s batches with the same crab and resolves when it reaches stage 5. Full Service credits the kitchen steward, the owners of weasels whose supplies were used, and the owners of butterflies that accelerated the batch. Offline recipients receive their credits on login.


<a id="spawning"></a>
## 生成与配置 / Spawning and configuration

服务器配置文件名为 `yagens_mobs-server.toml`。NeoForge 和 Fabric 使用 `config/yagens_mobs/` 下的全局配置，也可在存档的 `serverconfig/yagens_mobs/` 下放同名文件覆盖。Forge 1.20.1 直接加载存档的 `serverconfig/yagens_mobs/`。修改生成选项后重启服务器或重新打开单人存档。所有生物默认允许自然生成。

The server config file is `yagens_mobs-server.toml`. NeoForge and Fabric use `config/yagens_mobs/` and accept a per-world override in the world's `serverconfig/yagens_mobs/` directory. Forge 1.20.1 loads the file from the world's `serverconfig/yagens_mobs/` directory. Restart the server or reopen the singleplayer world after changing spawn options. Natural spawning is enabled by default.

| `[spawns.<id>]` | 生成池与地形 / Pool and habitat | 默认权重 / Default weight | 默认组大小 / Default group size |
| --- | --- | --- | --- |
| `desert_skate` | 怪物池。沙漠、恶地类群系的沙地，白天也可生成。 / Monster pool. Sand in deserts and badlands biomes, including in daylight. | 3 | 3–4 |
| `condroc` | 动物池。热带草原、热带高原、风袭热带草原、沙漠及三种恶地。 / Creature pool. Savannas, savanna plateaus, windswept savannas, deserts, and all three badlands variants. | 16 / 3 | 1–3 |
| `rock_hanger` | 怪物池。普通地下洞穴、溶洞和繁茂洞穴，跳过深暗之域和和平难度。 / Monster pool. Ordinary underground caves, dripstone caves, and lush caves, excluding the Deep Dark and Peaceful difficulty. | 普通、溶洞 30，繁茂 9 / 30 ordinary and dripstone, 9 lush | 1 |
| `bubble_salamander` | 水生动物池。河流、温水海洋和暖水海洋。 / Water creature pool. Rivers, lukewarm oceans, and warm oceans. | 河流 5，海洋 3 / 5 river, 3 ocean | 1–2 |
| `coral_fish` | 水生环境池。暖水海洋中活珊瑚附近的水域。 / Water ambient pool. Water near live coral in warm oceans. | 8 | 2–6 |
| `hearthclaw_crab` | 动物池。丛林、竹林和稀疏丛林的合适地面。 / Creature pool. Suitable ground in jungles, bamboo jungles and sparse jungles. | 20 | 1–2 |
| `peacock` | 动物池。稀疏丛林和竹林中上方有三格净空的土质地面。 / Creature pool. Dirt-tagged ground with three blocks of clearance in sparse and bamboo jungles. | 20 | 1–2 |
| `weaver_spider` | 动物池。主世界矿井和要塞中符合条件的结构落点。 / Creature pool. Eligible spots in Overworld mineshafts and strongholds. | 6 | 1–2 |
| `velocipod` | 动物池。沼泽、红树林沼泽的露天干燥地面。 / Creature pool. Dry ground under open sky in swamps and mangrove swamps. | 6 | 1–2 |
| `lumen_butterfly` | 动物池。繁花森林、平原、向日葵平原和草甸。 / Creature pool. Flower forests, plains, sunflower plains, and meadows. | 8 | 2–4 |
| `salvage_ray` | 末地外岛巢穴结构。 / Outer End nest structure. | `nestChance = 0.75` | 2–3 |
| `snowcache_weasel` | 动物池。雪原、雪针林、冰刺之地和雪林。 / Creature pool. Snowy plains, snowy taiga, ice spikes, and groves. | 6 | 1–2 |
| `slumber_snail` | 动物池。黑森林和蘑菇岛的草方块、灰化土、菌丝体和苔藓块。 / Creature pool. Grass blocks, podzol, mycelium, and moss blocks in dark forests and mushroom fields. | 黑森林 2，蘑菇岛 4 / 2 in dark forests, 4 in mushroom fields | 1–2 |
| `kavat` | 动物池。主世界、下界及末地的有效地面，任意亮度。 / Creature pool. Valid ground across the Overworld, Nether and End at any light level. | 基础 10，下界 20，主世界常规群系 5，沙漠和末地 3，樱花树林 2，蘑菇岛 1。 / Base 10, Nether 20, regular Overworld biomes 5, deserts and the End 3, cherry groves 2, mushroom fields 1. | 1–4 |

常规生物使用 `weight`、`minGroupSize`、`maxGroupSize`。将 `weight` 设为 0 可关闭自然生成。权重决定同一群系、同一池内抽中该条目的相对份额，生成尝试还要经过生物上限和地点检查。组大小是尝试数量，最大值小于最小值时使用最小值。秃鹫的热带草原和旱地条目分别乘 2 和 0.4，泡囊鲵海洋条目乘 0.5，繁茂洞穴的吊岩兽乘 0.3。缩放四舍五入，非零权重最低为 1。拾遗鳐的 `nestChance` 用于结构候选点判定，设为 0 可关闭巢穴生成。旧配置的 `enabled = false` 会迁移为对应的零值。

Regular creature entries use `weight`, `minGroupSize`, and `maxGroupSize`. Set `weight` to zero to disable natural spawning. Weight determines the relative share of selection within the same biome and pool. Spawn attempts also pass mob cap and placement checks. Group sizes count attempts. A maximum below the minimum is raised to the minimum. Condroc weights are scaled by 2 in savannas and 0.4 in arid biomes. Ocean salamanders use 0.5 and lush-cave Rock Hangers use 0.3. Scaling rounds to the nearest integer and keeps nonzero entries at a minimum of 1. Salvage Rays use `nestChance` for structure candidates and a chance of zero disables new nests. Legacy `enabled = false` settings migrate to the corresponding zero value.

NeoForge 1.21.1 中，模组生物都可以随区块保存，远离玩家也会保留。秃鹫可在露天陆地或树冠上方 0–3 格入场；吊岩兽也会从距洞顶 1–4 格的空气中寻找天然锚点，仍须满足黑暗与 16 格净空。 / On NeoForge 1.21.1, the mod's creatures survive distance-based despawning and save with their chunks. Condrocs can spawn up to three blocks above exposed ground or foliage. Rock Hangers can also find an anchor from air within four blocks of a cave ceiling. Darkness and 16 blocks of clearance still apply.

普通洞穴的吊岩兽在自然补刷时按落点条件加入候选池，溶洞和繁茂洞穴使用群系条目。 / During natural spawning, ordinary-cave Rock Hangers enter the candidate pool at eligible positions. Dripstone and lush caves use biome entries.

自然补刷时，沙漠鳐鱼、迅敏节虫、蓄辉蝶和雪藏鼬的落点被拒绝后，可以在同一列按物种高度图重试一次。雪藏鼬要求新落点水平 16 格内有存活的兔子。蓄辉蝶要求落脚处是长着花的草方块。迅敏节虫每个失败的候选落点有 25% 概率触发重试。原版群系、地面、距离和容量检查继续生效，区块初生成沿用原版流程。 / During natural spawning, a rejected Desert Skate, Velocipod, Lumen Butterfly or Snowcache Weasel position can retry once in the same column using the species' heightmap. A weasel retry requires a living rabbit within 16 blocks horizontally. A butterfly retry requires a flower growing on grass. A Velocipod has a 25% chance to retry each failed candidate. Vanilla biome, ground, distance and mob cap checks still apply. Initial chunk population follows the vanilla path.

### 宠物停火与避险 / Pet commands and hazards

在按键设置中绑定「让视野内的宠物停火」（默认未绑定）。按下时，画面内、视线无遮挡的自家宠物放弃当前攻击。它们保留跟随或待命状态，之后仍可响应新的攻击。 / Bind **Disengage visible pets** in Controls (unbound by default). It clears combat targets for your own pets visible on screen with a clear line of sight. Their follow or stay mode is preserved, and they can respond to a fresh attack.

驯服的库娃、迅敏节虫、泡囊鲵、蓄辉蝶和雪藏鼬在自主移动时避开岩浆、岩浆块、火、燃烧的营火及有刺植物。蓄辉蝶仍可接触仙人掌和凋零玫瑰。 / Tamed Kavats, Velocipods, Bubble Salamanders, Lumen Butterflies and Snowcache Weasels steer away from lava, magma blocks, fire, lit campfires and harmful plants during autonomous movement. Lumen Butterflies can still approach cacti and wither roses.

<a id="desert-skate"></a>
**Jade 主人显示。** 打开 Jade 的「动物主人」提示后，已驯服的迅敏节虫、雪藏鼬、泡囊鲵、蓄辉蝶和库娃可显示主人。玩家名由 Jade 的原版主人查询解析。 / **Jade owner display.** With Jade's animal owner tooltip enabled, a tamed Velocipod, Snowcache Weasel, Bubble Salamander, Lumen Butterfly or Kavat exposes its owner. Jade resolves the player's name through its normal owner lookup.

## 沙漠鳐鱼 / Desert Skate

**中文**

- **属性与生成。** 成年体生命 20、护甲 4、韧性 2。幼年体生命 10、护甲和韧性均为 0。自然群第一只是成年体，其余成员分别有 25% 概率为幼年体，可用 `juvenileChance` 调整。需要沙子或红沙，和平难度关闭自然生成。
- **潜沙。** 在沙层内移动，贴近沙面时留下有方向的沙迹。挖掉覆盖它的沙块可暴露真实位置。出沙后闲置 4 秒，在可潜入的沙地上每秒有 10% 概率回沙。所在位置下雨时会出沙，雨停后恢复潜沙。客户端选项 `sandTrails` 默认开启，可关闭沙迹显示。
- **诱饵。** 检索 32 格内落在沙地上的生肉和生鱼。可用生牛肉、鸡肉、羊肉、猪肉、兔肉、鳕鱼、鲑鱼、热带鱼、河豚和生沙漠鳐鱼肉。它会锁定目标最多 12 秒，游到诱饵下方再破沙进食。也可以直接右键喂已经出沙的鳐鱼。进食获得 30 秒生命恢复 II。也接受五种生珊瑚鱼肉。
- **狩猎。** 潜沙时，发现头顶 4 格内的玩家、兔子或村民后会先扬起沙粒预警。12 tick 后复查原目标的位置和视线，再破沙伏击。地面战斗中会追踪目标，目标逼近约 4 格时后退，并在有效射程内翘起尾部蓄力，随后从尾尖发射尖刺。蓄力 10 tick，尖刺伤害 4，射程 8 格。
- **背部减伤。** 两个年龄阶段都把来自上方的命中乘以 0.1，再进行护甲计算。弹射物取飞行方向的反向，近战取攻击者眼睛相对鳐鱼碰撞箱中心的方向。归一化后竖直分量达到 0.6 才算命中背部。无来源位置或绕过护甲的伤害不触发背甲。
- **成长与繁殖。** 幼体不主动攻击，跟随成年体，领头成年体战斗时会潜入可用沙层并躲在其下方。成长需要 20 分钟活跃实体时间，每吃一份生肉或生鱼减少 2 分钟。成年体进食后有 60 秒可繁殖，寻找 16 格内同样就绪的成年体，配对后产 1 只幼体，双方冷却 20 分钟。
- **掉落与食物。** 成年体必掉 1–3 块生鳐鱼肉，抢夺每级独立有 50% 概率加 1。幼体掉 1–2 块，无抢夺加成。生肉恢复 4 饱食度、2 饱和度，熟肉恢复 12 饱食度、12 饱和度。熔炉、烟熏炉、营火均可烹饪，获得熟肉解锁 **多汁的肉**，说明是“里面的水似乎烤不完！”。进食、潜沙、破沙和发射尖刺各有专属音效，伏击预警沿用沙上脚步声。
- **饮水兼容。** Thirst Was Taken 2 和 Homeostatic 的生肉水量与水分饱和度为 20 / 10，熟肉为 16 / 8。Homeostatic 的玩家水分饱和度上限为 5。Tough As Nails 采用生 20、熟 16 的水量和 20% 水合档，水分饱和度最高分别为 8 和 6.4。

**English**

- **Stats and spawning.** Adults have 20 health, 4 armor, and 2 armor toughness. Juveniles have 10 health and zero armor or toughness. The first skate in a natural group is an adult. Each additional member has a 25% juvenile chance by default, controlled by `juvenileChance`. Spawning requires sand or red sand and a difficulty above Peaceful.
- **Burrowing.** Skates move through sand, leaving a directional wake just below the surface. Digging away the sand exposes the skate at its actual position. After four idle seconds on suitable sand, a surfaced skate has a 10% chance per second to dive. Local rain drives skates to the surface and prevents them from burrowing until it clears. Client option `sandTrails` toggles the wake and defaults to on.
- **Bait.** Skates detect raw meat and fish that have landed on sand within 32 blocks. They accept raw beef, chicken, mutton, porkchop, rabbit, cod, salmon, tropical fish, pufferfish, and raw skate meat. A skate commits to bait for up to 12 seconds and surfaces directly below it to eat. A surfaced skate also accepts hand-feeding. A meal grants Regeneration II for 30 seconds. Skates also accept all five raw Coral Fish.
- **Hunting.** A buried adult emits a sand warning when a player, rabbit, or villager passes within four blocks above it. After 12 ticks it checks that the original prey remains close and visible before ambushing. On the surface it backs away as prey closes to about four blocks. It curls its tail for a ten-tick windup and fires a spine from the tip. The spine deals 4 base damage and travels up to eight blocks.
- **Dorsal armor.** Both ages take 10% of incoming damage from above before normal armor calculations. A projectile uses its reverse velocity. Melee uses the attacker's eye relative to the center of the skate's hitbox. The normalized direction needs an upward component of at least 0.6. Damage with no source position or that bypasses armor skips this reduction.
- **Growth and breeding.** Juveniles follow an adult and burrow beneath it in dry sand when it fights. Juveniles do not initiate attacks. They mature after 20 minutes of active entity time. Each raw meat or fish meal takes two minutes off that time. Fed adults remain ready for 60 seconds and seek another ready adult within 16 blocks. A pair produces one juvenile and both enter a 20-minute cooldown.
- **Loot and food.** Adults always roll 1–3 raw skate meat, with each Looting level independently having a 50% chance to add one. Juveniles drop 1–2 with no Looting bonus. Raw meat restores 4 hunger and 2 saturation. Cooked meat restores 12 hunger and 12 saturation. A furnace, smoker, or campfire cooks it. Obtaining cooked meat grants **Juicy Meat**. Eating, diving, emerging, and firing spines each have a distinct sound. The ambush warning uses the vanilla sand step.
- **Thirst integration.** Thirst Was Taken 2 and Homeostatic assign 20 water and 10 water saturation to raw meat, and 16 water and 8 water saturation to cooked meat. Homeostatic caps player water saturation at 5. Tough As Nails uses the same water amounts and its 20% hydration tier, yielding up to 8 and 6.4 water saturation respectively.

[实机 / In game](docs/assets-for-readme/desert-skate-intro.gif)

<a id="condroc"></a>
## 秃鹫 / Condroc

### 野外、食物与繁殖 / Wildlife, food and breeding

- **中文。** 秃鹫最常见于稀树草原及其变种，也会在沙漠和各类恶地露天生成。自然生成个体有 20% 概率为幼鸟，可用 `juvenileChance` 调整。幼鸟 20 分钟长大。秃鹫生命值 16。成年秃鹫主动俯冲抓挠僵尸类，基础伤害 8，攻击后重新拉升，对玩家保持中立。
- **English.** Condrocs are most common in savannas and their variants. They also spawn in exposed areas of deserts and all badlands variants. Each natural spawn has a 20% chance to be a chick, controlled by `juvenileChance`. Chicks mature after 20 minutes. Condrocs have 16 health. Adults dive at zombie-family mobs for 8 base damage, then pull up again. They do not hunt players.

- **中文。** 两个年龄阶段都搜寻约 24 格内掉落的腐肉和生肉、生鱼，吃一份获得生命恢复 I 15 秒。用腐肉手喂或让成年体自己捡食腐肉可进入 60 秒繁殖状态。两只就绪成年体在 16 格内配对，找有支撑的空位筑巢。巢内有 1–3 颗蛋，约 5 分钟后孵化，巢破碎并掉 2–4 根木棍。亲本冷却 5 分钟。
- **English.** Both ages seek dropped rotten flesh and raw meat or fish within about 24 blocks. A meal gives 15 seconds of Regeneration I. Adult Condrocs become ready to breed for 60 seconds after eating rotten flesh from hand-feeding or the ground. Two ready adults within 16 blocks can build a supported nest containing 1–3 eggs. After about five minutes it hatches the chicks, breaks, and drops 2–4 sticks. The parents have a five-minute cooldown.

- **中文。** 成年体空闲时优先去有腐肉的驿站。找不到驿站时可以落在裸露的金合欢原木或原木正上方的树冠上。正常巡飞以地表上方 8–12 格为目标，幼鸟飞得更低。幼鸟轻啾，成鸟低鸣；起飞、俯冲和落架各有对应的声音与字幕。成年体掉落 1–2 根秃鹫长羽，每级抢夺独立有 50% 概率增 1 根。幼鸟无长羽掉落。
- **English.** Idle adults prefer stocked Vulture Posts. Without one, they can rest on exposed acacia logs or on the canopy directly above a log. Adults aim to patrol 8–12 blocks above the ground, while chicks fly closer to the surface. Chicks chirp and adults give a low call. Takeoff, dives, and perching each have their own sound and subtitle. Adults drop 1–2 Flight Feathers with an independent 50% chance of one more per Looting level. Chicks drop no Flight Feathers.

### 驿站、货运与邮袋 / Posts, freight and Mailbags

**长羽箭。** 将燧石、木棍和秃鹫长羽竖着摆放，合成 4 支。前 2 秒不受重力影响，随后以普通箭一半的重力下坠。生存玩家使用无限弓仍会消耗长羽箭。 / Stack flint, a stick and a Flight Feather vertically to craft four Long Feather Arrows. They fly without gravity for two seconds, then fall at half normal arrow gravity. A Survival bow with Infinity still spends these arrows.

1. **建站 / Build a station.** 秃鹫驿站高两格，同向、同所有者的相邻柱段沿横梁相连，只有两端保留支柱。每列有一个栖位和一个下方货位。手持腐肉右键投放，也可用界面批量存取。点击界面顶部的驿站名称开始编辑，按 Enter 保存或按 Esc 取消。连起来的一座驿站共储存至多 **65,536** 个腐肉。驻站成鸟每 10 分钟消耗一个腐肉，每餐有 **50%** 概率在栖位掉落一根秃鹫长羽。缺粮时会离开。 / A Vulture Post stands two blocks tall. Adjacent columns with the same owner and orientation connect along the beam, leaving supports at the two ends. Each column provides one perch and one cargo slot. Right-click with rotten flesh or use the bulk inventory controls. Click the station name to edit it, then press Enter to save or Esc to cancel. A connected station holds up to **65,536** flesh in total. Each resting adult eats one every ten minutes. Each meal has a **50%** chance to drop one Flight Feather at the perch. Birds leave if supplies run out.
2. **装货 / Stage cargo.** 普通方块直接右键放入下格，潜行右键取回。用空摄物钳右键采集功能方块及其方块实体数据。也可潜行用空钳在两对角点选体积至多 64 格的区域。用已装载的钳子右键下格装货，潜行使用空钳收回功能方块或多格货物。空地上右键可原样放回，须有足够空间。大箱子的两半占两个相邻货位，运输时保留连体外观。依赖货物外部的模组网络可能要在目的地重新连接。 / Right-click a lower slot with an ordinary block to stage it, and sneak-right-click to take it back. Empty Cargo Tongs capture a functional block and its saved block entity data. Sneak-use empty tongs on two opposite corners to select up to 64 cells. Use loaded tongs on a lower slot to stage the load. Sneak-use empty tongs to retrieve functional or multi-block cargo, then use them in the world where it fits. A double chest takes two adjoining slots and keeps its joined appearance in flight. Modded networks connected to blocks outside the selection may need reconnection.
3. **派送 / Dispatch.** 右键横梁打开同维度的站点列表，查看谁放置了驿站、距离、方位、空闲柱数与腐肉成本。悬停可以查看预约来自哪座驿站。所有者可改名、设置列表可见性和是否返程。派送时立即预留目的站的货位，一格货物要一只就位成年秃鹫，费用为 `ceil(距离 / 100) × 秃鹫数量` 个腐肉，距离按站点中心之间的三维直线计算。目的站需有足够货位，满栖仍能卸货。落地后成鸟优先就空栖位。 / Right-click the beam to see stations in the same dimension, ownership markers, distance, bearing, available cargo slots, and fuel cost. Hover to see which stations reserved slots. The owner can change the name, listing visibility, and whether the birds return. Dispatch reserves destination cargo space immediately and assigns one perched adult per loaded block. It costs `ceil(distance / 100) × number of birds` rotten flesh, using straight-line 3D distance between station centers. A station with free cargo space can receive a shipment even if all perches are occupied. Arriving birds use available perches when they can.
4. **飞行与回收 / Flight and recovery.** 秃鹫并排挂着真实货物飞，边向前边爬升，巡航约 4 格/秒，地形净空目标为至少 24 格。开阔处约每分钟滑降一格，约两分钟振翅回升两格。每秒测一次真实位移，连续三次不超过两格时，尝试局部绕行。等区块加载的时间不计入卡住判断。运输、可选返程、泊站和坠货恢复期间临时加载有关区块。任何一只承运鸟死亡会让整件货物坠落，系统寻找可完整放置的位置并通知发送者坐标。货运存档可恢复，地形、承运鸟或目的站失效会转入恢复流程。 / Birds fly in formation with the visible cargo, climbing as they move forward. Cruise speed is about four blocks per second, with a target terrain clearance of at least 24 blocks. In open air they sink about one block per minute, then flap to regain two blocks after roughly two minutes. Three consecutive one-second samples of two blocks or less trigger a local detour search. Waiting for chunks does not count as a stall. Freight, optional return trips, docking, and cargo recovery temporarily keep relevant chunks loaded. If a carrier dies, the entire load falls. The server looks for room to place it intact and reports the position to the sender. Jobs are saved for resumption and can enter recovery if terrain, carriers, or the destination become invalid.
5. **邮袋 / Mailbag.** 用秃鹫长羽和皮革合成，可随身打开 27 格空间，禁止直接或间接套邮袋。右键自有驿站绑定并尝试装入最近的空闲成鸟。绑定显示会跟随驿站名称更新。袋里有成鸟且目的站有效时，用 **返站** 发出同维度的邮袋，无腐肉开销。洞穴里先搜索可通行的出口或合适的短途直达路线，找不到路线时保留原袋及成鸟。飞行中遇到障碍会尝试重算局部路线。返站后用驿站界面的 **领取邮袋** 拿回。送信失败或承运鸟死亡时优先把邮袋安置成可取回的包裹方块。若找不到放置位置，恢复任务会保留邮袋并继续寻找。拆除驿站时，站内已送达、尚未领取的邮袋会作为不会自然消失的物品掉出。 / A Flight Feather and leather craft a Mailbag with 27 slots. Mailbags cannot be nested directly or indirectly. Use one on your own post to bind it and attempt to capture the nearest available perched adult. The bound name follows station renames. With a bird inside and a valid destination, choose **Send Home** to dispatch within the same dimension for no rotten flesh. Underground, it first finds a passable exit or a viable short direct route. If neither exists, the bag and bird stay with you. Obstacles encountered in flight can trigger local replanning. On arrival, use the station's **Collect Mail** button. On delivery failure or carrier death, recovery places a retrievable parcel block. If no suitable spot exists, it keeps the bag and retries. Breaking a post drops its uncollected delivered bags as items with unlimited lifetime.

**寻路与存档 / Routing and saves**

- **中文。** 长途巡航会随着航程加载前方区块，根据前方地形调整高度。局部货运绕行会检查飞行编队和悬挂货物的空间，搜索半径 16 格，节点预算 2,400。邮袋的洞穴寻路使用 A*，按水平曼哈顿距离在 80 格内搜索，节点预算 12,000，经过的每一段都检查秃鹫和袋子能否一起通过。出发、遇到受阻路线和洞穴到站时需要局部搜索。运输任务保存路线、货物和承运鸟，发送者离线不影响服务器上的任务推进。
- **English.** Long trips load chunks ahead as the flight progresses and adjust altitude to the terrain. Local freight detours check clearance for both the formation and suspended load, with a 16-block search radius and a 2,400-node budget. Cave mail uses A* with a horizontal Manhattan radius of 80 blocks and a 12,000-node budget. Each edge checks space for the bird and bag together. Local searches handle departure, new obstructions, and enclosed destinations. Jobs save the route, cargo, and carriers, and can progress while the sender is offline.

[实机 / In game](docs/assets-for-readme/condroc-intro.gif)

<a id="rock-hanger"></a>
## 吊岩兽与抛索器 / Rock Hanger and Silk Launcher

**中文**

- **地点与属性。** 生命值 40，护甲 12。自然生成需要阴暗洞穴、可承重的洞顶和连续无碰撞、无液体的吊挂空间。会优先检查头顶，必要时检查同一洞室邻近列。默认从洞顶向下要求 16 格净空，由 `minimumAirBelow` 控制，可设 16–256。对着合格方块底面使用刷怪蛋可直接吊顶，此方式要求净空内是空气。普通方式放出的个体从落地状态开始。
- **洞顶循环。** 平时倒吊，岩丝休息长度随机为 1–6 格，隔一段时间伸缩，回升时偶尔下滑 1–2 格。捕食覆盖吊点下方约 3×3 列，以实际视线和通路为准，竖直距离受世界上下边界及阻挡限制。捕食对象是玩家、蜘蛛、洞穴蜘蛛。攻击前预警 16 tick，悬丝伏击伤害在简单、普通、困难下分别为 **12 / 18 / 24**。受伤后缩丝贴顶约 10 秒，再重新放丝。回收防御期间抵御弹射物。
- **进食与剪丝。** 吊点下方放蜘蛛眼可引它下来，吃一个回满血并进食约 3 秒。击毙蜘蛛类也可进入进食动作。进食时用剪刀右键本体可收 2 个岩丝。对可见吊丝用剪刀可剪断，收 1 个岩丝并使它坠落。同一次进食已经剪过毛束时，再剪吊丝仍会让它掉落，岩丝只结算一次。贴顶且线缩短到无法裁剪时等它重新下放。
- **落地与回吊。** 落地后主动近战玩家，简单、普通、困难伤害 **4 / 6 / 8**。它在地面会放弃久追不到的目标，也不主动追逐蜘蛛。没有可攻击目标时优先找头顶满足净空的洞顶，并搜索能通过的墙面、转角和顶面路线。到达后重新放丝，可反复诱食、采丝和回吊。身姿根据所贴表面和移动方向旋转。死亡掉落 2–4 个岩丝，抢夺每级独立有 50% 概率增加一个。
- **架索。** 潜行右键铁制抛索器打开五格弹仓，每格最多 64 卷。最左专用格为空时，一次只用一卷。专用格装入索卷时可从弹仓按所需长度消耗多卷，每卷提供 32 格。手持时预览落点，射击是直线。普通两锚架设受 64 格瞄准和锚间距上限约束。先打第一枚岩钉，然后向可通行的第二锚面射击。向空气使用或切换物品可让岩丝从单钉垂下。能找到原抛索器时按弹仓规则放垂。抛索器离手且无法匹配时只用已支付的一卷。绳子遇到阻挡或世界下界会缩短。栅栏、树叶和玻璃等面不能锚定，下半砖只取底面、上半砖只取顶面，双层半砖按整块处理。
- **攀爬。** 右键完整岩丝抓握，用方向键沿其移动。水平或较平缓的岩丝用双手吊挂，人体自然向下，接近竖直时过渡为抱索攀爬姿势。下行速度乘 1.6，疾跑键乘 1.5，两者可叠加。按潜行或跳跃脱离。用右键与岩钉互动可回收已花费的索卷。跨岛协助架索见下方拾遗鳐章节。

**English**

- **Habitat and stats.** Rock Hangers have 40 health and 12 armor. Natural spawning requires a dark cave, a sturdy ceiling, and an unobstructed, fluid-free hanging column. It checks overhead first and may check nearby columns in the same chamber. The default ceiling clearance is 16 blocks, controlled by `minimumAirBelow` from 16 to 256. A spawn egg can attach one directly under a suitable block if the required column is air. Other egg placements start it on the ground.
- **Ceiling behavior.** Hangers idle upside down on a strand 1–6 blocks long. They vary its length over time and occasionally slip 1–2 blocks when reeling back up. They detect players, spiders, and cave spiders in roughly a 3×3 column below the anchor, subject to line of sight, passage, and world height. A strike gives a 16-tick warning. Ambush damage is **12 / 18 / 24** on Easy, Normal, and Hard. An injured tethered Hanger reels itself against the ceiling for about ten seconds, then hangs again. It resists projectiles while in this defensive state.
- **Feeding and shearing.** A dropped spider eye below the anchor draws it down. It eats one, heals to full, and feeds for about three seconds. Killing a spider can also trigger feeding. Shear the body while feeding for two Rock Silk. Cutting an exposed tether gives one Rock Silk and drops the Hanger. Cutting after shearing the tuft during the same meal still drops the creature without a second yield. Wait for a braced Hanger to extend a visible tether before cutting it.
- **Ground and recovery.** On the ground it fights players for **4 / 6 / 8** damage on Easy, Normal, and Hard and gives up on unreachable targets. It does not seek spiders from the ground. Without a target, it looks for a valid ceiling overhead and searches for a route along walls, corners, and the ceiling. Once it reaches the roof, it can hang again, letting the feeding and shearing loop repeat. Its model rotates with the surface and direction of travel. Death yields 2–4 Rock Silk with an independent 50% chance of an extra silk per Looting level.
- **Rigging.** Sneak-right-click the reusable Iron Silk Launcher to open its five chamber slots. Each holds up to 64 spools. With the designated first slot empty, a shot uses a single spool. Loading that slot enables multi-spool lengths across the chamber, at 32 blocks per spool. The held launcher previews the straight shot and indicates invalid, obstructed, or out-of-reach aims. Ordinary rigging limits targeting and pin separation to 64 blocks. Fire a first pin, then aim at a clear second anchor, or use in the air to hang a line. Switching items can also hang the line. Hanging follows the chamber rules when the matching launcher is available and uses the paid spool when it is unavailable. A hanging line stops short of obstructions and the lower world limit. Fences, leaves, and glass cannot anchor a pin. Lower slabs accept the underside, upper slabs the top, and double slabs act as full blocks.
- **Climbing.** Right-click a completed silk line to grip it. Move along the strand with the movement keys. On horizontal or shallow silk, both hands grip overhead and the body hangs below. Steeper silk blends into the wraparound climbing pose. Descent multiplies speed by 1.6 and sprint multiplies it by 1.5. These multipliers stack. Sneak or jump to release. Right-click a pin to recover the paid spools. See Salvage Ray below for assisted long spans.

[实机 / In game](docs/assets-for-readme/rock-hanger-intro.gif)

<a id="bubble-salamander"></a>
## 泡囊鲵 / Bubble Salamander

**剪取泡囊。** 手持剪刀右键未佩戴的成年泡囊鲵，会掉落一个泡囊。野生个体可直接剪取，驯服的个体只接受主人操作。剪取会掉落与来源体色对应的独立泡囊物品。白化对应白色泡囊，混色对应彩色泡囊。彩色泡囊在手上有附魔光泽，放置后膜面有流动的虹彩。各色泡囊相邻时只在整片膜的外缘显示边框。相邻的彩色泡囊每帧都在边缘接续虹彩和透明度。旧存档中的泡囊保留颜色，再次放置或挖下时转换成对应色款。玩家可以在内上浮、下潜和疾游，头部进入泡囊时会像在空气中一样恢复氧气。泡囊内部视野清晰，游入真实水体时恢复水下雾和遮罩。剪取后的泡囊鲵暂时无法佩戴，活动满 6,000 个游戏刻（正常速度下五分钟）后恢复。装桶或卸载区块会暂停计时，放出或重新加载后接着生长。

**Shearing.** Use shears on an unworn adult to collect one Air Bladder. Anyone can shear a wild adult. A tamed adult accepts only its owner. Each coat drops its own bladder item and block. Albino salamanders drop white bladders and mixed coats drop rainbow bladders. Rainbow bladders glint as items and shimmer with moving colors when placed. Adjoining bladders of any color share a continuous outer rim. The color and translucency of adjacent rainbow membranes match at the seam throughout the animation. Legacy bladders keep their color and convert to the matching variant when placed or broken. Players can rise, dive and sprint-swim inside, and regain air while their head is within a bladder. The interior has clear visibility. Underwater fog and the screen overlay resume on entering real water. The salamander can be worn again after 6,000 entity ticks, or five minutes at normal speed. Time spent in a bucket or an unloaded chunk pauses regrowth.

主人传送到水中时，处于水中跟随模式的泡囊鲵会尝试在附近水域与主人会合。等待中的个体留在等待点。 / A following Bubble Salamander rejoins its owner in nearby water when the owner teleports into water. Waiting salamanders stay at their waiting point.

**中文**

- **栖息与生长。** 生命值 16，护甲和韧性为 0，捕食伤害 3。自然生成列需要从生成方块起连续 3–9 格水，水面上方是见天的空气。幼体会游动，通常 20 分钟长大，有与成体相同的体色系统，不能被佩戴。该生物没有专属物品掉落。
- **野外 AI。** 空闲时挑选可到达的水中目标，游一段再停顿。搁浅时尝试返回水中。野生个体会捕食鳕鱼、鲑鱼、热带鱼和河豚，优先找附近可见目标，跳过带名字和从桶里放出的鱼。捕杀一条鱼回复 2 点生命。
- **驯服与等待。** 同一个玩家给野生个体喂 3 条生鳕鱼或生鲑鱼后驯服，进度按玩家记，不显示信任度文本。驯服后可用四种原版生鱼手喂，回复 4 点生命。五种生珊瑚鱼肉也可用来驯服或喂食。喂幼体可加快成长。空手潜行右键切换等待和随主人在水中游动。等待时偶尔会离开原位，去吃等待点 7 格内的掉落生鱼，吃后回复 4 点生命并返回原位。允许生物拾取环境食物时才会捡食。驯服后不猎杀活鱼。
- **佩戴。** 在水下卸掉头盔，用主手空手右键自己的成年泡囊鲵。它套在头上，每 tick 补满空气，水下挖掘速度免受浸水与悬浮两项惩罚，清除并阻止挖掘疲劳。佩戴时提供持续的夜视画面，离开即结束且不覆盖已有药水效果。玩家眼睛离开水面自动摘下，可用 **B** 手动摘下。死亡、退出和切换维度也会解除佩戴。佩戴状态下，模型会随玩家从直立调整到水平游泳姿势，尾巴、鳍鳃和肢体随游动变化。
- **水桶。** 用水桶右键未佩戴个体可装桶，已驯服个体仅主人可装。重新放出后保留年龄、体色、混色种子、性别和驯服状态等实体数据。
- **繁殖与遗传。** 两只异性、已驯服、未佩戴且在水中的成年体，用生鱼进入繁殖。暖水海洋、温水海洋及深温水海洋禁繁殖。双方同主人时，后代自动驯服给该玩家。雌性有额外小鳍。体色及其花纹 **90% 母本、9% 父本、1% 重抽**。绿色、粉色、黄色、黑色、褐色、红色、蓝色权重各 2，白化与混色各 1。体色也作用于泡囊。新混色用单个 64 位种子确定斑块位置，客户端按需生成贴图，同时最多缓存 32 种动态花纹。较旧的 32 种预设花纹仍可读入。

**English**

- **Habitat and growth.** Salamanders have 16 health, zero armor and toughness, and a 3-damage hunting bite. Natural placement needs 3–9 consecutive water blocks starting at the spawn cell, with sky-exposed air above. Babies swim, normally mature in 20 minutes, and use the same color system as adults. Only adults can be worn. There is no species-specific item drop.
- **Wild behavior.** A salamander chooses a reachable point in the water, swims there, and pauses. A stranded salamander tries to return to the water. Wild individuals hunt nearby visible cod, salmon, tropical fish, and pufferfish. They skip named and bucket-released fish. A kill restores 2 health.
- **Taming and waiting.** Feed a wild salamander three raw cod or salmon from the same player. Progress is tracked per player without a visible trust counter. Tamed salamanders accept all four vanilla raw fish and heal 4 health. All five raw Coral Fish also work for taming or feeding. Feeding a baby speeds up growth. Sneak-right-click with an empty main hand to toggle waiting and underwater following. A waiting pet can pick up raw fish within seven blocks of its waiting point when mob pickup rules allow, heal 4 health, and return to that point. Tamed salamanders leave live fish alone.
- **Wearing.** Submerge, take off your helmet, and right-click your tamed adult with an empty main hand. The bubble refills air every tick, removes the submersion and floating mining penalties, and clears and prevents Mining Fatigue. It provides a continuous Night Vision view while fitted and leaves existing potion effects intact. It detaches when your eyes leave the water. Press **B** to remove it manually. Death, logout, and dimension changes also detach it. The model follows the wearer's upright or horizontal swimming pose, with animated limbs, gills, and tail.
- **Buckets.** Use a water bucket on an unworn salamander. Only its owner can bucket a tamed one. Releasing it preserves its age, coat, mixed seed, sex, and taming data.
- **Breeding and inheritance.** Feed raw fish to two tamed adults of opposite sexes while both are in water and neither is worn. Warm, lukewarm, and deep lukewarm oceans are excluded from breeding. Offspring of two pets with the same owner inherit that owner. Females have extra frills. Offspring inherit the mother's coat and pattern 90% of the time, the father's 9%, or roll a new coat 1%. Green, pink, yellow, black, brown, red, and blue each have weight 2. Albino and mixed each have weight 1. Coat color also affects the bubble. New mixed coats use a single 64-bit seed to generate patches on the client, which caches up to 32 generated patterns. The 32 older preset patterns remain readable.

[实机 / In game](docs/assets-for-readme/bubble-salamander-intro.gif)

<a id="velocipod"></a>
## 迅敏节虫 / Velocipod

空中离座后，驯服的迅敏节虫会滑降并寻找安全落点。无人骑乘时，它会协助 32 格内的主人攻击新目标。骑乘者上下坐骑时会调整重心，在背上仍可拉弓、用弩、投掷三叉戟和进食。 / After an airborne dismount, a tamed Velocipod glides toward a safe landing. While unridden, it assists an owner within 32 blocks against newly attacked targets. Riders shift their weight when mounting and dismounting, and can use bows, crossbows, tridents and food from the board stance.


**中文**

- **属性与取食。** 成年体 80 生命、8 护甲，幼体 40 生命、0 护甲。对玩家是中立生物，受攻击会反击，简单、普通、困难难度咬击 **8 / 10 / 12**。主动捕猎史莱姆，成年体可打所有体型，幼体只主动打最大生命 4 或以下的小、中史莱姆。每次有效咬击史莱姆给节虫 **生命恢复 II 4 秒**，幼体咬中合格史莱姆额外缩短 30 秒成长时间。会被它捕猎的史莱姆在 16 格内尝试向外逃离。
- **甘蔗。** 在环境交互规则允许时，会从甘蔗顶部吃掉一格，保留根部，并寻找符合原版种植条件的空位补种。手喂每份甘蔗有 **20%** 概率驯服。每吃一份恢复 **4 点生命**和 **50 点体力**。即使体力已满，主人也可以给受伤的节虫喂甘蔗。
- **育幼。** 成年体击杀最大型史莱姆可触发育幼。它先找干燥、有空间、附近没有敌对生物的安全地面位置，抵达后育幼 **60 秒**，产一只幼体。完成后繁殖冷却 20 分钟。幼体自然成长 20 分钟，有 90% 继承亲本体色、10% 随机抽色。绿、紫、蓝、粉、黄是两年龄阶段共有的五种配色。没有专属死亡物品掉落，死亡时背包内容会掉出。
- **迅敏翼鞘与哨片。** 幼体长大和成年体成功产下幼体时，各从发生该行为的个体掉落一片迅敏翼鞘。将记录了来源的翼鞘与一个铁锭无序合成，可做成绑定该个体的迅敏哨片。创造模式下，持翼鞘或哨片潜行右键可清除记录，再持空白物品右键一只迅敏节虫可重新记录。主人右键吹哨，可呼唤同维度 128 格内、所在区块正在模拟的个体。它会飞到主人身边寻找安全落点。骑乘时用自己的哨片吹哨，可让这只节虫在空中离座后留在原处。再次吹这片哨或重新骑乘会解除滞空。
- **骑乘。** 主人空手右键已驯服成年体可站上背部。战斗或育幼中的个体不能骑。方向键移动，地面约 **5 格/秒**。跳跃键起飞和抬升，空中前后移动结合视角俯仰控制升降，普通飞行 **12 格/秒**，疾跑 **36 格/秒**。降低高度接近地面会着陆。潜行下坐骑。骑手和节虫一起侧倾，最大 30°，冲刺时更快振翅。碰撞会检查骑手头顶空间。起飞、悬停、前飞、转向、降落和待机均有动画表现。
- **体力与背包。** 体力为 0–100，骑乘时以无数字进度条占用经验条位置。低于 30 点不能冲刺。着地每 tick 回 1 点，空中速度不超过 2 格/秒每 tick 回 0.2 点，普通飞行每 tick 耗 0.1 点，冲刺每 tick 耗 0.25 点。一次甘蔗回复 50 点。主人潜行右键或骑乘时按 **E** 打开 27 格背包。有甘蔗且低于 50 点时会自己消耗一份。
- **视角。** 原版第三人称背面、Ninjas Free Play 的自由和固定视角会随速度拉远。在 `config/yagens_mobs/yagens_mobs-client.toml` 中，`velocipodMaxCameraPullback` 默认最多增加 4 格，可设 0–16，设 0 关闭。

**English**

- **Stats and hunting.** Adults have 80 health and 8 armor. Juveniles have 40 health and no armor. Velocipods are neutral to players and retaliate when attacked. The bite deals **8 / 10 / 12** on Easy, Normal, and Hard. Adults hunt all sizes of regular slime. Juveniles only hunt small and medium slimes with a maximum of 4 health. A successful slime bite grants **Regeneration II for four seconds**. A juvenile also takes 30 seconds off its growth time for each successful bite on eligible prey. Slimes the Velocipod can hunt try to flee out of its 16-block radius.
- **Sugar cane.** When mob interactions are allowed, Velocipods eat a block off the top of a cane stalk, leave the root, and look for an empty slot where vanilla cane can grow. Each hand-fed cane has a **20%** chance to tame a wild Velocipod. Eating one restores **4 health** and **50 stamina**. Owners can feed injured Velocipods even when stamina is full.
- **Brooding.** Killing a largest-size slime can make an adult brood. It first seeks dry, clear ground away from hostile mobs. After **60 seconds** at a safe site it produces one juvenile, then enters a 20-minute cooldown. Juveniles mature in 20 minutes. A juvenile inherits the parent's color 90% of the time and rolls a random color 10% of the time. Both ages come in green, purple, blue, pink, and yellow. The species has no dedicated death loot and drops its backpack contents on death.
- **Wing Case and Whistle.** A Velocipod sheds one Wing Case when it matures or successfully produces a juvenile. Shapelessly craft one recorded Wing Case with one iron ingot to make a Whistle bound to that Velocipod. In Creative mode, sneak-use a Wing Case or Whistle to clear its record, then use the blank item on a Velocipod to record it. Its owner can use the Whistle to call it from up to 128 blocks away in the same dimension while its chunk is ticking. It flies over and seeks a safe landing nearby. Use its Whistle while riding to make the Velocipod hold position after an airborne dismount. Use it again or remount to release the hold.
- **Riding.** The owner can empty-hand right-click a tamed adult to stand on its back. A fighting or brooding adult cannot be mounted. Move at about **5 blocks/s** on the ground. Jump to take off or climb. In flight, forward and backward motion follow the camera pitch. Cruise at **12 blocks/s** or sprint at **36 blocks/s**. Descend to land and sneak to dismount. Mount and rider bank together up to 30° and the wings beat faster during sprints. Movement checks rider headroom. Takeoff, hovering, forward flight, turns, landing, and idle movement have distinct animation behavior.
- **Stamina and backpack.** Stamina ranges from 0 to 100 and replaces the experience bar with an unnumbered bar while riding. Sprint requires 30 stamina. Recover 1 per tick on the ground or 0.2 per tick in the air at up to 2 blocks/s. Ordinary flight consumes 0.1 per tick and sprinting consumes 0.25. A cane restores 50 points. The owner can sneak-right-click or press **E** while mounted to open a 27-slot backpack. The Velocipod eats a stored cane when below 50 stamina.
- **Camera.** The rear third-person camera and Ninjas Free Play free and fixed cameras pull back with speed. In `config/yagens_mobs/yagens_mobs-client.toml`, `velocipodMaxCameraPullback` defaults to four extra blocks and accepts 0–16. Set it to 0 to disable the pullback.

迅敏哨片吹出约 1.6 秒的单音长哨。节虫从远处赶来时可加速至每秒 18 格，接近主人时减速。加速沿用原本的体力条件。 / The whistle plays a single sustained note of about 1.6 seconds. A Velocipod answering from far away can reach 18 blocks/s and slows as it approaches its owner. The normal stamina rules for sprint flight still apply.

[实机 / In game](docs/assets-for-readme/velocipod-intro.gif)

<a id="lumen-butterfly"></a>
## 蓄辉蝶 / Lumen Butterfly

### 捕获、跟随与经验 / Taming, following and experience

主人使用传送命令时，跟随的蓄辉蝶会返回主人身边。若原区块已经卸载，服务器会按跟随记录短暂加载它并找回原来的个体。 / Following butterflies rejoin their owner after teleport commands. If the old chunk has unloaded, the server briefly loads the recorded chunk to recover the original butterfly.

- **中文。** 自然群是成年蝶，生命值 8，九种基础色等概率。幼体是繁殖产生的毛毛虫，通常在地面爬行，20 分钟后长大并参与蝶群经验分配和基础色能力。用对应植物右键一次即可驯服。主人潜行右键切换跟随和等待，最多 **7 只**跟随，满员后的新宠先等待。跟随中的蝶免疫主人伤害，所有蝶免疫仙人掌和凋零玫瑰。成蝶沿各自倾斜的椭圆轨道慢速围绕主人，面朝实际飞行方向。离开主人 32 格或穿越维度时，登记跟随的个体会尝试返回主人附近的安全位置。
- **English.** Natural groups consist of adults with 8 health and equally likely base colors. Caterpillars are born through breeding, normally crawl, and mature after 20 minutes. Experience sharing and base-color powers start at adulthood. One use of the matching plant tames a butterfly. Owners can sneak-right-click to switch between following and waiting. Up to **seven** butterflies can follow at a time, and newly tamed pets wait when the slots are full. Followers are immune to damage caused by their owner. All butterflies are immune to cactus and wither roses. Flying adults trace individual tilted elliptical orbits and face their actual direction of flight. Registered followers can rejoin their owner at a safe point from more than 32 blocks away or from another dimension.

- **中文。** 野生成蝶会飞向约 12 格内的经验球并吸收。玩家击杀生物时，把原本掉落的经验均分给同维度、32 格内的成年跟随蝶。绿色加成先算再均分，专用经验粒子从死亡生物飞到每只蝶。经验以小数保存，主人普通右键取回，整点进入经验条，余数保留在账本里。有主蝶死亡会把正余额返给主人，包括离线主人上线后的结算。无主蝶死亡时一般掉 2–3 个较大经验球，经验不足时更少，小数余量保留。
- **English.** Wild adults fly toward experience orbs in about a 12-block search area and absorb them. When a player kills a mob, its normal experience is split among adult followers within 32 blocks in the same dimension. The green multiplier is applied before division, and custom experience particles fly from the defeated mob to each butterfly. Balances preserve fractions. Right-click as owner to withdraw. Whole points reach the bar, with remainders kept in the ledger. A pet's positive balance returns to its owner on death, with offline payouts held until the owner is available. Wild butterflies normally drop two or three larger orbs on death. Low totals may produce fewer, and fractions are retained.

受伤的蓄辉蝶每吸收 1 点经验就恢复 1 点生命，按实际入账的经验计算，小数也有效。吸收的经验仍存入余额。 / Injured butterflies recover one health per experience point credited, including fractions. The absorbed XP remains in their balance.

跟随中的库娃完成击杀时，同一主人的跟随蝶也能按原有规则收取这次击杀实际产出的经验。待命库娃击杀时，游戏照常掉落经验球。 / The same owner's following butterflies can collect the experience awarded for a following Kavat's kill. Kills by a waiting Kavat use the ordinary experience drop rules.

### 颜色与能力 / Colors and powers

| 颜色 / Color | 驯服植物 / Taming plant | 效果、开销和叠加 / Effect, cost and stacking |
| --- | --- | --- |
| 金 / Gold | 蒲公英 / Dandelion | 金蝶自己或其跟随玩家濒死时可触发图腾。每只共享一个 10 分钟冷却，蝶群轮流触发。触发后回到 1 点生命，并获得生命恢复 II 45 秒、伤害吸收 II 5 秒和抗火 40 秒。 / Saves itself or its followed player from fatal damage. Its two uses share one ten-minute cooldown per butterfly. Ready gold followers take turns. The saved target returns to 1 health with Regeneration II for 45 seconds, Absorption II for 5 seconds, and Fire Resistance for 40 seconds. |
| 银灰 / Silver | 茜草花 / Azure Bluet | 蝶群吸收击杀经验时给主人 30 秒速度，每只加一级。 / When the swarm absorbs kill XP, grants Speed for 30 seconds at one level per silver follower. |
| 红 / Red | 虞美人 / Poppy | 蝶群吸收击杀经验时给主人 30 秒力量，每只加一级。 / When the swarm absorbs kill XP, grants Strength for 30 seconds at one level per red follower. |
| 黑 / Black | 凋零玫瑰 / Wither Rose | 主人没有夜视时可购买 30 秒夜视。同色中能付款的蝶均摊 1 经验。 / Buys 30 seconds of Night Vision when the owner lacks it. Eligible black butterflies split the total cost of 1 XP. |
| 粉 / Pink | 粉红色郁金香 / Pink Tulip | 主人未满血时维持生命恢复，每只参与者每秒消耗 1 经验并增加一级。已有其他生命恢复来源时让其先发挥。 / While the owner is injured, each contributing pink butterfly spends 1 XP per second and adds one level of Regeneration. Existing Regeneration from another source takes precedence. |
| 绿 / Green | 仙人掌 / Cactus | 击杀经验总量按 `1 + 跟随绿蝶数` 放大再均分。野生绿蝶吸收经验球时翻倍。 / Multiplies kill XP by `1 + number of green followers` before splitting. Wild green butterflies double the value of absorbed orbs. |
| 蓝 / Blue | 矢车菊 / Cornflower | 主人没有水下呼吸时可购买 30 秒水下呼吸。同色能付款的蝶均摊 1 经验。有蓝色成蝶跟随时，蝶群可以被气泡包裹着下水跟随。 / Buys 30 seconds of Water Breathing when the owner lacks it. Eligible blue butterflies split the total cost of 1 XP. An adult blue follower lets the swarm follow underwater inside bubbles. |
| 褐 / Brown | 棕色蘑菇 / Brown Mushroom | 加速 3 格内工作的熔炉、高炉、烟熏炉、酿造台和灶钳蟹厨房，也能缩短附近织纹蛛出书后的休息。每只成蝶每额外推进 80 游戏刻消耗 1 点经验，各目标单独扣费。速度为 `1 + 参与褐蝶数` 倍。可让驯服的褐蝶在工作区待命。 / Speeds up active furnaces, blast furnaces, smokers, brewing stands, and Hearthclaw kitchens within three blocks. It also shortens a nearby Weaver Spider's rest after weaving a book. Each adult helper spends 1 XP per 80 extra ticks added to each target. Speed is `1 + number of brown helpers` times normal. You can station a tamed brown butterfly at the work area. |
| 浅蓝 / Light Blue | 兰花 / Blue Orchid | 原版掉落流程使用时运或抢夺时，每只有余量的浅蓝蝶消费 1 经验，共同提高对应附魔的有效等级。时运 III 加两只可达时运 V，工具自身附魔保持原样。 / When mining or killing resolves applicable Fortune or Looting loot, each funded light-blue follower spends 1 XP to add one effective level. Fortune III plus two followers acts as Fortune V while leaving the tool's enchantments intact. |

### 繁殖与彩色 / Breeding and rainbow lineage

- **中文。** 成年蝶不靠喂食繁殖。附近 8 格有各自对应的植物时，不在冷却的成年蝶每秒有 1% 概率进入 60 秒可繁殖状态。支持对应的盆栽。两只已就绪异性接近后生一只幼体，亲本冷却五分钟。后代基础色 49% 随母、49% 随父、2% 随机。双亲同主则后代继承主人，跟随槽满时等待。
- **English.** Adult butterflies breed around plants. With its own matching plant within eight blocks and its cooldown over, each adult has a 1% roll per second for a 60-second readiness window. Matching potted plants count. Ready adults of opposite sexes produce one caterpillar when they meet and both enter a five-minute cooldown. The base color follows the mother 49%, the father 49%, or a random roll 2% of the time. A child with two parents owned by the same player inherits that owner and waits if the swarm is full.

- **中文。** 九个基础色按上表固定为九个位。自然生成只占自己的位。后代合并双亲血脉，并加入自己基础色的位。九个位齐全时变成有附魔光效的彩色变种，能力替换为群体护盾。彩蝶跟随时可保护自己和该主人的其他跟随蝶，每抵消 1 点经过护甲等结算后的伤害，消耗 1 经验。余额可低至 **−1,000**，有多只彩蝶时依次承接剩余伤害。可普通右键从主人经验偿债。自然生成没有彩蝶。
- **English.** The nine table rows define nine fixed lineage bits. A wild spawn begins with its own bit. A child combines both parents' bits and adds its own base color. Completing all nine produces a rainbow variant with an enchantment glint and a swarm shield in place of the base power. A following rainbow butterfly shields itself and its owner's other followers, spending 1 XP per point of final damage prevented. Each balance can reach **−1,000**. Multiple rainbows cover remaining damage in turn. The owner can right-click to repay the debt with their XP. Rainbow butterflies come from breeding rather than natural spawn rolls.

[环绕实机 / Orbit footage](docs/assets/lumen-butterfly-orbit.gif) · [经验吸收实机 / XP footage](docs/assets/lumen-butterfly-xp.gif)

<a id="salvage-ray"></a>
## 拾遗鳐 / Salvage Ray

**中文**

- **巢穴与变种。** 在末地外岛的末地高原、中地和荒地生成崖边巢穴 `yagens_mobs:salvage_ray_nest`。结构集合的候选间距参数为 19 区块、最小间隔参数为 7 区块。候选地表高度为 Y 41–106，朝前 7 格的地面至少低 16 格，后方 3 格仍要有接近候选高度的地面。默认合格候选点经过 75% 判定。巢穴是依地形造出的不规则末地石岩台，外缘点缀紫颂植物和花，中央留出降落和进出空间。巢匣首次就绪时生成 2–3 只常驻拾遗鳐。普通玩家放置的巢匣不创建新鳐群。可使用刷怪蛋。拾遗鳐生命 24、护甲 2，拥有蓝、紫、粉、黑、白化五种配色。单尾、双尾、三尾权重为 3∶2∶1，每尾六关节，末端动作随升降与转向逐节滞后。死亡会掉出仍带着的货物，没有专属肉类。
- **拾遗。** 巡航中约每 4 tick 搜索 64 格球形范围内的下坠物品。确认下方通向虚空后，根据目标速度和剩余下坠距离加速飞往预判的拦截点，并检查双方在相邻 tick 之间的接触，避免高速目标从身旁穿过。也会拾取地面的掉落物，一次顺手收集拾取点 2.5 格内可见的其他物品，最多携带 **64 件**，可以混装。运送地面物品途中发现虚空坠落物或待救援玩家时，会放下当前货物并优先拦截。优先返回已认定的常驻巢匣，必要时在约 128 格内择近找巢匣。箱子只剩部分容量时先存能存的，剩下的掉在巢匣上。货物随实体存档。
- **飞行避障。** 拾遗鳐会按自身碰撞体积寻找能飞过的入口。载人时也会为乘客留出空间。附近的地面掉落物如果找不到可拾取的位置，会暂时跳过。已锁定的拾取或救援目标在 60 秒内未接到，也会被放弃，拾遗鳐随后可以处理其他目标。
- **繁殖与幼体。** 成鳐把捡来的物品交给自己认定的巢匣时，若巢匣内有紫颂果，会根据实际存进去的数量判定。成功概率为 `(5 + 入箱数量 / 8) %`，例如 8 件为 6%，64 件为 13%。成功时消耗一颗紫颂果，繁殖就绪状态存档并持续到配对成功。两只就绪成鳐在 16 格内会尝试靠近，生出一只幼体后双方清除状态。幼体按成年模型的 55% 缩放，12 点生命、0 护甲，随机继承一位亲本的体色和尾数，跟随亲本，20 分钟后长大。幼体长大后才参与拾遗、救援、载人和架索。
- **巢匣与线路。** 右键拾遗巢匣打开 27 格库存，支持漏斗和比较器。点击库存界面的名称编辑，按回车保存。普通玩家可以给自己放置或自然生成的无主巢匣改名。服务器区域保护仍然生效，管理员也可管理他人的巢匣。用同一枚指南针依次右键两个巢匣可创建双向线路，一座巢匣可连到多个站点。手持指南针显示可视范围内的虚拟线路，潜行右键线路，或潜行右键巢匣后点击条目，可取消连接。右键红石切换该站的潜影弹拦截。拾遗鳐空闲时在当前巢匣附近 64 格内自由游动。
- **载人。** 手持紫颂果能吸引约 20 格内的空闲拾遗鳐。把紫颂果扔到地上才是投喂。它会捡起并带回巢匣，吃掉一颗，认定进食位置 8 格内的巢匣。拿紫颂果右键鳐鱼打开当前巢匣的直连航线，界面显示当前站名、距离和方位。拾遗鳐在选择窗口内等候，选站后玩家双手抓住腹部，由它飞往站点并在附近安全位置放下。到达后认定目的地并改用该处作为当前巢匣。潜行取消载人。
- **坠落救援。** 空手潜行右键巢匣登记，再操作一次取消。负责该巢的拾遗鳐会使用 64 格预判拦截逻辑救援已登记的玩家，包括向虚空坠落和下方有地面的高空急坠，并送回巢匣附近的安全落点。滑翔、创造飞行或已乘坐其他实体时不会触发。每只拾遗鳐成功接住玩家后冷却 30 秒。
- **长岩丝接力。** 用抛索器打好第一枚岩钉，保持牵线，右键空闲拾遗鳐，再瞄准第二锚面使用抛索器。岩丝延伸到拾遗鳐身上，抵达目标后它安装第二枚锚钉。这个流程跳过普通的 64 格限制，瞄准长度取玩家渲染距离和视线到维度高度边界距离的较小值，同时要求线路处于已加载区块、锚面有效且索卷足够。点空处会取消接力选择。每卷仍提供 32 格，第一格的装弹规则沿用普通抛索器。成功后岩丝可抓握和回收。失败时已付索卷会尝试从第一锚点返还。

**English**

- **Nests and variants.** The structure `yagens_mobs:salvage_ray_nest` generates on cliffs in the End highlands, midlands, and barrens. Its structure set uses a spacing of 19 chunks and a separation of 7. A site needs terrain at Y 41–106, a drop of at least 16 blocks seven blocks ahead, and ground near the site height three blocks behind. Eligible candidates have a default 75% roll. The nest is an irregular end-stone ledge with chorus plants and flowers on its edges and a clear flight approach to the box. The central box seeds 2–3 resident rays when it first becomes ready. Player-placed boxes do not seed a group. A spawn egg is available. Rays have 24 health and 2 armor and come in blue, purple, pink, black, and albino. One, two, and three tails have weights of 3:2:1. Each tail has six joints that lag in succession during turns, climbs, and dives. A ray drops any carried stack on death and has no dedicated meat drop.
- **Salvage.** While patrolling, a ray scans for falling items in a 64-block radius about every four ticks. It predicts where targets over the void will fall and adjusts its diving speed to intercept them. Contact checks account for motion between ticks so a fast target can be caught as it passes. A ray also gathers grounded drops, including other visible drops within 2.5 blocks of a pickup, up to **64 items** across mixed stacks. It lets go of ground cargo to intercept a void drop or rescue a falling player. It prefers its home box for delivery and can search for a nearby box within about 128 blocks. It stores whatever fits and drops the overflow on top of the box. Carried stacks are saved with the entity.
- **Flight navigation.** Rays look for openings wide enough for their bodies and leave room below when carrying a passenger. They skip nearby ground drops when they cannot find a reachable pickup position. A ray abandons a pickup or rescue target it has pursued for 60 seconds and can then pursue other targets.
- **Breeding and juveniles.** When an adult deposits recovered items in a known Nest Box with chorus fruit, the chance is `(5 + items actually deposited / 8) %`. Eight items give a 6% chance and 64 give a 13% chance. On success it eats one fruit and remains ready until breeding succeeds, including through a save and reload. Two ready adults within 16 blocks can approach and produce one juvenile, then both reset their readiness. A juvenile is 55% of adult size, has 12 health and no armor, inherits one random parent’s color and tail count, and follows that parent. It matures after 20 minutes and gains the ability to salvage, rescue, carry passengers, and rig lines.
- **Boxes and routes.** Right-click a Salvage Nest Box to open its 27-slot inventory. It works with hoppers and comparators. Click the inventory title to edit it and press Enter to save. Players can rename their own boxes and unowned boxes generated in nests. Server area protection still applies, and administrators can manage other players’ boxes. Use the same compass on two boxes to link them in both directions. Each box can have multiple connections. Holding a compass shows the virtual routes in view. Sneak-use a line or sneak-use the box and select a route to remove it. Right-click with redstone to toggle shulker bullet interception. Idle rays roam within 64 blocks of their current home.
- **Passenger routes.** Holding chorus fruit attracts idle rays within about 20 blocks. Drop the fruit to feed them. A ray brings dropped fruit back to a box, eats one, and recognizes boxes within eight blocks of the meal. Right-click a ray with fruit in hand to choose a direct route from its current home box. Entries show the box name, distance, and bearing. The ray waits while its passenger selects a route. On departure the player hangs beneath it with both hands, then the ray flies automatically and releases them at a safe point near the destination. It recognizes the arrival box and uses it as its new home. Sneak to cancel the ride.
- **Void rescue.** Empty-hand sneak-right-click a Nest Box to sign up or cancel. A resident ray uses 64-block predictive interception to catch registered players falling into the void or falling rapidly toward solid ground, then returns them safely to the box. Creative flight, elytra flight, and existing passengers do not trigger rescue. A ray has a 30-second cooldown after a successful pickup.
- **Long silk relay.** Fire the first pin, keep the line attached to the launcher, and right-click an available ray. Aim at the second anchor and use the launcher again. The silk follows the ray until it flies to the target and sets the second pin. The relay bypasses the ordinary 64-block limit. Aim distance is limited by the shorter of render distance and the height boundary along the view ray. It also requires loaded chunks, a valid anchor, and enough spools. Using the launcher while aiming at empty sky cancels the relay selection. Each spool gives 32 blocks and the designated chamber slot follows the normal launcher rules. The completed line can be climbed and recovered. A failed relay attempts to return the paid spools at the first anchor.

拾遗鳐吃下一颗紫颂果后获得 **生命恢复 II，8 秒**，带回巢匣进食和繁殖时吃果均会触发。 / Eating a chorus fruit grants a ray **Regeneration II for 8 seconds**, whether it brought the fruit back or ate it to breed.

**拾遗鳐蜕膜。** 幼体长大后掉落一片。用铁砧花费 1 级经验将一片蜕膜贴在护甲或鞘翅上，保留装备原有的铁砧惩罚。每件装备最多贴一片。穿戴时若即将坠入虚空，最低可放置层会生成最多 3×3 格的紫色云雾平台，消耗一件装备上的蜕膜。云雾 5 秒后消散，可站立和作为搭建支撑。每次连续坠落只能触发一次，用掉的蜕膜可用铁砧补贴。 / A juvenile sheds one molt upon reaching adulthood. Apply one molt to each piece of armor or elytra for one anvil level, preserving its prior work penalty. When a wearer is about to fall into the void, a single equipped coating is consumed to form up to a 3×3 cloud platform at the lowest build layer. The cloud supports standing and building, then disperses after five seconds. Protection triggers once per uninterrupted fall. A spent coating can be replaced at an anvil.

按住 Shift 查看装备上的紫色「虚空保护」提示。云雾在出现后 3.5 秒浮现细裂纹，4.4 秒时裂纹加深，5 秒时消散。 / Hold Shift over coated gear to see its purple Void Protection tooltip. Fine cracks appear after 3.5 seconds, deepen after 4.4 seconds, and the cloud disperses at 5 seconds.

[实机 / In game](docs/assets/salvage-ray/salvage-ray-ingame.gif) · [实机变种 / In-game variants](docs/assets/salvage-ray/salvage-ray-ingame-variants.png) · [新巢穴 / Redesigned nest](docs/assets/salvage-ray/salvage-ray-ingame-nest.png) · [幼体 / Juvenile](docs/assets/salvage-ray/salvage-ray-ingame-juvenile.png)

<a id="snowcache-weasel"></a>
## 雪藏鼬 / Snowcache Weasel

### 驯服、乘坐与整理 / Taming, perching, and sorting

- 雪藏鼬有 10 点生命值，成年和幼年各有蓝、浅蓝、浅粉、白色四种配色。用生兔肉必定驯服，生鸡肉有三分之一概率。给两只靠近的已驯服成年雪藏鼬各喂一块生兔肉或生鸡肉即可繁殖，繁殖后冷却 5 分钟。求偶期间会暂停整理。幼体可以驯服和上肩，长大后开始工作。
- 主人空手右键后，成年雪藏鼬坐在头顶，幼年雪藏鼬坐在肩上。乘坐期间，潜行右键箱子可循环切换这只鼬对该箱子的**存取、只存、只取**模式，大箱子视为一个箱子。空手潜行右键其他方块让它下来，并从新地点开始找箱子。
- 成年雪藏鼬坐在头顶时，按住潜行可查看它当前的工作点。金色轮廓标出工作点，青色轮廓标出半径 16 格内可识别的容器。放下后，工作点会更新到新位置。
- 成年驯服后会搜索工作点半径 16 格内的箱子，距离同时计算水平和高度。派发配方图沿用已设定的工作点。它按箱子里第一个非空格的创造模式标签分类，物品属于多个标签时采用标签列表中的首个分类标签。未列入任何分类标签的物品归为一类。空箱收到第一件物品后建立自己的分类。
- 它优先搬同标签的一批，一次最多搬九格。已装上的货物找不到同类位置时，优先放进最近且能容下整批的箱子，放置时先用箱尾。普通箱里的异类货物有合适去处才会启动搬运。箱位、模式和权限在物品实际转移时再次校验，未放下的货物会留在雪藏鼬身上，等待箱子变化。
- The weasel has 10 health. Adults and juveniles each come in blue, light blue, light pink, and white. Raw rabbit always tames it. Raw chicken succeeds one third of the time. Feed two nearby tamed adults one raw rabbit or raw chicken each to breed them. They pause work while courting and have a five-minute breeding cooldown. Juveniles can be tamed and ride on a shoulder, and they start work as adults.
- Right-click the weasel with an empty hand to pick it up. Adults perch on your head and juveniles perch on your shoulder. While carrying a weasel, sneak-right-click a chest to cycle **deposit and withdraw**, **deposit only**, and **withdraw only** for that weasel. Both halves of a large chest share one mode. Sneak-right-click another block with an empty hand to set it down and assign a new work area.
- Sneak while carrying an adult Snowcache Weasel on your head to see its current work point. Gold outlines the work point, and teal outlines eligible containers within 16 blocks. Setting the weasel down assigns the new work point.
- A tamed adult searches for chests within a three-dimensional radius of 16 blocks from its assigned work point. Blueprint jobs use the same work point. The first occupied slot defines the chest’s creative tab. Items on multiple tabs use the first category tab in tab order. Items absent from category tabs share an uncategorized group. The first item placed in an empty chest establishes its category.
- The weasel carries up to nine stacks of the same category per trip. If a matching chest cannot receive the remaining cargo, it first looks for the nearest chest that can hold the entire batch and starts by appending to occupied slots. Items in ordinary mixed chests are only picked up for a matching or empty destination. Permission, capacity, and interaction mode are rechecked during transfers.

雪藏鼬每吃一份生兔肉或生鸡肉就回满生命，繁殖冷却期间也能给受伤个体喂食。 / Eating raw rabbit or chicken fully heals a Snowcache Weasel. An injured weasel can eat during its breeding cooldown.

**雪藏鼬绒毛。** 雪藏鼬每次成功从实物容器取放物品，有 **2%** 概率掉一撮。主手持绒毛，副手拿样品。对箱子或当前版本支持的已放置精妙背包使用可固定这个物品，潜行使用可固定样品所属的创造模式标签页。设置新分类消耗一撮绒毛，清空容器后仍保留。副手留空时，使用绒毛会显示固定分类、首件物品推断的自动分类，或空容器的状态。潜行使用可清除固定分类。物品提示会显示当前绑定的使用键和潜行键。 / Each successful weasel transfer at a physical container has a **2%** chance to drop one fur. Hold fur in your main hand and a sample in your offhand. Use it on a chest or a supported placed Sophisticated Backpack to pin the item, or sneak-use to pin the sample's creative tab. Setting a new label consumes one fur and survives emptying the container. With an empty offhand, using the fur shows the pinned category, the automatic category inferred from the first item, or the empty-container state. Sneak-use clears the pinned category. The tooltip displays the current Use and Sneak bindings.

**驿站取件。** 用绒毛先右键自己驯服的成年雪藏鼬，再右键同维度的自有秃鹫驿站，绑定消耗一撮绒毛。雪藏鼬空闲时走到驿站取已送达的邮袋，或拾取驿站附近的秃鹫长羽。回到工作区后，邮袋内容每批最多九格，按平常规则分类。空邮袋可潜行右键雪藏鼬取回。服务端配置 `snowcacheWeasel.postRange` 默认允许驿站距离工作点水平 **256 格**，设为 0 停用取件。 / **Post pickups.** Use fur on your tamed adult weasel, then on your Vulture Post in the same dimension. A new link consumes one fur. An idle weasel walks to the post to collect delivered mail or pick up nearby Flight Feathers. It returns to its work area and sorts a mailbag's contents in batches of up to nine stacks. Sneak-use the weasel to reclaim the empty bag. The server setting `snowcacheWeasel.postRange` defaults to **256 blocks** horizontally from the work point. Set it to 0 to disable pickups.

雪藏鼬从容器取出分类物品或配方材料时，如果站在比容器底部高至少一格的位置，就会探身向下翻找。 / When a weasel retrieves sorting items or recipe ingredients from a container whose base is at least one block below its feet, it leans down to rummage.

**厨房补货。** 工作中的雪藏鼬把食材柜当作只存容器。厨房有灶钳蟹和有效目标菜品时，雪藏鼬会从工作范围内可取物的容器取料，送到厨房 8 格内且在其工作范围内的食材柜。补货会合计厨房附近食材柜里的存量，补齐一批所缺的直接食材。灶钳蟹自备的食材和需要放到餐具页的容器由原有流程处理。已指定菜品时按指定配方补货。更换菜品后，实际取放前会按新配方重新计算缺口。

**Kitchen restocking.** A working Snowcache Weasel treats Food Cabinets as deposit-only. A kitchen with a Hearthclaw chef and an active dish requests ingredients from accessible storage in the weasel's work area. Deliveries use a Food Cabinet within eight blocks of the kitchen and within the weasel's work area. The weasel counts nearby cabinets together and supplies missing direct ingredients for one batch. The chef's contribution and items for the Serving Supplies page follow the existing cooking rules. A selected order takes precedence over the daily dish. The weasel rechecks the recipe and its shortages when picking up and depositing items.

### 配方图 / Recipe Blueprint

- 同时安装 JEI 后，模组标签页和工作台配方会提供配方图。多人游戏中，客户端与服务端均需安装 JEI 才能编辑并派发配方图。配方用五张纸、一个墨囊和一个淡蓝色染料。
- 右键配方图，在搜索框输入物品名或注册名。也可以在玩家物品栏里把 JEI 的物品拖到配方图上。点击配方中的材料可以展开或折叠支线，点左右箭头翻配方，滚轮缩放，拖动画布平移，点「适应画布」可以重新取景。右侧合计区分别列出直接材料和按已展开子配方折算的材料，这两组数字无需相加。悬停物品图标可查看提示。相同的材料格共享已选子配方和合成余量。
- 工作台配方节点有**任意合成、仅此合成、散件**三个模式。任意合成在可用工作台配方中优先选库存覆盖较好的配方。仅此合成使用选定配方。散件保留该节点所需材料供玩家自行处理。
- 拿已保存的配方图右键驯服的成年雪藏鼬即可派单。它先卸下已有货物，再按任务取料。每一层先取箱中现成的直接材料，缺少的数量再按子配方收集。任务库存可超过普通整理的九格；缺料时仍会带回能拿到的材料和已完成的产物。有可达工作台时，它会按选定规则合成，在交互距离内可以接着做后续批次。存有计划材料的箱子或工作台暂时走不到时，会保留进度并重试约 30 秒。工作结束后，有物品才会提示领取，空手潜行右键取回成品、余料和配方产生的容器。
- 安装农夫乐事时可选烹饪锅配方。雪藏鼬会同时收集烹饪材料和出餐容器，玩家在烹饪锅完成这一步。
- Installing JEI makes the Recipe Blueprint available in the mod tab and at the crafting table. Editing and assigning jobs in multiplayer requires JEI on the server and the client. The recipe uses five paper, one ink sac, and one light blue dye.
- Right-click the blueprint to search JEI by item name or registry ID. From the player inventory, a JEI ingredient can also be dragged onto the item. Click an ingredient to expand or collapse its subrecipe, page through recipes with the arrows, scroll to zoom, and drag to pan. Fit Canvas resets the view. The materials panel lists direct ingredients and the totals after expanding subrecipes. These are alternative summaries. Hover an item to see its tooltip. Equivalent slots share the chosen subrecipe and surplus crafting output.
- Workbench nodes offer **Any recipe**, **Exact recipe**, and **Ingredients only**. Any recipe prefers the supported workbench recipe with the best stock coverage. Exact recipe uses the selected recipe. Ingredients only gathers the materials at that node for the player.
- Use a saved blueprint on your tamed adult weasel to assign the job. It unloads existing cargo first. At each recipe level it takes available direct ingredients from chests and uses subrecipes for the shortfall. A separate job inventory can hold more than nine stacks. It crafts at a reachable crafting table and continues subsequent batches while it stays within interaction range. If the weasel cannot reach a chest with required stock or a workbench, it retains progress and retries for about 30 seconds. A pickup notice appears only when items are available. After it finishes, sneak-right-click with an empty hand to retrieve the output, surplus materials, and remaining containers.
- Farmer's Delight cooking pot recipes include both the ingredients and the serving container. The player cooks the meal in the pot.

### 存储模组兼容 / Storage mod compatibility

**Pack Up 战利品容器。** 安装 Pack Up 2.0.0 后，成年雪藏鼬会自动整理工作区内可取货并能写回原槽的容器里的战利品，也会拆开从秃鹫驿站取回的邮袋里装着的战利品容器。每批最多搬运九堆，空页会清理，暂时放不下的战利品留在里面。战利品容器保留在原槽或原邮袋。单向出口继续按原有规则转运完整的战利品容器，送进可整理的箱子后即可拆包。也可以手持战利品容器右键自己的成年雪藏鼬直接交付，空手潜行右键可领回容器和已取出的货物。

**Pack Up Loot Packages.** With Pack Up 2.0.0 installed, an adult Snowcache Weasel automatically unpacks Loot Packages in its work area's readable, editable storage and in Mailbags collected from Vulture Posts. It sorts up to nine stacks at a time and removes empty pages. Loot stays in the package until there is room, and the package stays in its original slot or Mailbag. One-way outlets continue routing whole packages, which can be unpacked once they reach a compatible chest. You can also hand a package directly to your adult weasel and sneak-use it with an empty hand to reclaim the package and any goods it is carrying.

下表列出 0.3.1 已验证的模组版本。存储模组均为可选依赖。 / The table lists the versions verified for 0.3.1. All storage mods are optional.

| 平台 / Platform | 更多箱子 / Iron Chests | 精妙背包 / Sophisticated Backpacks | Refined Storage | 机械动力 / Create |
| --- | --- | --- | --- | --- |
| NeoForge 1.21.1 | 16.0.7 | 3.26.23.2263 | 2.0.9 | 6.0.10 |
| Forge 1.20.1 | 14.4.4 | 3.26.22.2264 | 1.12.4 | 6.0.8 |
| Fabric 1.21.1 | Fabric 2.0.4 | Fabric Port 3.23.4.3.106 | 2.0.9 | — |
| Fabric 1.21.11 | Fabric 2.0.5 | — | — | Create Fly 6.0.9-5 |
| Fabric 26.3 | Fabric 3.0.0 | Fabric Continuation 3.24.1.3 | — | Create Fly 6.0.9-2 |

Fabric 26.3 同时安装精妙背包移植版和 JEI 时，背包前置要求 JEI 31.16.0.87 或更新版本。 / On Fabric 26.3, the backpack port’s dependency requires JEI 31.16.0.87 or newer when both are installed.

在 Fabric 1.21.1 上，Create Reforged 6.0.10.2 和精妙核心 Fabric 移植版 1.2.9.21.168 同时加载时会在客户端烘焙模型阶段崩溃。为这两个版本分别使用独立实例。 / On Fabric 1.21.1, Create Reforged 6.0.10.2 and the Sophisticated Core Fabric port 1.2.9.21.168 crash during client model baking when installed together. Use separate instances for these two builds.

- **更多箱子与精妙背包**按第一个非空格分类，优先级固定为 100。把背包放在地上后才能让雪藏鼬访问。携带自己的雪藏鼬潜行右键，可以为这只鼬独立设置该箱子或背包的存取模式。背包移动后保留设置。
- **RS 终端与合成终端**默认只取，作为配方图任务的材料来源。携带自己的雪藏鼬打开终端可以切换其存取模式。**输入器**只存、**输出器**只取，通过端口面向的箱子、木桶或支持的背包交接。在它们原有的界面里可以编辑优先级，默认 98。
- **机械动力**通过装在固定物品库上的安山或黄铜漏斗存取，方向随漏斗模式。黄铜漏斗遵守自身筛选条件，红石停机时暂停搬运。携带自己的雪藏鼬空手潜行右键漏斗，可编辑优先级，默认 99。
- 数字越小越优先。容器满了、筛选不匹配或端口暂时不可用时，会尝试其他可用的容器。取自输出口的物品会去同分类或空的箱子，也能交给另一个优先级更高且库存独立的端口。已被 RS 端口用作交接箱的箱子会通过端口操作。

- **Iron Chests and placed Sophisticated Backpacks** use the first occupied slot for sorting and have a fixed priority of 100. While carrying your own weasel, sneak-right-click to assign a mode for that weasel. Its backpack setting follows the backpack when moved.
- **Refined Storage Grid and Crafting Grid** default to take-only and supply materials for Blueprint jobs. Open their menus while carrying your own weasel to change the mode. **Importers** are deposit-only and **Exporters** are take-only. They use the chest, barrel, or supported backpack they face as a handoff. Edit their priority in the native menu. The default is 98.
- **Create** uses an Andesite or Brass Funnel attached to a fixed Item Vault. Its mode follows the funnel direction. Brass filters and redstone pauses apply. Carry your own weasel and sneak-right-click the funnel with an empty hand to edit the priority. The default is 99.
- Lower numbers are considered first. Full, filtered, or inactive endpoints can be skipped. Items taken from an outlet go to a matching or empty box, or to a higher-priority inlet with independent storage. The weasel accesses RS handoff containers through their ports.

<a id="xaero-entity-icons"></a>
## Xaero 生物头像 / Xaero entity icons

安装 Xaero 的小地图后，实体雷达会显示模组生物的专用头像。收藏者的六种外观共用一张头像，孔雀各外观共用雄孔雀的蓝脸冠羽头像。在「实体雷达设置」中可将「图标」设为「总是显示」。同时安装 Xaero 的世界地图时，可在大地图里开启小地图的实体雷达叠层。

With Xaero’s Minimap installed, the Entity Radar shows custom faces for the mod’s creatures. The six Collector coats share one icon, and all peafowl forms use the blue face and crest of an adult male. Set Icons to Always in the radar settings. With Xaero’s World Map also installed, you can enable the minimap radar overlay on the full map.

<a id="recipes"></a>
## 合成与获取 / Crafting and acquisition

配方按工作台自上而下书写，`·` 表示空格。 / Recipe rows read from top to bottom on a crafting grid. `·` marks an empty slot.

安装 JEI 后，可对织纹蛛残肢、昏睡孢子瓶、孔雀羽或珊瑚鱼油查看用途（默认 `U`），或对药水查看配方（默认 `R`）。 / With JEI installed, view the uses of Weaver Spider Limbs, Slumber Spore Bottles, Peacock Feathers or Coral Fish Oils (default `U`), or look up the resulting potion's recipe (default `R`).

| 产物 / Result | 排列 / Pattern | 材料 / Ingredients |
| --- | --- | --- |
| 秃鹫驿站 / Vulture Post | `PPP` / `P·P` / `L·L` | P 金合欢木板 / Acacia Planks, L 金合欢原木 / Acacia Log |
| 摄物钳 / Cargo Tongs | `P·P` / `·P·` / `·P·` | P 金合欢木板 / Acacia Planks |
| 邮袋 / Mailbag | `··F` / `P·P` / `PPP` | F 秃鹫长羽 / Flight Feather, P 皮革 / Leather |
| 岩丝索卷 / Rock Silk Spool | `RRR` / `·S·` | R 岩丝 / Rock Silk, S 木棍 / Stick |
| 铁制抛索器 / Iron Silk Launcher | `II·` / `IXI` / `·S·` | I 铁锭 / Iron Ingot, X 弩 / Crossbow, S 木棍 / Stick |
| 拾遗巢匣 / Salvage Nest Box | `PCP` / `PEP` / `PPP` | P 紫珀块 / Purpur Block, C 紫颂果 / Chorus Fruit, E 末地石砖 / End Stone Bricks |

<a id="kavat"></a>
## 库娃与孵化器 / Kavat and incubator

库娃成年体采用 1.5× 模型体型，基础生命 40、攻击 8。野生库娃可供采样。孵化器产出的库娃属于启动任务的玩家，主人主手空手时潜行右键可切换跟随和原地待命，快捷栏上方会显示切换后的模式。 / Adult Kavats use a 1.5× species scale, have 40 health and deal 8 base damage. Wild Kavats supply genetic samples. Incubated Kavats belong to the player who starts the job. Sneak-right-click with an empty main hand to switch between following and staying. The new mode appears above the hotbar.

右键给受伤的库娃喂食可恢复生命，恢复量为 **饱食度 + 饱和度 ÷ 2**。原版和模组食物均按自身食物属性计算，满血时不会消耗食物。库娃在原地待命时持续获得 **生命恢复 I**。 / Feed an injured Kavat any vanilla or modded food to heal it by **hunger restored + half the saturation restored**. A Kavat at full health leaves the food untouched. A Kavat on stay duty gains **Regeneration I** while resting.

| 野生体色 / Wild coat | 来源 / Habitat | 复活材料 / Revival item |
| --- | --- | --- |
| 铜棕、铁灰、金黄、钻石蓝、绿宝石绿、青金石蓝、红石红 / Seven mineral coats | 常规地表、普通洞穴和下界一般区域 / Ordinary surface, caves and Nether terrain | 铜锭、铁锭、金锭、钻石、绿宝石、青金石、红石粉 / Copper ingot, iron ingot, gold ingot, diamond, emerald, lapis lazuli, redstone dust |
| 雪白 / Snow white | 下雪的露天地表 / Snowy surface | 雪块 / Snow block |
| 凋零黑 / Wither black | 下界凋零骷髅生成区域 / Nether wither skeleton spawning areas | 凋零玫瑰 / Wither rose |
| 龙息紫 / Dragon breath purple | 末地主岛 / Central End island | 龙息 / Dragon's breath |
| 紫颂花白 / Chorus flower white | 末地外岛 / Outer End islands | 紫颂花 / Chorus flower |
| 孢子粉 / Spore blossom pink | 繁茂洞穴 / Lush caves | 孢子花 / Spore blossom |
| 岩浆红 / Magma red | 玄武岩三角洲 / Basalt deltas | 岩浆块 / Magma block |
| 菌光体橙 / Shroomlight orange | 绯红森林、诡异森林 / Crimson and warped forests | 菌光体 / Shroomlight |
| 樱花粉 / Cherry pink | 樱花树林地表 / Cherry grove surface | 樱花原木 / Cherry log |
| 沙漠黄 / Desert yellow | 沙漠地表 / Desert surface | 沙子 / Sand |

库娃闲逛时以对角步慢行，转身时头肩先行、尾尖随后跟上。地面水平速度达到约 5.25 格/秒时切换为奔跑，降到 4.35 格/秒以下时恢复走姿。普通越坎会轻轻收爪，战斗中快速向前跃起时会伸展前肢。 / Kavats walk with alternating diagonal steps. The head and shoulders lead turns and the tail tip follows. They break into a gallop at about 5.25 blocks per second on the ground and return to a walk below 4.35. They tuck their paws for small hops and reach forward during fast combat leaps.

库娃会走到点燃的熔炉、高炉、烟熏炉或营火旁盘卧，也会偶尔侧躺。在主人四格内会偶尔打滚，附近至多还有一位旁观玩家且头上有空间时，有很小概率后空翻。着火的库娃可以在地面翻滚扑火。 / Kavats curl up beside lit furnaces, blast furnaces, smokers and campfires, and sometimes lie on their side. Within four blocks of their owner they sometimes roll and very rarely backflip with sufficient headroom and at most one other player nearby. A burning Kavat rolls on the ground to put itself out.

对已成为战斗目标的怪物，库娃会在水平距离 6–10 格、高差不超过 1.5 格且上方有净空时飞扑。每次飞扑后冷却 3 秒，进入近战范围后才造成普通近战伤害。 / Kavats pounce at hostile combat targets 6–10 horizontal blocks away when the height difference is at most 1.5 blocks and the arc is clear. Pounces have a three-second cooldown and deal normal melee damage on reaching attack range.

跟随中的库娃与主人相距超过 64 格时，会返回主人附近的安全位置。主人传送或跨维度时也会带上跟随的库娃。坐下等待、拴住或正在乘坐其他实体的库娃会留在原处。 / Following Kavats return to a safe spot near their owner beyond 64 blocks and accompany player teleports, including dimension changes. Sitting, leashed and riding Kavats stay behind.

入水后库娃划水浮在水面。跟随中的库娃会随潜水的主人下潜，换气或主人上浮时返回水面。 / Kavats paddle on the surface and dive after a submerged owner while following. They surface for air or when the owner resurfaces.

Xaero 小地图按品种显示笑面型、镜像型或噬血型的头像。噬血型成功救助时，主人会看到同款头像从屏幕中央浮现，附近可听到一声猫叫。 / Xaero’s Minimap shows a distinct face for each breed. A successful Vasca rescue flashes its radar portrait on the owner’s screen and plays a cat meow nearby.

库娃使用陆生动物池，每组尝试 1–4 只。基础权重为 10，下界取基础值的两倍。白天、全黑和和平难度都允许生成。末地主岛自然补刷时，与其他野生库娃至少相距 64 格。`spawns.kavat.mainIslandSpacing` 可调整间距，0 表示关闭。 / Kavats use the creature pool in groups of 1–4, with base weight 10 and double that weight in the Nether. Daylight, darkness and Peaceful difficulty all allow spawning. On the central End island, new natural spawns require 64 blocks of separation from other wild Kavats. Set `spawns.kavat.mainIslandSpacing` to 0 to disable spacing.

主世界常规群系的权重取基础值的 0.5 倍，沙漠和末地为 0.3 倍，樱花树林为 0.2 倍，蘑菇岛为 0.1 倍。 / Regular Overworld biomes use 0.5 times the base weight. Deserts and the End use 0.3, cherry groves use 0.2, and mushroom fields use 0.1.

主世界中，低于同一列地表至少 8 格且看不到天空的位置算地下。主世界地下生成要求脚下是深板岩，并且水平 64 格内没有另一只已加载的野生地下库娃。不同高度的地下库娃也会计入这段水平距离。 / An Overworld position counts as underground if it is at least eight blocks below the surface of its column and has no view of the sky. Underground spawning requires deepslate beneath the candidate and a 64-block horizontal radius clear of other loaded wild underground Kavats. The spacing applies across different elevations.

**采样和孵化 / Sampling and incubation**

- 基因提取器配方为 `G·G / G·G / ·I·`，G 为玻璃板，I 为铁锭。右键库娃消耗一个提取器，每只终生可提取一次，产出 1–3 个记录四项性状的遗传密码。 / Craft an extractor with four glass panes and one iron ingot. Use one on a Kavat to obtain 1–3 codes encoding its four traits, once per animal.
- 孵化器配方为 `IGI / G·G / IRI`，I 为铁锭，G 为玻璃，R 为红石粉。直接放入十个遗传密码或两份已记录的模板，每格一件。样本可取回，关闭界面或重进世界仍会保留。点击「开始培育」启动五分钟倒计时。打开「已故库娃」可翻阅个体模型、性状、代数和剩余切片次数，使用显示的材料复活或确认删除。孵化器一次放置，占 2×2×2 格，放置点是底层西北角。右键任一部件可打开同一界面。舱内有生物时无法启动。孵化或复活时，八面的上下舱瓣分层伸出，在中央闭合。倒计时归零时，库娃先蜷在托盘中央，银白色舱瓣同时开始打开。它保持蜷缩约 1.2 秒，待舱瓣完全收起后起身、伸懒腰，再恢复行动。孵化与复活共用这段动作。旧孵化器会在周围腾空后扩建，并保留任务和样本。中途拆除退还材料和暂存样本，复活记录回到主人名下。 / Craft the incubator with four iron ingots, three glass blocks and redstone dust. Place ten codes or two recorded imprints, one per slot. Stored samples survive closing the menu and reloading the world. Press Incubate to start the five-minute timer. Browse deceased Kavats to inspect their model, traits, generation and remaining imprints, pay the displayed revival cost, or confirm deletion. One incubator occupies a 2×2×2 volume extending east, south and up from the placed block. Use any part to open the same inventory. The chamber must be vacant to start. Upper and lower shutters extend in stages around the eight-sided chamber. When the timer expires, the Kavat appears curled on the central tray as the silver-white shutters start opening. It holds that pose for 1.2 seconds until the shutters retract, then stands, stretches and resumes normal movement. Hatching and revival use the same sequence. Legacy machines expand when the space is clear and retain their jobs and samples. Breaking the incubator returns staged samples and committed materials and restores pending revival records.
- 十个密码有一半概率全随机，另一半对每项性状独立从十个密码中抽一个来源，每个实际投入的密码占一票。 / Ten codes give a 50% chance of an entirely random phenotype. Otherwise each trait independently samples one of the ten codes, counting duplicate inputs.
- 一张纸加一块玻璃板无序合成一份空白库娃基因模板。手持空白模板右键自己驯服的库娃，记录其四项性状、原主人和代数。每只库娃终生可切片两次，复活保留已用次数。培育时，两份模板中至多一份来自操作者自己的库娃。 / Craft a blank genetic imprint from one paper and one glass pane in any arrangement. Use it directly on your own tamed Kavat to record its four traits, source owner and generation. Each Kavat provides two imprints in its lifetime, including after revival. At most one imprint in a breeding pair may come from the operator’s own Kavats.
- 四项相同的模板按较高代数独立判定每一项的变异概率。第 0 代完整复制；第 10 代每项有 10% 概率变成其他值。全同的子代加一代；发生任何变异或使用不同性状的模板，代数归零。 / Matching phenotypes use the higher generation as an independent mutation percentage for each trait. Generation zero clones exactly. At generation ten each trait has a 10% chance to change. A complete match advances one generation; mutation or crossing different phenotypes resets it to zero.
- 不同模板按各性状的固定环序继承。相同值保留，不同值等概率取最短闭区间，两边等长则全环随机。品种有特例：不同品种可产生三种中的任意一种。环序如下。 / Different imprints retain matching traits. Other traits sample the inclusive shortest arc uniformly, using the whole ring when the arcs tie. Different breeds can produce any of the three breeds.
  - 笑面 → 镜像 → 噬血 / Smeeta → Adarza → Vasca
  - 长耳长毛 → 长耳 → 中耳 → 折耳 / Tufted → Long → Medium → Folded
  - 凤尾 → 扇尾 → 鱼尾 → 叶尾 → 箭尾 / Phoenix → Fan → Fish → Leaf → Arrow
  - 铜棕 → 铁灰 → 金黄 → 钻石蓝 → 绿宝石绿 → 青金石蓝 → 红石红 → 雪白 → 凋零黑 → 龙息紫 → 紫颂花白 → 孢子粉 → 岩浆红 → 菌光体橙 → 樱花粉 → 沙漠黄 → 铜棕 / Copper → Iron → Gold → Diamond → Emerald → Lapis → Redstone → Snow → Wither → Dragon breath → Chorus flower → Spore blossom → Magma red → Shroomlight orange → Cherry pink → Desert yellow → Copper
- 驯服的库娃死亡后，主人可在空闲孵化器的已故库娃列表选中该个体，消耗一份对应材料复活，或二次确认永久删除。复活保留个体身份、命名、性状、代数、提取标记和剩余模板次数。 / Select a deceased companion in an idle incubator and spend one matching material to revive it, or confirm twice to erase its record. Identity, name, traits, generation and both lifetime sampling limits survive revival.

| 品种 / Breed | 能力 / Ability |
| --- | --- |
| 镜像型 / Adarza | 受到来自活体的伤害时，有 50% 概率把实际受到的伤害以双倍数值反射给攻击者。 / Each damaging hit from a living attacker has a 50% chance to reflect twice the damage received. |
| 笑面型 / Smeeta | 有攻击目标时隐形并召唤诱饵，主人能看见体色描边。目标消失或分身死亡后显形，冷却 18 秒。 / In combat the Kavat vanishes, showing its owner a coat-colored outline, and lures enemies to a decoy. Losing its target or decoy reveals it and starts an 18-second cooldown. |
| 噬血型 / Vasca | 攻击 10。同维度跟随中的库娃可在主人受到致命伤害时转移最多 20% 自身最大生命，至少为自己保留 1 点；无冷却。 / Attack damage 10. A following Vasca in the same dimension can spend up to 20% of its maximum health to save a mortally injured owner. It retains at least 1 HP and has no cooldown. |

## 收藏者 / Collector

温顺的陆生收藏者有 20 点生命。草原、沙漠、洞穴、雪原、沼泽和樱花六型随生成群系确定。默认单只生成，在适用群系的陆生动物池中权重为 1。服务端配置 `spawns.collector` 控制开关、权重与群体大小。

A Collector has 20 health and spawns alone by default. Prairie, desert, cave, snow, swamp and cherry coats follow the local biome. Each eligible biome receives a single entry of weight 1 in the creature pool. Server settings under `spawns.collector` control spawning, weight and group size.

- 三枚吊牌分别显示想收的物品。把其中一种丢在地上，它会走近取一个，甩到背上，然后把一件隐藏的回礼抛向投喂者。同种需求可以重复。成交只收起对应吊牌，经过 6,000 个世界刻后独立补货。
- Each tag shows one requested item. Drop it nearby and the Collector takes one, flicks it into its basket and tosses a mystery reward toward the player. Independent rolls can repeat. Only the completed tag disappears and renews after 6,000 world ticks.
- 数据包物品标签 / Datapack item tags: `yagens_mobs:collector/requests`, `yagens_mobs:collector/rewards`. 吊牌与回礼在重进存档后保留。 / Offers and pending rewards persist across saves.
- 需求和回礼各有独立的物品标签。1.21.1 默认可需求 1,211 种物品、回礼 1,212 种，两池各含 15 种本模组物品。紫水晶母岩仅作为回礼。其他版本按当地注册表抽取，可选的模组物品仅在已注册时参与。修改池子会影响新抽取的交易。五个版本都可在进入世界后执行客户端命令 `/ym_collector_catalog`。将游戏目录的 `collector-catalog.json` 导入[收藏者交易池编辑器](scripts/collector-pools.html)，即可按整合包的创造标签页编辑。
- Requests and rewards use independent item tags. The default 1.21.1 pools contain 1,211 requests and 1,212 rewards, each including 15 items from this mod. Budding amethyst is exclusive to the reward pool. Other versions draw from their local registries. Optional modded items participate when registered. Pool changes apply to newly rolled offers. On all five targets, run `/ym_collector_catalog` after joining a world and import `collector-catalog.json` from the game directory into the [Collector pool editor](scripts/collector-pools.html) to browse the modpack’s creative tabs.

Windows 下双击 [open-collector-editor.cmd](scripts/open-collector-editor.cmd) 可通过 Python 3 直接打开当前项目的交易池。每次写入都会回读并显示文件名及物品数。 / On Windows, launch [open-collector-editor.cmd](scripts/open-collector-editor.cmd) with Python 3 installed to edit the current checkout. Each save reads the files back and displays their item counts.

<a id="slumber-snail"></a>
## 眠菌螺 / Slumber Snail

眠菌螺有 **12 点生命值**。它会优先对 **8 格内**视线可及的着火生物喷孢。两类目标共用 **12 秒**的喷孢冷却。喷射后它会后退，退路受阻时会缩壳。

A Slumber Snail has **12 health**. It prioritizes visible burning creatures within **8 blocks**. Both targets share a **12-second** cooldown. It retreats after spraying and retracts into its shell if its retreat path is blocked.

- **图鉴。** 在支持帕秋莉联动的版本，用望远镜瞄准眠菌螺可记录它唯一的形态。/ **Field guide.** On platforms with Patchouli integration, aim a spyglass at a Slumber Snail to record its single form.

- **方块灭火。** 眠菌螺会寻找 **32 格内**的普通火和灵魂火，沿可行走的路线接近，直到离火焰的水平距离约 **8 格**才开始蓄势。视线畅通时可以向高处或低处喷孢，允许最多 **12 格**的高差。孢子云生成时会扑灭范围内无遮挡的火焰，灭火范围的水平半径为 **4 格**、竖直半径为 **3 格**。点燃的营火与蜡烛仍可用于照明。允许生物破坏时，眠菌螺才会以火焰方块为目标并扑灭方块上的火。对着火生物的反应独立于这项设置。
- **Putting out fire.** The snail searches within **32 blocks** and walks to a clear firing position within roughly **8 horizontal blocks** of a flame. It can aim up or down across a height difference of up to **12 blocks**. A new spore cloud extinguishes unobstructed ordinary and soul fire within an ellipsoid with a **4-block horizontal radius** and a **3-block vertical radius**. Lit campfires and candles stay lit. Targeting and extinguishing fire blocks require mob griefing. The snail reacts to burning creatures independently of that setting.

喷孢音效 / Spore spray sound · [Puff of Smoke by qubodup](https://freesound.org/s/714257/) (CC0)

- **孢子云与装瓶。** 云团是水平半径 2.5 格、竖直半径 1.4 格的椭球。每过一秒或用玻璃瓶装取一次，剩余档位减一，范围缩小。八档耗尽后消散，单团理论上最多装八瓶。同一团云对每个目标只生效一次。命中时会扑灭目标身上的火，并对玩家和普通生物施加基础 30 秒昏睡。旁观者、末影龙、凋零及 `yagens_mobs:slumber_immune` 标签中的实体免疫昏睡。
- **Spore clouds and bottling.** A fresh cloud is an ellipsoid with a horizontal radius of 2.5 blocks and a vertical radius of 1.4 blocks. Each elapsed second or filled glass bottle spends one of its eight stages and shrinks it. One cloud can yield up to eight bottles and affect each target once. Contact extinguishes burning targets and applies a base 30 seconds of Slumber to players and ordinary mobs. Spectators, Ender Dragons, Withers, and entities tagged `yagens_mobs:slumber_immune` are immune to Slumber.
- **酿造与抗性。** 用昏睡孢子瓶和粗制药水酿成 30 秒昏睡药水，红石延长到 60 秒。用火药制成喷溅型，再加入龙息制成滞留型。三种瓶型的普通版和延长版都在模组创造标签页。昏睡会中断玩家当前的疾跑，并在效果持续期间禁止疾跑。玩家仍可行走、跳跃和交互。昏睡会暂停怪物和动物的主动行动。受到近战、弹射物或爆炸伤害时立即醒来，即使伤害被伤害吸收效果抵消。每次成功施加昏睡留下一层独立计时 10 分钟的抗性，下一次的持续时间按当前抗性层数逐层减半。抗性随个体存档，死亡时清除。
- **Brewing and resistance.** Brew an Awkward Potion with a Bottle of Slumber Spores for a 30-second Potion of Slumber. Redstone extends it to 60 seconds. Use gunpowder to make a splash potion, then dragon’s breath to make a lingering potion. The creative tab includes both durations for all three forms. Slumber ends the player's current sprint and prevents sprinting until it wears off. Players can still walk, jump, and interact. Slumber pauses a mob's active behavior. Melee, projectile, or explosion damage wakes the target immediately, even if absorption takes the entire hit. Each successful application adds a resistance mark that lasts 10 minutes and halves the next duration per active mark. Marks are stored with the affected entity and disappear on death.

- **眠菌螺壳。** 眠菌螺死亡时固定掉落一枚壳。按住使用键向准心方向喷射，每次最多喷 4 秒。射程由 8 格逐渐增加到 16 格，停止后冷却为本次喷射时长的两倍。活壳和失活壳各自计时。活壳能扑灭火焰，并根据每个目标实际被喷中的时间累计昏睡。基础时长为命中时长的 10 倍，最高 40 秒，按该目标首次被喷中时已有的抗性缩短。每轮喷射对同一目标最多留下 1 层抗性。壳喷出的孢子无法用瓶收集。
- **烹饪与重新激活。** 用熔炉、烟熏炉或营火烤一遍得到失活的眠菌螺壳，它仍可喷射气雾灭火。失活壳和三个昏睡孢子瓶可无序合成一枚活壳。失活壳再烤一遍得到熟眠菌螺壳，可食用，恢复 8 饱食度和 8 饱和度。Thirst Was Taken 2、Homeostatic 和 Tough As Nails 可通过数据包读取 4 水分和 4 水分饱和度。
- **Slumber Snail Shells.** A snail always drops one shell on death. Hold Use to spray in the direction you aim for up to four seconds. Range grows from eight to sixteen blocks over the burst. The cooldown lasts twice the time spent spraying. Each usable shell type has its own cooldown. Live shells put out fire and build up Slumber on each target. The base duration is ten times the time that target spends in the spray, up to 40 seconds. Existing resistance at first contact shortens the duration, and a burst adds at most one resistance mark per target. Shell spores cannot be bottled.
- **Cooking and reactivation.** Cook the shell in a furnace, smoker, or campfire to deactivate it. An inactive shell still sprays a fire-suppressing mist. Shapelessly craft it with three Bottles of Slumber Spores to reactivate it. Cook it a second time for a food that restores 8 hunger and 8 saturation. Data for Thirst Was Taken 2, Homeostatic, and Tough As Nails provides 4 thirst and 4 water saturation.

## 珊瑚鱼 / Coral Fish

珊瑚鱼是有 **8 点生命值**的被动鱼类，有管珊瑚、脑纹珊瑚、气泡珊瑚、火珊瑚和鹿角珊瑚五种外观。

Coral Fish are passive fish with **8 health**. Their five variants match tube, brain, bubble, fire and horn coral.

- **生成。** 在暖水海洋中成组生成，生成点上方必须仍是水，且距活珊瑚、珊瑚扇或珊瑚块不超过 6 格曼哈顿距离。最近的活珊瑚决定个体的变种。五种共用水生环境池里的一个条目，默认为权重 8、每组尝试 2–6 只，可在 `spawns.coral_fish` 中配置。将权重设为 0 可关闭自然生成。以 NeoForge 1.21.1 为例，同池的热带鱼权重为 25，河豚为 15。
- **巡游。** 单独活动的鱼和领游鱼偏爱同变种活珊瑚块周围的水域，尤其是被数面珊瑚围出的缝隙和凹处。找不到合适通路时会尝试在开放水域巡游，空间不足时会悬停。转弯和接近目的地时会减速。
- **结群。** 成年鱼和幼鱼都会加入 10 格内可见的同变种鱼群。成员在领游鱼的侧后方保持间距。受惊、被海泡菜吸引或进入繁殖时会暂时散开。领游鱼离开水域、距离超过 14 格或长期无法跟上时，成员会寻找其他同伴或自行巡游。
- **繁殖。** 在水下分别给两只同变种的成年鱼喂海泡菜，每窝有 1–4 只同变种幼鱼。父母的冷却为 5 分钟，幼鱼 20 分钟长大。可以用海泡菜加快幼鱼成长。
- **水桶搬运。** 手持水桶右键可装起成鱼或幼鱼。珊瑚鱼桶提示鱼的变种，放出后保留变种、年龄、生命值和名字。
- **掉落与烹饪。** 死亡掉落 1–3 份对应的生鱼肉和 0–1 份对应的鱼油。每级抢夺分别为鱼肉和鱼油各判定一次 50% 的额外掉落，单次成功加一份。生鱼肉恢复 4 饱食度和 3 饱和度，可用熔炉、烟熏炉或营火烤成对应的熟鱼肉，恢复 8 饱食度和 6 饱和度。
- **鱼油。** 手持对应鱼油右键活珊瑚植株、立置珊瑚扇、墙挂珊瑚扇或珊瑚块即可防止它干死。对匹配的失活变种使用会先复活，墙挂扇保留朝向，植株和珊瑚扇仍需要支撑。鱼油保护随存档保存，原珊瑚被拆除后，新放的珊瑚需要重新涂抹。
- **酿造。** 任意一种珊瑚鱼油可代替金胡萝卜，将普通、喷溅或滞留型粗制药水酿成同形态的原版夜视药水。
- **珊瑚育苗床。** 用两块砂岩、一块沙砾和三块海晶石合成。把育苗床放进水源，对它使用一份鱼油即可接种同种珊瑚。床下两层各 3×3 格中的沙子和沙砾会逐格变成活珊瑚块。与床同高的八个相邻格若有水源和支撑，会长出珊瑚植株或珊瑚扇。底面不能承托时可沿侧面长出墙挂扇。每 10 秒生长一格，断水时暂停。被埋住的珊瑚块有鱼油保护。原有方块和植物按可生长条件保留，完成后可再次接种。
- **图鉴与小地图。** 支持帕秋莉的版本在生物图鉴中提供一个珊瑚鱼条目。用望远镜观察成鱼或幼鱼都能记录对应体色，共五种。开启 Xaero 小地图的生物雷达后，五种珊瑚鱼分别显示各自的头像。
- **Spawning.** In warm oceans, groups spawn at submerged positions within six blocks of Manhattan distance of live coral plants, fans or blocks. The nearest live coral determines each fish's variant. The five variants share a water ambient entry with weight 8 and 2–6 spawn attempts per group. Change these settings under `spawns.coral_fish`. Set the weight to 0 to disable natural spawning. On NeoForge 1.21.1, tropical fish have weight 25 and pufferfish have weight 15 in the same pool.
- **Cruising.** Solo fish and school leaders favor water near matching live coral blocks, especially gaps and pockets bordered by coral on several sides. They try open water when they cannot find a route through the reef and hover when space is tight. They slow down when turning or approaching a destination.
- **Schooling.** Adults and juveniles join visible same-variant fish within 10 blocks. Followers swim alongside and behind the leader, leaving room between fish. Panic, temptation and breeding temporarily interrupt schooling. Followers look for another school or resume roaming if the leader leaves the water, moves more than 14 blocks away or becomes unreachable.
- **Breeding.** Feed two submerged adults of the same variant a sea pickle each. Each litter has 1–4 young of that variant. Adults have a five-minute breeding cooldown, and young mature in 20 minutes. Sea pickles speed up their growth.
- **Bucket transport.** Use a water bucket on an adult or juvenile. The filled item lists the variant. Releasing the fish preserves its variant, age, health and name.
- **Drops and cooking.** A fish drops 1–3 raw fish and 0–1 oil of its own variant. Each Looting level rolls a separate 50% chance to add one meat and one oil. Raw fish restores 4 hunger and 3 saturation. Cook it in a furnace, smoker or campfire to get the matching cooked fish, which restores 8 hunger and 6 saturation.
- **Oil.** Use the corresponding oil on a living coral plant, floor fan, wall fan or full coral block to keep it alive out of water. Oil revives dead coral of the same type and keeps wall fans facing the same way. Plants and fans still need support. Coatings persist across saves. Apply oil again after removing and replacing a coral.
- **Brewing.** Any of the five Coral Fish Oils can replace a golden carrot when brewing vanilla Night Vision. Regular, splash and lingering Awkward Potions retain their form.
- **Field guide and minimap.** Platforms with Patchouli integration list a single Coral Fish entry. Observe an adult or a juvenile with a spyglass to record one of the five colors. With Xaero's entity radar enabled, the minimap shows a different face for each color.
- **Coral Nursery Bed.** Craft it from two sandstone blocks, one gravel and three prismarine blocks. Place the bed in source water and use one fish oil to inoculate it with matching coral. Sand and gravel in the two 3×3 layers below the bed become live coral blocks. Source water in the eight cells around the bed can grow coral plants or fans where there is support. Wall fans can use side support when the floor cannot support a plant. One cell grows every ten seconds, and growth pauses when the bed dries out. Buried coral blocks receive the oil's protection. Eligible cells are checked again during growth. Inoculate again after the bed finishes.

### 通用鱼食与菜品 / Fish Feed and Dishes

五种生珊瑚鱼肉都可喂猫、豹猫和泡囊鲵，也可作为沙漠鳐鱼的诱饵。泡囊鲵的驯服、主人喂食和繁殖条件仍各自判定。农夫乐事的鱼汤也接受五种生鱼肉。下列菜品使用的珊瑚鱼可以是任意一种。

All five raw Coral Fish can feed cats, ocelots and Bubble Salamanders or bait Desert Skates. Bubble Salamanders keep their usual taming, owner-feeding and breeding requirements. Farmer's Delight Fish Stew also accepts all five raw variants. Any Coral Fish variant works in the dishes below.

| 菜品 | 制作 | 饱食度 / 饱和度与效果（每份） |
| --- | --- | --- |
| 海苔鱼卷 | 熟珊瑚鱼、干海带、面包，无序合成两份 | 7 / 6.5，0.8 秒吃完 |
| 潮汐鱼汤 | 熟珊瑚鱼、烤马铃薯、甜菜根和一个碗，无序合成一份。农夫乐事的厨锅也可用生珊瑚鱼、马铃薯和甜菜根烹煮，再用碗盛出一份 | 14 / 14，20 秒海豚的恩惠，吃完返还碗 |
| 海陆烤串 | 熟珊瑚鱼、熟沙漠鳐鱼肉、胡萝卜和木棍，无序合成两串 | 12 / 11，兼容饮水模组时补水 |
| 珊瑚鱼三明治 | 需要农夫乐事。熟珊瑚鱼、面包、番茄和卷心菜，无序合成一份 | 16 / 14.5 |
| 鳐鱼番茄炖饭 | 需要农夫乐事。用厨锅烹煮生沙漠鳐鱼肉、稻米、番茄酱和洋葱，再用碗盛出 | 11 / 7，3 分钟滋养，吃完返还碗，兼容饮水模组时补水 |

| Dish | Recipe | Hunger / saturation and effects per serving |
| --- | --- | --- |
| Kelp Fish Roll | Shapelessly craft two rolls from cooked Coral Fish, dried kelp and bread | 7 / 6.5, eaten in 0.8 seconds |
| Tidal Fish Soup | Shapelessly craft one serving from cooked Coral Fish, a baked potato, a beetroot and a bowl. With Farmer's Delight, cook raw Coral Fish, a potato and beetroot in a Cooking Pot and serve one portion in a bowl | 14 / 14, 20 seconds of Dolphin's Grace, returns a bowl |
| Surf and Sand Skewer | Shapelessly craft two skewers from cooked Coral Fish, cooked Desert Skate, a carrot and a stick | 12 / 11, restores water with a supported thirst mod |
| Coral Fish Sandwich | Requires Farmer's Delight. Shapelessly craft one from cooked Coral Fish, bread, a tomato and cabbage | 16 / 14.5 |
| Desert Skate Tomato Rice | Requires Farmer's Delight. Cook raw Desert Skate, rice, tomato sauce and an onion in a Cooking Pot and serve in a bowl | 11 / 7, three minutes of Nourishment, returns a bowl and restores water with a supported thirst mod |

每串海陆烤串与每碗鳐鱼番茄炖饭在 Thirst Was Taken 2 和 Homeostatic 中提供 8 水分和 4 水分饱和度。在 Tough As Nails 中为 8 水分、20% 水合档。灶钳蟹可按当前加载的工作台或厨锅配方制作这些菜。

Each skewer or bowl of tomato rice supplies 8 water and 4 water saturation in Thirst Was Taken 2 and Homeostatic, or 8 water with the 20% hydration tier in Tough As Nails. Hearthclaw Crabs can prepare the dishes using the crafting and Cooking Pot recipes currently loaded.

<a id="hearthclaw-crab"></a>
## 灶钳蟹 / Hearthclaw Crab

灶钳蟹是被动陆生生物，有 **16 点生命值**和 **2 点护甲**。它在丛林、竹林和稀疏丛林的合适地面上自然生成，包括长有草或蕨的地方，也可以用刷怪蛋放置。成年蟹能繁殖，也会自行认领空闲厨房。安装 Xaero 小地图并开启生物图标后，可在小地图上通过专用头像识别灶钳蟹。

在支持帕秋莉联动的版本，可用望远镜记录灶钳蟹的 **18 种外观**。幼蟹、无帽成年蟹、戴厨师帽的成年蟹，各有阶段 0–5。旧记录会按原图卡的外观迁移并保留观察日期。图鉴只展示已记录的外观。

The Hearthclaw Crab is a passive land animal with **16 health** and **2 armor**. It spawns on suitable ground in jungles, bamboo jungles and sparse jungles, including among grass and ferns. A spawn egg is also available. Adults can breed and claim vacant kitchens on their own. With entity icons enabled, Xaero's Minimap displays a dedicated Hearthclaw Crab face.

On platforms with the Patchouli integration, the Field Guide records **18 forms** through the spyglass. Juveniles, adults without hats, and adults with chef hats each have stages 0–5. Older records keep their dates and migrate according to the appearance on the original card. The guide displays your recorded forms.

厨房用镐采集，食材柜用斧采集，木制工具也能完整采集。

Use a pickaxe to collect the kitchen and an axe to collect the food cabinet. Wooden tools are sufficient for both blocks.

- **偏好食物和繁殖。** 野生或闲置的灶钳蟹会被手持西瓜片的玩家吸引。分别给两只成年蟹喂一片西瓜片即可繁殖。西瓜片也可加快幼蟹成长。
- **壳片。** 成年灶钳蟹死亡时掉落 1–3 片灶钳蟹壳片，抢夺每级独立有 50% 概率额外掉落一片。每喂一片西瓜都有 5% 概率掉落一片壳片，在求偶和繁殖冷却期间仍可投喂。成功繁殖时两只亲代各掉一片，幼蟹长成时掉一片，厨师每次晋升也掉一片。幼蟹死亡时无壳片。
- **认领厨房。** 灶钳蟹会在 16 格内找自己能走到的空闲厨房。一座厨房只有一只厨师蟹，成年蟹认领后会戴上厨师帽。幼蟹需要长大后才能认领。繁殖出的幼蟹暂时继承一方亲本的阶段配色，成年后按自己的制作批次升阶。厨房前留空，放一个下半砖踏台可以让钳子更贴合台面的高度。
- **每日菜单。** 成年蟹首次认领厨房时，会从含有至少两种实际食材的合成或厨锅配方中抽取一道菜。之后按主世界时钟每 24,000 游戏刻的日出换菜。用指令把时钟向前跨日也会换菜。回拨只校准日期，等时钟再次向前跨过日出才换菜。日出时处于昏睡状态的蟹会沿用旧菜，醒来后也不会补抽。给清醒的厨师蟹喂一片闪烁的西瓜片可立即重抽。日出刷新和投喂重抽时，有其他菜可选就会换一道。喂食不会改变下次日出的时间。昏睡时投喂不会消耗西瓜片。头顶的气泡显示菜品和每批会提供的一整种食材，例如两根胡萝卜。做菜时，气泡内会在菜品左侧显示一个较小、粗线条的进度环。客户端配置 `hearthclawProgressPosition` 默认为 `LEFT`，设为 `SURROUND` 可让进度环围绕菜品。
- **指定菜品。** 指定后厨师一直按该配方制作，每日菜单仍照常更新。左键点击「指定菜品」可按产物所属模组浏览。每种成品只显示一次，进入后可翻看完整配方并确认。方形菜品按钮优先显示指定菜品，其次显示已认领厨房的灶钳蟹每日菜品，两者都没有时显示问号。右键清除指定并恢复每日菜单。安装 JEI 时优先用 JEI 显示配方，未安装 JEI 时仍可查看农夫乐事厨锅的原生布局和餐具。
- **菜品筛选与拖拽。** 在选择器中可跨模组查看所有菜品，切换药水效果筛选，按名称、饱食度、饱和度、两者之和、用料最多的配方所占材料格数或配方数量排序。箭头切换排序方向。右键菜品可加星置顶，再点取消。把玩家物品栏或 JEI 的菜品拖到厨房页眉的「指定菜品」图标，可直接设定配方，不消耗食物。有多个配方时，优先保留当前匹配的配方，也可在选择器中手动改选。
- **开停业。** 厨房初始停业。熄灭的营火表示停业，亮着的营火表示开业。打开后会连续出菜，次数栏的 `∞` 表示留空且不限次数。填入次数后，每成功交付一批扣减一次，减到零就停业。持续红石信号会反转开停业。比如停业时通电会开业，通电期间手动停业后再断电，厨房会重新开业。
- **备料与取餐。** 把食材放进厨房 8 格内的食材柜。自动做菜使用独立餐具页中的空碗、玻璃瓶、空桶或南瓜。食材柜有 63 格，收纳可食用物品以及当前食物配方使用的食材，包括农夫乐事的稻米。食材资格随配方和标签重新加载。炉口做菜时发出 13 级方块光，伴有营火的噼啪声。玩家开关食材柜或灶钳蟹取放食材时，双门会开合并发声。灶钳蟹会先装盘，剩余成品再入柜。缺料或交付位置不足时保留原料。
- **厨师阶段。** 新生成的灶钳蟹是阶段 0，五对肢体和身体同色。累计完成 8、32、128、512、2048 批菜后依次进入阶段 1–5。钳子先变红，再依次染红从前往后的步足。每升一阶，每批制作时间从 10 秒减少 1 秒。厨房 3 格内每只有经验的褐色蓄辉蝶额外推进一份进度，沿用褐色蓄辉蝶的工作加速消耗。例如阶段 5 加一只蝶需要 2.5 秒。
- **自动处理肉类。** 缺少熟肉时，蟹可按熔炉配方用对应的生肉现做，计入原本的制作时间。餐具页可放农夫乐事的刀。蟹优先用厨房 4 格内放在砧板上的适配刀具。也可从餐具页取刀，在范围内的空砧板上切肉。猪肉和培根都可用时优先用培根，手头只有猪肉也能现切。成品、剩余食材和刀具耐久随成功交付结算。能存入食材柜的余料会入柜，其余副产物掉在厨房旁。
- **手动使用。** 用页眉箭头切换原版工作台、熔炉、农夫乐事厨锅和餐具页。每页放入的物品可留在厨房，下次打开继续使用。手动熔炼需要燃料。安装农夫乐事后，厨锅页使用厨房自带的热源。安装 JEI 后，工作台和厨锅页可用 JEI 的「转移物品」从玩家物品栏填入食材。手动烹煮时，把碗等餐具放进厨锅自己的餐具槽。厨房用碗、木板、熔炉和平滑石头制作，食材柜用木板、木质活板门和箱子制作。

- **Favorite food and breeding.** Wild or unassigned crabs approach players holding melon slices. Feed one slice each to two adults to breed them. Melon slices can also help juveniles grow.
- **Shell fragments.** Adults drop 1–3 Hearthclaw Shell Fragments on death. Each level of Looting independently has a 50% chance to add one. Every melon feeding has a 5% chance to yield one fragment. Crabs still accept melon while in love or on breeding cooldown. Each parent sheds a fragment after successful breeding, a juvenile sheds one when it grows up, and a chef sheds one at each promotion. Juveniles do not drop fragments on death.
- **Claiming a kitchen.** A crab looks for a reachable, unclaimed kitchen within 16 blocks. Each kitchen can have one chef. An adult puts on a chef hat after claiming it. Juveniles can claim a kitchen once grown. Offspring temporarily inherit one parent's stage color. Their own cooked batches determine their adult stage. Keep the front of the kitchen accessible. A bottom slab makes it easier for the crab's claws to reach the counter.
- **Daily menu.** The adult crab picks a crafting or cooking-pot recipe with at least two distinct food ingredients when it first claims a kitchen. After that, the menu changes at Overworld sunrise every 24,000 clock ticks. A command that advances the clock into a later day also refreshes the menu. Rewinding the clock only resets the tracked date, so the menu changes when the clock next crosses a sunrise moving forward. A crab under Slumber at sunrise keeps its previous dish for that day. Feed an awake chef a Glistering Melon Slice to reroll the daily dish immediately. Sunrise and feeding both choose a different dish when one is available. Feeding leaves the next sunrise unchanged, and a sleeping chef does not consume the slice. The chef's bubbles show the dish and the full amount of one ingredient it contributes to each batch. A small, thick ring to the left of the dish shows cooking progress. Change the client setting `hearthclawProgressPosition` from `LEFT` to `SURROUND` to draw the ring around the dish.
- **Custom orders.** The selected recipe stays active while the daily menu updates. Choose Dish groups outputs by mod and lists each item once. Open an item to page through its recipes and confirm one. The square dish button shows the selected dish, the chef's daily dish if no order is set, or a question mark if neither is available. Right-click to return to the daily dish. The preview uses JEI when available and can display the native Farmer's Delight cooking-pot layout, including its serving container, without JEI.
- **Dish filters and drag-and-drop.** Browse dishes from all mods together and filter by status effects. Sort by name, hunger, saturation, their sum, the largest recipe's ingredient slot count, or the number of recipes. The arrow reverses the order. Right-click a dish to pin or unpin it. Drag food from your inventory or JEI onto the Choose Dish icon to set its recipe and keep the real food. A drop retains a matching current recipe when possible. Use the picker to choose a specific alternative.
- **Business hours.** Kitchens start closed. A lit campfire icon shows the kitchen is open. An unlit campfire shows it is closed. The `∞` placeholder marks a blank batch field for continuous cooking. Enter a limit to close after that many successful batches. Continuous redstone power reverses the business setting. A closed kitchen opens while powered. Close it by hand while it is powered and it will open again when power goes away.
- **Stocking and serving.** Put ingredients into 63-slot food cabinets within eight blocks. Their accepted ingredients follow loaded food recipes, including raw rice from Farmer's Delight. The separate Serving Supplies page holds bowls, glass bottles, empty buckets and pumpkins for automatic cooking. The hearth emits block light level 13 and crackles while cooking. The chef fills serving plates first, then puts the rest in cabinets. Cabinet doors animate and play a sound when a player opens or closes them, or when the crab accesses stock. Missing ingredients or insufficient space for the finished batch leave the stock intact.
- **Chef stages.** Newly spawned crabs are stage 0 and their limbs match the shell. Successful batch totals of 8, 32, 128, 512 and 2,048 unlock stages 1–5. Claws turn red first, then the legs turn red in pairs from front to back. Batch time starts at ten seconds and falls by one second per stage. Each charged brown Lumen Butterfly within three blocks of the kitchen adds one share of progress at its normal workstation XP cost. A stage 5 chef takes 2.5 seconds with one helper.
- **Preparing meat.** When cooked meat runs short, the crab can heat the corresponding raw meat during the normal work cycle. With Farmer's Delight, the crab prefers a compatible knife stored on a cutting board within four blocks. It can also use a knife from Serving Supplies at an empty board within that range. If a recipe accepts both porkchops and bacon, the crab prefers bacon and can cut it from raw porkchops. Knife durability, ingredients and output are settled together on delivery. Extra ingredients go into the cabinet, and byproducts the cabinet cannot store are dropped by the kitchen.
- **Using the kitchen yourself.** Page arrows switch between vanilla crafting, smelting, the native Farmer's Delight cooking pot when installed, and Serving Supplies. Each page stores its contents with the kitchen. Manual smelting needs fuel. The cooking pot uses the kitchen's built-in heat source. JEI can transfer ingredients from the player's inventory into the crafting and cooking pot grids. For manual cooking, put bowls and other vessels into the cooking pot's own serving slot. Craft a kitchen from a bowl, planks, a furnace and smooth stone. Craft a food cabinet from planks, wooden trapdoors and a chest.

### 盘子 / Serving plates

用八个下界石英围住一片灶钳蟹壳片，一次可合成八个盘子。手持食物右键可放上一份，每盘最多九份，可混放。空手右键中心会吃最上面一份，右键边缘可把它取回。蛋糕按原版方式逐片吃。部分其他模组的食物需要放到地上才能食用，可先从边缘取下。空手左键能立刻拆下盘子。潜行右键盘子可将盘子连同食物一起收回，再摆放仍保留原有食物和顺序。

手持盘子时潜行对空右键可切换当前客户端的显示方式。默认 `FLAT`，食物平放叠在盘中，各自保留放入时朝向玩家或灶钳蟹的角度。整盘收起、重新摆放后也会保留角度。`UPRIGHT` 模式下，食物图标从正面供玩家查看，最新一份在前，其余交错排成 V 形。配置键为 `hearthclawPlateDisplay`。灶钳蟹优先将成品放入厨房 8 格内的盘子，从最近的盘子开始。

收起的盘子在手持、物品栏和掉落时会显示最上面的一份食物，摆回地面时可看到全部内容。

Surround one Hearthclaw Shell Fragment with eight Nether Quartz to craft eight serving plates. Use food on a plate to add one portion. A plate holds up to nine portions and accepts mixed foods. With an empty hand, use the center to eat the top portion or the rim to take it. Cake retains its vanilla slices. Placeable dishes that need their own block interaction can be taken from the rim. Break a plate instantly with an empty hand, or sneak-use it to pick it up with the food in place. Setting it back down retains the contents and order.

Sneak-use a held plate in the air to switch your client display. In the default `FLAT` mode, food stacks on the plate. Each portion faces the side from which the player or chef served it. Packing and replacing the plate preserves those angles. In `UPRIGHT` mode, icons face the camera and spread into a V with the newest portion in front. This uses the `hearthclawPlateDisplay` client setting. Chefs serve onto the nearest plates within eight blocks of the kitchen before using cabinets.

A packed plate shows its top portion in hand, in the inventory and when dropped. Place the plate to see all its servings.

<a id="peacock"></a>
## 孔雀与羽扇 / Peacock and Feather Fan

孔雀是有 10 点生命值的被动生物，拥有雄鸟、雌鸟和雏鸟三套外观。雏鸟会跟随亲鸟。喂西瓜种子可让成年孔雀进入繁殖状态。雄鸟在此状态下会走向成年雌鸟，面对她展开尾羽。开屏可表现为抬尾展开、前拱开屏或振翅跃起时开屏。亲鸟双方均处于繁殖状态时，一次成功繁殖会在雌鸟身边产出一只雏鸟，雄鸟掉下一根孔雀羽。成年孔雀死亡掉落 1–2 根孔雀羽，抢夺每级固定多掉一根。

用四根孔雀羽和一根木棍制作羽扇。工作台配方由上到下为 `羽·羽 / ·羽· / 棍·羽`，`·` 为空格。羽扇耐久 369，可用孔雀羽在铁砧修补。右键向前方 120°、5 格内无遮挡的生物扇风，基础冷却为 20 游戏刻（1 秒）。淡灰绿色的细小风粒从玩家身前散开，沿扇形范围飞行，并在射程边缘或方块前消散。达到可繁殖条件的动物进入 10 秒「春心荡漾」。每次扇风对每个实际受益目标结算一次耐久，耐久附魔可以免除该次消耗。空扇不耗耐久。仍使用原有繁殖玩法的生物，例如库娃和蓄辉蝶，继续遵循自己的规则。

| 附魔 / Enchantment | 效果 / Effect | 最高等级 / Max | 权重 / Weight |
| --- | --- | --- | --- |
| 劲风 / Reach Wind | 每级增加 1 格距离。 / Adds one block of reach per level. | 5 | 5 |
| 狂风 / Gale | 推开范围内无遮挡的其他玩家和生物，包括怪物、幼体及繁殖冷却中的动物。每级增加 0.34 格每刻的水平速度和 0.08 格每刻的上抬速度。坠落时扇向范围内地面的上表面，可减缓下落并清零此前累计的摔落距离，按一次生效结算耐久。 / Pushes other players and mobs in the clear cone, including monsters, young animals and animals on breeding cooldown. Each level adds 0.34 blocks per tick of horizontal velocity and 0.08 blocks per tick upward. Fan an upward-facing surface within reach while falling to slow your descent and reset accumulated fall distance. This counts as one use of durability. | 5 | 4 |
| 暖风 / Warm Wind | 给扇风范围内的玩家及非怪物生物 2 秒同等级的生命恢复。可以独立于繁殖生效。 / Grants two seconds of Regeneration at the same level to players and non-monster mobs in the cone, independently of breeding. | 3 | 2 |
| 燥风 / Dry Wind | 每级缩短 1 分钟繁殖冷却。冷却归零后需在下一扇进入繁殖状态。 / Removes one minute of breeding cooldown per level. Newly eligible animals enter love mode on a later gust. | 5 | 2 |
| 疾风 / Swift Wind | 每级减少 4 游戏刻（基础冷却的 20%），V 级时羽扇冷却为 0。 / Removes four game ticks (20% of the base cooldown) per level. Level V removes the item cooldown. | 5 | 5 |

附魔台还可给羽扇附上耐久，经验修补可通过附魔书施加。用一根孔雀羽酿造粗制药水，可以得到春心荡漾药水。基础药效为 40 秒，喷溅和滞留形式沿用原版的距离和时长规则。春心荡漾药水和昏睡药水都在原版「食物与饮品」标签页。劲风、狂风、暖风、燥风和疾风的附魔书相邻排列在原版「原材料」标签页末尾。

Peafowl are passive, have 10 health and come in male, female and chick forms. Chicks follow their parents. Feed melon seeds to put adult birds in love mode. A ready male approaches an adult female and presents his train with an upright, forward-curved or wing-assisted display. When both birds are ready, a successful pairing produces one chick beside the female, and the male sheds one feather. Adult peafowl drop one or two feathers on death, plus exactly one per Looting level.

Craft a Feather Fan with four Peacock Feathers and a stick. The three rows are `F·F / ·F· / W·F`, where `F` is a feather, `W` is a stick and `·` is empty. The fan has 369 durability and accepts feathers as anvil repairs. Use it to send a gust through a clear 120° cone with a five-block reach and a base cooldown of 20 game ticks (one second). Small gray-green wind particles scatter from the player across the fan-shaped area and fade at the reach limit or before hitting a block. Eligible animals enter love mode for ten seconds through Spring Fever. One point of durability is attempted per affected target, even if multiple enchantments apply, and Unbreaking can prevent that wear. An ineffective gust spends no durability. Animals with distinct breeding systems, such as Kavats and Lumen Butterflies, still follow their own breeding rules.

The enchanting table offers the five wind enchantments and Unbreaking. Apply Mending from an enchanted book. Brew a Peacock Feather into an Awkward Potion to make a Potion of Spring Fever. Its base effect lasts 40 seconds, with vanilla splash and lingering rules. Spring Fever and Slumber potions are in the vanilla Food & Drinks tab. Reach Wind, Gale, Warm Wind, Dry Wind and Swift Wind books appear together at the end of Ingredients.

孔雀条目收录于支持帕秋莉的四个版本。使用望远镜可分别记录成年雄鸟、成年雌鸟和雏鸟，在图鉴内解锁对应照片。 / The four targets with Patchouli integration include the Peacock entry. Observe an adult male, an adult female and a chick with a spyglass to unlock their portraits.

成年雄鸟、成年雌鸟和雏鸟有各自的叫声。孔雀开屏、跃起振翅、受伤及死亡也有对应音效。 / Adult males, adult females, and chicks have distinct calls. Peacocks also make separate sounds when displaying, leaping with a wingbeat, taking damage, and dying.

**孔雀进度 / Peacock advancements**

「龙生九子」和「爱神降临」都使用原版的挑战框。 / The Dragon's Nine Children and Cupid Has Arrived both use the vanilla challenge frame.

| 进度 / Advancement | 获取方式 / Requirement |
| --- | --- |
| 龙生九子 / The Dragon's Nine Children | 让九个不同物种各有一对亲代被同一扇风吹入春心荡漾，并在该次药效的十秒内分别完成繁殖。不同变种归为同一物种，原版产卵生物按原版完成交配的时机计数。 / Put a pair from each of nine different species in love with a single gust and have all nine species complete breeding during its ten-second effect. Variants count as one species. Vanilla egg-laying animals count at their normal breeding milestone. |
| 别碰这个 / Don't Touch That | 用孔雀羽酿造春心荡漾药水，并从酿造台取出。 / Brew a Potion of Spring Fever with a Peacock Feather and collect it from the brewing stand. |
| 爱神降临 / Cupid Has Arrived | 获得一把同时带有劲风 V、狂风 V、暖风 III、燥风 V 和疾风 V 的羽扇。 / Obtain one Feather Fan with Reach Wind V, Gale V, Warm Wind III, Dry Wind V and Swift Wind V. |

<a id="weaver-spider"></a>

## 织纹蛛 / Weaver Spider

织纹蛛成年体生命值 16、护甲 2，受攻击时会还击。自然生成于主世界有遮蔽的废弃矿井和要塞部件内，包括恶地矿井。只有合法结构落点才会把织纹蛛加入当地陆生动物候选池，默认权重 6，每组尝试 1–2 只。

每间要塞图书馆在第一次有玩家走进来时会生成一窝织纹蛛，默认 1–2 只，记录由整个世界共用。重访和重启后保留记录，已有存档中的图书馆也适用。服务端可以调整 `spawns.weaver_spider`，权重设为 0 时关闭自然补刷和图书馆首次生成。

- 织纹蛛能附着在结实的墙面和洞顶，爬过内侧夹角，也能绕过外沿登上平台。它会用这些路径追击高处的攻击者，贴近并能直接咬到才攻击。基础伤害与原版蜘蛛一致，为 2 点。空闲时，它也会偶尔爬上附近的表面。
- 用附魔装备或附魔书右键成年织纹蛛，或把物品丢在它附近。成年蛛会寻找 12 格内、上下相差至多 4 格且能抵达的附魔掉落物，接近后摄取附魔并把原物品留在地上。附魔Ⅰ、Ⅱ、Ⅲ、Ⅳ、Ⅴ分别存入 1、2、4、8、16 点，以此类推。原物品保留耐久、名称和剩余附魔。被吃空的附魔书变为普通书。
- 在雕纹书架里放普通书。成年蛛会寻找 12 格内、上下相差至多 4 格并可抵达的书架，织书约需 2 秒，成功后休息 5 秒。3 格内有经验的褐色成蝶可以加快休息倒计时。一只持续协助时约为 2.5 秒，两只约为 1.7 秒。随机抽中的附魔权重等于该项的当前点数。写入等级由可支付点数和附魔本身的最高等级共同限制，书留在原槽位，成功才扣点。
- 使用单片眼镜右键织纹蛛可查看库存、各项可织出的最高等级和专一附魔。用金粒、玻璃板和线合成单片眼镜。
- 主世界日出时，成年蛛随机选择现存附魔条目的三分之二（向上取整，各条最多选一次），每项增加 1 点。某项至少 32 点并严格超过第二名的两倍时形成专一性。专一后，同样数量的日出增量全加给该项，手喂和地面取食也只摄取该项，织书仍从完整库存抽取。库存变化后立即重算专一性，失去专一性后可以摄取其他附魔。日出回拨和未加载期间不会补发增量。
- 矿井的运输矿车有 20% 概率额外提供 1–2 个织纹蛛的卵。它是可以空手瞬间挖取的方块。放置后孵化 5 分钟，挖起和重放会保留剩余时间。
- 对两只有库存的成年蛛分别喂线，它们会产下一枚卵。每个亲本随机交给卵一半库存点数，点数为奇数时向下取整。继承的附魔点数随卵保存，挖取和重放后仍会传给孵化的幼体。幼体能呈现达到专一标准的外观，成年后才开始摄取、自然增长和织书。专一外观分为盔甲、工具、剑、弓弩、三叉戟、宝藏、诅咒、羽扇、钓鱼竿和未知十类。
- 幼体成年时掉落一片织纹蛛蜕。用蛛蜕和一张幻翼膜无序合成理纹补片。在锻造台把补片放入模板槽、物品放入中间槽，右侧材料槽留空。消耗一片补片即可清零物品的铁砧累积惩罚。
- 织纹蛛死亡固定掉落一个残纹茧。每项附魔点数分别除以四并向下取整。手持残纹茧右键成年蛛，可以将其中的点数转给它，茧在转空时消耗。
- 织纹蛛死亡掉落 0–2 个残肢。每级抢夺独立有 50% 概率额外掉落一个。食用残肢获得 15 秒编织知识 I 和 15 秒中毒 II。用残肢和粗制药水酿出编织知识 I（3 分钟），红石延长至 8 分钟，萤石粉升级成编织知识 II（1 分 30 秒）。使用附魔台时，编织知识在原版随机浮动之后给内部附魔等级每级加 5，用于选择词条等级和判断是否继续抽取。

The Weaver Spider is a neutral creature found in covered portions of Overworld mineshafts and strongholds, including badlands mineshafts. Adults have 16 health and 2 armor. Eligible structure positions add it to the local Creature candidates, with a default weight of 6 and groups of 1–2.

Each stronghold library spawns one initial group when a player first enters it, with 1–2 spiders by default. The record is shared by players in the world and survives revisits and restarts. Existing strongholds are eligible. Set `spawns.weaver_spider.weight` to zero to disable both natural spawning and the initial library group.

- Weaver Spiders can grip sturdy walls and ceilings, climb through inside corners and round outside edges onto ledges. They use these routes to reach attackers above them and need a clear bite at close range. Their base attack deals 2 damage, the same as a vanilla spider. They also occasionally climb nearby surfaces while idle.
- Right-click an adult with enchanted equipment or a book, or drop it nearby. Adults approach eligible dropped items within 12 blocks and four blocks of height difference, absorb enchantments and leave the item on the ground. Levels I through V are worth 1, 2, 4, 8 and 16 points. The source item keeps its name, damage and any remaining enchantments. An emptied enchanted book becomes an ordinary book.
- Put plain books in a reachable chiseled bookshelf within 12 blocks and four blocks of height difference. An adult takes about two seconds to weave a book and rests for five seconds after finishing. Brown adult butterflies with stored XP within three blocks speed up the rest timer. Continuous help from one butterfly brings it to about 2.5 seconds, and two bring it to about 1.7 seconds. The current stock weights the random enchantment draw. The spider makes the highest level permitted by its stock and the enchantment, then charges the points once the book is in the original slot.
- Craft a Monocle from gold nuggets, a glass pane and string. Use it on a spider to read the stock, the highest available levels and the specialty.
- At Overworld dawn, an adult adds one point to each of two thirds of its existing enchantments, rounded up. A leading entry of at least 32 points and strictly more than twice the runner-up creates a specialty. All daily growth and feeding go to that entry, including feeding from dropped items. The spider continues weaving from its full stock. Any change to the stock immediately reevaluates the specialty. Dawn does not replay after rewinding time or leaving the spider unloaded.
- Mineshaft chest minecarts have a 20% chance to contain 1–2 additional Weaver Spider Eggs. Place an egg block to incubate it for five minutes. You can break it instantly by hand and place it again to resume incubation.
- Feed string to two adults that hold enchantments. They lay one egg, and each parent transfers a random half of its points, rounded down. The egg keeps its inherited points when broken and passes them to the hatchling. The young can show the qualifying specialty pattern and begin absorbing, growing points and weaving as adults. Specialty appearances cover armor, tools, swords, bows and crossbows, tridents, treasure, curses, fans, fishing rods and unclassified enchantments.
- A young spider drops one molt when it grows up. Craft a Reweaving Patch from one molt and one Phantom Membrane. Put the patch in a smithing table's template slot and the item in the middle slot. Leave the addition slot empty. One patch clears the item's prior work penalty.
- A Weaver Spider always drops one Remnant Cocoon on death. It holds one quarter of the spider's points for each enchantment, rounded down. Use the cocoon on an adult to transfer the points. The cocoon is consumed when its stock is depleted.
- A Weaver Spider drops 0–2 limbs on death, with an independent 50% chance of one extra per Looting level. Eating a limb gives 15 seconds each of Weaving Knowledge I and Poison II. Brew a limb into an Awkward Potion for Weaving Knowledge I (3 minutes). Redstone extends it to 8 minutes, and Glowstone Dust upgrades it to Weaving Knowledge II (1 minute 30 seconds). At an enchanting table, the effect adds 5 to the final internal enchanting level per effect level after the vanilla random adjustment.

### 织纹蛛线饵 / Weaver Spider Thread Baits

每种线饵都用两根线和下表的两件材料无序合成，一次产出一个。拿线饵右键成年织纹蛛即可喂食。单片眼镜的末页会显示待生效的线饵。 / Each shapeless bait recipe uses two pieces of String and the two materials below to make one bait. Right-click an adult with a bait to feed it. Pending baits appear on the Monocle's last page.

| 线饵 / Bait | 额外材料 / Other ingredients | 效果 / Effect |
| --- | --- | --- |
| 解纹线饵 / Unbinding Thread Bait | 紫水晶碎片、糖 / Amethyst Shard, Sugar | 下一次成功摄取附魔时绕过专一性筛选，手喂和地面取食都能触发。 / Bypass the specialty filter for one successful meal, by hand or from a dropped item. |
| 错纹线饵 / Shuffle Thread Bait | 蜘蛛眼、红石粉 / Spider Eye, Redstone Dust | 在现有条目之间洗牌库存点数，保留点数值本身和总量。 / Permute the existing point counts among the stored enchantments. |
| 越纹线饵 / Breakthrough Thread Bait | 回响碎片、下界合金碎片 / Echo Shard, Netherite Scrap | 下一本书的附魔等级上限提高一级，最多叠三次。出书时按产出等级扣点，同时清空加成。超上限的书可以通过铁砧应用到兼容装备上。 / Raise the cap on the next woven book by one level per bait, up to three. The book uses the normal point cost for its actual level and spends the charges when placed in the shelf. Its elevated levels can be applied to compatible items with an anvil. |
| 匀纹线饵 / Balancing Thread Bait | 下界石英、黏液球 / Nether Quartz, Slimeball | 按正态曲线分配同样总量，再按原有排名赋值，允许并列，每项至少保留 1 点。 / Apportion the same number of points along a bell curve, preserving the previous rank order with ties allowed and at least one point per entry. |
| 护纹线饵 / Reserve Thread Bait | 蜜脾、岩丝 / Honeycomb, Rock Silk | 给专一型喂食，下一本书保留维持专一性所需的点数。织纹蛛可降低出书等级，也会等待足够库存。 / Feed a specialist to protect its specialty on the next book. It can weave a lower rank or wait for available stock. |
| 合纹线饵 / Double-Weave Thread Bait | 秃鹫长羽、墨囊 / Condroc Flight Feather, Ink Sac | 下一本书尝试织入两项可用于同种装备的兼容附魔，两项分别扣点。缺少合适的第二项时产出单附魔书。 / Try to put two compatible enchantments that can share an item on the next book, paying for each. Weave one enchantment when there is no eligible second entry. |

错纹或匀纹生效后会立即重算专一性。越纹、护纹和合纹可以同时用于同一本书，三类效果都在书成功写入书架时结算。 / Shuffling and balancing immediately recalculate the specialty. Breakthrough, Reserve, and Double-Weave can affect the same output and all settle when the book is written to the shelf.

NeoForge 1.21.1、Forge 1.20.1、Fabric 1.21.1 和 Fabric 1.21.11 安装帕秋莉手册后，可在生物图鉴查看织纹蛛条目。用望远镜分别观察普通与十类专一外观的成年蛛和幼蛛，共可记录 22 种外观。安装 Xaero 小地图后，织纹蛛使用自己的面部头像。 / With Patchouli installed on NeoForge 1.21.1, Forge 1.20.1, Fabric 1.21.1 or Fabric 1.21.11, the field guide includes the Weaver Spider. Use a spyglass to record both ages of the ordinary and ten specialty patterns, for 22 appearances in total. Xaero's Minimap displays a dedicated Weaver Spider face icon.

织纹蛛有独立的闲置、爬行和取食音效。成功取食附魔物品或接受线饵时会发出取食声，附魔书织成时播放原版附魔台音效。 / Weaver Spiders have their own idle, step and feeding sounds. Absorbing enchantments or accepting a thread bait triggers a feeding cue. A finished book plays the vanilla enchantment-table sound.

## 维护索引 / Maintenance index

- **生成与配置 / Spawning and configuration** · [SpawnDefaults](common/src/main/java/yagen/waitmydawn/yagens_mobs/core/SpawnDefaults.java) · [ServerConfigs](platforms/neoforge-1.21.1/src/main/java/yagen/waitmydawn/yagens_mobs/config/ServerConfigs.java) · [Biome modifiers](platforms/neoforge-1.21.1/src/main/resources/data/yagens_mobs/neoforge/biome_modifier/)
- **实体与互动 / Entities and interactions** · [Entity behaviors](platforms/neoforge-1.21.1/src/main/java/yagen/waitmydawn/yagens_mobs/entity/) · [Condroc transport](platforms/neoforge-1.21.1/src/main/java/yagen/waitmydawn/yagens_mobs/entity/vulture/transport/) · [Rock Silk](platforms/neoforge-1.21.1/src/main/java/yagen/waitmydawn/yagens_mobs/entity/rockhanger/silk/) · [Lumen Butterfly](platforms/neoforge-1.21.1/src/main/java/yagen/waitmydawn/yagens_mobs/entity/butterfly/) · [Salvage Ray](platforms/neoforge-1.21.1/src/main/java/yagen/waitmydawn/yagens_mobs/entity/salvage/)
- **配方、掉落与成就 / Recipes, loot and advancement** · [Recipes](platforms/neoforge-1.21.1/src/main/resources/data/yagens_mobs/recipe/) · [Loot](platforms/neoforge-1.21.1/src/main/resources/data/yagens_mobs/loot_table/) · [Juicy Meat](platforms/neoforge-1.21.1/src/main/resources/data/yagens_mobs/advancement/husbandry/juicy_meat.json)
