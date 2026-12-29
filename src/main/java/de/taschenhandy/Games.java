package de.taschenhandy;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.HashSet;
import java.util.Set;

/** Spiele gegen Kontakte. Regeln und Karten liegen auf dem Server (spiele.sql). */
final class Games {
    private enum Page { MENU, NEW, PLAY }

    private static Page page = Page.MENU;
    private static JsonArray games = new JsonArray();
    private static final Set<String> invited = new HashSet<>();
    private static long open;
    private static int offset, ticks, wild = -1;
    private static boolean busy;

    private Games() {}

    static void reset() {
        page = Page.MENU;
        offset = 0;
        wild = -1;
        refresh();
    }

    static boolean back() {
        if (page == Page.MENU) return false;
        reset();
        return true;
    }

    static void tick() {
        if (Phone.view == Phone.View.GAMES && Handy.mode != Handy.Mode.CLOSED && ++ticks % 40 == 0) refresh();
    }

    private static void refresh() {
        if (busy || !Net.linked()) return;
        busy = true;
        Net.rpc("uno_list", new JsonObject(), (status, res) -> {
            busy = false;
            if (status == 200 && res.isJsonArray()) games = res.getAsJsonArray();
            else if (status == 404) Net.note = L.t("spiele.sql fehlt", "spiele.sql missing");
        });
    }

    private static void call(String function, JsonObject body) {
        Net.rpc(function, body, (status, res) -> {
            Net.note = status == 200 || status == 204 ? "" : status == 404 ? L.t("spiele.sql fehlt", "spiele.sql missing")
                    : L.t("Geht nicht", "Not possible");
            busy = false;
            refresh();
        });
    }

    private static JsonObject game() {
        for (JsonElement e : games)
            if (e.getAsJsonObject().get("id").getAsLong() == open) return e.getAsJsonObject();
        return null;
    }

    static void draw(Canvas c) {
        c.rect(0, 14, Phone.W, Phone.H - 14, 0xFF0B3D2E);
        if (!Net.linked()) {
            Phone.center(c, L.t("Bitte anmelden", "Please sign in"), 70, 0xFFFFFFFF);
            return;
        }
        if (page == Page.MENU) menu(c);
        else if (page == Page.NEW) invite(c);
        else play(c);
        if (!Net.note.isEmpty()) c.text(Phone.fit(Net.note, Phone.W - 6), 3, Phone.H - 9, 0xFFFDE047);
    }

    private static void menu(Canvas c) {
        c.text("Games", 4, 18, 0xFFFFFFFF);
        // Symbol-Kachel: eine Uno-Karte
        Phone.key(c, "", 6, 30, 40, 50, 0xFFDC2626, () -> { invited.clear(); offset = 0; page = Page.NEW; });
        c.rect(11, 45, 30, 20, 0xFFFDE047);
        c.text("UNO", 17, 51, 0xFFDC2626);
        int y = 86;
        for (int i = games.size() - 1; i >= 0 && y < 160; i--, y += 15) {
            JsonObject g = games.get(i).getAsJsonObject();
            long id = g.get("id").getAsLong();
            boolean mine = g.get("mine").getAsBoolean(), over = !g.get("winner").isJsonNull();
            String label = "#" + id + " " + (over ? L.t("vorbei", "over") : mine ? L.t("Du bist dran", "Your turn") : "UNO");
            Phone.key(c, Phone.fit(label, 88), 4, y, 92, 13, mine && !over ? 0xFF16A34A : 0xFF1E293B,
                    () -> { open = id; offset = 0; wild = -1; page = Page.PLAY; });
        }
    }

    private static void invite(Canvas c) {
        c.text(L.t("Mitspieler ", "Players ") + (invited.size() + 1) + "/16", 4, 18, 0xFFFFFFFF);
        int size = Net.contacts.size();
        if (offset >= size) offset = 0;
        for (int i = offset; i < Math.min(size, offset + 7); i++) {
            Net.Contact p = Net.contacts.get(i);
            Phone.key(c, Phone.fit((invited.contains(p.id()) ? "[x] " : "[ ] ") + p.name(), 88), 4, 30 + (i - offset) * 15,
                    92, 13, 0xFF1E293B, () -> {
                        if (!invited.remove(p.id()) && invited.size() < 15) invited.add(p.id());
                    });
        }
        if (size > 7) Phone.key(c, "\u25BC", 4, 137, 92, 11, 0xFF334155, () -> offset += 7);
        Phone.key(c, L.t("Starten", "Start"), 4, 151, 92, 14, 0xFF16A34A, () -> {
            if (invited.isEmpty()) return;
            JsonArray ids = new JsonArray();
            invited.forEach(ids::add);
            JsonObject body = new JsonObject();
            body.add("p_players", ids);
            call("uno_create", body);
            page = Page.MENU;
        });
    }

