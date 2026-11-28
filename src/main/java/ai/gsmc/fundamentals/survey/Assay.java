package ai.gsmc.fundamentals.survey;

import ai.gsmc.fundamentals.Fundamentals;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * What a sample is made of, in percent by mass, from tools/build_assay_data.py: its elements, its formula if it has one, the
 * elements its grade is reckoned in, and for an ore block the share of it that is the mineral.
 */
public record Assay(Map<String, Double> elements, Optional<String> formula, List<String> grade, Optional<Double> mineral) {

    /** Below this a line is a trace, given in parts per million. */
    public static final double TRACE = 0.1;

    public static final Codec<Assay> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).fieldOf("elements").forGetter(Assay::elements),
            Codec.STRING.optionalFieldOf("formula").forGetter(Assay::formula),
            Codec.STRING.listOf().optionalFieldOf("grade", List.of()).forGetter(Assay::grade),
            Codec.DOUBLE.optionalFieldOf("mineral").forGetter(Assay::mineral)
    ).apply(i, Assay::new));

    public static final DataMapType<net.minecraft.world.item.Item, Assay> ASSAYS = DataMapType.builder(Fundamentals.id("assay"), Registries.ITEM, CODEC)
            .synced(CODEC, false).build();

    public static void registerDataMaps(RegisterDataMapTypesEvent event) {
        event.register(ASSAYS);
    }

    public static Assay of(ItemStack stack) {
        return stack.isEmpty() ? null : stack.getItemHolder().getData(ASSAYS);
    }

    public double percent(String symbol) {
        return elements.getOrDefault(symbol, 0.0);
    }

    /** The grade: its elements together, in percent. */
    public double gradePercent() {
        return grade.stream().mapToDouble(this::percent).sum();
    }

    private static String pct(double value) {
        return String.format(Locale.ROOT, value >= 10 ? "%.1f" : value >= 1 ? "%.2f" : "%.3f", value);
    }

    /** The readout: the major elements by mass, then the traces in ppm, then the grade. */
    public List<Component> lines(ItemStack sample) {
        String key = "assay.fundamentals.";
        List<Component> lines = new ArrayList<>();
        List<Map.Entry<String, Double>> sorted = elements.entrySet().stream().sorted(Map.Entry.<String, Double>comparingByValue().reversed()).toList();
        MutableComponent head = Component.translatable(key + "of", sample.getHoverName());
        formula.ifPresent(f -> head.append(Component.literal(" " + f).withStyle(ChatFormatting.GRAY)));
        lines.add(head.withStyle(ChatFormatting.AQUA));
        StringBuilder majors = new StringBuilder(), traces = new StringBuilder();
        for (Map.Entry<String, Double> e : sorted) {
            if (e.getValue() >= TRACE) {
                majors.append(majors.isEmpty() ? "" : "  ").append(e.getKey()).append(' ').append(pct(e.getValue())).append('%');
            } else {
                traces.append(traces.isEmpty() ? "" : "  ").append(e.getKey()).append(' ').append(Math.round(e.getValue() * 10000)).append(" ppm");
            }
        }
        lines.add(Component.literal(majors.toString()).withStyle(ChatFormatting.WHITE));
        if (!traces.isEmpty()) lines.add(Component.translatable(key + "trace", traces.toString()).withStyle(ChatFormatting.GRAY));
        if (!grade.isEmpty()) {
            String of = grade.size() > 3 ? "REE" : String.join("+", grade);
            lines.add(mineral.map(share -> Component.translatable(key + "ore", Math.round(share * 100), pct(gradePercent()), of))
                    .orElseGet(() -> Component.translatable(key + "grade", pct(gradePercent()), of)).withStyle(ChatFormatting.GOLD));
        }
        return lines;
    }
}
