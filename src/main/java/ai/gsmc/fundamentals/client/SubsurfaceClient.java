package ai.gsmc.fundamentals.client;

import ai.gsmc.fundamentals.survey.Ground;
import ai.gsmc.fundamentals.survey.HolotableBlockEntity;
import ai.gsmc.fundamentals.survey.MuonTelescopeBlockEntity;
import ai.gsmc.fundamentals.survey.SeismographBlockEntity;
import ai.gsmc.fundamentals.survey.Survey;
import ai.gsmc.fundamentals.survey.SurveyRecord;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

import java.util.Arrays;

/** The muon telescope's picture, the seismograph's wiggle traces, and the holotable's hologram. */
public final class SubsurfaceClient {

    private SubsurfaceClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class, event -> {
            event.registerBlockEntityRenderer(Survey.muonTelescopeEntity(), context -> new Picture());
            event.registerBlockEntityRenderer(Survey.seismographEntity(), context -> new Wiggles());
            event.registerBlockEntityRenderer(Survey.holotableEntity(), context -> new Hologram());
        });
    }

    static void quad(VertexConsumer quads, PoseStack.Pose pose, float x0, float y0, float x1, float y1, float z, int colour) {
        quads.addVertex(pose, x0, y0, z).setColor(colour);
        quads.addVertex(pose, x1, y0, z).setColor(colour);
        quads.addVertex(pose, x1, y1, z).setColor(colour);
        quads.addVertex(pose, x0, y1, z).setColor(colour);
    }

    static int argb(int a, int r, int g, int b) {
        return (Math.clamp(a, 0, 255) << 24) | (Math.clamp(r, 0, 255) << 16) | (Math.clamp(g, 0, 255) << 8) | Math.clamp(b, 0, 255);
    }

    /**
     * The telescope's picture on its display, a pixel to each direction it counts: grey where as many came through as rock lets,
     * toward cyan-white where more did (less mass, a void), toward orange where fewer did (more mass, ore); black where nothing
     * can come from, and sky blue through open sky. Looking up, it lies on the top as a map of what is overhead; looking into a wall,
     * on the back, as the wall would look to someone behind it.
     */
    static final class Picture implements BlockEntityRenderer<MuonTelescopeBlockEntity> {
        /** The display's glass in model pixels, its edge in from the frame, and its plane just above the display's face. */
        private static final float EDGE = 2.5F, SPAN = 11, FACE = 14.02F;

        @Override
        public void render(MuonTelescopeBlockEntity telescope, float partialTick, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
            ms.pushPose();
            Direction facing = telescope.facing();
            if (facing.getAxis().isVertical()) {
                // flat on top: +x east, +y south across it, read from above
                ms.translate(0, FACE / 16, 0);
                ms.mulPose(Axis.XP.rotationDegrees(90));
            } else {
                // on the back, facing whoever stands behind it looking the way it looks
                InstrumentClient.faceFront(ms, facing.getOpposite());
                ms.translate(-0.5, 0.5, FACE / 16 - 0.5);
                ms.scale(1, -1, 1);
            }
            ms.scale(1 / 16F, 1 / 16F, 1 / 16F);
            VertexConsumer quads = buffer.getBuffer(RenderType.debugQuads());
            PoseStack.Pose pose = ms.last();
            int n = MuonTelescopeBlockEntity.PIXELS;
            float px = SPAN / n;
            boolean exposed = telescope.seconds() > 0;
            for (int j = 0; j < n; j++) {
                for (int i = 0; i < n; i++) {
                    int colour = exposed ? colour(telescope, i, j) : 0xFF0A0E10;
                    float x = EDGE + i * px, y = EDGE + j * px;
                    quad(quads, pose, x, y, x + px, y + px, 0, colour);
                }
            }
            ms.popPose();
        }

        static int colour(MuonTelescopeBlockEntity telescope, int i, int j) {
            if (telescope.open(i, j)) return 0xFF6C9CC8;
            double t = telescope.transmission(i, j);
            if (Double.isNaN(t)) return 0xFF0A0A12;
            double d = Math.clamp((t - 1) * 2, -1, 1);
            int grey = 104;
            if (d >= 0) return argb(255, (int) (grey + (190 - grey) * d), (int) (grey + (250 - grey) * d), (int) (grey + (255 - grey) * d));
            return argb(255, (int) (grey + (255 - grey) * -d), (int) (grey + (140 - grey) * -d), (int) (grey + (40 - grey) * -d));
        }
    }

    /**
     * The seismograph's screen, a processed section as a wiggle-trace display: a trace a channel across it from the first geophone
     * to the last, time and so depth running down, each trace's positive lobes filled black, so that strong reflectors stand out as
     * bands and a bright spot as a black bar.
     */
    static final class Wiggles implements BlockEntityRenderer<SeismographBlockEntity> {
        /** The screen on the lid, in model pixels seen face on, and its plane just in front of the lid. */
        private static final float LEFT = 2.5F, RIGHT = 13.5F, BOTTOM = 7.5F, TOP = 13.5F, Z = -1.98F / 16;
        private static final int INK = 0xFF101418, LINE = 0xFF4A5058;

        @Override
        public void render(SeismographBlockEntity recorder, float partialTick, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
            byte[][] traces = recorder.traces();
            if (traces.length == 0) return;
            ms.pushPose();
            InstrumentClient.faceFront(ms, recorder.facing());
            ms.translate(-0.5, -0.5, Z);
            ms.scale(1 / 16F, 1 / 16F, 1 / 16F);
            VertexConsumer quads = buffer.getBuffer(RenderType.debugQuads());
            PoseStack.Pose pose = ms.last();
            int channels = traces.length;
            float spacing = (RIGHT - LEFT) / channels;
            for (int c = 0; c < channels; c++) {
                float base = LEFT + (c + 0.5F) * spacing;
                byte[] trace = traces[c];
                int n = trace.length;
                float dy = (TOP - BOTTOM) / n;
                quad(quads, pose, base - 0.02F, BOTTOM, base + 0.02F, TOP, 0, LINE);
                for (int s = 0; s < n; s++) {
                    float amp = trace[s] / 127F * spacing * 1.4F, y = TOP - (s + 1) * dy;
                    if (amp > 0) quad(quads, pose, base, y, base + amp, y + dy, 0.004F, INK);
                    else quad(quads, pose, base + amp, y + dy * 0.4F, base, y + dy * 0.6F, 0.004F, INK);
                }
            }
            ms.popPose();
        }
    }

    /**
     * The hologram: a translucent block of light over the table, each cell of the record a voxel, drawn only where a cell meets
     * one of another kind, so the rock is a faint shell and what lies in it shows through; ore in gold, orange or red by how dense,
     * water blue, lava orange, oil dark amber, anything built green, a void's walls pale cyan. Fainter where the survey was less
     * sure. The mesh is built once for each record and cut and drawn from that; it turns smoothly to the table's setting.
     */
    static final class Hologram implements BlockEntityRenderer<HolotableBlockEntity> {
        static final int MAX_FACES = 40000;
        /** The table top, and how high above it the hologram floats. */
        static final float TOP = 12 / 16F, LIFT = 0.2F;
        private static final int[][] SIDES = {{0, 1, 0}, {0, -1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}};
        private static final float[] SHADE = {1.0F, 0.6F, 0.75F, 0.75F, 0.88F, 0.88F};

        @Override
        public boolean shouldRenderOffScreen(HolotableBlockEntity tile) {
            return true;
        }

        @Override
        public AABB getRenderBoundingBox(HolotableBlockEntity tile) {
            return new AABB(tile.getBlockPos()).inflate(HolotableBlockEntity.MAX, 2 * HolotableBlockEntity.MAX, HolotableBlockEntity.MAX);
        }

        @Override
        public void render(HolotableBlockEntity tile, float partialTick, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
            SurveyRecord record = tile.record();
            if (record == null || tile.getLevel() == null) return;
            HolotableBlockEntity.Footprint table = HolotableBlockEntity.footprint(tile.getLevel(), tile.getBlockPos());
            if (table == null) return;
            int key = 31 * record.hashCode() + tile.cut();
            if (tile.mesh == null || tile.meshKey != key) {
                tile.mesh = mesh(record, tile.cut());
                tile.meshKey = key;
            }
            float target = tile.turn() * 45;
            if (Float.isNaN(tile.shownTurn)) tile.shownTurn = target;
            float gap = ((target - tile.shownTurn) % 360 + 540) % 360 - 180;
            // eases toward its turn at ninety degrees a second, whatever the frame rate
            float step = 4.5F * net.minecraft.client.Minecraft.getInstance().getTimer().getRealtimeDeltaTicks();
            tile.shownTurn += Math.signum(gap) * Math.min(Math.abs(gap), step);
            double scale = HolotableBlockEntity.scale(record, table.w(), table.d());
            float sx = record.sizeX() * record.cell(), sz = record.sizeZ() * record.cell();
            ms.pushPose();
            ms.translate(table.corner().getX() - tile.getBlockPos().getX() + table.w() / 2F, TOP + LIFT,
                    table.corner().getZ() - tile.getBlockPos().getZ() + table.d() / 2F);
            ms.mulPose(Axis.YP.rotationDegrees(tile.shownTurn));
            ms.scale((float) scale, (float) scale, (float) scale);
            ms.translate(-sx / 2, 0, -sz / 2);
            VertexConsumer quads = buffer.getBuffer(RenderType.debugQuads());
            PoseStack.Pose pose = ms.last();
            Mesh mesh = (Mesh) tile.mesh;
            for (int v = 0; v < mesh.colours.length; v++) {
                quads.addVertex(pose, mesh.xyz[3 * v], mesh.xyz[3 * v + 1], mesh.xyz[3 * v + 2]).setColor(mesh.colours[v]);
            }
            frame(quads, pose, sx, record.sizeY() * record.cell(), sz, (float) (0.03 / scale));
            ms.popPose();
        }

        /** The volume's edges, thin lines of cyan light. */
        static void frame(VertexConsumer quads, PoseStack.Pose pose, float x, float y, float z, float w) {
            int c = 0x7060E0FF;
            float[][] edges = {{0, 0, 0, x, 0, 0}, {0, y, 0, x, y, 0}, {0, 0, z, x, 0, z}, {0, y, z, x, y, z},
                    {0, 0, 0, 0, y, 0}, {x, 0, 0, x, y, 0}, {0, 0, z, 0, y, z}, {x, 0, z, x, y, z},
                    {0, 0, 0, 0, 0, z}, {x, 0, 0, x, 0, z}, {0, y, 0, 0, y, z}, {x, y, 0, x, y, z}};
            for (float[] e : edges) {
                float x0 = Math.min(e[0], e[3]) - w, y0 = Math.min(e[1], e[4]) - w, z0 = Math.min(e[2], e[5]) - w;
                float x1 = Math.max(e[0], e[3]) + w, y1 = Math.max(e[1], e[4]) + w, z1 = Math.max(e[2], e[5]) + w;
                box(quads, pose, x0, y0, z0, x1, y1, z1, c);
            }
        }

        static void box(VertexConsumer q, PoseStack.Pose p, float x0, float y0, float z0, float x1, float y1, float z1, int c) {
            q.addVertex(p, x0, y1, z0).setColor(c); q.addVertex(p, x0, y1, z1).setColor(c); q.addVertex(p, x1, y1, z1).setColor(c); q.addVertex(p, x1, y1, z0).setColor(c);
            q.addVertex(p, x0, y0, z0).setColor(c); q.addVertex(p, x1, y0, z0).setColor(c); q.addVertex(p, x1, y0, z1).setColor(c); q.addVertex(p, x0, y0, z1).setColor(c);
            q.addVertex(p, x0, y0, z0).setColor(c); q.addVertex(p, x0, y1, z0).setColor(c); q.addVertex(p, x1, y1, z0).setColor(c); q.addVertex(p, x1, y0, z0).setColor(c);
            q.addVertex(p, x0, y0, z1).setColor(c); q.addVertex(p, x1, y0, z1).setColor(c); q.addVertex(p, x1, y1, z1).setColor(c); q.addVertex(p, x0, y1, z1).setColor(c);
            q.addVertex(p, x0, y0, z0).setColor(c); q.addVertex(p, x0, y0, z1).setColor(c); q.addVertex(p, x0, y1, z1).setColor(c); q.addVertex(p, x0, y1, z0).setColor(c);
            q.addVertex(p, x1, y0, z0).setColor(c); q.addVertex(p, x1, y1, z0).setColor(c); q.addVertex(p, x1, y1, z1).setColor(c); q.addVertex(p, x1, y0, z1).setColor(c);
        }

        /** The colour of a kind of cell, with its alpha; zero for what is not drawn on its own. */
        static int colour(byte kind, int band) {
            return switch (kind) {
                case Ground.ROCK -> 0x24A0B4C8;
                case Ground.VOID -> 0x5878E6FF;
                case Ground.ORE -> band == 2 ? 0xD0FF5070 : band == 1 ? 0xC8FF8C30 : 0xC0F0C850;
                case Ground.WATER -> 0xA03C78FF;
                case Ground.LAVA -> 0xE0FF6E14;
                case Ground.OIL -> 0xE8965A14;
                case Ground.STRUCTURE -> 0xB078FF8C;
                default -> 0;
            };
        }

        /** Whether a face of {@code kind} toward {@code next} (-1 outside the volume or cut away) is drawn. */
        static boolean shows(byte kind, int next) {
            if (kind == next) return false;
            if (kind == Ground.ROCK) return next == -1 || next == Ground.UNKNOWN;
            if (kind == Ground.VOID) return next == Ground.ROCK || next == Ground.ORE || next == Ground.STRUCTURE;
            return true;
        }

        record Mesh(float[] xyz, int[] colours) {}

        static Mesh mesh(SurveyRecord record, int cut) {
            int nx = record.sizeX(), ny = record.sizeY(), nz = record.sizeZ(), c = record.cell();
            int keep = nx - cut * Math.max(1, (nx + HolotableBlockEntity.CUTS - 1) / HolotableBlockEntity.CUTS);
            if (keep <= 0) keep = nx;
            float[] out = new float[MAX_FACES * 12];
            int[] colours = new int[MAX_FACES * 4];
            int at = 0, faces = 0;
            // the rock's shell last, so a crowded record loses it before what it holds
            for (int pass = 0; pass < 2 && faces < MAX_FACES; pass++) {
                for (int y = 0; y < ny && faces < MAX_FACES; y++) {
                    for (int z = 0; z < nz && faces < MAX_FACES; z++) {
                        for (int x = 0; x < keep && faces < MAX_FACES; x++) {
                            byte kind = record.kind(x, y, z);
                            if (kind == Ground.UNKNOWN || (kind == Ground.ROCK) != (pass == 1)) continue;
                            int base = colour(kind, record.band(x, y, z));
                            float alpha = (base >>> 24) * (0.45F + 0.55F * record.confidence(x, y, z) / 3);
                            for (int s = 0; s < 6 && faces < MAX_FACES; s++) {
                                int ax = x + SIDES[s][0], ay = y + SIDES[s][1], az = z + SIDES[s][2];
                                int next = ax < 0 || ay < 0 || az < 0 || ax >= keep || ay >= ny || az >= nz ? -1 : record.kind(ax, ay, az);
                                if (!shows(kind, next)) continue;
                                int r = (int) ((base >> 16 & 255) * SHADE[s]), g = (int) ((base >> 8 & 255) * SHADE[s]), b = (int) ((base & 255) * SHADE[s]);
                                Arrays.fill(colours, faces * 4, faces * 4 + 4, argb((int) alpha, r, g, b));
                                at = face(out, at, x * c, y * c, z * c, c, s);
                                faces++;
                            }
                        }
                    }
                }
            }
            return new Mesh(Arrays.copyOf(out, at), Arrays.copyOf(colours, faces * 4));
        }

        /** Writes one face of a cell, its corners wound outward. */
        static int face(float[] out, int at, float x, float y, float z, float c, int side) {
            float x1 = x + c, y1 = y + c, z1 = z + c;
            float[][] corners = switch (side) {
                case 0 -> new float[][]{{x, y1, z}, {x, y1, z1}, {x1, y1, z1}, {x1, y1, z}};
                case 1 -> new float[][]{{x, y, z}, {x1, y, z}, {x1, y, z1}, {x, y, z1}};
                case 2 -> new float[][]{{x1, y, z}, {x1, y1, z}, {x1, y1, z1}, {x1, y, z1}};
                case 3 -> new float[][]{{x, y, z}, {x, y, z1}, {x, y1, z1}, {x, y1, z}};
                case 4 -> new float[][]{{x, y, z1}, {x1, y, z1}, {x1, y1, z1}, {x, y1, z1}};
                default -> new float[][]{{x, y, z}, {x, y1, z}, {x1, y1, z}, {x1, y, z}};
            };
            for (float[] p : corners) {
                out[at++] = p[0];
                out[at++] = p[1];
                out[at++] = p[2];
            }
            return at;
        }
    }
}
