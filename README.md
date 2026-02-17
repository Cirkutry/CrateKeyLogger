# CrateKeyLogger Plugin

Since AdvancedCrates has no logging system this comes into the picture as a separate log command that you can add along with rewards to track key statistics.  Should support MC version 1.8.8 to 1.21.11

## Commands

- `/ckl log <player> <key> <amount> <source>`: Logs a crate key transaction manually.
  - `<player>`: Player name (string)
  - `<key>`: Key type (must match values in config.yml → key list)
  - `<amount>`: Number of keys (must be a number)
  - `<source>`: Source type (must match values in config.yml → source list)

- `/ckl stats <duration> [filters]`: Displays key statistics within a time period.
  - Duration format: `d` = days, `h` = hours, `m` = minutes
  - Optional filters:
    - `player=<name>`
    - `key=<keytype>`
    - `source=<source>`

- `/ckl reload`: Reloads the plugin configuration.

## Permissions
`cklogger.admin`: Required to use all /ckl commands (Default: op)

## Building from Source

1. Clone the repository
2. Ensure you have Maven installed
3. Run `mvn clean install`
4. The compiled JAR will be in the `target/` directory

## Support

If you encounter issues join the Discord server: https://discord.com/invite/EBM9MKkD7F or open a issue in this repo.

## License

This project is licensed under the GPLv3 license.