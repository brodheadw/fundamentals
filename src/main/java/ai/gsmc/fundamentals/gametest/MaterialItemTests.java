package ai.gsmc.fundamentals.gametest;

import ai.gsmc.fundamentals.Fundamentals;
import ai.gsmc.fundamentals.material.Material;
import ai.gsmc.fundamentals.registry.MaterialItems;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

@GameTestHolder(Fundamentals.MOD_ID)
@PrefixGameTestTemplate(false)
public class MaterialItemTests {

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    @GameTest(template = "empty")
    public void everyItemHasItsModelAndName(GameTestHelper helper) throws Exception {
        JsonObject lang;
        try (Reader in = new InputStreamReader(Fundamentals.class.getResourceAsStream("/assets/fundamentals/lang/en_us.json"), StandardCharsets.UTF_8)) {
            lang = new Gson().fromJson(in, JsonObject.class);
        }
        helper.assertTrue(!MaterialItems.items().isEmpty(), "no material items were registered");
        for (Item item : BuiltInRegistries.ITEM) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            if (!id.getNamespace().equals(Fundamentals.MOD_ID)) {
                continue;
            }
            helper.assertTrue(Fundamentals.class.getResource("/assets/fundamentals/models/item/" + id.getPath() + ".json") != null, id + " has no model");
            helper.assertTrue(lang.has(item.getDescriptionId()), id + " has no name");
        }
        helper.succeed();
    }

    /** A blockstate keyed on a property the block lacks loads as the missing-model cube. */
    @GameTest(template = "empty")
    public void everyBlockstateNamesTheBlocksOwnProperties(GameTestHelper helper) throws Exception {
        for (Block block : BuiltInRegistries.BLOCK) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            if (!id.getNamespace().equals(Fundamentals.MOD_ID)) {
                continue;
            }
            var stream = Fundamentals.class.getResourceAsStream("/assets/fundamentals/blockstates/" + id.getPath() + ".json");
            if (stream == null) {
                continue;
            }
            JsonObject json;
            try (Reader in = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                json = new Gson().fromJson(in, JsonObject.class);
            }
            var properties = block.getStateDefinition().getProperties().stream().map(p -> p.getName()).toList();
            java.util.List<String> keys = new java.util.ArrayList<>();
            if (json.has("variants")) {
                for (String variant : json.getAsJsonObject("variants").keySet()) {
                    for (String pair : variant.split(",")) {
                        if (!pair.isEmpty()) keys.add(pair.split("=")[0]);
                    }
                }
            }
            if (json.has("multipart")) {
                for (var part : json.getAsJsonArray("multipart")) {
                    var when = part.getAsJsonObject().getAsJsonObject("when");
                    if (when != null) when.keySet().stream().filter(k -> !k.equals("OR") && !k.equals("AND")).forEach(keys::add);
                }
            }
            for (String key : keys) {
                helper.assertTrue(properties.contains(key), id + "'s blockstate names '" + key + "', which the block does not have " + properties);
            }
        }
        helper.succeed();
    }

    /** TFMG's plastic pipe asks for any plastic plate; ours are polyethylene and PVC. */
    @GameTest(template = "empty")
    public void plasticPipeTakesOurPlasticPlates(GameTestHelper helper) {
        TagKey<Item> plastic = TagKey.create(Registries.ITEM, ResourceLocation.parse("c:plates/plastic"));
        helper.assertTrue(new ItemStack(item("tfmg:plastic_sheet")).is(plastic) && new ItemStack(item("fundamentals:pvc_sheet")).is(plastic),
                "polyethylene and PVC sheet should both count as plastic plates");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public void everyMaterialTagHoldsSomething(GameTestHelper helper) {
        for (Material material : MaterialItems.materials()) {
            for (String tag : material.tags()) {
                helper.assertTrue(BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, ResourceLocation.parse(tag))).filter(named -> named.size() > 0).isPresent(),
                        material.id() + " should be found under #" + tag);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public void theAdvancementsLoad(GameTestHelper helper) {
        for (String name : new String[] {"root", "bloom", "mortar", "collection", "concentrate", "rare_earths", "magnet"}) {
            helper.assertTrue(helper.getLevel().getServer().getAdvancements().get(Fundamentals.id(name)) != null,
                    "advancement " + name + " did not load");
        }
        helper.succeed();
    }

}
