package com.mrmodder.yetanothermodlibrary.client.light;

import com.mrmodder.yetanothermodlibrary.mixins.client.ViewAreaAccessor;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher.CompiledSection;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher.RenderSection;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3dc;
import org.joml.Vector3fc;

import java.util.List;

/**
 * Finds the chunk sections that a light can see. It starts at the light and only goes on where the light gets through. Veil's
 * own search leaves out most of what's more than 60 blocks away, and some of what's behind a corner. Sodium has a good one, so
 * with that only {@link #entrance} is used.
 */
public final class ShadowSections {
    private static final Direction[] DIRECTIONS = Direction.values();
    private static final int NEW = -1;
    private static final int OUT_OF_VIEW = -2;

    private static final LongArrayFIFOQueue QUEUE = new LongArrayFIFOQueue();
    // The sides that the light comes in through, one bit for each. The section with the light in it has none
    private static final Long2IntOpenHashMap ENTERED = new Long2IntOpenHashMap();

    static {
        ENTERED.defaultReturnValue(NEW);
    }

    private ShadowSections() {}

    public static void find(ViewArea area, Vec3 lens, Frustum view, List<RenderSection> found) {
        SectionPos start = SectionPos.of(lens);
        ENTERED.clear();
        ENTERED.put(start.asLong(), 0);
        QUEUE.enqueue(start.asLong());
        while (!QUEUE.isEmpty()) {
            long pos = QUEUE.dequeueLong();
            int entered = ENTERED.get(pos);
            RenderSection section = sectionAt(area, pos);
            if (section != null) {
                found.add(section);
            }
            for (Direction direction : DIRECTIONS) {
                if (!leadsAway(start, pos, direction) || !getsThrough(section, entered, direction)) {
                    continue;
                }
                long next = SectionPos.offset(pos, direction);
                int side = 1 << direction.getOpposite().ordinal();
                int known = ENTERED.get(next);
                if (known == NEW) {
                    boolean inView = isInView(next, lens, view);
                    ENTERED.put(next, inView ? side : OUT_OF_VIEW);
                    if (inView) {
                        QUEUE.enqueue(next);
                    }
                } else if (known != OUT_OF_VIEW) {
                    ENTERED.put(next, known | side);
                }
            }
        }
    }

    // Light goes straight, so it never turns back
    private static boolean leadsAway(SectionPos start, long pos, Direction direction) {
        int distance = switch (direction.getAxis()) {
            case X -> SectionPos.x(pos) - start.x();
            case Y -> SectionPos.y(pos) - start.y();
            case Z -> SectionPos.z(pos) - start.z();
        };
        return distance * direction.getAxisDirection().getStep() >= 0;
    }

    // Whether any of the light that came in can leave this way
    private static boolean getsThrough(@Nullable RenderSection section, int entered, Direction direction) {
        if (section == null || entered == 0) {
            return true;
        }
        CompiledSection compiled = section.getCompiled();
        if (compiled == CompiledSection.UNCOMPILED) {
            // It's built soon, unless it's at the edge of the loaded world. Those never are, and shouldn't be in the way
            return !section.hasAllNeighbors();
        }
        for (Direction side : DIRECTIONS) {
            if ((entered & 1 << side.ordinal()) != 0 && compiled.facesCanSeeEachother(side, direction)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isInView(long pos, Vec3 lens, Frustum view) {
        AABB box = new AABB(SectionPos.of(pos).origin()).expandTowards(15, 15, 15);
        return box.distanceToSqr(lens) < Mth.square(ShadowPass.reach()) && view.isVisible(box);
    }

    // Sodium can only start its search in a loaded chunk, but a light can be farther away, like on a ship. This is the first
    // place in the middle of the light where the chunks are loaded. Null if they already are where the light starts
    @Nullable
    static SectionPos entrance(Vector3dc lens, Vector3fc aim, float reach) {
        ChunkSource chunks = Minecraft.getInstance().level.getChunkSource();
        for (int distance = 0; distance < reach; distance += 8) {
            BlockPos pos = BlockPos.containing(lens.x() + aim.x() * distance, lens.y() + aim.y() * distance, lens.z() + aim.z() * distance);
            // A chunk only gets built when the ones around it are there too
            if (ChunkPos.rangeClosed(new ChunkPos(pos), 1).allMatch(chunk -> chunks.hasChunk(chunk.x, chunk.z))) {
                return distance == 0 ? null : SectionPos.of(pos);
            }
        }
        return null;
    }

    // The game keeps its sections in a grid around the player that repeats, so it can return one from the other side
    @Nullable
    private static RenderSection sectionAt(ViewArea area, long pos) {
        BlockPos origin = SectionPos.of(pos).origin();
        RenderSection section = ((ViewAreaAccessor) area).yetaml$getRenderSectionAt(origin);
        return section != null && section.getOrigin().equals(origin) ? section : null;
    }
}
