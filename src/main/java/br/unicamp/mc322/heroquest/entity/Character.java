package br.unicamp.mc322.heroquest.entity;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.dice.CombatRoll;
import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.exception.GameRuleException;
import br.unicamp.mc322.heroquest.exception.InvalidActionException;
import br.unicamp.mc322.heroquest.exception.OutOfRangeException;
import br.unicamp.mc322.heroquest.item.Armor;
import br.unicamp.mc322.heroquest.item.Weapon;
import br.unicamp.mc322.heroquest.model.Position;
import br.unicamp.mc322.heroquest.model.Team;
import br.unicamp.mc322.heroquest.spell.Spell;
import br.unicamp.mc322.heroquest.spell.SpellEffectResult;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Abstract combatant hierarchy shared by all Heroes and Monsters.
 * Encapsulates stats, HP/MP invariants, equipment slots, spellbooks, buffs, and combat resolution.
 */
public abstract class Character extends BoardEntity {

    private final String name;
    private final String archetypeTitle;
    private final int baseAttackDice;
    private final int baseDefenseDice;
    private final int maxHp;
    private int currentHp;
    private final int mindPoints;

    private Weapon mainHand;
    private Weapon offHand;
    private Armor equippedArmor;

    private final List<Spell> activeSpells = new ArrayList<>();
    private final List<Spell> baseSpellTemplate = new ArrayList<>();

    private int stunnedTurns;
    private int bonusAttackDiceBuff;
    private int bonusDefenseDiceBuff;

    protected Character(
            Position initialPosition,
            String name,
            String archetypeTitle,
            int baseAttackDice,
            int baseDefenseDice,
            int maxHp,
            int mindPoints) {
        super(initialPosition);
        this.name = Objects.requireNonNull(name, "name must not be null");
        this.archetypeTitle = Objects.requireNonNull(archetypeTitle, "archetypeTitle must not be null");
        if (baseAttackDice < 0 || baseDefenseDice < 0 || maxHp <= 0 || mindPoints < 0) {
            throw new IllegalArgumentException("Invalid character base stats");
        }
        this.baseAttackDice = baseAttackDice;
        this.baseDefenseDice = baseDefenseDice;
        this.maxHp = maxHp;
        this.currentHp = maxHp;
        this.mindPoints = mindPoints;
    }

    public abstract Team getTeam();

    @Override
    public String getName() {
        return name;
    }

    public String getArchetypeTitle() {
        return archetypeTitle;
    }

    @Override
    public boolean blocksMovement() {
        return isAlive();
    }

    @Override
    public boolean blocksVision() {
        return false;
    }

    public int getBaseAttackDice() {
        return baseAttackDice;
    }

    public int getBaseDefenseDice() {
        return baseDefenseDice;
    }

    public int getMaxHp() {
        return maxHp;
    }

    public int getCurrentHp() {
        return currentHp;
    }

    public int getMindPoints() {
        return mindPoints;
    }

    public boolean isAlive() {
        return currentHp > 0;
    }

    public boolean isStunned() {
        return stunnedTurns > 0;
    }

    public void applyStun(int turns) {
        if (turns > 0) {
            this.stunnedTurns = Math.max(this.stunnedTurns, turns);
        }
    }

    public boolean consumeStunTurn() {
        if (stunnedTurns > 0) {
            stunnedTurns--;
            return true;
        }
        return false;
    }

    public int getBonusAttackDiceBuff() {
        return bonusAttackDiceBuff;
    }

    public void addBonusAttackDice(int extraDice) {
        if (extraDice > 0) {
            this.bonusAttackDiceBuff += extraDice;
        }
    }

    public int getBonusDefenseDiceBuff() {
        return bonusDefenseDiceBuff;
    }

    public void addBonusDefenseDice(int extraDice) {
        if (extraDice > 0) {
            this.bonusDefenseDiceBuff += extraDice;
        }
    }

    public void clearTurnDefenseBuff() {
        this.bonusDefenseDiceBuff = 0;
    }

    public int heal(int amount) {
        if (amount <= 0 || !isAlive()) {
            return 0;
        }
        int before = currentHp;
        currentHp = Math.min(maxHp, currentHp + amount);
        return currentHp - before;
    }

    public void restoreFullHp() {
        this.currentHp = maxHp;
    }

    public int applyDirectDamage(int damage) {
        if (damage <= 0 || !isAlive()) {
            return 0;
        }
        int before = currentHp;
        currentHp = Math.max(0, currentHp - damage);
        return before - currentHp;
    }

    public Optional<Weapon> getMainHand() {
        return Optional.ofNullable(mainHand);
    }

    public Optional<Weapon> getOffHand() {
        return Optional.ofNullable(offHand);
    }

