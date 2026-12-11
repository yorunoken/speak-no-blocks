# Speak No Blocks

This is a Fabric mod for Minecraft 26.3.

I originally saw this concept on a few YouTube videos, but none of them had any way to install them, so I made this!

It uses a local offline AI model to process your voice, so no data leaves your computer. It’s fast, private, and works even if your internet dies (unless you were connected to a server).

Enjoy! =)

## Installation

Grab the latest `.jar` from [Releases](https://github.com/yorunoken/speak-no-blocks/releases/tag/v1.0) or [Modrinth](https://modrinth.com/mod/speak-no-blocks).

### Requirements

This release targets Minecraft 26.3.

You need `Fabric API` and `Mod Menu`. Mod Menu provides the settings screen used to download the local English and Dutch speech models.

### Setup Guide
This mod must be installed on **both the Client and the Server**.

1. **Install the Mod**: 
   - Drop the `.jar` into the `mods` folder on both Client and Server.
   
2. **Install the English and Dutch AI Models (Client Only)**:
   > **Critical Step:** The mod will not recognize voice commands until both models are installed (about 79 MB combined).
   
   - Launch Minecraft and go to the main menu.
   - Click the **Mods** button.
   - Find **Speak No Blocks** in the list.
   - Click the **Config** (or Settings) button.
   - Click **"Download English + Dutch Models"** and wait for both downloads to finish. Both small models use roughly 600 MB of memory while recognition is running.
   
3. **Join Server**: Once the download is complete, join the server and start speaking!

When upgrading from the English release, download both models once. The upgrade adds Dutch default triggers to your existing config while preserving custom commands. The old English model folder (`vosk-model`) is left untouched.

## Configuration

The config file is located at `config/speak-no-blocks.jsonc`.

```json
{
  "radius": 16,
  "voiceCommands": [...]
}

```

`radius` sets the block-search distance around affected players. `voiceCommands` maps spoken words to blocks.

Use the Speak No Blocks settings in Mod Menu to change the block radius, whether a voice command affects all players or only the speaker, and whether matching inventory items are cleared. When “Affect all players” is off, only the player who spoke is affected. On an e4mc world, configure these settings on the host.

## Usage

1. Ensure your microphone is set as the default input device in your OS.
2. Join the server.
3. Speak a Dutch or English block name ("hout" or "wood" destroys all types of wood; "coal ore" or "steenkoolerts" targets only coal ore).
4. Valid blocks within the radius of every online player are destroyed, and matching items are removed from every online player's inventory and offhand. Equipped armor is preserved.

## Developer Info

### Building from Source

```bash
# Linux / Mac
./gradlew build

# Windows
gradlew build

```

## License

MIT
