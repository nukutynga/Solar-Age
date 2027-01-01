package com.example.solarage;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screens.MenuScreens;

public class SolarAgeClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        MenuScreens.register(SolarAge.CRUSHER_MENU, SolarScreen::new);
        MenuScreens.register(SolarAge.FURNACE_MENU, SolarScreen::new);
        MenuScreens.register(SolarAge.CONVERTER_MENU, SolarScreen::new);
        MenuScreens.register(SolarAge.ACCUMULATOR_MENU, SolarScreen::new);
    }
}
