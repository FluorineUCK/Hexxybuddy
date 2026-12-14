<p align="center">
  <img src="docs/logo.png" alt="Hexxybuddy" width="160" height="160">
</p>

# Hexxybuddy 1.1.1

CCBSMP 二周目 · Minecraft 1.21.1 / NeoForge 21.1.265 / JDK 21。依赖 Hex Casting pre68、HexBundle 0.20.1 中的 MoreIotas、Buddycards 5.2.2、Buddy Battles 1.21.1-0.1.0。

为CCBSMP而作的新模组，当然主要是为了自动化打牌。

## 安装与构建

- 双端用同一份 `build/libs/hexxybuddy-1.1.1.jar` 替换旧版，不要安装 sources 或测试包。
- 本仓库只发布 Hexxybuddy 本体。使用原生 Buddy Battles 不需要 Hotai 或整合包对战脚本。
- 在项目目录执行 `.\gradlew.bat --offline build`（需已缓存 Wrapper）。Java 插件本地 compileOnly 构建，从 D:/CCBSMP 下的 run/versions/CCBSMP Test/mods 和 outputs/auth-integration-v1/local-server/libraries 读取依赖。可用 -PccbsmpRoot=... 或 CCBSMP_ROOT 修改根目录。无自动部署。
- 模组入口为 `Hexxybuddy`，法术注册在 `registry/HexxybuddyActions`，实现在 `casting/actions`。本仓库不分发游戏或依赖模组，请自行准备上述依赖目录。

## 栈效果

|名称|ID（hexxybuddy:）|图案|输入 → 输出|
|---|---|---|---|
|末灵之思|orders|EAST wqqwweewq|末灵 → 收购卡牌栈列表|
|鉴定师之馏化|matches|EAST weewwqqwe|栈、栈 → 种类、闪卡、评级相同，忽略数量|
|鉴定师之纯化|card_info|EAST wqweewqww|栈 → [卡组名、牌号、闪卡值、评级值]，非卡牌为 Null|
|挑战者之策略|challenge|卓越|代理、牌盒栈、对手 → 布尔|
|应战者之策略|accept_challenge|卓越|代理、牌盒栈、挑战者 → 布尔|

卓越法术需启迪，图案随世界变化，原生远古卷轴池可选中。每次有效施法消耗 100 份紫水晶粉；预检失败返回假，不消耗。栈类型错误或超出 Hex 范围按原生事故处理。施法需能解析到在线玩家；代理和对手均须在原生交互距离及施法范围内，且位置允许操作。不能代理别的玩家。

**从 1.1.0 升级：** 两个卓越法术的图案已更换。挑战者之策略为亮牌（44 段），应战者之策略为扣牌（41 段）。请按当前世界的笔顺重新绘制，替换已保存的旧图案。其余三个法术不变。

## 使用

1. 用 hexpose:get_stack 读取地上的牌盒，或从 moreiotas:item/inventory/stacks 结果中选出牌盒。传入完整 ItemStackIota，不是散卡列表或物品类型。按 BB 牌盒容量、战斗注册表、稀有度重复上限和单槽数量检查。数据可重用，不生成、转移或消耗实物。
2. 示例：鸡、牌盒栈、成年村民 → 挑战者之策略。支持 BB 允许的成年村民、成年猪灵和末灵。按施法玩家和 NPC 记录原生冷却。与村民开战立即为施法玩家记 25 点 minor_negative，输赢或中断均不撤销。原生参战类自行结算，附属不读写奖励。
3. 对玩家成功仅代表邀请已发出。每名施法者同时最多一份有效邀请，沿用 BB 邀请时限。接收方持牌盒主手右击消息中的代理，或用自己的代理、牌盒栈、对方代理施放应战者之策略。收到普通玩家的右击挑战时，第三项用挑战玩家。没有邀请不会反向挑战。
4. 代理名称在邀请、战报和结算消息中带 `[AI]`。原生对战使用 Buddy Battles 的 `MobBattleAI`，伤害中断、NPC 牌组及战利品沿用原生逻辑。
5. 进度依次为「人工智障」（主动与 NPC 开战）、「这就是科技，小子」（发出玩家邀请）和隐藏挑战「哈 ↑ 哈 ↓」（主动挑战玩家后正常落败）。触发独立，中断不计负。
