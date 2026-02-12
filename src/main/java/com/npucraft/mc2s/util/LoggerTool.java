package com.npucraft.mc2s.util;

import com.npucraft.mc2s.MC2S;

public final class LoggerTool {
    private static java.util.logging.Logger logger = MC2S.instance.getLogger();

    public static void roomLog(String name, String message) {
        logger.info(String.format("§c[MC2S] Room %s: %s", name,message));
    }
}
