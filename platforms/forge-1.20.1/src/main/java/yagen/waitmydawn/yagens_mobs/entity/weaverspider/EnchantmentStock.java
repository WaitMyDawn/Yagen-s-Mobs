package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;

final class EnchantmentStock {
    private final Map<ResourceLocation, Integer> points = new LinkedHashMap<>();

    static int cost(int level) {
        return level >= 1 && level <= Integer.SIZE - 1 ? 1 << (level - 1) : 0;
    }

    static int bestLevel(int points, int maxLevel) {
        return points <= 0 ? 0 : Math.min(maxLevel, Integer.SIZE - Integer.numberOfLeadingZeros(points));
    }

    Map<ResourceLocation, Integer> snapshot() {
        return Map.copyOf(points);
    }

    boolean isEmpty() {
        return points.isEmpty();
    }

    boolean any(Predicate<ResourceLocation> eligible) {
        return points.keySet().stream().anyMatch(eligible);
    }

    boolean add(ResourceLocation id, int count) {
        if (!canAdd(id, count)) return false;
        points.put(id, get(id) + count);
        return true;
    }

    boolean canAdd(ResourceLocation id, int count) {
        return count > 0 && count <= Integer.MAX_VALUE - get(id);
    }

    void remove(ResourceLocation id, int count) {
        int remaining = points.getOrDefault(id, 0) - count;
        if (remaining > 0) points.put(id, remaining);
        else points.remove(id);
    }

    int get(ResourceLocation id) {
        return points.getOrDefault(id, 0);
    }

    void clear() {
        points.clear();
    }

    CompoundTag save() {
        var stored = new CompoundTag();
        points.forEach((id, count) -> stored.putInt(id.toString(), count));
        return stored;
    }

    void load(CompoundTag stored) {
        clear();
        for (String key : stored.getAllKeys()) {
            var parsed = ResourceLocation.tryParse(key);
            if (parsed != null && stored.contains(key, Tag.TAG_INT)) add(parsed, stored.getInt(key));
        }
    }

    ResourceLocation dominant(Predicate<ResourceLocation> eligible) {
        ResourceLocation first = null;
        int largest = 0;
        int runnerUp = 0;
        for (var entry : points.entrySet()) {
            if (!eligible.test(entry.getKey())) continue;
            int value = entry.getValue();
            if (value > largest) {
                runnerUp = largest;
                largest = value;
                first = entry.getKey();
            } else if (value > runnerUp) {
                runnerUp = value;
            }
        }
        return largest >= 32 && largest > 2L * runnerUp ? first : null;
    }

    void grow(RandomSource random, ResourceLocation specialist, Predicate<ResourceLocation> eligible) {
        var entries = new ArrayList<>(points.keySet().stream().filter(eligible).toList());
        int growth = entries.size() - entries.size() / 3;
        if (growth == 0) return;
        if (specialist != null && eligible.test(specialist)) {
            add(specialist, Math.min(Integer.MAX_VALUE - get(specialist), growth));
            return;
        }
        for (int i = 0; i < growth; i++) {
            int next = i + random.nextInt(entries.size() - i);
            ResourceLocation selected = entries.set(next, entries.get(i));
            entries.set(i, selected);
            add(selected, 1);
        }
    }

    ResourceLocation draw(RandomSource random, Predicate<ResourceLocation> eligible) {
        return draw(random, points.entrySet().stream().filter(entry -> eligible.test(entry.getKey())).toList());
    }

    static ResourceLocation draw(RandomSource random, List<Map.Entry<ResourceLocation, Integer>> candidates) {
        long total = candidates.stream().mapToLong(Map.Entry::getValue).sum();
        if (total == 0) return null;
        long sample;
        long ticket;
        do {
            sample = random.nextLong() >>> 1;
            ticket = sample % total;
        } while (sample - ticket + (total - 1) < 0);
        for (var entry : candidates) {
            ticket -= entry.getValue();
            if (ticket < 0) return entry.getKey();
        }
        throw new IllegalStateException("Enchantment weights changed during draw");
    }

    boolean shuffle(RandomSource random) {
        if (points.values().stream().distinct().limit(2).count() < 2) return false;
        var counts = new ArrayList<>(points.values());
        for (int i = counts.size() - 1; i > 0; i--) {
            int other = random.nextInt(i + 1);
            int value = counts.set(other, counts.get(i));
            counts.set(i, value);
        }
        int index = 0;
        for (var entry : points.entrySet()) entry.setValue(counts.get(index++));
        return true;
    }

    boolean redistribute() {
        if (points.size() < 2) return false;
        var ranked = points.entrySet().stream().sorted(Map.Entry.<ResourceLocation, Integer>comparingByValue().reversed()
                .thenComparing(Map.Entry.comparingByKey())).toList();
        var counts = bellCurve(ranked.stream().mapToLong(Map.Entry::getValue).sum(), ranked.size());
        boolean changed = false;
        for (int rank = 0; rank < ranked.size(); rank++) {
            var entry = ranked.get(rank);
            int assigned = counts[counts.length - 1 - rank];
            if (entry.getValue() != assigned) {
                entry.setValue(assigned);
                changed = true;
            }
        }
        return changed;
    }

