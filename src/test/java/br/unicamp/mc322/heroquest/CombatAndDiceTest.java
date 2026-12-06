package br.unicamp.mc322.heroquest;

import static org.junit.jupiter.api.Assertions.*;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.board.QuestObjective;
import br.unicamp.mc322.heroquest.dice.CombatDieFace;
import br.unicamp.mc322.heroquest.dice.CombatRoll;
import br.unicamp.mc322.heroquest.entity.CombatResult;
import br.unicamp.mc322.heroquest.entity.hero.Barbarian;
import br.unicamp.mc322.heroquest.entity.hero.Elf;
import br.unicamp.mc322.heroquest.entity.monster.Goblin;
import br.unicamp.mc322.heroquest.entity.monster.OrcWarrior;
import br.unicamp.mc322.heroquest.entity.monster.Skeleton;
import br.unicamp.mc322.heroquest.item.armor.LightArmor;
import br.unicamp.mc322.heroquest.item.consumable.HeroicBrew;
import br.unicamp.mc322.heroquest.item.weapon.Dagger;
import br.unicamp.mc322.heroquest.model.Position;
import org.junit.jupiter.api.Test;

class CombatAndDiceTest {

    @Test
    void combatDieMapsAuthenticHeroQuestProbabilities() {
        assertEquals(CombatDieFace.SKULL, CombatDieFace.fromD6(1));
        assertEquals(CombatDieFace.SKULL, CombatDieFace.fromD6(2));
        assertEquals(CombatDieFace.SKULL, CombatDieFace.fromD6(3));
        assertEquals(CombatDieFace.WHITE_SHIELD, CombatDieFace.fromD6(4));
        assertEquals(CombatDieFace.WHITE_SHIELD, CombatDieFace.fromD6(5));
        assertEquals(CombatDieFace.BLACK_SHIELD, CombatDieFace.fromD6(6));
        assertThrows(IllegalArgumentException.class, () -> CombatDieFace.fromD6(0));
        assertThrows(IllegalArgumentException.class, () -> CombatDieFace.fromD6(7));
    }

    @Test
    void combatRollCountsEachFaceAccurately() {
        CombatRoll roll =
                new CombatRoll(
                        java.util.List.of(
                                CombatDieFace.SKULL,
                                CombatDieFace.SKULL,
                                CombatDieFace.WHITE_SHIELD,
                                CombatDieFace.BLACK_SHIELD));
        assertEquals(2, roll.skulls());
        assertEquals(1, roll.whiteShields());
        assertEquals(1, roll.blackShields());
    }

    @Test
    void dualWieldAggregatesBothWeaponBonusesInMelee() {
        // Elf starts with base 2 ATK + ShortSword (+2) + Dagger (+1) = 5 ATK in melee
        Elf elf = new Elf("Legolas");
        assertEquals(5, elf.getEffectiveAttackDice(1));
        // At range 3, only the throwable Dagger (+1) applies: base 2 + 1 = 3 ATK
        assertEquals(3, elf.getEffectiveAttackDice(3));
    }

    @Test
    void daggerIsRetainedInMeleeAndConsumedOnceWhenThrown() throws Exception {
        DungeonBoard board = new DungeonBoard(6, 6, "Test", "Test", QuestObjective.CLEAR_ALL_MONSTERS);
        Elf elf = new Elf("Sylvan");
        board.placeHero(elf, new Position(0, 0));
        OrcWarrior adjacentOrc = new OrcWarrior(new Position(0, 1));
        OrcWarrior farOrc = new OrcWarrior(new Position(0, 3));
        board.spawnMonster(adjacentOrc);
        board.spawnMonster(farOrc);

        FixedDiceRoller dice = new FixedDiceRoller().defaultFace(CombatDieFace.WHITE_SHIELD);

        // Melee attack at distance 1 should NOT consume off-hand Dagger
        CombatResult melee = elf.attackTarget(adjacentOrc, board, dice);
        assertNull(melee.consumedWeaponName());
        assertTrue(elf.getOffHand().isPresent());

        // Thrown attack at distance 3 consumes Dagger exactly once
        CombatResult ranged = elf.attackTarget(farOrc, board, dice);
        assertEquals("Dagger", ranged.consumedWeaponName());
        assertTrue(elf.getOffHand().isEmpty());
        assertEquals(0, elf.getInventory().getWeapons().stream().filter(Dagger.class::isInstance).count());
    }

