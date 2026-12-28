package dev.waywardrealms.entities.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public class GuardGameTests {
    @GameTest(maxTicks = 140, padding = 16)
    public void recruit(GameTestHelper h) { GuardScenarios.recruit(h); }
    @GameTest(maxTicks = 140, padding = 16)
    public void melee(GameTestHelper h) { GuardScenarios.melee(h); }
    @GameTest(maxTicks = 140, padding = 16)
    public void bow(GameTestHelper h) { GuardScenarios.bow(h); }
    @GameTest(maxTicks = 140, padding = 16)
    public void crossbow(GameTestHelper h) { GuardScenarios.crossbow(h); }
    @GameTest(maxTicks = 140, padding = 16)
    public void trident(GameTestHelper h) { GuardScenarios.trident(h); }
    @GameTest(maxTicks = 140, padding = 16)
    public void mounted(GameTestHelper h) { GuardScenarios.mounted(h); }
    @GameTest(maxTicks = 140, padding = 16)
    public void defense(GameTestHelper h) { GuardScenarios.defense(h); }
}
