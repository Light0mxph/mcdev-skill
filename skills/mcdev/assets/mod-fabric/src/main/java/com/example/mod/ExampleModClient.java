package com.example.mod;

import net.fabricmc.api.ClientModInitializer;

/**
 * Entrypoint SOLO-CLIENTE. Aquí va render, keybinds, HUD, screens.
 * Este código nunca carga en un servidor dedicado, así que es seguro tocar net.minecraft.client.*
 */
public final class ExampleModClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ExampleMod.LOGGER.info("ExampleMod inicializado (cliente)");
    }
}