    public Optional<Armor> getEquippedArmor() {
        return Optional.ofNullable(equippedArmor);
    }

    protected void setMainHandWeapon(Weapon weapon) {
        this.mainHand = weapon;
    }

    protected void setOffHandWeapon(Weapon weapon) {
        this.offHand = weapon;
    }

    protected void setArmorInternal(Armor armor) {
        this.equippedArmor = armor;
    }

    public void unequipWeapons() {
        this.mainHand = null;
        this.offHand = null;
    }

    public void unequipArmor() {
        this.equippedArmor = null;
    }

    protected void registerStartingSpell(Spell spell) {
        Objects.requireNonNull(spell, "spell must not be null");
        baseSpellTemplate.add(spell.copy());
        activeSpells.add(spell.copy());
    }

    public void addTemporarySpell(Spell spell) {
        Objects.requireNonNull(spell, "spell must not be null");
        activeSpells.add(spell.copy());
    }

    public void resetSpellbook() {
        activeSpells.clear();
        for (Spell template : baseSpellTemplate) {
            activeSpells.add(template.copy());
        }
    }

    public Optional<Spell> restoreOneSpentSpell() {
        for (Spell template : baseSpellTemplate) {
            long baseCount =
                    baseSpellTemplate.stream()
                            .filter(s -> s.getName().equals(template.getName()))
                            .count();
            long activeCount =
                    activeSpells.stream()
                            .filter(s -> s.getName().equals(template.getName()))
                            .count();
            if (activeCount < baseCount) {
                Spell restored = template.copy();
                activeSpells.add(restored);
                return Optional.of(restored);
            }
        }
        return Optional.empty();
    }

    public List<Spell> getActiveSpells() {
        return Collections.unmodifiableList(activeSpells);
    }

    public boolean canCastSpells() {
        return !activeSpells.isEmpty();
    }

    public SpellEffectResult castSpell(
            int spellIndex, Position targetPos, DungeonBoard board, DiceRoller dice)
            throws GameRuleException {
        if (spellIndex < 0 || spellIndex >= activeSpells.size()) {
            throw new InvalidActionException("Selected spell slot does not exist.");
        }
        Spell spell = activeSpells.get(spellIndex);
        SpellEffectResult result = spell.cast(this, targetPos, board, dice);
        activeSpells.remove(spellIndex);
        return result;
    }

    public int getMinAttackRange() {
        if (mainHand == null && offHand == null) {
            return 1;
        }
        int min = Integer.MAX_VALUE;
        if (mainHand != null) {
            min = Math.min(min, mainHand.getMinRange());
        }
        if (offHand != null) {
            min = Math.min(min, offHand.getMinRange());
        }
        return min;
    }

    public int getMaxAttackRange() {
        if (mainHand == null && offHand == null) {
            return 1;
        }
        int max = 1;
        if (mainHand != null) {
            max = Math.max(max, mainHand.getMaxRange());
        }
        if (offHand != null) {
            max = Math.max(max, offHand.getMaxRange());
        }
        return max;
    }

    public boolean canAttackAtDistance(int distance) {
        if (mainHand == null && offHand == null) {
            return distance == 1;
        }
        return (mainHand != null && mainHand.canAttackAtDistance(distance))
                || (offHand != null && offHand.canAttackAtDistance(distance));
    }

    /**
     * Hook overridden by subclasses with conditional attack passives (e.g., Barbarian Battle Fury).
     */
    protected int getPassiveAttackBonus(int distance) {
        return 0;
    }

    /**
     * Computes total combat attack dice for a strike at {@code distance}, properly aggregating
     * dual-wielded one-handed weapons that can both strike at that range.
     */
    public int getEffectiveAttackDice(int distance) {
        int weaponBonus = 0;
        if (mainHand != null && mainHand.canAttackAtDistance(distance)) {
            weaponBonus += mainHand.getAttackBonus();
        }
        if (offHand != null && offHand.canAttackAtDistance(distance)) {
            weaponBonus += offHand.getAttackBonus();
        }
        return Math.max(1, baseAttackDice + weaponBonus + bonusAttackDiceBuff + getPassiveAttackBonus(distance));
    }

    public int getEffectiveDefenseDice() {
        int armorBonus = (equippedArmor != null) ? equippedArmor.getDefenseBonus() : 0;
        return Math.max(0, baseDefenseDice + armorBonus + bonusDefenseDiceBuff);
    }

    /**
     * Hook allowing subclasses (e.g., Skeleton) to modify incoming physical skulls before defense.
     */
    protected int adjustIncomingPhysicalSkulls(int rawSkulls, int attackDistance) {
        return rawSkulls;
    }

