package br.unicamp.mc322.heroquest;

import static org.junit.jupiter.api.Assertions.*;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.board.QuestObjective;
import br.unicamp.mc322.heroquest.dice.CombatDieFace;
import br.unicamp.mc322.heroquest.entity.hero.Barbarian;
import br.unicamp.mc322.heroquest.entity.hero.Dwarf;
import br.unicamp.mc322.heroquest.entity.hero.Elf;
import br.unicamp.mc322.heroquest.entity.hero.Wizard;
import br.unicamp.mc322.heroquest.entity.monster.Goblin;
import br.unicamp.mc322.heroquest.exception.EquipmentRestrictionException;
import br.unicamp.mc322.heroquest.exception.InvalidActionException;
import br.unicamp.mc322.heroquest.item.Inventory;
import br.unicamp.mc322.heroquest.item.armor.ArcaneBracers;
import br.unicamp.mc322.heroquest.item.armor.HeavyArmor;
import br.unicamp.mc322.heroquest.item.consumable.HealingPotion;
import br.unicamp.mc322.heroquest.item.weapon.Broadsword;
import br.unicamp.mc322.heroquest.item.weapon.WizardStaff;
import br.unicamp.mc322.heroquest.model.Position;
import java.util.List;
import org.junit.jupiter.api.Test;

class HeroInheritanceAndEquipmentTest {

    @Test
    void wizardCannotEquipRestrictedGearButCanEquipArcaneGear() throws Exception {
        Wizard wizard = new Wizard("Merlin");
        assertThrows(EquipmentRestrictionException.class, () -> wizard.equipWeapon(new Broadsword()));
        assertThrows(EquipmentRestrictionException.class, () -> wizard.equipArmor(new HeavyArmor()));

        ArcaneBracers bracers = new ArcaneBracers();
        wizard.equipArmor(bracers);
        assertTrue(wizard.getEquippedArmor().isPresent());
        assertEquals(3, wizard.getEffectiveDefenseDice());
        assertTrue(wizard.getMainHand().orElseThrow() instanceof WizardStaff);
    }

    @Test
    void inventoryEnforcesMaxCapacityInvariant() throws Exception {
        Inventory inventory = new Inventory();
        for (int i = 0; i < Inventory.MAX_CAPACITY; i++) {
            inventory.add(new HealingPotion());
        }
        assertTrue(inventory.isFull());
        assertThrows(EquipmentRestrictionException.class, () -> inventory.add(new HealingPotion()));
    }

    @Test
    void bothElfAndWizardCanCastPreparedSpells() throws Exception {
        DungeonBoard board = new DungeonBoard(5, 5, "Test", "Test", QuestObjective.CLEAR_ALL_MONSTERS);
        Elf elf = new Elf("Lyra");
        board.placeHero(elf, new Position(0, 0));
        elf.applyDirectDamage(4);

        assertTrue(elf.canCastSpells());
        FixedDiceRoller dice = new FixedDiceRoller().withD6(3);
        elf.castSpell(0, null, board, dice); // SimpleHeal: 3 + (4/2) = 5 -> capped at 6/6
        assertEquals(elf.getMaxHp(), elf.getCurrentHp());

        Wizard wizard = new Wizard("Alaric");
        assertTrue(wizard.canCastSpells());
        assertEquals(6, wizard.getActiveSpells().size());
    }

    @Test
    void barbarianWhirlwindCleaveHitsAllAdjacentEnemiesOncePerQuest() throws Exception {
        DungeonBoard board = new DungeonBoard(5, 5, "Test", "Test", QuestObjective.CLEAR_ALL_MONSTERS);
        Barbarian hero = new Barbarian("Thorg");
        board.placeHero(hero, new Position(2, 2));
        Goblin g1 = new Goblin(new Position(2, 3));
        Goblin g2 = new Goblin(new Position(1, 2));
        board.spawnMonster(g1);
        board.spawnMonster(g2);

        FixedDiceRoller dice = new FixedDiceRoller().defaultFace(CombatDieFace.SKULL);
        List<String> logs = hero.useClassAbility(board, dice);
        assertFalse(logs.isEmpty());
        assertFalse(g1.isAlive());
        assertFalse(g2.isAlive());
        assertFalse(hero.isClassAbilityReady());
        assertThrows(InvalidActionException.class, () -> hero.useClassAbility(board, dice));
    }

    @Test
    void dwarfStoneSkinBoostsDefenseAndRepairsArmor() throws Exception {
        DungeonBoard board = new DungeonBoard(5, 5, "Test", "Test", QuestObjective.CLEAR_ALL_MONSTERS);
        Dwarf dwarf = new Dwarf("Thorin");
        board.placeHero(dwarf, new Position(0, 0));
        dwarf.getEquippedArmor().orElseThrow().degrade(3);
        assertEquals(3, dwarf.getEquippedArmor().orElseThrow().getCurrentDurability());

        dwarf.useClassAbility(board, new FixedDiceRoller());
        assertEquals(5, dwarf.getEffectiveDefenseDice()); // 2 base + 1 LightArmor + 2 Stone Skin
        assertEquals(5, dwarf.getEquippedArmor().orElseThrow().getCurrentDurability());
        assertTrue(dwarf.autoDetectsAdjacentTraps());
        assertEquals(2, dwarf.getTrapDisarmRollThreshold());
        assertEquals(10, dwarf.getTrapSalvageGold());
    }

    @Test
    void elfElvenGraceAndStarlightVolleyWorkProperly() throws Exception {
        DungeonBoard board = new DungeonBoard(6, 6, "Test", "Test", QuestObjective.CLEAR_ALL_MONSTERS);
        Elf elf = new Elf("Tauriel");
        assertEquals(1, elf.getMovementBonus());
        board.placeHero(elf, new Position(0, 0));
        Goblin target = new Goblin(new Position(0, 4));
        board.spawnMonster(target);

        FixedDiceRoller dice = new FixedDiceRoller().defaultFace(CombatDieFace.SKULL);
        elf.useClassAbility(board, dice);
        assertFalse(target.isAlive());
        assertFalse(elf.isClassAbilityReady());
    }

    @Test
    void wizardArcaneMeditateRestoresSpellAndHeals() throws Exception {
        DungeonBoard board = new DungeonBoard(5, 5, "Test", "Test", QuestObjective.CLEAR_ALL_MONSTERS);
        Wizard wizard = new Wizard("Orin");
        board.placeHero(wizard, new Position(0, 0));
        wizard.applyDirectDamage(3);
        int spellsBefore = wizard.getActiveSpells().size();

        wizard.useClassAbility(board, new FixedDiceRoller());
        assertEquals(3, wizard.getCurrentHp());
        assertEquals(spellsBefore + 1, wizard.getActiveSpells().size());
        assertFalse(wizard.isClassAbilityReady());
    }
}
