package br.unicamp.mc322.heroquest;

import static org.junit.jupiter.api.Assertions.*;

import br.unicamp.mc322.heroquest.board.CampaignFactory;
import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.board.QuestObjective;
import br.unicamp.mc322.heroquest.dice.CombatDieFace;
import br.unicamp.mc322.heroquest.dice.RandomDiceRoller;
import br.unicamp.mc322.heroquest.engine.ArmoryShop;
import br.unicamp.mc322.heroquest.entity.hero.Barbarian;
import br.unicamp.mc322.heroquest.entity.hero.Dwarf;
import br.unicamp.mc322.heroquest.entity.hero.Wizard;
import br.unicamp.mc322.heroquest.entity.monster.DreadSorcerer;
import br.unicamp.mc322.heroquest.entity.monster.Goblin;
import br.unicamp.mc322.heroquest.entity.monster.OrcWarrior;
import br.unicamp.mc322.heroquest.entity.monster.SkeletonMage;
import br.unicamp.mc322.heroquest.exception.EquipmentRestrictionException;
import br.unicamp.mc322.heroquest.exception.InsufficientGoldException;
import br.unicamp.mc322.heroquest.model.Position;
import java.util.List;
import org.junit.jupiter.api.Test;

class MonsterAiAndCampaignTest {

    @Test
    void unalertedMonsterDoesNotMoveOrAttack() {
        DungeonBoard board = new DungeonBoard(6, 6, "SleepTest", "Test", QuestObjective.CLEAR_ALL_MONSTERS);
        Barbarian hero = new Barbarian("Stealth");
        Goblin goblin = new Goblin(new Position(0, 2));
        board.spawnMonster(goblin);
        board.placeHero(hero, new Position(0, 0));
        goblin.setAlerted(false);

        List<String> logs = goblin.takeTurn(board, hero, new FixedDiceRoller());
        assertTrue(logs.isEmpty());
        assertEquals(new Position(0, 2), goblin.getPosition());
    }

    @Test
    void goblinPerformsHitAndRunRetreatAfterAttacking() {
        DungeonBoard board = new DungeonBoard(6, 6, "GoblinAI", "Test", QuestObjective.CLEAR_ALL_MONSTERS);
        Barbarian hero = new Barbarian("Tank");
        board.placeHero(hero, new Position(0, 0));
        Goblin goblin = new Goblin(new Position(0, 2));
        goblin.setAlerted(true);
        board.spawnMonster(goblin);

        FixedDiceRoller dice = new FixedDiceRoller().defaultFace(CombatDieFace.WHITE_SHIELD);
        List<String> logs = goblin.takeTurn(board, hero, dice);
        assertFalse(logs.isEmpty());
        assertTrue(logs.stream().anyMatch(l -> l.contains("darts back")));
        assertTrue(goblin.getPosition().manhattanDistanceTo(hero.getPosition()) >= 2);
    }

    @Test
    void skeletonMageCastsMagicMissileFromLineOfSight() {
        DungeonBoard board = new DungeonBoard(6, 6, "MageAI", "Test", QuestObjective.CLEAR_ALL_MONSTERS);
        Barbarian hero = new Barbarian("Target");
        board.placeHero(hero, new Position(0, 0));
        SkeletonMage mage = new SkeletonMage(new Position(0, 4));
        mage.setAlerted(true);
        board.spawnMonster(mage);

        assertEquals(2, mage.getActiveSpells().size());
        List<String> logs = mage.takeTurn(board, hero, new FixedDiceRoller());
        assertTrue(logs.stream().anyMatch(l -> l.contains("Magic Missile")));
        assertEquals(5, hero.getCurrentHp()); // 8 - 3 unerring arcane dmg
        assertEquals(1, mage.getActiveSpells().size());
    }

    @Test
    void orcWarriorGainsChargeBonusWhenClosingTwoOrMoreTiles() {
        DungeonBoard board = new DungeonBoard(6, 6, "OrcAI", "Test", QuestObjective.CLEAR_ALL_MONSTERS);
        Barbarian hero = new Barbarian("Defender");
        board.placeHero(hero, new Position(0, 0));
        OrcWarrior orc = new OrcWarrior(new Position(0, 4));
        orc.setAlerted(true);
        board.spawnMonster(orc);

        FixedDiceRoller dice = new FixedDiceRoller().defaultFace(CombatDieFace.WHITE_SHIELD);
        List<String> logs = orc.takeTurn(board, hero, dice);
        assertEquals(new Position(0, 1), orc.getPosition());
        assertTrue(logs.stream().anyMatch(l -> l.contains("CHARGE")));
    }

