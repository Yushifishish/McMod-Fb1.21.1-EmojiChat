# Emoji Chat
A test space
You know, everything needs to be tested before you can release it
11/15 12:31:23 This is where Minecraft Mod Emoji Chat is stored
## 内置表情包 / Built-in emoji pack

模组自带一个内置资源包（常驻启用），位于 `src/main/resources/resourcepacks/emoji_pack/`：

- `REDMoon.jpg` → `[REDMoon]`
- `TetoMushroom.jpg` → `[TetoMushroom]`
- `Watch.jpg` → `[Watch]`

首次启动确认使用须知后会自动导入到 `config/emoji-chat/custom/`，之后用 `/yushifishish emojichat pack refresh` 也能重新扫描。
加图只需把文件放进 `resourcepacks/emoji_pack/assets/emoji-chat/emoji/`：文件名即表情名，支持 png/jpg，单张 ≤128 KB。

资源包结构：`pack.mcmeta` + `pack.png` + `assets/<命名空间>/emoji/`，用 `ResourceManagerHelper.registerBuiltinResourcePack(...)` 以 `ALWAYS_ENABLED` 注册。

## Setup

For setup instructions, please see the [Fabric Documentation page](https://docs.fabricmc.net/develop/getting-started/creating-a-project#setting-up) related to the IDE that you are using.

## License

This template is available under the CC0 license. Feel free to learn from it and incorporate it in your own projects.