    protected int countDefenseShields(CombatRoll defenseRoll) {
        return getTeam() == Team.HERO ? defenseRoll.whiteShields() : defenseRoll.blackShields();
    }

    protected void onThrownWeaponConsumed(Weapon weapon) {
        // Subclasses such as Hero also remove the thrown weapon from Inventory.
    }

    private String describeActiveWeaponForDistance(int distance) {
        List<String> names = new ArrayList<>();
        if (mainHand != null && mainHand.canAttackAtDistance(distance)) {
            names.add(mainHand.getName());
        }
        if (offHand != null && offHand.canAttackAtDistance(distance)) {
            names.add(offHand.getName());
        }
        if (names.isEmpty()) {
            return "Unarmed";
        }
        return String.join(" + ", names);
    }

    /**
     * Resolves a standard weapon or unarmed attack against {@code defender}.
     */
    public CombatResult attackTarget(Character defender, DungeonBoard board, DiceRoller dice)
            throws GameRuleException {
        Objects.requireNonNull(defender, "defender must not be null");
        if (!defender.isAlive()) {
            throw new InvalidActionException(defender.getName() + " is already defeated.");
        }
        int distance = getPosition().manhattanDistanceTo(defender.getPosition());
        if (!canAttackAtDistance(distance)) {
            throw new OutOfRangeException(
                    defender.getName()
                            + " is at distance "
                            + distance
                            + " (weapon range: "
                            + getMinAttackRange()
                            + ".."
                            + getMaxAttackRange()
                            + ").");
        }
        if (!board.hasLineOfSight(getPosition(), defender.getPosition())) {
            throw new OutOfRangeException("No line of sight to " + defender.getName() + ".");
        }

        int attackDice = getEffectiveAttackDice(distance);
        String weaponLabel = describeActiveWeaponForDistance(distance);
        this.bonusAttackDiceBuff = 0;

        CombatResult result =
                resolveAttackRoll(defender, weaponLabel, attackDice, distance, board, dice, true);
        return result;
    }

    /**
     * Resolves a custom/ability physical combat roll with an explicit dice pool.
     */
    protected CombatResult resolveAttackRoll(
            Character defender,
            String weaponLabel,
            int attackDice,
            int distance,
            DungeonBoard board,
            DiceRoller dice,
            boolean checkThrownConsumption) {
        CombatRoll attackRoll = dice.rollCombatDice(attackDice);
        int rawSkulls = attackRoll.skulls();
        int adjustedSkulls = defender.adjustIncomingPhysicalSkulls(rawSkulls, distance);

        List<String> notes = new ArrayList<>();
        if (adjustedSkulls < rawSkulls) {
            notes.add(
                    "  "
                            + defender.getName()
                            + "'s trait reduced ranged impact by "
                            + (rawSkulls - adjustedSkulls)
                            + " Skull.");
        }

        int defenseDice = defender.getEffectiveDefenseDice();
        CombatRoll defenseRoll = dice.rollCombatDice(defenseDice);
        int blocked = defender.countDefenseShields(defenseRoll);
        int damage = Math.max(0, adjustedSkulls - blocked);
        defender.applyDirectDamage(damage);

        boolean armorDegraded = false;
        boolean armorBroken = false;
        if (adjustedSkulls > 0
                && defender.equippedArmor != null
                && !defender.equippedArmor.isBroken()
                && (blocked > 0 || damage > 0)) {
            defender.equippedArmor.degrade(1);
            armorDegraded = true;
            armorBroken = defender.equippedArmor.isBroken();
        }

        String consumedWeapon = null;
        if (checkThrownConsumption && distance > 1) {
            if (offHand != null
                    && offHand.isConsumableWhenThrown()
                    && offHand.canAttackAtDistance(distance)) {
                Weapon thrown = offHand;
                offHand = null;
                consumedWeapon = thrown.getName();
                onThrownWeaponConsumed(thrown);
            } else if (mainHand != null
                    && mainHand.isConsumableWhenThrown()
                    && mainHand.canAttackAtDistance(distance)) {
                Weapon thrown = mainHand;
                mainHand = null;
                consumedWeapon = thrown.getName();
                onThrownWeaponConsumed(thrown);
            }
        }

        boolean defeated = !defender.isAlive();
        if (defeated) {
            notes.add("  " + board.handleCharacterDefeat(defender, this));
        }

        return new CombatResult(
                getName(),
                defender.getName(),
                weaponLabel,
                attackDice,
                attackRoll,
                adjustedSkulls,
                defenseDice,
                defenseRoll,
                blocked,
                damage,
                defender.getCurrentHp(),
                defender.getMaxHp(),
                defeated,
                consumedWeapon,
                armorDegraded,
                armorBroken,
                notes);
    }
}
