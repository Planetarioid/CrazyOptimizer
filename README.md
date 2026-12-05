# CrazyOptimizer

Client-side Fabric mod for Minecraft 1.21.11 and Java 21.

## Default keybind

Press **V** to run the sequence. Rebind it under **Options → Controls → Key Binds**.

## Sequence

1. Find and equip the leftmost axe in hotbar slots 1–9. Cancel if none is present.
2. Wait a newly randomized, inclusive **20–60 ms**.
3. Send one normal Minecraft attack input.
4. Wait a newly randomized, inclusive **30–110 ms**.
5. Find a mace. A **Density V** mace takes priority over all other maces, including Breach. If multiple Density V maces exist, the leftmost wins. If no Density V mace exists, the leftmost mace wins. Cancel if no mace exists.
6. Equip the selected mace.
7. Wait a newly randomized, inclusive **30–50 ms**.
8. Send one normal Minecraft attack input and finish.

All three delays are independently randomized each activation. The macro runs once per keypress and does not loop.

## Build

Use JDK 21 and run:

```sh
gradle build
```

The mod jar will be in `build/libs/`.
