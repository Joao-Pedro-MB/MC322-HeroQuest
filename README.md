<picture>
  <source media="(prefers-color-scheme: dark)" srcset="./assets/hero-dark.svg">
  <source media="(prefers-color-scheme: light)" srcset="./assets/hero-light.svg">
  <img alt="MC322 HeroQuest CLI — Tactical Dungeon Crawler in Java 21" src="./assets/hero-dark.svg" width="100%">
</picture>

<p align="center">
  <a href="https://github.com/Joao-Pedro-MB/MC322-HeroQuest/actions/workflows/ci.yml"><img src="https://github.com/Joao-Pedro-MB/MC322-HeroQuest/actions/workflows/ci.yml/badge.svg" alt="CI"></a>
  <a href="./LICENSE"><img src="https://img.shields.io/badge/license-MIT-059669.svg" alt="MIT License"></a>
  <img src="https://img.shields.io/badge/Java-21_LTS-EA580C.svg" alt="Java 21 LTS">
  <img src="https://img.shields.io/badge/Tests-67_JUnit_5-2563EB.svg" alt="67 JUnit 5 Tests">
  <img src="https://img.shields.io/badge/Runtime_Deps-Zero-7C3AED.svg" alt="Zero Runtime Dependencies">
</p>

**A complete, playable HeroQuest tabletop dungeon crawler for the terminal — engineered in pure Java 21 as a textbook showcase of Object-Oriented Programming (encapsulation, inheritance, polymorphism, composition, custom exceptions, and testable deep modules).**

Originally built for **MC322 (Object-Oriented Programming)** at **UNICAMP**, and rebuilt into a full real-time tactical CLI game (`v2.1.0`) with **instant single-keypress WASD/Arrow movement**, **24-bit TrueColor circular torchlight & 3-state Fog-of-War**, **on-board combat/spell animations**, a **3-Quest Campaign + King's Armory Shop**, and **67 deterministic JUnit 5 tests**.

<p align="center">
  <img src="./assets/terminal-gameplay.svg" alt="HeroQuest CLI 79-column ANSI dungeon board, Hero HUD, and Combat Dice log" width="92%">
</p>

---

## Quickstart (≤ 2 Commands)

Requires **Java 21+** and **Maven 3.8+** (zero external runtime dependencies).

### 1. Build & Play Interactively
```bash
./play.sh
```
*(Or manually: `mvn -B clean verify && java -jar target/heroquest.jar`)*

### 2. Watch an Instant Autonomous AI Dungeon Run (`--demo`)
```bash
java -jar target/heroquest.jar --demo --seed 42
```
Try different hero classes or plain ASCII mode:
```bash
java -jar target/heroquest.jar --demo --seed 42 --hero elf
java -jar target/heroquest.jar --demo --seed 42 --hero wizard --no-color
```

---

## Game Modes & Tactical Mechanics

- **3-Quest HeroQuest Campaign + King's Armory Shop:**
  1. **Quest 1 — *The Trial*:** Breach the western catacombs, clear Zargon's vanguard, and unlock the Exit Stairs `>>`.
  2. **The King's Armory:** Spend looted gold (`moedasOuro`) on `Battle Axe`, `Crossbow`, `Royal Plate`, `Arcane Bracers`, `Healing Potion`, `Heroic Brew`, `Arcane Scroll`, `Trap Toolkit`, or Blacksmith armor repairs (`15g`).
  3. **Quest 2 — *The Forgotten Crypts*:** Seeded, BFS-verified procedural crypts populated with undead casters, chests, shrines, and hidden traps.
  4. **Quest 3 — *Zargon's Sanctum*:** Breach central Room 11 on the classic `19 × 26` board to confront the **Dread Sorcerer (`DS`)** boss and his undead guards!
- **Classic & Seeded Procedural Modes:** Play the faithful 22-room single-floor classic dungeon or generate fresh seeded layouts (`494/494` tiles guaranteed reachable via BFS).
- **Authentic HeroQuest Combat Dice:** Every physical clash rolls 6-sided HeroQuest dice — **50% `[SKULL]`** (attack), **33.3% `[H-SHIELD]`** (Hero defense), **16.7% `[M-SHIELD]`** (Monster defense) — displaying every die face in the combat log.
- **Real-Time Alternate-Screen TUI & Dynamic Animations:** Zero-flicker in-place screen updates (`\033[?1049h` + `\033[H`) after **every single `W/A/S/D` or Arrow Key press** (no Enter needed!), tumbling `2d6` dice rolls, on-board melee slashes, *Whirlwind Cleave* arcs, streaking ranged projectiles, *Fireball* 5-tile cross explosions, *Search* radar pulses, live `<>` *Teleport* targeting cursor, and step-by-step animated Monster turns (with clean `--line-mode`, `--fast`, and `--no-color` flags).
- **Circular Torchlight, Monster Occlusion & 3-State Fog-of-War:** Active circular torch radius (`r = 6`) casts a flickering warm TrueColor aura around `@H`, monsters in corridors block line-of-sight behind them, closed doors (`++`/`+`) keep rooms dark and foes asleep until opened, visited chambers fade into cool slate memory (`··`, hiding monsters out of sight), and unexplored dungeon remains shrouded in seamless dark mist (`░░`).

