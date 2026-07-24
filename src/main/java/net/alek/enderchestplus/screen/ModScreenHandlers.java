package net.alek.enderchestplus.screen;

import net.minecraft.inventory.SimpleInventory;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.resource.featuretoggle.FeatureSet;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.util.Identifier;

public class ModScreenHandlers {

    public static final ScreenHandlerType<SoundedEnderChestScreenHandler> ENDER_CHEST_SCREEN_HANDLER =
            Registry.register(
                    Registries.SCREEN_HANDLER,
                    Identifier.of("enderchest-plus", "ender_chest"),
                    new ScreenHandlerType<>(
                            // Client-side dummy factory: real contents arrive via slot-sync packets after opening.
                            (syncId, playerInventory) ->
                                    new SoundedEnderChestScreenHandler(syncId, playerInventory, new SimpleInventory(27)),
                            FeatureSet.empty()
                    )
            );

    // Call this once from the common mod initializer to guarantee the class (and its static registration) loads.
    public static void register() {
    }
}