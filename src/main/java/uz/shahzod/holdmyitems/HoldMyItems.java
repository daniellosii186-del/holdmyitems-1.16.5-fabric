package uz.shahzod.holdmyitems;

import net.fabricmc.api.ClientModInitializer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class HoldMyItems implements ClientModInitializer {
    public static final String MOD_ID = "holdmyitems";
    private static final Logger LOGGER = LogManager.getLogger();

    @Override
    public void onInitializeClient() {
        LOGGER.info("Hold My Items 1.16.5 Fabric yuklandi");
    }
}
