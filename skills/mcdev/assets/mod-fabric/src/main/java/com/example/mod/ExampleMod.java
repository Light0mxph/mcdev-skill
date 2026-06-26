package com.example.mod;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Entrypoint COMÚN (ambos lados) del mod de ejemplo generado por mcdev.
 * NO referencies aquí clases de cliente (net.minecraft.client.*): crashea el server dedicado.
 * Lo de cliente va en ExampleModClient (ver reference/mods.md).
 */
public final class ExampleMod implements ModInitializer {

    public static final String MODID = "examplemod";
    public static final Logger LOGGER = LoggerFactory.getLogger(MODID);

    @Override
    public void onInitialize() {
        LOGGER.info("ExampleMod inicializado (común)");

        // Registro de contenido (patrón en reference/mods.md). La API de Item.Settings es
        // sensible a la versión (1.21.2+ pide registry key); confirma en fabricmc.net/develop:
        //
        // public static final Item RUBY = Registry.register(
        //     Registries.ITEM, Identifier.of(MODID, "ruby"), new Item(new Item.Settings()));
    }
}
