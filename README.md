# Fent Knights RuneLite Plugin

A companion plugin for the Fent Knights OSRS clan that connects your RuneLite client to the clan's Discord bot.

## Features

- 🔗 **Account Linking** - Link your OSRS account to Discord with a simple 5-digit code
- 📊 **Auto Level-Up Posts** - Automatically share level-ups to Discord
- 💎 **Drop Notifications** - Share valuable drops with the clan
- 👥 **See Online Clanmates** - Know who's playing right now
- 🎨 **Clanmate Highlighting** - Easily spot fellow Fent Knights in-game

## Installation

### For Users (Plugin Hub)
*Coming soon - awaiting Plugin Hub approval*

### For Development

1. Clone this repository
2. Make sure you have Java 11+ and Gradle installed
3. Run `./gradlew build` to compile
4. The plugin JAR will be in `build/libs/`

## Setup

1. Install the plugin in RuneLite
2. Open the plugin configuration
3. Click "Generate Code" to get your 5-digit link code
4. In Discord, use `/link code:XXXXX` to link your account
5. You're all set!

## Configuration

| Setting | Description | Default |
|---------|-------------|---------|
| API URL | URL of the Fent Knights API server | http://localhost:3001 |
| Send Level Ups | Post level-ups to Discord | Enabled |
| Send Rare Drops | Post valuable drops to Discord | Enabled |
| Drop Value Threshold | Minimum GP value for drop notifications | 100,000 |
| Highlight Clanmates | Show indicator for clanmates | Enabled |
| Clanmate Color | Color for clanmate highlighting | Green |
| Show Overlay | Display connection status overlay | Enabled |

## API Endpoints

The plugin communicates with these API endpoints:

- `POST /api/link/generate` - Generate link code
- `POST /api/link/verify` - Verify link code
- `POST /api/heartbeat` - Player online status
- `POST /api/event/levelup` - Level up notification
- `POST /api/event/achievement` - Drop/achievement notification
- `GET /api/clan/online` - Get online clanmates

## Building

```bash
# Build the plugin
./gradlew build

# Run tests
./gradlew test

# Clean build
./gradlew clean build
```

## Contributing

This plugin is developed for the Fent Knights clan. Feel free to submit issues or pull requests!

## License

BSD 2-Clause License
