package com.mrmodder.yetanothermodlibrary.api.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mrmodder.yetanothermodlibrary.Yetanothermodlibrary;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.Util;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import static org.lwjgl.opengl.GL33C.*;

/**
 * Measures how busy the CPU and the GPU are, and how much of that goes into something your mod draws.
 * Make one monitor for each thing you want to measure, and put {@link #begin} and {@link #end} around it.
 * Frames where you don't use a monitor don't count for it.
 */
@EventBusSubscriber(modid = Yetanothermodlibrary.MOD_ID, value = Dist.CLIENT)
public final class PerformanceMonitor {
    private static final long REPORT_EVERY = 500_000_000L; // Nanoseconds
    // The GPU is a few frames behind the CPU, and asking for its times too early would make the game wait for it
    private static final int GPU_FRAMES = 5;

    // Mods get loaded at the same time, so it has to be safe to add to this from any thread
    private static final List<PerformanceMonitor> MONITORS = new CopyOnWriteArrayList<>();
    @Nullable private static Boolean canTimeGpu;

    // The current frame, times in nanoseconds
    private static boolean drawing;
    private static long frameStart;
    private static long lastFrameEnd;
    private static long tickStart;
    private static long inTicks;

    private final Consumer<Report> onReport;
    private Report report = new Report(0, new Load(0, 0), new Load(0, 0));

    // What this monitor measured in the current frame
    private boolean used;
    private boolean measuring;
    private long measuringSince;
    private long measured;
    private int count;

    // Everything since the last report
    private final List<Frame> cpu = new ArrayList<>();
    private final List<Frame> gpu = new ArrayList<>();
    private long elapsed;
    private long longestFrame;

    private final GpuFrame[] gpuFrames = new GpuFrame[GPU_FRAMES];
    private int nextGpuFrame;
    @Nullable private GpuFrame gpuFrame;

    /** @param onReport gets called twice a second while the monitor is being used, at the end of a frame. */
    public PerformanceMonitor(Consumer<Report> onReport) {
        this.onReport = onReport;
        MONITORS.add(this);
    }

    /** Starts measuring. Only works while a frame is being drawn, but you can do it more than once per frame. */
    public void begin() {
        RenderSystem.assertOnRenderThread();
        if (drawing && !this.measuring) {
            this.used = this.measuring = true;
            this.stamp();
            this.measuringSince = Util.getNanos();
        }
    }

    /** @param drawn how many things you drew since {@link #begin}. The report tells you what one of them costs. */
    public void end(int drawn) {
        if (this.measuring) {
            this.measuring = false;
            this.measured += Util.getNanos() - this.measuringSince;
            this.count += drawn;
            this.stamp();
        }
    }

    /** The last report. It's all zeros until there is one. */
    public Report report() {
        return this.report;
    }

    /**
     * Averages over the last half second, in milliseconds.
     *
     * @param frameTime from one frame to the next, so this includes waiting for VSync or an FPS limit
     * @param gpu       includes the gaps where the GPU waits for the CPU. If both are high, it's usually the CPU that's
     *                  slow. All zeros if this computer can't measure it
     */
    public record Report(double frameTime, Load cpu, Load gpu) {
        /** The one that needs the most time. If the game is slow, this is what holds it back. */
        public Load slower() {
            return this.cpu.perFrame > this.gpu.perFrame ? this.cpu : this.gpu;
        }
    }

    /**
     * @param perFrame all the work for a frame, including everything that isn't yours
     * @param perItem  what one of the things you drew costs
     */
    public record Load(double perFrame, double perItem) {
        /** How long a frame would take if you drew this many more, or fewer if it's negative. */
        public double withMore(double items) {
            return this.perFrame + this.perItem * items;
        }
    }

