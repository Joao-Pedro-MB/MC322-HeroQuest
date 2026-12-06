# Architecture & Object-Oriented Design (`MC322-HeroQuest` v2.1)

This project was redesigned to showcase clean **Object-Oriented Programming (OOP)** principles taught in **UNICAMP MC322** alongside modern **Java 21** practices.

## 1. Core OOP Pillars in Practice

### Encapsulation & Invariants
- **No public mutable fields:** Every entity (`BoardEntity`, `Character`, `Hero`, `Monster`, `Weapon`, `Armor`, `Inventory`, `DungeonBoard`) keeps all state strictly `private` and exposes only validated domain operations.
- **Immutable Value Objects (Java 21 `record`s):** `Position`, `CombatRoll`, `CombatResult`, `SpellEffectResult`, and `StepOutcome` are immutable records with defensive `List.copyOf(...)` copies, preventing accidental state corruption across modules.
- **Integer Armor Durability & HP Clamping:** `Character.heal` / `applyDirectDamage` clamp HP strictly within `[0, maxHp]`, and `Armor` maintains integer durability (`currentDurability` in `[0, maxDurability]`) that automatically drops `getDefenseBonus()` to `0` when broken.

### Inheritance (Heritage) with Behavioral Specialization
Rather than shallow data-only subclasses, each subclass overrides real polymorphic hooks (`@Override`):
- **`BoardEntity` → `Character` → `Hero`:**
  - `Barbarian`: overrides `getPassiveAttackBonus(distance)` (*Battle Fury* at `<=50% HP`) and `useClassAbility` (*Whirlwind Cleave* hitting all adjacent enemies).
  - `Dwarf`: overrides `autoDetectsAdjacentTraps()`, `getTrapDisarmRollThreshold()` (`2+` = 83%), `getTrapSalvageGold()` (`10g`), and `useClassAbility` (*Stone Skin* `+2 DEF` + armor repair).
  - `Elf`: overrides `getMovementBonus()` (`+1` tile per move), prepares `SimpleHeal` & `Tempest`, and implements *Starlight Volley*.
  - `Wizard`: enforces equipment restrictions via `HeroArchetype.WIZARD` (`EquipmentRestrictionException`), amplifies offensive spells via `6 MP`, and implements *Arcane Meditate*.
- **`BoardEntity` → `Character` → `Monster`:**
  - `Goblin`: hit-and-run retreat AI after attacking.
  - `Skeleton`: overrides `adjustIncomingPhysicalSkulls(...)` to reduce ranged physical damage by `1` Skull.
  - `SkeletonMage`: ranged `MagicMissile` caster that kites out of melee.
  - `OrcWarrior`: gains `+1` Attack Die on a `>=2`-tile momentum charge.
  - `DreadSorcerer`: Quest 3 boss that summons a `Skeleton` bodyguard once and casts `Fireball` / `Tempest` / `MagicMissile`.

### Polymorphism & Clean Interfaces
- **`Item` / `Equipment` / `ConsumableItem`:** Weapons, armor, and consumables share `Item`; consumables execute polymorphic `consume(Hero, DungeonBoard, DiceRoller)` without caller `switch` statements.
- **`Spell` Interface:** A single unified `cast(Character caster, Position targetPos, DungeonBoard board, DiceRoller dice)` contract serves both `Hero` and `Monster` casters using `Team` alignment instead of duplicated `usaMagia(Heroi)` / `usaMagia(Monstro)` methods or `ClassCastException` catches.
- **Persistent Floor Props (`PropEntity`):** `Trap`, `TreasureChest`, `AncientShrine`, and `StairsExit` live on a dedicated board layer so walking over them never deletes them.

### Deep Modules & Test Seams
- **`DungeonBoard` (Deep Module):** Hides the entire `19 × 26` grid topology behind a small interface: symmetric `EnumMap<Direction, EdgeType>` walls & doors, exact Amanatides-Woo grid DDA line-of-sight with corridor monster occlusion, circular `TORCH_RADIUS = 6` 3-state fog-of-war (`UNEXPLORED` → `VISIBLE` → `EXPLORED_FOG`), and BFS pathfinding.
- **`DiceRoller` & `TerminalIO` & `MonsterActionObserver` Seams:** All stochastic rolls flow through `DiceRoller` (`RandomDiceRoller` vs `FixedDiceRoller`), all terminal rendering & raw POSIX keypress input flow through `TerminalIO` (`InteractiveTtyIO` alternate-screen TUI vs `LineStreamIO` for pipes/tests), and step-by-step monster animations attach via `MonsterActionObserver` — keeping every domain class (`model`, `dice`, `item`, `spell`, `entity`, `board`) 100% free of I/O and `Thread.sleep`.

### Custom Checked Exception Hierarchy
All rule violations descend from `GameRuleException`:
- `IllegalMoveException` (wall, bounds, occupied tile, unexplored teleport)
- `EquipmentRestrictionException` (Wizard gear restriction, full backpack)
- `OutOfRangeException` (target outside weapon/spell range or blocked by LOS)
- `InvalidActionException` (already acted, unopened/spent prop, full HP heal)
- `InsufficientGoldException` (Armory purchase exceeding available gold)

The turn loop catches `GameRuleException` cleanly at the command boundary, printing the rule explanation without consuming the player's action.

## 2. Package Layout

```text
src/main/java/br/unicamp/mc322/heroquest/
├── HeroQuestApp.java          # CLI entrypoint (--demo, --seed, --hero, --no-color)
├── model/                     # Immutable Position record, Direction, Team, EdgeType, Visibility
├── dice/                      # DiceRoller seam, RandomDiceRoller, CombatDieFace, CombatRoll
├── exception/                 # GameRuleException hierarchy (5 domain subclasses)
├── item/                      # Item, Equipment, Weapon, Armor, ConsumableItem, Inventory
│   ├── weapon/                # Dagger, ShortSword, Broadsword, BattleAxe, Crossbow, WizardStaff
│   ├── armor/                 # ArcaneBracers, LightArmor, HeavyArmor, RoyalPlate
│   └── consumable/            # HealingPotion, HeroicBrew, ArcaneScroll, TrapToolkit
├── spell/                     # Spell interface + Fireball, MagicMissile, SimpleHeal, Teleport, Tempest
├── entity/                    # BoardEntity, Character, CombatResult
│   ├── hero/                  # HeroArchetype, Hero + Barbarian, Dwarf, Elf, Wizard
│   ├── monster/               # Monster + Goblin, Skeleton, SkeletonMage, OrcWarrior, DreadSorcerer
│   └── prop/                  # PropEntity + TreasureChest, Trap, TrapType, AncientShrine, StairsExit
├── board/                     # DungeonBoard, ClassicBoardTopology, ProceduralMapGenerator, CampaignFactory
├── engine/                    # GameEngine, SessionMenus, ArmoryShop, DemoAgent, QuestResult
└── ui/                        # TerminalIO (InteractiveTtyIO/LineStreamIO), ConsoleRenderer, AnimationDirector, BoardOverlay, HudState, AnsiPalette
```

The original 2020 Dia UML archive is preserved at [`docs/legacy/HeroQuestUML.dia`](./legacy/HeroQuestUML.dia).
