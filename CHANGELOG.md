# CHANGELOG

本文件记录每个已交付版本的功能变化。每次独立交付递增补丁版本号（0.1.x）。

## 0.1.5 - 2026-12-06

### 中文

- 修复自定义配方的核心九宫格外沿整行或整列留空时无法合成的问题；外围四格的摆放位置不变。
- 核心九格或外围四格全部留空时，保留数据包加载的配方。
- 玩家加入时直接同步现有配方，不再重复重建；启动和 `/reload` 仍会应用配置，并保留灵歌附魔台配方的原匹配顺序。
- 修复关闭服务器时的配置读取错误。

### English

- Fixed custom recipes failing to craft when an entire row or column along the edge of the core grid is empty. The four outer ingredient positions are unchanged.
- If all nine core slots or all four outer slots are empty, the recipe loaded from the datapack is kept.
- Joining players receive the existing recipe without rebuilding it. The configured recipe is still applied at startup and on `/reload`, keeping its original matching order.
- Fixed a configuration error when stopping the server.

## v0.1.4

### 简体中文

- 扩展对幻梦：再颂 1.21.1 早期正式版本的支持（0.5.0.1～0.5.0.9）。
- 完善自定义合成配方的物品 ID 校验，避免无效物品被视为空槽。
- 更新项目文档及第三方素材授权说明。

### English

- Expanded compatibility with earlier Eidolon: Repraised releases for Minecraft 1.21.1 (0.5.0.1 through 0.5.0.9).
- Improved custom recipe validation to prevent invalid item IDs from being treated as empty slots.
- Updated project documentation and third-party asset attribution.

## 0.1.3 - 2026-12-04

**首次公开发行版本。**

### 发布

- 项目采用 GPL-3.0-only 协议公开，新增 `LICENSE` 与 `NOTICE`。
- 新增项目图标 `src/main/resources/icon.png`，通过 `neoforge.mods.toml` 的 `logoFile` 配置为游戏内 Mod 图标。
- 新增 `docs/images/` 展示图：附魔界面、默认合成配方、项目图标。
- 新增中英文 README（`README.md` / `README_zh_CN.md`）。
- 构建改为通过公开 Maven 源解析前置 Mod，不再随仓库分发第三方 JAR。
- Mod 元数据：作者 Nekori，协议 GPL-3.0-only。


### 新增

- **游戏内配置界面**：在客户端注册 NeoForge 原生 `IConfigScreenFactory`，使用原生 `ConfigurationScreen`。NeoForge 模组列表、Configured、Catalogue 都通过该标准扩展点访问，未对任何 Mod 单独适配，也没有新增前置依赖。全部四个分区及 25 项参数均可查看与编辑。
- **TOML 双语注释**：全部配置分区与参数改为中文在前、英文在后的双语 `Builder.comment()` 注释，覆盖用途、档位对应关系、计算公式、经验为实际扣除等级、两项限制的无限制写法、各槽位位置、空槽写法与外围至少保留一种材料的要求、以及修改后的生效方式。配置文件名称、参数名、类型、默认值与已保存数值均保持不变。
- **配置界面国际化**：新增 `ModConfigSpec.Builder.translation()` 键与对应的 `zh_cn.json` / `en_us.json` 文案，覆盖四个分区标题、25 项参数名与全部说明。

## 0.1.2 - 2026-12-04

### 修复

- **两位数经验数字再右移 2px**：`10`～`99` 的右对齐基准由 `X = 17` 改为 `X = 19`（相对 16×16 经验图标左上角）。单位数与单独 `1` 的基准不变（分别为 15 与 16）。纵向坐标、字体、颜色、描边与亮暗切换均未改动。

## 0.1.1 - 2026-12-04

### 修复

- **经验数字像素位置**：改为按字形做光学对齐。单独的数字 `1` 右对齐基准为 `X = 16`，单位数 `2`～`9` 为 `X = 15`，两位数 `10`～`99` 为 `X = 17`（相对 16×16 经验图标左上角）。此前统一为 `X = 14`，数字偏左、对底图遮挡较多。纵向坐标、字体、颜色、描边与亮暗切换均未改动。

### 变更

- 建立轻量版本管理：`gradle.properties` 的 `mod_version` 递增为 `0.1.1`，JAR 内 `neoforge.mods.toml` 与产物文件名同步。
- 构建新增 `distJar` 任务，`build` 时自动把当前版本 JAR 复制到 `dist\`，历史版本不被覆盖。

## 0.1.0 - 2026-12-03

首个交付版本。

### 功能

- 材料消耗改为可配置物品（默认小型灵魂宝石 `eidolon_repraised:lesser_soul_gem`），按 `Enchantment#getAnvilCost()` 分四档计费，并按目标等级递增，上限可配。
- 经验消耗 = `clamp(ceil(铁砧成本 × 目标等级 × 倍率) + 已有附魔种数 × 附加费, 1, 上限)`，创造模式免费。
- 接管幻梦的 `soulEnchanterMaximumUses` 与 `soulEnchanterMaximumEnchantments` 两项上限。
- 用配置重建 `eidolon_repraised:soul_enchanter` 工作台配方，外围固定 `上/右/下/左` 四格，空位保留索引。
- 重做灵歌附魔台 GUI：独立贴图、材料槽占位与红铜边框、10 档经验图标、悬浮提示区分资源不足。

### 修复

- 材料槽仍只接受原版灵魂碎片：补齐 `mayPlace`、`quickMoveStack`、扣费三处身份判断（见 0.1.0 交付后的第一轮反馈修复，已并入本版本内容）。
- 经验数字改为独立字体 `eidolon_custom_enchanter:experience` + 1px 八向描边，去除原生阴影。