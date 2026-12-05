# Emoji Chat

Fabric 1.21.1 的聊天表情模组。在聊天框输入 `[` 会像指令补全一样弹出候选，选中后补全成 `[名字]`；
聊天里直接显示成大图，点一下还能看更大的一张。

表情**不需要每个人都装资源包**：本地有的表情会在进服时上传到服务端，服务端再广播给其他玩家。

## 功能

| | |
|---|---|
| 输入补全 | 输入 `[` 弹候选，↑/↓ 或滚轮选择，Tab/回车补全；菜单底部有「保留原文」用来原样发送 `[文本]` |
| 归属区分 | 自己的表情写 `[名字]`；别人的表情带后缀 `[名字@玩家]`，不会和同名的撞车 |
| 两种样式 | 经典（22px 行高、大图标）／紧凑（12px、带滚动条），滚轮速度可调 |
| 聊天内渲染 | 表情单独占一块，大小和上下留白可调（默认 36px、上下各 2 行） |
| 点击查看 | 聊天框打开时点表情弹大图；也可 `/yushifishish emojichat see <名字>` |
| 管理界面 | 缩略图、格式、使用次数；重命名、删除、禁用／启用 |
| 资源包导入 | 扫描 `assets/<命名空间>/emoji/`，一键导入到本地库 |
| 服务端分发 | 上传、落盘、广播；专用服、单机、局域网都生效；原版客户端不会收到自定义包 |
| 多语言 | 简体中文 / English / 日本語，其余语言回落英文 |

## 环境

- Minecraft **1.21.1**
- Fabric Loader **>= 0.16.0**
- Fabric API
- Cloth Config API（客户端必需，配置存储与设置界面）
- Mod Menu（可选，只影响入口显示）

服务端装同一个 jar 即可（不需要 Cloth Config）；单机和局域网开放会自动启用同一套服务端逻辑。

## 使用

1. 表情来源二选一：
   - 直接把图片放进 `config/emoji-chat/custom/`，文件名就是表情名（png/jpg，单个 ≤128 KB）；
   - 或者用资源包（结构 `assets/<命名空间>/emoji/名字.png`），进游戏后用「从资源包导入」或 `/yushifishish emojichat pack refresh`。
2. 聊天框输入 `[` 选表情，回车发送。
3. 看大图：打开聊天框点表情，或用 `see` 命令。

## 命令

| 命令 | 作用 |
|---|---|
| `/yushifishish emojichat custom` | 列出本地表情 |
| `/yushifishish emojichat custom refresh` | 重新读取本地目录 |
| `/yushifishish emojichat menu` | 打开管理界面 |
| `/yushifishish emojichat pack` | 列出带表情的资源包 |
| `/yushifishish emojichat pack refresh` | 从资源包导入 |
| `/yushifishish emojichat ban <名字>` / `permit <名字>` | 禁用 / 启用表情 |
| `/yushifishish emojichat see <名字>` | 查看大图 |
| `/yushifishish emojichat add <名字>` | 把表情存进本地库 |
| `/yushifishish emojichat help` | 帮助 |

服务端命令在自己的根下（避免和客户端命令树互相覆盖）：

| 命令 | 作用 |
|---|---|
| `/yushifishish-server list` | 列出服务端表情 |
| `/yushifishish-server reload` | 重载服务端库 |
| `/yushifishish-server ban <玩家>` | 禁止该玩家上传表情 |
| `/yushifishish-server unban <玩家>` | 恢复上传权限 |

`ban` / `unban` / `reload` 需要权限等级 2。

## 配置

`config/emoji-chat.json`，也可以在管理界面「其他」里直接调：

| 键 | 默认 | 说明 |
|---|---|---|
| `enableEmojiSuggestions` | `true` | 输入 `[` 时弹候选 |
| `menuStyle` | `CLASSIC` | `CLASSIC` / `COMPACT` |
| `menuScrollSpeed` | `2` | 滚轮每格滚几行 |
| `emojiScalePercent` | `400` | 表情显示大小（相对 9px 行高，100–500） |
| `emojiPaddingLines` | `2` | 表情块上下各留几行空白（0–4） |
| `autoUploadOnJoin` | `true` | 进服自动上传 |
| `customEmojiFolder` | `config/emoji-chat/custom` | 本地表情目录 |

## 项目结构

```
src/main/java/com/yushifishish/emojichat/
    EmojiChat.java            模组入口、网络包注册
    EmojiChatServer.java      服务端入口、命令
    EmojiRules.java           命名 / 图片 / 大小校验
    network/                  上传、同步、库列表三个包
    server/                   服务端存储与广播

src/client/java/com/yushifishish/emojichat/
    client/                   客户端逻辑：配置、加载、纹理、
                              补全状态、渲染、命令、文件操作
    client/ui/                界面：授权、导入、管理、重命名、大图
    mixin/                    聊天补全、聊天渲染、HUD 叠加

src/main/resources/
    fabric.mod.json
    emoji-chat.mixins.json
    assets/emoji-chat/        模组图标与三语文案
```

## 运行数据

```
config/emoji-chat/custom/       本地表情
config/emoji-chat/banned.json   禁用列表
config/emoji-chat/usage.json    使用次数
<世界目录>/emoji-chat/          服务端表情库
```

## 许可证

MIT，见 [LICENSE](LICENSE)。
