/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.neoforged.api.distmarker.Dist
 *  net.neoforged.bus.api.SubscribeEvent
 *  net.neoforged.fml.common.EventBusSubscriber
 *  net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent$DebugText
 */
package com.starnav.client;

import java.util.List;
import java.util.regex.Pattern;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;

@EventBusSubscriber(modid="starnav", value={Dist.CLIENT})
public final class DebugScreenFilter {
    private static final Pattern[] BLOCKED = new Pattern[]{Pattern.compile("^XYZ:.*"), Pattern.compile("^Block:.*"), Pattern.compile("^Chunk:.*"), Pattern.compile("^Facing:.*"), Pattern.compile("^Chunk-relative:.*"), Pattern.compile("^Targeted Block:.*"), Pattern.compile("^Targeted Fluid:.*")};
    private static final String REPLACEMENT = "\u00a78[\u043d\u0430\u0432\u0438\u0433\u0430\u0446\u0438\u044f \u043f\u043e \u0437\u0432\u0451\u0437\u0434\u0430\u043c \u2014 \u043a\u043e\u043e\u0440\u0434\u0438\u043d\u0430\u0442\u044b \u0441\u043a\u0440\u044b\u0442\u044b]";

    private DebugScreenFilter() {
    }

    @SubscribeEvent
    public static void onDebugText(CustomizeGuiOverlayEvent.DebugText event) {
        DebugScreenFilter.filter(event.getLeft());
        DebugScreenFilter.filter(event.getRight());
    }

    private static void filter(List<String> lines) {
        boolean replacedOnce = false;
        block0: for (int i = 0; i < lines.size(); ++i) {
            String line = lines.get(i);
            for (Pattern p : BLOCKED) {
                if (!p.matcher(line).matches()) continue;
                if (!replacedOnce) {
                    lines.set(i, REPLACEMENT);
                    replacedOnce = true;
                    continue block0;
                }
                lines.remove(i);
                --i;
                continue block0;
            }
        }
    }
}