### Playable Hero Classes (Polymorphic Passives & Active Skills)

| Hero Class | Base Stats (ATK / DEF / HP / MP) | Starting Gear & Spells | Passive Trait | Active Class Ability (1/Quest) |
| :--- | :---: | :--- | :--- | :--- |
| **Barbarian** | `3 / 2 / 8 / 2` | Broadsword (`+3 ATK`), Healing Potion | **Battle Fury:** `+1 ATK` die when `HP ≤ 50%` | **Whirlwind Cleave:** Strikes all adjacent enemies with `+1 ATK` die |
| **Dwarf** | `2 / 2 / 7 / 3` | Short Sword (`+2`), Light Armor (`+1`), Trap Toolkit | **Master Sapper:** Auto-spots adjacent traps, disarms on `2+` (`83%`) & salvages `+10g` | **Stone Skin:** `+2 DEF` dice until next turn & repairs `+2` armor durability |
| **Elf** | `2 / 2 / 6 / 4` | Short Sword + Dagger (dual-wield), *Simple Heal*, *Tempest* | **Elven Grace:** `+1` bonus movement square every turn | **Starlight Volley:** `4`-die ranged strike in LOS up to 5 tiles |
| **Wizard** | `1 / 2 / 4 / 6` | Wizard Staff (reach 2), 2× Dagger, **6 Elemental Spells** | **Arcane Mastery:** `+1` bonus damage on *Fireball* & *Magic Missile* (restricted from heavy gear) | **Arcane Meditate:** Recovers a *Magic Missile* spell and restores `2 HP` |

### Monster AI Archetypes (`Monster` Hierarchy)

| Token | Monster | AI & Special Behavior |
| :---: | :--- | :--- |
| `GG` | **Goblin** | Fast hit-and-run skirmisher (`8 MOV`): dashes in, strikes, and retreats up to 2 tiles |
| `SK` | **Skeleton** | Relentless BFS phalanx; hollow bones reduce ranged physical attacks by `1` Skull |
| `EM` | **Skeleton Mage** | Keeps range `2–5` in LOS, casts *Magic Missile*, and kites away from melee |
| `OR` | **Orc Warrior** | Heavy shock trooper gaining `+1` Attack Die on a `≥2`-tile momentum charge |
| `DS` | **Dread Sorcerer** *(Boss)* | Summons a `Skeleton` bodyguard once when engaged and casts *Fireball*, *Tempest*, and *Magic Missile* |

---

## Object-Oriented Architecture (UML Class Diagram)

Full design notes are in [`docs/ARCHITECTURE.md`](./docs/ARCHITECTURE.md) (legacy 2020 Dia diagram preserved in [`docs/legacy/HeroQuestUML.dia`](./docs/legacy/HeroQuestUML.dia)).