    @Test
    void armorAddsDefenseBonusDegradesAndBreaksProperly() throws Exception {
        DungeonBoard board = new DungeonBoard(6, 6, "Test", "Test", QuestObjective.CLEAR_ALL_MONSTERS);
        Barbarian hero = new Barbarian("Conan");
        LightArmor armor = new LightArmor();
        hero.equipArmor(armor);
        board.placeHero(hero, new Position(0, 0));
        Goblin goblin = new Goblin(new Position(0, 1));
        board.spawnMonster(goblin);

        assertEquals(6, armor.getCurrentDurability());
        assertEquals(3, hero.getEffectiveDefenseDice()); // 2 base + 1 LightArmor

        // Goblin rolls 2 skulls, Hero rolls 3 white shields -> blocks all, armor degrades by 1
        FixedDiceRoller dice =
                new FixedDiceRoller()
                        .withCombatFaces(
                                CombatDieFace.SKULL,
                                CombatDieFace.SKULL,
                                CombatDieFace.WHITE_SHIELD,
                                CombatDieFace.WHITE_SHIELD,
                                CombatDieFace.WHITE_SHIELD);
        CombatResult res = goblin.attackTarget(hero, board, dice);
        assertEquals(0, res.damageDealt());
        assertTrue(res.armorDegraded());
        assertFalse(res.armorBroken());
        assertEquals(5, armor.getCurrentDurability());

        // Degrade to 0 -> armor breaks and defense bonus drops to 0
        armor.degrade(5);
        assertTrue(armor.isBroken());
        assertEquals(0, armor.getDefenseBonus());
        assertEquals(2, hero.getEffectiveDefenseDice());

        // Repair restores full durability
        armor.repairFull();
        assertFalse(armor.isBroken());
        assertEquals(6, armor.getCurrentDurability());
        assertEquals(3, hero.getEffectiveDefenseDice());
    }

    @Test
    void skeletonReducesRangedPhysicalSkullsByOne() throws Exception {
        DungeonBoard board = new DungeonBoard(6, 6, "Test", "Test", QuestObjective.CLEAR_ALL_MONSTERS);
        Elf elf = new Elf("Aelar");
        board.placeHero(elf, new Position(0, 0));
        Skeleton skeleton = new Skeleton(new Position(0, 3));
        board.spawnMonster(skeleton);

        // 3 attack dice all Skulls -> reduced to 2 by Skeleton ranged trait; 2 defense dice miss
        FixedDiceRoller dice =
                new FixedDiceRoller()
                        .withCombatFaces(
                                CombatDieFace.SKULL,
                                CombatDieFace.SKULL,
                                CombatDieFace.SKULL,
                                CombatDieFace.SKULL,
                                CombatDieFace.SKULL);
        CombatResult res = elf.attackTarget(skeleton, board, dice);
        assertEquals(2, res.effectiveSkulls());
        assertEquals(2, res.damageDealt());
        assertEquals(1, skeleton.getCurrentHp());
    }

    @Test
    void barbarianBattleFuryGrantsBonusAttackDieAtHalfHpOrLess() {
        Barbarian barbarian = new Barbarian("Korg");
        // Base 3 + Broadsword 3 = 6 ATK at full HP (8/8)
        assertEquals(6, barbarian.getEffectiveAttackDice(1));
        barbarian.applyDirectDamage(4); // now 4/8 HP (<= 50%)
        assertEquals(7, barbarian.getEffectiveAttackDice(1));
    }

    @Test
    void heroicBrewBoostsNextAttackAndClearsAfterward() throws Exception {
        DungeonBoard board = new DungeonBoard(6, 6, "Test", "Test", QuestObjective.CLEAR_ALL_MONSTERS);
        Barbarian hero = new Barbarian("Grom");
        HeroicBrew brew = new HeroicBrew();
        hero.addItemToInventory(brew);
        board.placeHero(hero, new Position(0, 0));
        OrcWarrior orc = new OrcWarrior(new Position(0, 1));
        board.spawnMonster(orc);

        FixedDiceRoller dice = new FixedDiceRoller().defaultFace(CombatDieFace.WHITE_SHIELD);
        hero.useConsumable(brew, board, dice);
        assertEquals(8, hero.getEffectiveAttackDice(1)); // 3 base + 3 broadsword + 2 brew

        CombatResult res = hero.attackTarget(orc, board, dice);
        assertEquals(8, res.attackDiceCount());
        assertEquals(6, hero.getEffectiveAttackDice(1)); // buff consumed
    }
}