    // First and last, so that the work of other mods gets counted as well
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    private static void onFrameStart(RenderFrameEvent.Pre event) {
        drawing = true;
        frameStart = Util.getNanos();
        for (PerformanceMonitor monitor : MONITORS) {
            monitor.gpuFrame = monitor.nextGpuFrame();
            monitor.stamp();
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    private static void onFrameEnd(RenderFrameEvent.Post event) {
        long now = Util.getNanos();
        drawing = false;
        for (PerformanceMonitor monitor : MONITORS) {
            monitor.finishFrame(now);
        }
        inTicks = 0;
        lastFrameEnd = now;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    private static void onTickStart(ClientTickEvent.Pre event) {
        tickStart = Util.getNanos();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    private static void onTickEnd(ClientTickEvent.Post event) {
        inTicks += Util.getNanos() - tickStart;
    }

    private void finishFrame(long now) {
        if (this.used) {
            this.end(0); // In case someone forgot
            this.stamp();
            if (this.gpuFrame != null) {
                this.gpuFrame.count = this.count;
                this.gpuFrame.waiting = true;
            }
            this.cpu.add(new Frame(now - frameStart + inTicks, this.measured, this.count));
            this.elapsed += now - lastFrameEnd;
            this.longestFrame = Math.max(this.longestFrame, now - lastFrameEnd);
            if (this.elapsed - this.longestFrame >= REPORT_EVERY) {
                this.makeReport();
            }
        }
        this.used = false;
        this.measured = 0;
        this.count = 0;
    }

    private void makeReport() {
        double frameTime = (this.elapsed - this.longestFrame) / 1_000_000.0 / (this.cpu.size() - 1);
        this.report = new Report(frameTime, average(this.cpu, this.report.cpu), average(this.gpu, this.report.gpu));
        this.elapsed = this.longestFrame = 0;
        this.onReport.accept(this.report);
    }

    // Works out the averages and starts over. The longest frame gets left out, so that one freeze doesn't count.
    // Without anything new it keeps the old averages
    private static Load average(List<Frame> frames, Load old) {
        if (frames.size() < 2) {
            return old;
        }
        frames.remove(Collections.max(frames, Comparator.comparingLong(Frame::time)));
        long time = 0;
        long measured = 0;
        int count = 0;
        for (Frame frame : frames) {
            time += frame.time;
            measured += frame.measured;
            count += frame.count;
        }
        Load load = new Load(time / 1_000_000.0 / frames.size(),
                count > 0 ? measured / 1_000_000.0 / count : old.perItem);
        frames.clear();
        return load;
    }

    // Writes down when the GPU gets to this point
    private void stamp() {
        if (this.gpuFrame != null) {
            this.gpuFrame.stamp();
        }
    }

    // Finds a GpuFrame that can be used for this frame, after reading the times it still has from an older one
    @Nullable
    private GpuFrame nextGpuFrame() {
        if (canTimeGpu == null) {
            // Some computers do have these timers, but with 0 bits
            canTimeGpu = (GL.getCapabilities().OpenGL33 || GL.getCapabilities().GL_ARB_timer_query)
                    && glGetQueryi(GL_TIMESTAMP, GL_QUERY_COUNTER_BITS) > 0;
        }
        if (!canTimeGpu) {
            return null;
        }
        if (this.gpuFrames[this.nextGpuFrame] == null) {
            this.gpuFrames[this.nextGpuFrame] = new GpuFrame();
        }
        GpuFrame frame = this.gpuFrames[this.nextGpuFrame];
        if (frame.waiting) {
            if (!frame.isDone()) {
                return null; // The GPU is very far behind. It gets another try next frame
            }
            Frame times = frame.read();
            if (times.time >= 0) { // Some GPU clocks start over from 0 now and then
                this.gpu.add(times);
            }
        }
        frame.reset();
        this.nextGpuFrame = (this.nextGpuFrame + 1) % GPU_FRAMES;
        return frame;
    }

    // Times in nanoseconds. measured is the part between begin and end
    private record Frame(long time, long measured, int count) {}

    // The GPU's side of a frame. It gets a stamp when the frame starts, at every begin and end, and when the frame ends
    private static final class GpuFrame {
        private final IntArrayList stamps = new IntArrayList();
        private int used;
        int count;
        boolean waiting;

        // Not GL_TIME_ELAPSED, because only one of those can run at a time and the F3 screen has one already
        void stamp() {
            if (this.used == this.stamps.size()) {
                this.stamps.add(glGenQueries());
            }
            glQueryCounter(this.stamps.getInt(this.used++), GL_TIMESTAMP);
        }

        // The last stamp is also the last one to come in
        boolean isDone() {
            return glGetQueryObjecti(this.stamps.getInt(this.used - 1), GL_QUERY_RESULT_AVAILABLE) != GL_FALSE;
        }

        Frame read() {
            long measured = 0;
            for (int begin = 1; begin < this.used - 1; begin += 2) {
                measured += this.time(begin + 1) - this.time(begin);
            }
            return new Frame(this.time(this.used - 1) - this.time(0), measured, this.count);
        }

        private long time(int stamp) {
            return glGetQueryObjecti64(this.stamps.getInt(stamp), GL_QUERY_RESULT);
        }

        void reset() {
            this.used = 0;
            this.waiting = false;
        }
    }
}
