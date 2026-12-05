# Emoji Chat

[简体中文](README.md) · [English](README.en_us.md) · [日本語](README.ja_jp.md)

A chat emoji mod for Fabric 1.21.1. Type `[` in the chat box and a suggestion list pops up like command
completion; pick one and it completes to `[name]`. Emojis are rendered inline as images in chat, and
clicking one opens a bigger preview that can be saved to your own library.

**Nobody needs a resource pack**: emojis stored locally are uploaded to the server automatically and
broadcast to everyone else, so any player with the mod installed will see them.

## Features

| | |
|---|---|
| Completions | Type `[` to open the picker; ↑/↓ or the scroll wheel to move, Tab/Enter to complete. While the menu is open the chat history is hidden so it cannot cover it. A "keep as text" row sends `[text]` unchanged |
| Two styles | Classic (22px rows, large icons) or Compact (12px rows, scrollbar); scroll speed is adjustable |
| In-chat rendering | Each emoji gets its own block; size and vertical padding are adjustable (36px and 2 lines by default) |
| Click to view | Click an emoji in the open chat for a large preview, and add it to your library from there |
| Ownership | Your own emojis are `[name]`; other players' are `[name@player]`, so identical names never collide. `[name@yourself]` falls back to the plain name |
| Manager screen | Thumbnail, format and usage count per emoji; rename, delete, disable/enable |
| Rename sync | Renaming in the manager updates the server entry, and other players see the change immediately |
| Resource pack import | Scans `assets/<namespace>/emoji/` and imports everything into the local library |
| Server distribution | Upload, store on disk, broadcast; works on dedicated servers, singleplayer and LAN. Vanilla clients never receive the custom packets |
| Server admin | List/reload the server library; ban a player from uploading and remove the emojis they already uploaded (operators included) |
| Localization | Simplified Chinese / English / Japanese, other languages fall back to English |

## Requirements

- Minecraft **1.21.1**
- Fabric Loader **>= 0.16.0**
- Fabric API
- Cloth Config API (required on the client for config storage and the settings screen)
- Mod Menu (optional, only affects the mod list entry)

The server needs the same jar (without Cloth Config). Singleplayer and LAN worlds enable the same
server-side logic automatically.

## Usage

1. Put emojis in one of two places:
   - Drop images into `config/emoji-chat/custom/`; the file name is the emoji name (png/jpg, ≤128 KB each);
   - Or use a resource pack (`assets/<namespace>/emoji/<name>.png`) and import it with the manager
     button or `/ejc pack refresh`.
2. Type `[` in the chat box, pick an emoji and press Enter. Your own emojis insert `[name]`, other
   players' insert `[name@player]`.
3. Click an emoji in the chat to open the preview, or use the `see` command; the preview can save the
   image into your own library.

## Commands

Client commands have a long and a short form; both are equivalent:

```
/yushifishish emojichat <subcommand>
/ejc <subcommand>
```

| Subcommand | Description |
|---|---|
| `custom` | List local emojis |
| `custom refresh` | Re-read the local folder |
| `menu` | Open the manager screen |
| `pack` | List resource packs that contain emojis |
| `pack refresh` | Import from resource packs |
| `ban <name>` / `permit <name>` | Disable / enable an emoji |
| `see <name>` | Open the preview; suggestions only list emojis seen in chat (last 100 messages) |
| `add <name>` | Save an emoji into your local library |
| `help` / `?` | Help |

Server commands:

```
/yushifishish-server emojichat <subcommand>
/ejc-s <subcommand>
```

| Subcommand | Description |
|---|---|
| `list` | List server emojis |
| `reload` | Reload the server library |
| `ban <player>` | Block uploads from that player and remove their existing emojis |
| `unban <player>` | Allow uploads again |

`reload` / `ban` / `unban` require permission level 2.

## Configuration

`config/emoji-chat.json`, also editable from the "Other" page of the manager:

| Key | Default | Description |
|---|---|---|
| `enableEmojiSuggestions` | `true` | Show the picker when typing `[` |
| `menuStyle` | `CLASSIC` | `CLASSIC` / `COMPACT` |
| `menuScrollSpeed` | `2` | Rows scrolled per wheel notch |
| `emojiScalePercent` | `400` | Emoji size relative to the 9px line height (100–500) |
| `emojiPaddingLines` | `2` | Blank lines above and below each emoji block (0–4) |
| `autoUploadOnJoin` | `true` | Upload automatically (also after renaming or importing) |
| `customEmojiFolder` | `config/emoji-chat/custom` | Local emoji folder |

## Project structure

```
src/main/java/com/yushifishish/emojichat/
    EmojiChat.java            Mod entrypoint, packet registration
    EmojiChatServer.java      Server entrypoint, commands
    EmojiRules.java           Name / image / size validation
    network/                  Upload, rename, remove, sync, library list
    server/                   Server storage, ownership, bans, broadcast

src/client/java/com/yushifishish/emojichat/
    client/                   Config, loading, textures, suggestion state,
                              chat rendering, commands, file helpers
    client/ui/                Consent, import, manager, rename, preview
    mixin/                    Chat completion, chat rendering, suggestions

src/main/resources/
    fabric.mod.json
    emoji-chat.mixins.json
    assets/emoji-chat/        Mod icon and translations
```

## Runtime data

```
config/emoji-chat/custom/       Local emojis
config/emoji-chat/usage.json    Usage counts
config/emoji-chat/banned.json   Locally disabled emojis

<world directory>/emoji-chat/   Server emoji library
    *.png / *.jpg               Emoji files
    owners.json                 Ownership (UUID)
    owner-names.json            Ownership (player name)
    banned-players.json         Players blocked from uploading
    banned-names.json           Same, by player name
```

## License

MIT, see [LICENSE](LICENSE).
