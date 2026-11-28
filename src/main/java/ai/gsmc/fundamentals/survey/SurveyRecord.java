package ai.gsmc.fundamentals.survey;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.nio.ByteBuffer;
import java.util.Arrays;

/**
 * What a subsurface survey saw, carried on a Survey Record: a box of cells from {@code origin}, its lowest north-west corner, each
 * {@code cell} blocks a side, x fastest then z then y. A cell's byte holds its class in the low three bits (the {@link Ground}
 * classes, 0 unknown), how sure the survey is in the next two (0 a guess to 3 certain), and for ore its density band in the top
 * three. A coarse survey has big cells and low confidence, and so comes out blurred. {@code method} is what made it.
 */
public record SurveyRecord(ResourceKey<Level> dimension, BlockPos origin, int sizeX, int sizeY, int sizeZ, int cell, String method, byte[] cells) {

    public static final int MAX_CELLS = 32768;
    public static final String SEISMIC = "seismic", MUON = "muon";

    private static final Codec<byte[]> BYTES = Codec.BYTE_BUFFER.xmap(buffer -> {
        byte[] bytes = new byte[buffer.remaining()];
        buffer.duplicate().get(bytes);
        return bytes;
    }, ByteBuffer::wrap);

    public static final Codec<SurveyRecord> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(SurveyRecord::dimension),
            BlockPos.CODEC.fieldOf("origin").forGetter(SurveyRecord::origin),
            Codec.intRange(1, 256).fieldOf("x").forGetter(SurveyRecord::sizeX),
            Codec.intRange(1, 256).fieldOf("y").forGetter(SurveyRecord::sizeY),
            Codec.intRange(1, 256).fieldOf("z").forGetter(SurveyRecord::sizeZ),
            Codec.intRange(1, 16).fieldOf("cell").forGetter(SurveyRecord::cell),
            Codec.STRING.fieldOf("method").forGetter(SurveyRecord::method),
            BYTES.fieldOf("cells").forGetter(SurveyRecord::cells))
            .apply(i, SurveyRecord::new));

    public static final StreamCodec<ByteBuf, SurveyRecord> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public SurveyRecord decode(ByteBuf buf) {
            return new SurveyRecord(ResourceKey.create(Registries.DIMENSION, net.minecraft.resources.ResourceLocation.STREAM_CODEC.decode(buf)),
                    BlockPos.STREAM_CODEC.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.STRING_UTF8.decode(buf), ByteBufCodecs.byteArray(MAX_CELLS).decode(buf));
        }

        @Override
        public void encode(ByteBuf buf, SurveyRecord record) {
            net.minecraft.resources.ResourceLocation.STREAM_CODEC.encode(buf, record.dimension.location());
            BlockPos.STREAM_CODEC.encode(buf, record.origin);
            ByteBufCodecs.VAR_INT.encode(buf, record.sizeX);
            ByteBufCodecs.VAR_INT.encode(buf, record.sizeY);
            ByteBufCodecs.VAR_INT.encode(buf, record.sizeZ);
            ByteBufCodecs.VAR_INT.encode(buf, record.cell);
            ByteBufCodecs.STRING_UTF8.encode(buf, record.method);
            ByteBufCodecs.byteArray(MAX_CELLS).encode(buf, record.cells);
        }
    };

    public static final DataComponentType<SurveyRecord> COMPONENT = DataComponentType.<SurveyRecord>builder()
            .persistent(CODEC).networkSynchronized(STREAM_CODEC).build();

    public SurveyRecord {
        if (cells.length != sizeX * sizeY * sizeZ || cells.length > MAX_CELLS) {
            throw new IllegalArgumentException("a survey of " + sizeX + "×" + sizeY + "×" + sizeZ + " cannot hold " + cells.length + " cells");
        }
    }

    public static byte pack(byte kind, int confidence, int band) {
        return (byte) (kind & 7 | (confidence & 3) << 3 | (band & 7) << 5);
    }

    public int index(int x, int y, int z) {
        return x + sizeX * (z + sizeZ * y);
    }

    public byte kind(int x, int y, int z) { return (byte) (cells[index(x, y, z)] & 7); }
    public int confidence(int x, int y, int z) { return cells[index(x, y, z)] >> 3 & 3; }
    public int band(int x, int y, int z) { return cells[index(x, y, z)] >> 5 & 7; }

    /** The class of the cell holding a world position, or unknown outside the survey. */
    public byte kindAt(BlockPos pos) {
        int x = Math.floorDiv(pos.getX() - origin.getX(), cell), y = Math.floorDiv(pos.getY() - origin.getY(), cell),
                z = Math.floorDiv(pos.getZ() - origin.getZ(), cell);
        if (x < 0 || y < 0 || z < 0 || x >= sizeX || y >= sizeY || z >= sizeZ) return Ground.UNKNOWN;
        return kind(x, y, z);
    }

    public int count(byte kind) {
        int n = 0;
        for (byte b : cells) if ((b & 7) == kind) n++;
        return n;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof SurveyRecord r && r.dimension.equals(dimension) && r.origin.equals(origin) && r.sizeX == sizeX && r.sizeY == sizeY
                && r.sizeZ == sizeZ && r.cell == cell && r.method.equals(method) && Arrays.equals(r.cells, cells);
    }

    @Override
    public int hashCode() {
        return 31 * (31 * origin.hashCode() + method.hashCode()) + Arrays.hashCode(cells);
    }
}
