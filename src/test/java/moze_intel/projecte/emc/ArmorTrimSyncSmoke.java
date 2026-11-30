package moze_intel.projecte.emc;

import com.mojang.serialization.Lifecycle;
import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import moze_intel.projecte.api.ItemInfo;
import moze_intel.projecte.emc.components.processor.ArmorTrimProcessor;
import moze_intel.projecte.network.packets.to_client.SyncEmcPKT;
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SmithingTrimRecipe;
import net.minecraft.world.item.equipment.trim.TrimPattern;

/** Recipe relationships and packet data only; does not bind components to built-in item holders. */
public final class ArmorTrimSyncSmoke {

    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        RegistryAccess registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var values = new Object2LongOpenHashMap<ItemInfo>();
        values.put(ItemInfo.fromItem(Items.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE), 100);
        values.put(ItemInfo.fromItem(Items.DUNE_ARMOR_TRIM_SMITHING_TEMPLATE), 60);
        EMCMappingHandler.updateEmcValues(values);

        // This registry is local to the fixture and never installed into the built-in registries.
        var patterns = new MappedRegistry<TrimPattern>(Registries.TRIM_PATTERN, Lifecycle.stable());
        Identifier patternId = Identifier.fromNamespaceAndPath("test", "pattern");
        var pattern = patterns.register(ResourceKey.create(Registries.TRIM_PATTERN, patternId),
                new TrimPattern(patternId, Component.literal("Test pattern"), false), RegistrationInfo.BUILT_IN);
        patterns.freeze();
        SmithingTrimRecipe recipe = new SmithingTrimRecipe(new Recipe.CommonInfo(true),
                Ingredient.of(Items.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE, Items.DUNE_ARMOR_TRIM_SMITHING_TEMPLATE),
                Ingredient.of(Items.IRON_CHESTPLATE), Ingredient.of(Items.DIAMOND), pattern);
        var holder = new RecipeHolder<SmithingTrimRecipe>(ResourceKey.create(Registries.RECIPE,
                Identifier.fromNamespaceAndPath("test", "trim")), recipe);
        ArmorTrimProcessor.refreshTemplateCosts(new FixtureRecipes(registries, List.of(holder)));
        require(ArmorTrimProcessor.getTemplateCosts().equals(Map.of(patternId, 60L)), "minimum template cost was not derived from the recipe");

        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
        try {
            SyncEmcPKT.STREAM_CODEC.encode(buffer, EMCMappingHandler.createPacketData());
            SyncEmcPKT decoded = SyncEmcPKT.STREAM_CODEC.decode(buffer);
            require(decoded.trimTemplateCosts().equals(Map.of(patternId, 60L)), "template costs did not survive EMC packet round trip");
            require(decoded.data().getLong(ItemInfo.fromItem(Items.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE)) == 100, "base EMC table changed in transit");
            require(buffer.readableBytes() == 0, "packet decoder left unread bytes");
        } finally {
            buffer.release();
        }

        values.removeLong(ItemInfo.fromItem(Items.DUNE_ARMOR_TRIM_SMITHING_TEMPLATE));
        EMCMappingHandler.updateEmcValues(values);
        ArmorTrimProcessor.refreshTemplateCosts(new FixtureRecipes(registries, List.of(holder)));
        require(ArmorTrimProcessor.getTemplateCosts().get(patternId) == 0, "an unpriced template alternative must not inflate the result");
        ArmorTrimProcessor.refreshTemplateCosts(new FixtureRecipes(registries, List.of()));
        require(ArmorTrimProcessor.getTemplateCosts().isEmpty(), "reload retained a removed pattern");
        ArmorTrimProcessor.setTemplateCosts(Map.of(patternId, 60L));
        EMCMappingHandler.clearEmcMap();
        require(ArmorTrimProcessor.getTemplateCosts().isEmpty(), "EMC reset retained template costs");
        System.out.println("PASS: trim recipe template costs, minimum/unknown alternatives, EMC packet round trip, reload/reset cleanup");
    }

    private static final class FixtureRecipes extends RecipeManager {
        private final Collection<RecipeHolder<?>> recipes;

        private FixtureRecipes(HolderLookup.Provider registries, Collection<RecipeHolder<?>> recipes) {
            super(registries);
            this.recipes = recipes;
        }

        @Override
        public Collection<RecipeHolder<?>> getRecipes() {
            return recipes;
        }
    }
}
