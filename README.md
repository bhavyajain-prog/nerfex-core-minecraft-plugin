# NerfexCore - Custom Tab Menu Plugin

A beautiful Minecraft Spigot/Paper plugin that provides a highly customizable tab menu with animated headers, footers, and player list formatting.

## Features

- **Beautiful Tab Menu Design** - Eye-catching header and footer with customizable colors and borders
- **Real-time Updates** - Displays live player count, ping, TPS, and server information
- **Animated Elements** - Smooth animations for visual appeal
- **Player List Customization** - Format player names with ping display
- **Fully Configurable** - Easy-to-edit YAML configuration
- **Performance Optimized** - Efficient update system with configurable intervals
- **Reload Command** - Change configuration without restarting the server

## Installation

1. Download `NerfexCore-1.0.0.jar` from the `target/` directory
2. Place it in your server's `plugins/` folder
3. Start or restart your server
4. Configure the plugin by editing `plugins/NerfexCore/config.yml`
5. Use `/tabmenu reload` to apply changes

## Commands

| Command           | Description                | Permission          |
| ----------------- | -------------------------- | ------------------- |
| `/tabmenu`        | Display plugin information | None                |
| `/tabmenu reload` | Reload configuration       | `nerfexcore.reload` |

**Aliases:** `/tab`, `/tm`

## Configuration

The plugin creates a `config.yml` file with the following options:

```yaml
tab:
  # Update interval in ticks (20 ticks = 1 second)
  update-interval: 40

  # Tab header (supports multiple lines)
  header:
    - "&8&m━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
    - ""
    - "&b&l✦ &f&lWELCOME TO THE SERVER &b&l✦"
    - ""
    - "&7Players Online: &b%online%&7/&b%max%"
    - ""

  # Tab footer (supports multiple lines)
  footer:
    - ""
    - "&7Ping: &b%ping%ms &8| &7TPS: &b%tps%"
    - ""
    - "&8&m━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

  # Player name format in tab list
  player-format:
    enabled: true
    format: "&7[%ping%ms] &f%player%"

  # Animations for header/footer
  animations:
    enabled: true
    frames:
      - "&b✦"
      - "&3✦"
      - "&b✦"
      - "&f✦"
```

### Placeholders

The following placeholders are available:

- `%player%` - Player's name
- `%ping%` - Player's ping in milliseconds
- `%online%` - Current online player count
- `%max%` - Maximum player count
- `%world%` - Player's current world
- `%tps%` - Server TPS (Ticks Per Second)
- `%animation%` - Current animation frame

### Color Codes

Use `&` followed by a color code:

- `&0` - Black
- `&1` - Dark Blue
- `&2` - Dark Green
- `&3` - Dark Aqua
- `&4` - Dark Red
- `&5` - Dark Purple
- `&6` - Gold
- `&7` - Gray
- `&8` - Dark Gray
- `&9` - Blue
- `&a` - Green
- `&b` - Aqua
- `&c` - Red
- `&d` - Light Purple
- `&e` - Yellow
- `&f` - White
- `&l` - Bold
- `&m` - Strikethrough
- `&n` - Underline
- `&o` - Italic
- `&r` - Reset

## Building from Source

### Requirements

- Java 17 or higher
- Maven 3.6+

### Build Steps

```bash
cd /path/to/nerfexcore
mvn clean install
```

The compiled JAR will be in the `target/` directory as `NerfexCore-1.0.0.jar`

## Project Structure

```plaintext
nerfexcore/
├── src/
│   └── main/
│       ├── java/
│       │   └── com/
│       │       └── nerfex/
│       │           ├── NerfexCore.java          # Main plugin class
│       │           ├── commands/
│       │           │   └── TabMenuCommand.java  # Command handler
│       │           ├── listeners/
│       │           │   └── PlayerListener.java  # Event listener
│       │           └── managers/
│       │               └── TabManager.java      # Tab menu manager
│       └── resources/
│           ├── plugin.yml                       # Plugin metadata
│           └── config.yml                       # Default configuration
├── pom.xml                                      # Maven configuration
└── README.md                                    # This file
```

## Compatibility

- **Minecraft Version:** 1.20.1 (compatible with most 1.20.x versions)
- **Server Software:** Spigot, Paper, and Paper-based forks
- **Java Version:** 17+

## Support

For issues, questions, or feature requests, please create an issue on the project repository.

## License

This project is open source and available for modification and distribution.

## Credits

Developed by Nerfex