    private static int color(char c) {
        return switch (c) {
            case 'r' -> 0xFFDC2626;
            case 'g' -> 0xFF16A34A;
            case 'b' -> 0xFF2563EB;
            case 'y' -> 0xFFCA8A04;
            default -> 0xFF18181B;
        };
    }

    private static String face(String card) {
        return switch (card.charAt(1)) {
            case 'S' -> "\u00D8";
            case 'R' -> "\u21C4";
            case 'D' -> "+2";
            case 'F' -> "+4";
            case 'W' -> "W";
            default -> card.substring(1);
        };
    }

    private static void send(int card, char chosen) {
        JsonObject body = new JsonObject();
        body.addProperty("p_id", open);
        body.addProperty("p_card", card);
        body.addProperty("p_color", String.valueOf(chosen));
        wild = -1;
        call("uno_play", body);
    }

    private static void play(Canvas c) {
        JsonObject g = game();
        if (g == null) {
            Phone.center(c, L.t("Laedt...", "Loading..."), 70, 0xFFFFFFFF);
            return;
        }
        c.text("UNO #" + open, 4, 18, 0xFFFFFFFF);
        Phone.key(c, "x", 86, 15, 11, 11, 0xFF52525B, () -> {
            JsonObject body = new JsonObject();
            body.addProperty("p_id", open);
            call("uno_leave", body);
            page = Page.MENU;
        });
        JsonArray players = g.getAsJsonArray("players");
        for (int i = 0; i < players.size(); i++) { // zwei Spalten, bis 16 Spieler
            JsonObject p = players.get(i).getAsJsonObject();
            String name = p.get("name").getAsString();
            if (name.length() > 9) name = name.substring(0, 9);
            c.small(name + " " + p.get("n").getAsInt(), 4 + (i % 2) * 48, 29 + (i / 2) * 8,
                    p.get("turn").getAsBoolean() ? 0xFFFDE047 : 0xFFD1D5DB);
        }
        String top = g.get("top").getAsString();
        char now = g.get("color").getAsString().charAt(0);
        c.rect(8, 93, 22, 28, 0xFFFFFFFF);
        c.rect(10, 95, 18, 24, color(now));
        c.text(face(top), 13, 103, 0xFFFFFFFF);
        if (!g.get("winner").isJsonNull()) {
            Phone.center(c, L.t("Sieger:", "Winner:"), 130, 0xFFFDE047);
            Phone.center(c, g.get("winner").getAsString(), 142, 0xFFFFFFFF);
            return;
        }
        boolean mine = g.get("mine").getAsBoolean();
        if (mine) Phone.key(c, L.t("Ziehen", "Draw"), 40, 100, 54, 14, 0xFF334155, () -> {
            JsonObject body = new JsonObject();
            body.addProperty("p_id", open);
            call("uno_draw", body);
        });
        if (wild >= 0) {
            int i = 0, card = wild;
            for (char chosen : new char[]{'r', 'g', 'b', 'y'}) {
                Phone.key(c, "", 6 + i++ * 23, 130, 20, 26, color(chosen), () -> send(card, chosen));
            }
            return;
        }
        JsonArray hand = g.getAsJsonArray("hand");
        if (offset >= hand.size()) offset = 0;
        for (int i = offset; i < Math.min(hand.size(), offset + 12); i++) {
            String card = hand.get(i).getAsString();
            int at = i - offset, index = i;
            boolean fits = card.charAt(0) == 'w' || card.charAt(0) == now || card.charAt(1) == top.charAt(1);
            int shade = fits && mine ? color(card.charAt(0)) : (color(card.charAt(0)) & 0xFEFEFE) >> 1 | 0xFF000000;
            Phone.key(c, face(card), 3 + (at % 6) * 16, 123 + (at / 6) * 21, 14, 19, shade, () -> {
                if (!mine || !fits) return;
                if (card.charAt(0) == 'w') wild = index;
                else send(index, card.charAt(0));
            });
        }
        if (hand.size() > 12) Phone.key(c, L.t("Mehr", "More"), 40, 114, 54, 8, 0xFF334155, () -> offset += 12);
    }
}