```mermaid
classDiagram
    direction TB

    class BoardEntity {
        <<abstract>>
        -Position position
        +getName()* String
        +getMapToken()* String
        +blocksMovement()* boolean
        +blocksVision()* boolean
    }

    class Character {
        <<abstract>>
        -int baseAttackDice
        -int baseDefenseDice
        -int currentHp
        -int mindPoints
        -Weapon mainHand
        -Weapon offHand
        -Armor equippedArmor
        -List~Spell~ activeSpells
        +attackTarget(defender, board, dice) CombatResult
        +castSpell(index, targetPos, board, dice) SpellEffectResult
        #getPassiveAttackBonus(distance) int
        #adjustIncomingPhysicalSkulls(skulls, dist) int
    }

    class Hero {
        <<abstract>>
        -HeroArchetype archetype
        -Inventory inventory
        -int gold
        +equipWeapon(weapon)
        +equipArmor(armor)
        +useClassAbility(board, dice)* List~String~
    }

    class Monster {
        <<abstract>>
        -int movementPoints
        -int goldReward
        -boolean alerted
        +takeTurn(board, hero, dice) List~String~
        #performAiTurn(board, hero, dice)* List~String~
    }

    class PropEntity {
        <<abstract>>
        +isVisibleToHero() boolean
    }

    BoardEntity <|-- Character
    BoardEntity <|-- PropEntity
    Character <|-- Hero
    Character <|-- Monster

    Hero <|-- Barbarian
    Hero <|-- Dwarf
    Hero <|-- Elf
    Hero <|-- Wizard

    Monster <|-- Goblin
    Monster <|-- Skeleton
    Monster <|-- SkeletonMage
    Monster <|-- OrcWarrior
    Monster <|-- DreadSorcerer

    PropEntity <|-- TreasureChest
    PropEntity <|-- Trap
    PropEntity <|-- AncientShrine
    PropEntity <|-- StairsExit

    class Item {
        <<interface>>
        +getName() String
        +getGoldValue() int
    }
    class Equipment {
        <<abstract>>
        -boolean wizardRestricted
        +isUsableBy(archetype) boolean
    }
    class Weapon {
        <<abstract>>
        -int attackBonus
        -boolean twoHanded
        -int maxRange
        -boolean consumableWhenThrown
    }
    class Armor {
        <<abstract>>
        -int defenseBonus
        -int currentDurability
        +degrade(amount)
        +repairFull()
    }
    class ConsumableItem {
        <<abstract>>
        +consume(hero, board, dice)* String
    }
    class Spell {
        <<interface>>
        +cast(caster, targetPos, board, dice) SpellEffectResult
    }
    class DiceRoller {
        <<interface>>
        +rollMovementDice(count) List~Integer~
        +rollCombatDice(count) CombatRoll
    }
    class DungeonBoard {
        -Character[][] characters
        -PropEntity[][] props
        -Visibility[][] visibility
        +moveHeroStep(dir, dice) StepOutcome
        +hasLineOfSight(from, to) boolean
        +findNextStepBfs(start, target, doors) Optional~Position~
    }

    Item <|.. Equipment
    Item <|.. ConsumableItem
    Equipment <|-- Weapon
    Equipment <|-- Armor
    Hero o-- Inventory
    Inventory o-- Item
    Character o-- Spell
    DungeonBoard o-- BoardEntity
    DungeonBoard ..> DiceRoller : seam
    DiceRoller <|.. RandomDiceRoller
```

---

## Controls & Board Legend

| Key | Action | Notes |
| :---: | :--- | :--- |
| `W/A/S/D` or `↑↓←→` | **Move** (instant step!) | Auto-rolls `2d6 + bonus` on 1st step; updates torchlight & Fog-of-War after every move; walk into `++`/`+` doors to open! |
| `1` / `X` | **Attack** *(Action)* | Selects enemies in weapon range & LOS; animates slash/projectile & HeroQuest Combat Dice |
| `2` / `C` | **Cast Spell** *(Action)* | Opens Spellbook modal (`Fireball`, `MagicMissile`, `Tempest`, `SimpleHeal`, live-cursor `Teleport`) |
| `3` / `Z` | **Search** *(Action)* | Emits golden radar pulse revealing hidden traps (`XX`) & disarming chest needle traps |
| `4` / `T` | **Disarm Trap** *(Action)* | Disarms an adjacent revealed trap (`100%` with *Trap Toolkit*, `83%` for Dwarf, `50%` base) |
| `5` / `U` | **Class Skill** *(Action)* | Triggers your hero's signature once-per-quest active skill with custom board animation |
| `6` / `I` | **Inventory** *(Free)* | In-place backpack modal (`1..9`, `A..C` for slots 10–12) to equip gear or drink potions |
| `7` / `F` | **Interact** *(Free)* | Open adjacent Chest (`$$`), pray at Shrine (`++`), or ascend unlocked Exit Stairs (`>>`) |
| `Space` / `E` | **End Turn** | Passes turn to Zargon — watch visible monsters stalk and strike step-by-step |
| `H` / `Q` | **Help / Quit** | Opens in-place legend overlay or exits cleanly (restoring terminal state) |

---

## Verification & Testing

Run the full Maven compile (`-Xlint:all`), 67 JUnit 5 tests, and executable JAR build:
```bash
mvn -B clean verify
```

---

## Credits & History

- **Coursework Origin:** UNICAMP — **MC322 (Object-Oriented Programming)**, 2020.
- **Original Collaborators:** João Pedro de Moraes Bonucci (`Joao-Pedro-MB`), Matheus Neves (`mtnevess`), and Victor Scholze (`VictorScholze`).
- **License:** [MIT License](./LICENSE).
