# Las Vegas Casino (Fabric, Minecraft 1.21.11)

This project is the source for a Fabric mod with a clickable casino screen,
an expanded two-level casino build, physical interactive slot-machine blocks,
diamond deposits and withdrawals, persistent balances and leaderboards, slots,
blackjack, and European roulette.

## Build

Requires JDK 21 and Gradle. From this directory run:

```sh
gradle build
```

The mod JAR will be in `build/libs/`. Install that JAR, along with Fabric API,
in the `mods` folder for Minecraft 1.21.11.

## Play

- Press **K** or run `/casino` to open the interface.
- Deposits exchange at **1 diamond = 1 chip**.
- Withdrawals use the same rate: **1 chip = 1 diamond**.
- Enter a custom bet of 10–1,000 chips on the games or roulette screen before
  choosing a game or roulette outcome.
- Select **Build Casino** in the bank screen to build the expanded resort
  around you. Its entrance faces negative Z; use a clear area.
- Select **Install Slot Machines** after building. The 30 red terminals become
  interactive mod blocks; click one to open the slots page. Machines are also
  available with `/give @s vegas_casino:slot_machine`.
- Slots accept bets from 10 to 1,000 chips. Three matching symbols pay 5x;
  a pair pays 2x; otherwise the bet is lost.
- Blackjack supports hit/stand. The dealer stands on 17; a win pays 2x, a
  push returns the stake, and a natural blackjack pays 2.5x.
- European roulette (single zero) supports red/black, even/odd, and straight-up
  bets on 0-36. Outside bets pay 2x; a correct number pays 36x.
- The balance is stored in the world's scoreboard and persists with the world.
- The leaderboard records total stakes, net losses, and net profits across all
  games. Open **Leaderboard** in the GUI or run `/vegas top spent`,
  `/vegas top lost`, or `/vegas top won`. It ranks the top 10 known players.
- Server operators can run `/vegas balance`, `/vegas deposit <diamonds>`,
  `/vegas withdraw <chips>`, `/vegas slots <bet>`,
  `/vegas blackjack start <bet>`, `/vegas blackjack hit`,
  `/vegas blackjack stand`, and `/vegas roulette <bet> <choice>`.

The roulette game is a standard wheel game, not Russian roulette.
