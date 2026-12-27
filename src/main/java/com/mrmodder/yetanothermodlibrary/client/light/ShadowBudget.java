package com.mrmodder.yetanothermodlibrary.client.light;

import com.mrmodder.yetanothermodlibrary.api.client.PerformanceMonitor;
import com.mrmodder.yetanothermodlibrary.api.client.PerformanceMonitor.Load;
import com.mrmodder.yetanothermodlibrary.api.client.PerformanceMonitor.Report;
import com.mrmodder.yetanothermodlibrary.config.ClientConfig;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// Decides which lights get a shadow map, going by what PerformanceMonitor measures. Every view of a map draws the world
// again, and that's work for the CPU as well as the GPU, so this looks at both
final class ShadowBudget {
    // This many views can always be drawn. With 1 the nearest spot or area light keeps its map no matter what, and with 6 a
    // point light would as well. 0 lets every map go
    private static final int FEWEST_VIEWS = 1;
    // A light only gets a map if the CPU and GPU would both still be done within this part of a frame
    private static final double COMFORTABLE = 0.8;
    // How many reports to wait after taking views away. There are two per second. Doubles while it keeps going wrong, so
    // that a light that's too expensive doesn't keep switching back and forth
    private static final int SHORTEST_WAIT = 10;
    private static final int LONGEST_WAIT = 120;
    // What a view costs depends on what's around it, so this forgets it when nothing got drawn for this many reports
    private static final int REMEMBERED = 20;

    private static final PerformanceMonitor MONITOR = new PerformanceMonitor(ShadowBudget::onReport);

    // How many views the lights can have together
    private static int allowed = FEWEST_VIEWS;
    private static int waiting;
    private static int nextWait = SHORTEST_WAIT;
    private static int notDrawnFor = REMEMBERED;

    // Since the last report
    private static int frames;
    private static int drawnInAll;

    // This frame
    private static final List<Integer> MISSING = new ArrayList<>(); // How many views each light without a map needs
    private static int lights;
    private static int used;
    private static int drawn;

    private ShadowBudget() {}

    static int allowed() { return allowed; }

    static void start() {
        MISSING.clear();
        lights = used = drawn = 0;
    }

    // Asks for all the views that a light needs. It can't have only some of them
    static boolean take(int views) {
        if (lights++ == 0) {
            MONITOR.begin(); // Frames without a light that wants a map don't get measured
        }
        if (used + views > allowed) {
            MISSING.add(views);
            return false;
        }
        used += views;
        return true;
    }

    // Whether to draw a view that nobody uses, just to find out what one costs
    static boolean wantsSample() { return notDrawnFor >= REMEMBERED; }

    // viewsDrawn can be less than what the lights asked for, because the ones that aren't on the screen get skipped
    static void end(int viewsDrawn) {
        if (lights > 0) {
            drawn = viewsDrawn;
            drawnInAll += viewsDrawn;
            frames++;
            MONITOR.end(viewsDrawn);
        }
    }

    // Shows what this is doing on the F3 screen
    static void onDebugText(CustomizeGuiOverlayEvent.DebugText event) {
        if (lights > 0) {
            event.getLeft().addAll(List.of(
                    "",
                    "Shadow maps: " + (lights - MISSING.size()) + " of " + lights + " lights, " + drawn + " views",
                    describe("CPU", MONITOR.report().cpu()),
                    describe("GPU", MONITOR.report().gpu())));
        }
    }

    private static String describe(String name, Load load) {
        return String.format(Locale.ROOT, "%s: %.1f ms per frame, %.2f ms per view",
                name, load.perFrame(), load.perItem());
    }

    private static void onReport(Report report) {
        // The report has averages in it, so this needs one as well. The last frame could be very different from the others if
        // the player is turning around
        double usuallyDrawn = (double) drawnInAll / frames;
        notDrawnFor = drawnInAll > 0 ? 0 : notDrawnFor + 1;
        drawnInAll = frames = 0;
        double available = 1000.0 / targetFps();
        double comfortable = available * COMFORTABLE;
        Load slower = report.slower();
        // Frames can also be long because they're waiting for VSync, and taking maps away wouldn't help with that
        if (report.frameTime() > available * 1.05 && slower.perFrame() > comfortable) {
            int tooMany = (int) Math.ceil((slower.perFrame() - comfortable) / slower.perItem());
            allowed = Math.max(FEWEST_VIEWS, used - tooMany);
            if (allowed < used) {
                waiting = nextWait;
                nextWait = Math.min(nextWait * 2, LONGEST_WAIT);
            }
        } else if (waiting > 0) {
            waiting--;
        } else {
            nextWait = Math.max(nextWait - 1, SHORTEST_WAIT);
            if (!wantsSample()) {
                giveMore(report, comfortable, usuallyDrawn);
            }
        }
    }

    // Makes room for the nearest lights that wouldn't be too much. The next ones could cost more than the ones so far, so
    // the views don't more than double at once, unless a single light needs that many
    private static void giveMore(Report report, double comfortable, double usuallyDrawn) {
        int more = 0;
        for (int views : MISSING) {
            double extra = used - usuallyDrawn + more + views; // As if all the views were on the screen
            if ((more == 0 || more + views <= used)
                    && report.cpu().withMore(extra) < comfortable && report.gpu().withMore(extra) < comfortable) {
                more += views;
            }
        }
        if (more > 0) {
            allowed = used + more;
        }
    }

    // There's no point in trying to be faster than the player's own limit
    private static int targetFps() {
        return Math.min(ClientConfig.SHADOW_MAPS_FPS.get(), Minecraft.getInstance().options.framerateLimit().get());
    }
}
