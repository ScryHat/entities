package dev.waywardrealms.entities.test;

import java.util.Map;
import java.nio.file.Path;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.StructureUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(NeoForgeGuardTests.ID)
public final class NeoForgeGuardTests {
    public static final String ID = "wayward_realms_entities_tests";
    private static final Map<String, Consumer<GameTestHelper>> SCENARIOS = Map.ofEntries(
            Map.entry("recruit", GuardScenarios::recruit),
            Map.entry("melee", GuardScenarios::melee),
            Map.entry("bow", GuardScenarios::bow),
            Map.entry("crossbow", GuardScenarios::crossbow),
            Map.entry("trident", GuardScenarios::trident),
            Map.entry("mounted", GuardScenarios::mounted),
            Map.entry("defense", GuardScenarios::defense));

    public NeoForgeGuardTests(IEventBus bus) {
        StructureUtils.testStructuresSourceDir = Path.of(System.getProperty("wayward.testStructureRoot"));
        DeferredRegister<Consumer<GameTestHelper>> functions = DeferredRegister.create(Registries.TEST_FUNCTION, ID);
        SCENARIOS.forEach((name, scenario) -> functions.register(name, () -> scenario));
        functions.register(bus);
        bus.addListener(NeoForgeGuardTests::registerInstances);
    }

    private static void registerInstances(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Identifier.fromNamespaceAndPath(ID, "default"));
        SCENARIOS.forEach((name, scenario) -> {
            Identifier id = Identifier.fromNamespaceAndPath(ID, name);
            var data = new TestData<>(environment, Identifier.fromNamespaceAndPath(ID, "empty"),
                    140, 0, true, Rotation.NONE, false, 1, 1, false, 16);
            event.registerTest(id, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id), data));
        });
    }
}
