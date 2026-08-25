# lbDailyRewards

Daily reward calendar with streaks for Paper 1.21.4. Players open a GUI, claim today's reward, and streak tracking rewards consistency. Rewards are fully config-driven.

## Features

- Paginated reward GUI with claim states (claimed / available / locked)
- Streak logic with configurable reset behaviour
- Reward types: items, commands, money-ready reward registry
- Join notification when a claim is available
- Per-player YAML persistence
- Full `messages.yml` localization

## Requirements

- Paper 1.21.4
- Java 21

## Commands

| Command | Description | Permission |
| --- | --- | --- |
| `/dailyrewards` | Open the reward GUI | `dailyrewards.use` |
| `/dailyrewards reload` | Reload configs | `dailyrewards.reload` |
| `/dailyrewards reset <player>` | Reset a player's streak | `dailyrewards.admin` |
| `/dailyrewards give <player> <reward>` | Grant a reward manually | `dailyrewards.admin` |

Aliases: `/daily`, `/dr`

## Permissions

| Permission | Default | Description |
| --- | --- | --- |
| `dailyrewards.use` | `true` | Open the GUI and claim |
| `dailyrewards.vip` | `false` | Access to the VIP reward pool |
| `dailyrewards.admin` | `op` | Admin subcommands |
| `dailyrewards.reload` | `op` | Reload config |

## Building

```
mvn package
```

Drop `target/lbDailyRewards.jar` into your `plugins/` folder and restart.
