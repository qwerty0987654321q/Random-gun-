# TaCZ Gun Drops (Fabric 1.21.1)

При ломании блока с шансом 2% выпадает случайное оружие TaCZ (не в креативе).

## Нужно
Fabric Loader, Fabric API, TaCZ: Refabricated 1.21.1, Forge Config API Port.

## Настройка: config/taczgundrops.json
- `chance` — шанс (1.0 = 100%)
- `blocks` — например ["minecraft:stone"]; пустой список = все блоки
- `guns` — ID оружия, можно добавлять из своих ганпаков

## Сборка
GitHub Actions собирает jar сам (вкладка Actions → build → артефакт mod).
Локально: Gradle 8.10+ и Java 21, команда `gradle build`.
