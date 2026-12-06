package br.unicamp.mc322.heroquest;

import static org.junit.jupiter.api.Assertions.*;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.board.QuestObjective;
import br.unicamp.mc322.heroquest.dice.CombatDieFace;
import br.unicamp.mc322.heroquest.entity.hero.Barbarian;
import br.unicamp.mc322.heroquest.entity.hero.Wizard;
import br.unicamp.mc322.heroquest.entity.monster.OrcWarrior;
import br.unicamp.mc322.heroquest.entity.monster.Skeleton;
import br.unicamp.mc322.heroquest.entity.prop.Trap;
import br.unicamp.mc322.heroquest.entity.prop.TrapType;
import br.unicamp.mc322.heroquest.exception.IllegalMoveException;
import br.unicamp.mc322.heroquest.exception.InvalidActionException;
import br.unicamp.mc322.heroquest.exception.OutOfRangeException;
import br.unicamp.mc322.heroquest.item.consumable.ArcaneScroll;
import br.unicamp.mc322.heroquest.item.consumable.HealingPotion;
import br.unicamp.mc322.heroquest.item.consumable.TrapToolkit;
import br.unicamp.mc322.heroquest.model.Direction;
import br.unicamp.mc322.heroquest.model.EdgeType;
import br.unicamp.mc322.heroquest.model.Position;
import br.unicamp.mc322.heroquest.spell.Fireball;
import br.unicamp.mc322.heroquest.spell.MagicMissile;
import br.unicamp.mc322.heroquest.spell.SimpleHeal;
import br.unicamp.mc322.heroquest.spell.Teleport;
import br.unicamp.mc322.heroquest.spell.Tempest;
import org.junit.jupiter.api.Test;

class SpellAndConsumableTest {

    @Test
    void fireballDealsMindBoostedPrimaryAndOrthogonalSplashDamage() throws Exception {
        DungeonBoard board = new DungeonBoard(6, 6, "Test", "Test", QuestObjective.CLEAR_ALL_MONSTERS);
        Wizard wizard = new Wizard("Ignis"); // 6 MP -> +1 Fireball bonus = 5 primary dmg
        board.placeHero(wizard, new Position(0, 0));
        OrcWarrior primary = new OrcWarrior(new Position(0, 3)); // 4 HP, 2 MP (0 resist dice)
        Skeleton adjacent = new Skeleton(new Position(1, 3)); // 3 HP -> takes 2 splash
        board.spawnMonster(primary);
        board.spawnMonster(adjacent);

        new Fireball().cast(wizard, primary.getPosition(), board, new FixedDiceRoller());
        assertFalse(primary.isAlive());
        assertEquals(1, adjacent.getCurrentHp());
    }

    @Test
    void magicMissileRespectsLineOfSightAndMindScaling() throws Exception {
        DungeonBoard board = new DungeonBoard(6, 6, "Test", "Test", QuestObjective.CLEAR_ALL_MONSTERS);
        Wizard wizard = new Wizard("Vex");
        board.setEdge(new Position(0, 1), Direction.EAST, EdgeType.WALL);
        board.placeHero(wizard, new Position(0, 0));
        OrcWarrior blocked = new OrcWarrior(new Position(0, 3));
        board.spawnMonster(blocked);

        assertThrows(
                OutOfRangeException.class,
                () -> new MagicMissile().cast(wizard, blocked.getPosition(), board, new FixedDiceRoller()));

        // Open wall -> Wizard (6 MP) deals 4 unerring damage, defeating 4 HP OrcWarrior
        board.setEdge(new Position(0, 1), Direction.EAST, EdgeType.OPEN);
        new MagicMissile().cast(wizard, blocked.getPosition(), board, new FixedDiceRoller());
        assertFalse(blocked.isAlive());
    }

    @Test
    void simpleHealCapsAtMaxHpAndRejectsFullHealth() throws Exception {
        DungeonBoard board = new DungeonBoard(5, 5, "Test", "Test", QuestObjective.CLEAR_ALL_MONSTERS);
        Wizard wizard = new Wizard("Sage");
        board.placeHero(wizard, new Position(0, 0));

        assertThrows(
                InvalidActionException.class,
                () -> new SimpleHeal().cast(wizard, null, board, new FixedDiceRoller().withD6(5)));

        wizard.applyDirectDamage(3);
        new SimpleHeal().cast(wizard, null, board, new FixedDiceRoller().withD6(6));
        assertEquals(wizard.getMaxHp(), wizard.getCurrentHp());
    }