    private record Fraction(int index, long remainder) {}

    static int[] bellCurve(long total, int size) {
        if (size < 2) return size == 0 ? new int[0] : new int[]{Math.toIntExact(total)};
        long[] weights = new long[size];
        for (int i = 0; i < size; i++) {
            double x = (2.0 * i - (size - 1)) / (size - 1);
            weights[i] = Math.round(1_000_000 * Math.exp(-.5 * x * x));
        }
        Arrays.sort(weights);
        int[] shares = new int[size];
        int end = size;
        long balance = total - size;
        long weightSum = Arrays.stream(weights).sum();
        int limit = Integer.MAX_VALUE - 1;
        // Cap the largest shares first, then apportion the remaining balance exactly.
        while (end > 0 && BigInteger.valueOf(balance).multiply(BigInteger.valueOf(weights[end - 1]))
                .compareTo(BigInteger.valueOf(weightSum).multiply(BigInteger.valueOf(limit))) >= 0) {
            int index = --end;
            shares[index] = Integer.MAX_VALUE;
            balance -= limit;
            weightSum -= weights[index];
        }
        var fractions = new ArrayList<Fraction>(end);
        long assigned = 0;
        for (int i = 0; i < end; i++) {
            var portion = BigInteger.valueOf(balance).multiply(BigInteger.valueOf(weights[i]))
                    .divideAndRemainder(BigInteger.valueOf(weightSum));
            int extra = portion[0].intValueExact();
            shares[i] = 1 + extra;
            assigned += extra;
            fractions.add(new Fraction(i, portion[1].longValueExact()));
        }
        fractions.sort(Comparator.comparingLong(Fraction::remainder).reversed());
        for (int i = 0; i < balance - assigned; i++) shares[fractions.get(i).index()]++;
        Arrays.sort(shares);
        return shares;
    }

    void giveHalfTo(EnchantmentStock child, RandomSource random) {
        var before = snapshot();
        long remaining = before.values().stream().mapToLong(Integer::longValue).sum();
        long picks = remaining / 2;
        for (var entry : before.entrySet()) {
            int count = entry.getValue();
            int moved = sampleShare(random, remaining, count, picks);
            remaining -= count;
            picks -= moved;
            int accepted = Math.min(moved, Integer.MAX_VALUE - child.get(entry.getKey()));
            if (accepted > 0 && child.add(entry.getKey(), accepted)) remove(entry.getKey(), accepted);
        }
    }

    boolean transferTo(EnchantmentStock target) {
        boolean transferred = false;
        for (var entries = points.entrySet().iterator(); entries.hasNext();) {
            var entry = entries.next();
            var id = entry.getKey();
            int count = entry.getValue();
            int accepted = Math.min(count, Integer.MAX_VALUE - target.get(id));
            if (!target.add(id, accepted)) continue;
            if (accepted == count) entries.remove();
            else entry.setValue(count - accepted);
            transferred = true;
        }
        return transferred;
    }

    // A uniform sample of points without replacement induces a hypergeometric count for each entry.
    // Sum relative probabilities outwards from the mode so runtime follows the width of the distribution.
    static int sampleShare(RandomSource random, long total, int count, long picks) {
        long min = Math.max(0, picks - (total - count));
        long max = Math.min(count, picks);
        if (min == max) return (int) min;
        long mode = Math.max(min, Math.min(max, (long) ((picks + 1.0) * (count + 1.0) / (total + 2.0))));
        double sum = 1;
        for (int direction : new int[]{-1, 1}) {
            double weight = 1;
            for (long i = mode; direction < 0 ? i > min : i < max; i += direction) {
                weight *= relativeWeight(total, count, picks, i, direction);
                sum += weight;
                if (weight < 1e-16) break;
            }
        }
        double ticket = random.nextDouble() * sum;
        if (ticket < 1) return (int) mode;
        ticket -= 1;
        for (int direction : new int[]{-1, 1}) {
            double weight = 1;
            for (long i = mode; direction < 0 ? i > min : i < max; i += direction) {
                weight *= relativeWeight(total, count, picks, i, direction);
                if (ticket < weight) return (int) (i + direction);
                ticket -= weight;
                if (weight < 1e-16) break;
            }
        }
        return (int) mode;
    }

    private static double relativeWeight(long total, int count, long picks, long current, int direction) {
        long missed = total - count - picks + current;
        if (direction < 0) {
            return (double) current * missed / (((double) count - current + 1) * (picks - current + 1));
        }
        return (double) (count - current) * (picks - current) / ((current + 1.0) * (missed + 1.0));
    }
}
