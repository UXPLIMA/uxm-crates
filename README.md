<p align="center">
  <img src="docs/images/banner.jpg" alt="uxmCrates: crates whose odds a player can read" width="100%">
</p>

<p align="center">
  <a href="https://github.com/UXPLIMA/uxm-crates/releases/latest"><img alt="Release" src="https://img.shields.io/badge/dynamic/json?url=https%3A%2F%2Fraw.githubusercontent.com%2FUXPLIMA%2Fuxm-crates%2Fmain%2F.release-please-manifest.json&query=%24%5B%27.%27%5D&label=release&prefix=v&color=4c9a2a"></a>
  <a href="https://github.com/UXPLIMA/uxm-crates/actions/workflows/ci.yml"><img alt="CI" src="https://github.com/UXPLIMA/uxm-crates/actions/workflows/ci.yml/badge.svg"></a>
  <img alt="Paper | Folia 26.2+" src="https://img.shields.io/badge/Paper%20%7C%20Folia-26.2%2B-62b47a">
  <img alt="GPL-3.0" src="https://img.shields.io/badge/license-GPL--3.0-blue">
</p>

**uxmCrates** is crates for Paper and Folia whose odds a player can read, whose reveal draws no entity into the
world, and whose rewards are never lost. Crates, keys, rewards, reveals and every line a player reads are plain
files you can change, in seven languages, or edit in game.

One jar, nothing else required. Vault, PlayerPoints, EcoBits, Treasury, PlaceholderAPI, Floodgate and the claim
plugins are used when they are present.

**[Download](https://github.com/UXPLIMA/uxm-crates/releases/latest)** ·
**[Manual](https://docs.uxplima.com/minecraft/plugins/uxmcrates)** ·
**[Report a bug](https://github.com/UXPLIMA/uxm-crates/issues)**

## What it does

### Real odds

<img src="docs/images/preview.jpg" alt="A crate's preview with a diamond hovered, showing its weight and the player's chance of 7.44 percent" width="100%">

The preview shows the chance each reward has for the player looking at it, with exhausted and permission-locked
rewards taken out. The same function feeds the draw, so the number on screen is the number the server rolls
against. `odds.show` in `config.conf` hides it.

### Nothing won is lost

The reward is decided and stored before the first frame of the reveal. A full inventory, a disconnect or a failed
tick leaves it waiting in `/crates claim`.

### Reveals, groups and keys

- **Reveals** drawn per viewer: window reveals, and world reveals sent as packets to the viewers only. A Bedrock
  player gets a window reveal instead of a world one.
- **Reward groups:** one opening draws one reward from each group, so it can give an armour piece, a consumable
  and a sum of money.
- **Keys** as virtual balances or items, craftable, tradeable when a key file allows it, with a ledger of every
  movement.

### Envoys

Supply crates that drop in an area on a schedule, with a hologram over each one, and are taken away again.

### Moving in

An in-game editor for crates, keys and rewards writes the same files an operator edits by hand. Crates from
ExcellentCrates, CrazyCrates and SpecializedCrates migrate with a report of every value that did not carry over.
Data is stored in SQLite, MySQL, MariaDB or PostgreSQL.

## Install

Download `uxmCrates-<version>.jar` from the [latest release](https://github.com/UXPLIMA/uxm-crates/releases/latest),
check it against `SHA256SUMS`, put it in `plugins/` and start the server. Paper or Folia 26.2 or later, Java 25.
More in [the manual](https://docs.uxplima.com/minecraft/plugins/uxmcrates).

## Build

```sh
./gradlew build       # format check, static analysis, the shaded jar and its check
./gradlew runServer   # a local Paper server with the plugin
```

More in [docs/README.md](docs/README.md). Every picture on this page was taken in game on a test server.

By [UXPLIMA](https://github.com/UXPLIMA) · GPL-3.0
