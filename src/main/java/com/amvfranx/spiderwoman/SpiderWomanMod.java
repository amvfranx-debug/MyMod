package com.amvfranx.spiderwoman;

import com.amvfranx.spiderwoman.web.WebSwingHandler;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SpiderWomanMod implements ModInitializer {
    public static final String MOD_ID = "spider_woman";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        UseItemCallback.EVENT.register(WebSwingHandler::useItem);
        UseBlockCallback.EVENT.register(WebSwingHandler::useBlock);
        ServerTickEvents.END_SERVER_TICK.register(WebSwingHandler::tick);
        LOGGER.info("Initializing {}", MOD_ID);
    }
}
