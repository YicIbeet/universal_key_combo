# 万用组合键补丁（Universal Key Combo Patch）

| 游戏版本 | 加载器 | 状态 |
|---|---|---|
| 1.18.2 | Forge 40.3.11 | **0.1.0 正式版**（离线自检 58/58；纯规则 30/30；实机 1：日志正常、用户目测无问题；正式包与 GitHub Release 已出；未逐项验收） |

Minecraft **1.18.2 / Forge 40.3.11** 纯客户端模组。Forge 原有的组合键只能使用 Ctrl / Shift / Alt 作为修饰键；本模组沿用 Forge 的按键规则，把修饰键扩展到**任意键盘键**：在原有按键设置界面按住 `J` 再按 `K`，就把该动作设为 `J + K`。

- 下载走 [GitHub Releases](https://github.com/YicIbeet/universal_key_combo/releases)，当前正式版：
  [`v0.1.0-1.18.2`](https://github.com/YicIbeet/universal_key_combo/releases/tag/v0.1.0-1.18.2)。
- GitHub 仓库：[YicIbeet/universal_key_combo](https://github.com/YicIbeet/universal_key_combo)（默认分支 `1.18.2`）；安装说明：[docs_release/安装说明.md](docs_release/安装说明.md)。

## 身份

| 项 | 值 |
|---|---|
| 中文名 | 万用组合键补丁 |
| 英文显示名 | Universal Key Combo Patch |
| `mod_id` | `universal_key_combo` |
| Java 包 | `org.ibeet.universalkeycombo` |
| 版本 | `0.1.0` |
| 运行侧 | 纯客户端 |
| 许可 | MIT |

## 使用

1. 打开 **选项 → 控制 → 按键绑定**。
2. 点击要修改的按键，进入等待输入状态。
3. **单键**：按下并松开目标键即可（保持原行为）。
4. **组合键**：按住任意非 Ctrl / Shift / Alt 的键盘键，再按主键。按键会显示为 `修饰键 + 主键`。
5. 主键可以是鼠标按钮；自定义修饰键只支持键盘键。

规则与边界：

- 每个按键仍是一个修饰键 + 一个主键，沿用 Forge 的优先级、按住状态、界面拦截与冲突显示；不支持三键组合。
- Ctrl / Shift / Alt 仍走 Forge 原生修饰键；它们始终优先于自定义修饰键。
- 同时按住多个自定义修饰键时，最近按下且仍被按住的**已配置**修饰键生效。
- 原版硬编码组合（Ctrl+Q 丢整组、Shift+点击、Ctrl+1..9 等）不在范围内。
- 不改 Forge 的按键事件管线与其它模组按键；不改协议，服务端不需要安装。
- 自定义修饰键保存在 `options.txt` 的 `key_<名称>:<主键>:<修饰键>` 行；重置键位会一并清除。

## 实现摘要

- `KeyComboRules`：无 Minecraft 依赖的纯规则（标准修饰键、可用性、优先级、`options.txt` 行格式）。
- `KeyComboTracker` / `KeyComboRegistry`：按键按下顺序与所有 `KeyMapping` 的注册表；`KeyComboSupport` 负责标准/自定义修饰键的选择。
- `KeyMappingMixin`：给 `KeyMapping` 加自定义修饰键字段、显示、默认值、冲突判断和设置清净。
- `ForgeKeyMappingMixin`（接口）：把 Forge 的 `isActiveAndMatches` / `isConflictContextAndModifierActive` / `hasKeyModifierConflict` 改为自定义意识。
- `KeyBindingMapMixin`：在存在自定义修饰键时替换点击解析；没有自定义修饰键时完全走 Forge 原路径。
- `KeyBindsScreenMixin`：在现有按键设置界面里捕获“按住修饰键再按主键”的组合。
- `OptionsMixin`：在 `load` / `save` 尾部读写第二个键；不解析 `options.txt` 内部回调。
- `KeyboardHandlerMixin`：把按键事件送入按下顺序表。

**不使用的实现**：refmap、`@Shadow`、`@Accessor`、`@Invoker`、AccessTransformer；方法注入使用官方名 + SRG 名并 `remap=false`。

## 构建与自检

```powershell
cd projects\universal_key_combo
.\build.cmd build --offline
python -X utf8 tools\test_offline.py
```

期望：**58/58 PASS**（纯规则 **30/30**）；产物 `build/libs/universal_key_combo-0.1.0.jar`。
发布流水线：`tools\release\make_release.ps1`（`release.json`；两条拒绝演练通过；0.1.0 正式包已出并归档，GitHub 仓库与 Release 已发布）。

## 文档

- [需求文档](docs/需求文档.md)
- [测试规范](docs/测试规范.md)
- [当前状态](docs/当前状态.md)
- [交接文档](docs/交接文档.md)
- [安装说明](docs_release/安装说明.md)
- [研究记录](../../research/报告/minecraft-1.18.2-任意按键组合键-客户端可行性.md)

## License

MIT — 见 [LICENSE](LICENSE)。
