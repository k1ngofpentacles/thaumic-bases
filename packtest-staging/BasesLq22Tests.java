package dev.movingcastle.packtest;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Lane queue lq-22 (user card 2026-12-01, "Revolver = silver rule"): the silver revolver upgrade hurts whatever silver weapons hurt. The targets tag lists The
 * Silver Age's {@code #thesilverage:sensitive_to_silver} as an optional entry; with The Silver Age loaded, every entity type in that tag is a silver target.
 * Batch {@code bases_lq22_}. Moves into tools/pack-test with the 0.16.x merge, like BasesU4Tests.
 */
@GameTestHolder(PackTest.MODID)
@PrefixGameTestTemplate(false)
public final class BasesLq22Tests {
    private static final TagKey<EntityType<?>> TARGETS = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thaumicbases", "revolver_silver_targets"));
    private static final TagKey<EntityType<?>> SILVER = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thesilverage", "sensitive_to_silver"));

    private BasesLq22Tests() {
    }

    @GameTest(batch = "bases_lq22_", template = "empty")
    public static void bases_lq22_silver_rule(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        // the data file names the tag as optional (holds with or without The Silver Age)
        ResourceLocation file = ResourceLocation.fromNamespaceAndPath("thaumicbases", "tags/entity_type/revolver_silver_targets.json");
        try (Reader reader = helper.getLevel().getServer().getResourceManager().getResourceOrThrow(file).openAsReader()) {
            StringBuilder text = new StringBuilder();
            char[] buf = new char[512];
            for (int n; (n = reader.read(buf)) > 0; ) {
                text.append(buf, 0, n);
            }
            String json = text.toString().replaceAll("\\s", "");
            if (!json.contains("{\"id\":\"#thesilverage:sensitive_to_silver\",\"required\":false}")) {
                problems.add("the targets tag does not list #thesilverage:sensitive_to_silver as optional: " + json);
            }
        } catch (IOException e) {
            problems.add("cannot read " + file + ": " + e);
        }
        // undead stay targets
        if (!EntityType.ZOMBIE.is(TARGETS)) {
            problems.add("a zombie is not a silver target");
        }
        // with The Silver Age: whatever silver weapons hurt is a target
        if (ModList.get().isLoaded("thesilverage")) {
            int checked = 0;
            for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
                if (type.is(SILVER)) {
                    checked++;
                    if (!type.is(TARGETS)) {
                        problems.add(BuiltInRegistries.ENTITY_TYPE.getKey(type) + " is sensitive to silver but not a revolver silver target");
                    }
                }
            }
            if (checked == 0) {
                problems.add("The Silver Age is loaded but its sensitive_to_silver tag is empty");
            }
        }
        TestSupport.done(helper, problems);
    }
}
