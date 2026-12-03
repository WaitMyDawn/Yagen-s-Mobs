package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import java.util.Arrays;
import java.util.stream.Stream;
import yagen.waitmydawn.yagens_mobs.guide.FieldNotes;

final class WeaverGuide {
    private WeaverGuide() {}

    static void register() {
        FieldNotes.registerForms("weaver_spider", WeaverSpider.class,
                Stream.of(false, true).flatMap(young -> Arrays.stream(WeaverPattern.values())
                        .map(pattern -> form(young, pattern))).toList(),
                spider -> form(spider.isBaby(), spider.pattern()));
    }

    private static String form(boolean young, WeaverPattern pattern) {
        return (young ? "young/" : "adult/") + pattern.id();
    }
}
