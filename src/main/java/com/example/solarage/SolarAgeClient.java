package com.example.solarage;

import net.fabricmc.api.ClientModInitializer;

public class SolarAgeClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // this class is written by build.gradle, which looks up where the game keeps its screen registry
        ScreenRegistration.register();
    }
}