    @Test
    void teleportValidatesBoundsRangeExploredAndOccupancy() throws Exception {
        DungeonBoard board = new DungeonBoard(10, 10, "Test", "Test", QuestObjective.CLEAR_ALL_MONSTERS);
        board.setEdge(new Position(0, 3), Direction.EAST, EdgeType.WALL);
        Wizard wizard = new Wizard("Blink");
        board.placeHero(wizard, new Position(0, 0));
        OrcWarrior occupant = new OrcWarrior(new Position(0, 2));
        board.spawnMonster(occupant);

        Teleport teleport = new Teleport();
        // Out of bounds
        assertThrows(
                IllegalMoveException.class,
                () -> teleport.cast(wizard, new Position(-1, 0), board, new FixedDiceRoller()));
        // Out of range (> 6)
        assertThrows(
                OutOfRangeException.class,
                () -> teleport.cast(wizard, new Position(7, 0), board, new FixedDiceRoller()));
        // Occupied tile
        assertThrows(
                IllegalMoveException.class,
                () -> teleport.cast(wizard, new Position(0, 2), board, new FixedDiceRoller()));
        // Unexplored behind wall
        assertThrows(
                IllegalMoveException.class,
                () -> teleport.cast(wizard, new Position(0, 4), board, new FixedDiceRoller()));

        // Valid explored unoccupied tile within 6
        teleport.cast(wizard, new Position(2, 2), board, new FixedDiceRoller());
        assertEquals(new Position(2, 2), wizard.getPosition());
        assertEquals(wizard, board.getCharacterAt(new Position(2, 2)).orElseThrow());
    }

    @Test
    void tempestDealsDamageAndStunsMonsterForOneTurn() throws Exception {
        DungeonBoard board = new DungeonBoard(6, 6, "Test", "Test", QuestObjective.CLEAR_ALL_MONSTERS);
        Wizard wizard = new Wizard("Storm");
        board.placeHero(wizard, new Position(0, 0));
        OrcWarrior orc = new OrcWarrior(new Position(0, 1));
        orc.setAlerted(true);
        board.spawnMonster(orc);

        new Tempest().cast(wizard, orc.getPosition(), board, new FixedDiceRoller());
        assertEquals(2, orc.getCurrentHp());
        assertTrue(orc.isStunned());

        // Stunned monster skips its turn and deals zero damage
        var turnLogs = orc.takeTurn(board, wizard, new FixedDiceRoller().defaultFace(CombatDieFace.SKULL));
        assertTrue(turnLogs.get(0).contains("STUNNED"));
        assertEquals(wizard.getMaxHp(), wizard.getCurrentHp());
        assertFalse(orc.isStunned());
    }

    @Test
    void consumablesHealingPotionArcaneScrollAndTrapToolkitWork() throws Exception {
        DungeonBoard board = new DungeonBoard(5, 5, "Test", "Test", QuestObjective.CLEAR_ALL_MONSTERS);
        Barbarian hero = new Barbarian("Bram");
        board.placeHero(hero, new Position(0, 0));
        hero.applyDirectDamage(6);

        HealingPotion potion = hero.getInventory().findFirst(HealingPotion.class).orElseThrow();
        hero.useConsumable(potion, board, new FixedDiceRoller().withD6(3)); // heals 3+2=5 -> 7/8
        assertEquals(7, hero.getCurrentHp());

        ArcaneScroll scroll = new ArcaneScroll();
        hero.addItemToInventory(scroll);
        hero.useConsumable(scroll, board, new FixedDiceRoller());
        assertEquals(1, hero.getActiveSpells().size()); // Non-caster gained a 1-shot Magic Missile!

        TrapToolkit kit = new TrapToolkit();
        hero.addItemToInventory(kit);
        Trap trap = new Trap(new Position(0, 1), TrapType.SPEAR);
        trap.reveal();
        // Even with d6=1 (would normally fail!), toolkit guarantees 100% safe disarm
        String msg = trap.attemptDisarm(hero, new FixedDiceRoller().withD6(1));
        assertTrue(msg.contains("Trap Toolkit"));
        assertFalse(trap.isActive());
        assertEquals(1, hero.getTrapsDisarmed());
        assertTrue(hero.getInventory().findFirst(TrapToolkit.class).isEmpty());
    }
}