    @Test
    void dreadSorcererBossSummonsSkeletonOnceAndCastsSpells() {
        DungeonBoard board = new DungeonBoard(6, 6, "BossAI", "Test", QuestObjective.SLAY_BOSS_AND_ESCAPE);
        Barbarian hero = new Barbarian("Champion");
        board.placeHero(hero, new Position(0, 0));
        DreadSorcerer boss = new DreadSorcerer(new Position(0, 3));
        boss.setAlerted(true);
        board.spawnMonster(boss);

        assertEquals(1, board.getAliveMonsters().size());
        List<String> logs = boss.takeTurn(board, hero, new FixedDiceRoller().defaultFace(CombatDieFace.SKULL));
        assertTrue(boss.hasSummonedMinion());
        assertEquals(2, board.getAliveMonsters().size());
        assertTrue(logs.stream().anyMatch(l -> l.contains("SUMMONS")));
        assertTrue(logs.stream().anyMatch(l -> l.contains("Fireball")));
    }

    @Test
    void armoryShopHandlesPurchasesRestrictionsInsufficientGoldAndRepairs() throws Exception {
        ArmoryShop shop = new ArmoryShop();
        Dwarf dwarf = new Dwarf("Gimli");
        dwarf.addGold(150);

        // Purchase Battle Axe (120g)
        int axeIndex = findCatalogIndex(shop, "Battle Axe");
        String bought = shop.purchaseItem(dwarf, axeIndex);
        assertTrue(bought.contains("Battle Axe"));
        assertEquals(30, dwarf.getGold());
        assertEquals("Battle Axe", dwarf.getMainHand().orElseThrow().getName());

        // Insufficient gold for Royal Plate (150g)
        int plateIndex = findCatalogIndex(shop, "Royal Plate");
        assertThrows(InsufficientGoldException.class, () -> shop.purchaseItem(dwarf, plateIndex));

        // Repair damaged armor (15g)
        dwarf.getEquippedArmor().orElseThrow().degrade(4);
        String repaired = shop.repairEquippedArmor(dwarf);
        assertTrue(repaired.contains("full durability"));
        assertEquals(15, dwarf.getGold());
        assertEquals(6, dwarf.getEquippedArmor().orElseThrow().getCurrentDurability());

        // Wizard cannot buy Royal Plate even with 500g
        Wizard wizard = new Wizard("Gandalf");
        wizard.addGold(500);
        assertThrows(
                EquipmentRestrictionException.class, () -> shop.purchaseItem(wizard, plateIndex));
    }

    @Test
    void campaignFactoryProducesAllThreeQuestsAndClassicDungeon() {
        Barbarian hero = new Barbarian("Hero");
        DungeonBoard q1 = CampaignFactory.createQuest1TheTrial(hero);
        assertEquals(QuestObjective.CLEAR_AND_ESCAPE, q1.getObjective());
        assertTrue(q1.getAliveMonsters().size() >= 5);
        assertTrue(q1.findExitStairsPosition().isPresent());

        DungeonBoard q2 = CampaignFactory.createQuest2ForgottenCrypts(hero, new RandomDiceRoller(7L));
        assertEquals(7, q2.getAliveMonsters().size());
        assertTrue(q2.findExitStairsPosition().isPresent());

        DungeonBoard q3 = CampaignFactory.createQuest3ZargonsSanctum(hero);
        assertEquals(QuestObjective.SLAY_BOSS_AND_ESCAPE, q3.getObjective());
        assertTrue(q3.getAliveMonsters().stream().anyMatch(m -> m.isBoss()));
        assertFalse(q3.isExitUnlocked());

        DungeonBoard classic = CampaignFactory.createClassicDungeon(hero);
        assertEquals(QuestObjective.CLEAR_ALL_MONSTERS, classic.getObjective());
        assertEquals(8, classic.getAliveMonsters().size());
    }

    private int findCatalogIndex(ArmoryShop shop, String name) {
        var entries = shop.getCatalog();
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).label().equals(name)) {
                return i;
            }
        }
        fail("Catalog item not found: " + name);
        return -1;
    }
}
