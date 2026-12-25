<img src="src/main/resources/assets/random-chunks/icon.png" width="128" align="right" alt="Logo: nine columns, each made of a different block">

# Random Chunks

Walk into a chunk and everything the world generated there turns into one random block. Try to beat Minecraft anyway.

A Fabric mod for Minecraft 26.3 and newer. Only the server needs it, together with [Fabric API](https://modrinth.com/mod/fabric-api). It also works in singleplayer. Players who have a challenge mod installed see at the top right that it is on.

## How it works

- A chunk changes once, when the first player walks, swims or flies in. After that it stays that way.
- From bedrock to treetops, stone, ores, trees, water and lava all become the same block. Grass, flowers and other things you can walk through disappear.
- The block is drawn from every full block a player can break, except villager job blocks such as looms. All 16 colours of wool share one ticket, so useful blocks come up more often.
- Blocks you placed stay, also in a chunk that nobody has entered yet.
- What you need to win stays: bedrock, end portal frames, portals, spawners and the dragon egg. So do chests and everything else that holds items.
- Swimmers are lifted to the top when their water turns solid.

## Commands

It is off until an operator starts it.

| Command | What it does |
|---|---|
| `/randomchunks start` | New chunks change from now on, starting with the one you stand in |
| `/randomchunks stop` | New chunks stay normal. Changed ones stay changed |
| `/randomchunks stats` | How many chunks changed and how many different blocks came up |
| `/challenge start random-chunks <players>` | On for these players only: chunks change when one of them enters |

Use a new world for a new game.

## Build

Needs Java 25. `./gradlew build` puts the mod in `build/libs`.

## More challenges

This mod is part of [Panic's Challenges](https://github.com/navaneethkrishna30/panics-challenges), a modpack with all of them.

## License

[MIT](LICENSE.txt). You can freely use, copy, change and share this mod, also in your own mods, modpacks and videos. In return, credit it with a link to this repository: <https://github.com/navaneethkrishna30/random-chunks>. The license text has that link, so keep the text with every copy.
