# 幻梦：自定义灵歌附魔台 | Eidolon: Custom Soul Enchanter

[English](README.md) | **简体中文**

<img src="docs/images/icon.png" alt="Eidolon: Custom Soul Enchanter" width="128" align="right">

本 Mod 为 [幻梦：再颂（Eidolon: Repraised）](https://www.mcmod.cn/class/15864.html) 的附属 Mod，适用于 Minecraft 1.21.1 NeoForge，未对原版幻梦（Eidolon）进行适配。

## 简介

由于灵歌附魔台的功能十分强大，而附魔代价较低，玩家很容易获得拥有大量附魔的毕业装备。幻梦：再颂本身也仅提供了两项相关配置，分别为单件物品的灵歌附魔次数限制和已有附魔种数限制。

因此制作了这个附属 Mod，全面接管灵歌附魔台的相关配置，使附魔所需的经验、消耗物品及数量、附魔限制和合成配方均可通过配置文件自行调整。

## 默认调整

### 附魔消耗

默认将消耗物品由灵魂碎片替换为小型灵魂宝石，并根据本次附魔的原版铁砧成本系数、目标附魔等级以及被附魔物品已有的附魔种数来提高附魔费用。

铁砧成本系数是 Minecraft 为每种附魔定义的原生数值，例如锋利的成本系数为1，耐久为2，时运和抢夺为4。其他 Mod 添加的附魔也会按照其自身的铁砧成本系数计算费用。

**材料消耗**

- 原机制：每次附魔固定消耗一枚灵魂碎片。
- 新机制：根据附魔的原生铁砧成本系数决定基础材料费用，并随目标附魔等级递增。

```
材料费用 = 档位基础费用 +（目标等级 - 1）× 每级增量
```

例如，默认配置下，锋利 I、锋利 III、锋利 V 分别需要消耗2、4、6枚小型灵魂宝石，而成本系数更高的时运 I、时运 II、时运 III 则分别需要消耗6、7、8枚小型灵魂宝石。

**经验消耗**

- 原机制：根据目标附魔等级决定经验消耗，最高扣除5级。
- 新机制：根据原生铁砧成本系数与目标附魔等级计算基础费用，并根据被附魔物品已有的附魔种数增加额外费用。

```
经验费用 = 向上取整（铁砧成本系数 × 目标等级 × 经验倍率）
         + 已有附魔种数 × 额外费用
```

例如，在默认配置下，为一件已经拥有两种附魔的装备提升抢夺至 II 级：

```
铁砧成本系数：4
目标附魔等级：2
物品已有附魔：2种

材料费用 = 6 + (2 - 1) × 1 = 7枚
经验费用 = 4 × 2 × 2.0 + 2 × 2 = 20级
```

已有附魔种数按照本次附魔前的物品状态计算，升级已有附魔时也会将其计入。

材料与经验费用均受配置中的消耗上限限制。

默认单次附魔最多消耗10枚小型灵魂宝石及30级经验。

经验费用为实际扣除的经验等级。例如，拥有40级经验的玩家进行一次消耗30级的附魔后，将剩余10级经验。

![灵歌附魔台的附魔界面](docs/images/enchanting.png)

附魔界面的材料提示、经验图标和消耗说明均会随配置自动变化。

### 合成配方

默认提高了灵歌附魔台的合成难度，使其需要投入更多魔法材料及高级资源。

![灵歌附魔台的默认合成配方](docs/images/recipe.png)

魔力工作台中央3×3及外围的4个材料槽位均可通过配置文件自行修改，秘仪教典和 JEI 中的配方也会随之更新。

## 配置文件

所有配置均集中在同一个 TOML 文件中，文件名为 `eidolon_custom_enchanter-server.toml`，位于整合包或服务器根目录的 `config/` 文件夹下。

- 单人游戏：`.minecraft/config/eidolon_custom_enchanter-server.toml`
- 独立服务端：`<服务端目录>/config/eidolon_custom_enchanter-server.toml`

该文件为服务端权威配置，客户端通过 NeoForge 配置同步自动获取同一份数值。修改后需要重新进入世界或重启服务端才会生效；如果使用游戏内配置界面修改，NeoForge 会针对需要重启的参数给出原生提示。

文件提供中英文双语注释，并支持游戏内配置界面（见下方[支持环境](#支持环境)）。

以下为默认配置及参数说明。

### 材料消耗

```toml
[material]

# 消耗物品 ID
item = "eidolon_repraised:lesser_soul_gem"

# 根据附魔的原生铁砧成本系数决定基础材料费用
tier1Cost = 2    # 系数 ≤ 1
tier2Cost = 4    # 系数 = 2
tier3Cost = 6    # 系数为 3～4
tier4Cost = 10   # 系数 ≥ 5

# 目标附魔等级每提高一级增加的材料数量
costPerLevel = 1

# 单次材料消耗上限
maxCost = 10
```

### 经验消耗

```toml
[experience]

# 基础经验消耗倍率
costMultiplier = 2.0

# 物品每拥有一种附魔增加的经验等级费用
costPerExistingEnchantment = 2

# 单次实际扣除的经验等级上限
maxCost = 30
```

### 附魔限制

```toml
[limits]

# 单件物品可进行灵歌附魔的次数
soulEnchanterMaximumUses = -1

# 允许进行灵歌附魔的物品已有附魔种数
soulEnchanterMaximumEnchantments = -1
```

以上两项为幻梦：再颂原有的配置，安装本附属后统一在此处调整，负数表示无限制。

### 合成配方

```toml
[recipe]

# 中央合成区域
topLeft      = "eidolon_repraised:magic_ink"
topCenter    = "eidolon_repraised:codex"
topRight     = "eidolon_repraised:magic_ink"

middleLeft   = "eidolon_repraised:gold_inlay"
middleCenter = "minecraft:enchanting_table"
middleRight  = "eidolon_repraised:gold_inlay"

bottomLeft   = "minecraft:obsidian"
bottomCenter = "minecraft:crying_obsidian"
bottomRight  = "minecraft:obsidian"

# 外围辅助材料
outerTop     = "eidolon_repraised:prestigious_palm"
outerRight   = "eidolon_repraised:resolute_belt"
outerBottom  = "minecraft:netherite_ingot"
outerLeft    = "eidolon_repraised:resolute_belt"
```

通过物品 ID 指定对应槽位的材料，使用空字符串 `""` 表示留空。外围至少需要保留一个材料。

## 支持环境

- Minecraft 1.21.1
- NeoForge
- 前置 Mod：[Eidolon: Repraised](https://github.com/Alexthw46/Eidolon-Repraised) 1.21.1-0.5.0.9 或更高版本
- 支持简体中文及英文
- 支持游戏内配置
- 支持单人游戏及多人服务器

多人游戏需要在客户端与服务端同时安装本附属，平衡配置由服务端统一管理。

### 游戏内配置

本 Mod 注册了 NeoForge 原生的配置界面扩展点，下列入口均可打开：

- NeoForge 的 Mod 列表界面 → 选择本 Mod → Config
- [Configured](https://www.curseforge.com/minecraft/mc-mods/configured)（若已安装）
- [Catalogue](https://www.curseforge.com/minecraft/mc-mods/catalogue)（若已安装）

上述配置管理 Mod 均为可选，不是本 Mod 的前置依赖。

## Credits

- Elucent — Eidolon
- Alexthw — Eidolon: Repraised

## License

本项目以 [GPL-3.0-only](LICENSE) 协议发布，版权归 Nekori 所有。完整协议文本见 [LICENSE](LICENSE)，每次打包也会放进 JAR 内的 `META-INF/LICENSE`。

### 素材来源与授权链

本附属使用的灵歌附魔台 GUI 贴图，其底图可追溯到 Elucent 的 Eidolon（BSD 3-Clause），由 Alexthw 的 Eidolon: Repraised 继承并扩充，再由本附属修改：

| 环节 | 作者 | 协议 | 出处 |
| --- | --- | --- | --- |
| Eidolon（原版） | Elucent | BSD 3-Clause | [Team-Eidolon/eidolon](https://github.com/Team-Eidolon/eidolon/blob/1.19.x/LICENSE.md)、[CurseForge 许可页](https://www.curseforge.com/minecraft/mc-mods/eidolon/license) |
| Eidolon: Repraised（1.21.1 移植） | Alexthw | GPL-3.0-only | [Modrinth](https://modrinth.com/mod/eidolonrepraised)、[GitHub](https://github.com/Alexthw46/Eidolon-Repraised) |
| 本附属（修改） | Nekori | GPL-3.0-only | 本仓库 |

BSD 3-Clause 的完整全文（含版权声明、三项条件与免责声明）见 [LICENSES/BSD-3-Clause-eidolon.txt](LICENSES/BSD-3-Clause-eidolon.txt)，同样会随每次打包进入 JAR 的 `META-INF/LICENSES/`。

### 实际使用的上游素材与本附属改动

`src/main/resources/assets/eidolon_custom_enchanter/textures/gui/soul_enchanter.png`

**取自上游**：`eidolon_repraised-1.21.1-0.5.0.9.jar` 内的 `assets/eidolon_repraised/textures/gui/soul_enchanter.png`。其中 176×166 的容器底图被原样保留——29,216 个像素里有 29,008 个与上游文件逐字节相同（99.29%）；这张底图源自 Elucent，由 Alexthw 继承。Alexthw 的十档经验图标也一并复用。

**本附属的改动**：

1. 位于 x 31..54、y 43..66 的 24×24 材料槽区域（208 个像素）被重绘：原本的灵魂碎片槽位图样改为空白槽位，以便运行时在其上绘制配置指定的材料。
2. 材料槽外围的红铜边框从底图中裁出，移到 256×256 图集的 (176, 43) 独立区域，以便单独叠加绘制。
3. 经验图标从按钮条中拆出为独立区域，并复制成十个不含数字的独立图标，各有亮、暗两种版本。

`src/main/resources/icon.png` 为本附属原创绘制的项目图标，不取自上游素材。

本仓库**不重新分发**上游的源码、类文件或 JAR。构建时通过公开 Maven 源解析依赖，运行时尚需玩家自行安装前置 Mod。

**说明一次**：Eidolon: Repraised 发行 JAR 内的协议字段仍写作 "All rights reserved"，且其仓库未附带 LICENSE 文件，与分发页面声明的 GPL-3.0-only 不一致。此处仅作记录，不作为阻塞项；本项目依据上述署名与授权链发布。

署名：Elucent — Eidolon；Alexthw — Eidolon: Repraised；Nekori — Eidolon: Custom Soul Enchanter。

如相关权利持有人认为上述署名或授权有误，请在仓库提交 issue，相关素材将被调整或移除。
