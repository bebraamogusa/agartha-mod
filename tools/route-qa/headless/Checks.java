package gardenchecks;

import com.agartha.worldgen.Garden;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod("gardenchecks")
public class Checks {
    public Checks(IEventBus bus) {
        var functions = DeferredRegister.create(Registries.TEST_FUNCTION, "gardenchecks");
        var test = functions.register("circuit", () -> helper -> {
            int[] breaks = {0,2,0,1,0,3,0,1};
            // Mask 1 clears the first two contacts and fails at the third.

            for (int i=0; i<8; i++) helper.assertTrue(Garden.firstBreak(i)==breaks[i], "contact " + i);
            helper.succeed();
        });
        var slope = functions.register("crystal_slope", () -> CrystalSlope::run);
        functions.register(bus);
        bus.addListener((RegisterGameTestsEvent event) -> {
            var id = Identifier.fromNamespaceAndPath("agartha","circuit");
            var env = event.registerEnvironment(id);
            event.registerTest(id, new FunctionGameTestInstance(test.getKey(),
                new TestData<>(env,Identifier.fromNamespaceAndPath("gardenchecks","empty"), 80, 0, true)));
            var slopeId = Identifier.fromNamespaceAndPath("agartha","crystal_slope");
            event.registerTest(slopeId, new FunctionGameTestInstance(slope.getKey(),
                new TestData<>(env,Identifier.fromNamespaceAndPath("gardenchecks","slope"), 100, 0, true)));
        });
    }
}

