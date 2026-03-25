# OSRS Duels

A RuneLite plugin that syncs player data to the OSRS Duels web dashboard.

## Features

- Configurable sync interval (5-3600 seconds)
- Bank, inventory, equipment, skills, looting bag tracking
- Manual "Sync Now" button
- GZIP compression for large payloads
- Automatic retry on failed syncs
- Sidebar panel with sync status indicator

## Configuration

| Setting | Description |
|---------|-------------|
| API Sync Key | Your authentication key for the OSRS Duels server |
| API Base URL | The URL of your OSRS Duels API (default: http://localhost:3000) |
| Enable Sync | Toggle automatic syncing on/off |
| Sync Interval | How often to sync data (default: 30 seconds) |

## Development

```bash
# Build
./gradlew jar

# Run in dev mode (launches RuneLite with plugin loaded)
./gradlew runClient
```

## License

BSD 2-Clause License - see [LICENSE](LICENSE) for details.
