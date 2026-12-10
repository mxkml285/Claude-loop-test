package de.smartcomfort.app;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/** Plain-Java checks for ShuffleList, run on the Mac by build.sh (no JUnit needed). */
public class ShuffleListTest {
    static int failures = 0;

    static void check(String what, Object expected, Object actual) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            failures++;
            System.out.println("FAIL " + what + ": expected " + expected + ", got " + actual);
        }
    }

    static String entry(String id, String path, String title) {
        return "<entry><id>yt:video:" + id + "</id><yt:videoId>" + id + "</yt:videoId><title>" + title
                + "</title><link rel=\"alternate\" href=\"https://www.youtube.com/" + path + "\"/></entry>";
    }

    public static void main(String[] a) throws Exception {
        Map<String, Integer> m = ShuffleList.parse("AAAAAAAAAAA\t3600\nBBBBBBBBBBB\t1799\nbroken line\nCCCCCCCCCCC\t1800\n");
        check("parse size", 3, m.size());
        check("eligible count", 2, ShuffleList.eligibleCount(m, 1800));
        check("round trip", m, ShuffleList.parse(ShuffleList.format(m)));

        // Feed: shorts, trailers and known videos are skipped.
        String feed = "<feed>" + entry("NEWNEWNEW01", "watch?v=NEWNEWNEW01", "Dr. X: Sleep | Huberman Lab")
                + entry("SHORTSHORT1", "shorts/SHORTSHORT1", "Quick tip")
                + entry("TRAILERTRA1", "watch?v=TRAILERTRA1", "Season Trailer")
                + entry("AAAAAAAAAAA", "watch?v=AAAAAAAAAAA", "Known") + "</feed>";
        List<String> n = ShuffleList.newFromFeed(feed, m.keySet());
        check("feed new", List.of("NEWNEWNEW01"), n);

        check("length", 2117, ShuffleList.lengthFromWatchPage("x\"lengthSeconds\":\"2117\",\"y"));
        check("length missing", -1, ShuffleList.lengthFromWatchPage("<html></html>"));

        // Random pick without repeats: two episodes, then a new round that avoids the last one.
        Set<String> played = new HashSet<>();
        Random r = new Random(1);
        String p1 = ShuffleList.pick(m, played, null, 1800, r);
        String p2 = ShuffleList.pick(m, played, p1, 1800, r);
        check("never short", false, "BBBBBBBBBBB".equals(p1) || "BBBBBBBBBBB".equals(p2));
        check("no repeat", false, p1.equals(p2));
        String p3 = ShuffleList.pick(m, played, p2, 1800, r);
        check("new round avoids last", false, p3.equals(p2));
        check("history restarted", 1, played.size());
        Map<String, Integer> one = ShuffleList.parse("AAAAAAAAAAA\t3600\n");
        Set<String> pl = new HashSet<>();
        check("single episode repeats", "AAAAAAAAAAA", ShuffleList.pick(one, pl, "AAAAAAAAAAA", 1800, r));
        check("empty list", null, ShuffleList.pick(ShuffleList.parse("BBBBBBBBBBB\t60\n"), new HashSet<>(), null, 1800, r));

        // The built-in start list: only full episodes.
        Map<String, Integer> seed = ShuffleList.parse(new String(Files.readAllBytes(Paths.get("res/raw/huberman_seed.txt")), "UTF-8"));
        check("seed all eligible", seed.size(), ShuffleList.eligibleCount(seed, 1800));
        check("seed not empty", true, seed.size() > 100);

        Map<String, Integer> kml = ShuffleList.parse(new String(Files.readAllBytes(Paths.get("res/raw/kml_seed.txt")), "UTF-8"));
        check("kml seed all eligible", kml.size(), ShuffleList.eligibleCount(kml, 1200));
        check("kml seed not empty", true, kml.size() > 0);

        if (failures > 0) { System.out.println(failures + " Zufalls-Prüfungen fehlgeschlagen"); System.exit(1); }
        System.out.println("Zufallslisten: alle Prüfungen bestanden (Huberman " + seed.size() + ", kmL " + kml.size() + ")");
    }
}
