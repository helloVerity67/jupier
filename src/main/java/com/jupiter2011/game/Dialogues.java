package com.jupiter2011.game;

import com.jupiter2011.ModContent;
import com.jupiter2011.entity.CrewMemberEntity;
import com.jupiter2011.entity.CrewMemberEntity.Role;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/** Interactive dialogues: clickable options in chat (no extra client code needed). */
public final class Dialogues {
    private Dialogues() {}

    public record Opt(String label, String next) {}
    public record Node(String speaker, List<String> lines, List<Opt> opts) {}

    private static final Map<String, Function<ServerPlayerEntity, Node>> NODES = new HashMap<>();
    private static final Map<UUID, Long> LAST_GREET = new HashMap<>();

    private static void st(String key, String speaker, String[] lines, String... opts) {
        Node n = node(speaker, lines, opts);
        NODES.put(key, p -> n);
    }

    private static Node node(String speaker, String[] lines, String... opts) {
        List<Opt> o = new ArrayList<>();
        for (int i = 0; i + 1 < opts.length; i += 2) o.add(new Opt(opts[i], opts[i + 1]));
        return new Node(speaker, List.of(lines), o);
    }

    private static void dyn(String key, Function<ServerPlayerEntity, Node> f) { NODES.put(key, f); }

    private static String[] L(String... s) { return s; }

    static {
        // ---------- overworld (before the mission) ----------
        st("caseoh.root", "Case O.",
                L("Welcome aboard, rookie! I'm Case O., commander of the Jupiter Expedition.",
                        "The ship is fuelled and ready. Do you want to join the mission?"),
                "Yes, let's go!", "!join", "No, not now.", "!decline", "Tell me about the crew.", "caseoh.crew");
        st("caseoh.crew", "Case O.",
                L("Forrest is our brain. Darren fixes everything that breaks. O Algo keeps morale up.",
                        "And Joe Bart... well, Joe keeps to himself."),
                "Back", "caseoh.root");
        st("forrest.root", "Forrest Waldron", L("Hi! I checked the trajectory three times. Jupiter is very, very far away."),
                "What do you do here?", "forrest.job", "Bye.", "!close");
        st("forrest.job", "Forrest Waldron", L("Navigation, science, and keeping our new pet Gubby alive. Long story."), "Back", "forrest.root");
        st("speed.root", "Darren Watkins Jr.", L("YO! If something breaks on this ship, I'm the one who fixes it. Usually with a wrench. Sometimes with my hands."),
                "What breaks the most?", "speed.job", "Bye.", "!close");
        st("speed.job", "Darren Watkins Jr.", L("The toilet. Always the toilet. Don't ask."), "Back", "speed.root");
        st("algo.root", "O Algo", L("Hey hey hey! Did you hear the one about the astronaut who walked into a bar? He needed space! Hahaha!"),
                "Another one!", "algo.job", "Bye.", "!close");
        st("algo.job", "O Algo", L("Why did the Key cross the road? ...Because it was KEYS KEYS KEYS! Okay, that one was weird. Forget it."), "Back", "algo.root");
        st("joe.root", "Joe Bartolozzi", L("Oh, hi! Great ship, isn't it? So many doors. So many ways in."),
                "Ways in?", "joe.job", "Bye.", "!close");
        st("joe.job", "Joe Bartolozzi", L("Hm? Nothing. Just... safety checks. Have a good flight!"), "Back", "joe.root");

        // ---------- ship: the trip ----------
        dyn("caseoh.trip", p -> {
            Mission m = MissionManager.activeFor(p);
            List<String> o = new ArrayList<>(List.of(
                    "What do I need to do?", "caseoh.tasks",
                    "Where is Darren?", "!guide:SPEED", "Where is Forrest?", "!guide:FORREST",
                    "Where is O Algo?", "!guide:ALGO", "Where is Joe Bart?", "!guide:JOE"));
            if (m != null && m.toiletDone && m.gubbyDone && m.keyDone) { o.add("Are we there yet? (skip the wait)"); o.add("!skip"); }
            return node("Case O.", L("Rookie, we have 15 minutes until we reach Jupiter. Help the crew and don't let anything go wrong!"),
                    o.toArray(new String[0]));
        });
        st("caseoh.tasks", "Case O.",
                L("Three jobs: 1) Help Darren fix the toilet. 2) Help Forrest feed Gubby. 3) Help O Algo find the key to his safe.",
                        "Do them in any order. If they're not done when we arrive... it won't end well."),
                "Back", "caseoh.trip");
        dyn("speed.trip", p -> {
            Mission m = MissionManager.activeFor(p);
            if (m == null) return node("Darren Watkins Jr.", L("..."));
            if (m.toiletDone) return node("Darren Watkins Jr.", L("Toilet's fixed! You're a legend! Zero-gravity plumbing is the worst."));
            if (!m.hasTools) return node("Darren Watkins Jr.",
                    L("The toilet is clogged AGAIN. I need a Plunger and a Wrench. They're in a Tool Crate in the Tool Room!"),
                    "Where is the Tool Room?", "!room:TOOLS");
            if (!m.plungedAll) return node("Darren Watkins Jr.",
                    L("Great, you've got the tools! Right-click the toilet with the Plunger 5 times. Then we tighten it with the Wrench."));
            return node("Darren Watkins Jr.", L("Almost there! Now tighten the bolts with the Wrench!"));
        });
        dyn("forrest.trip", p -> {
            Mission m = MissionManager.activeFor(p);
            if (m == null) return node("Forrest Waldron", L("..."));
            if (m.gubbyDone) return node("Forrest Waldron", L("Gubby is happy and full! Thank you!"));
            return node("Forrest Waldron",
                    L("Gubby, our new pet, is hungry and thirsty! Get a Gubby Snack from the Galley and a Gubby Drink from the Lounge, then right-click Gubby with them.",
                            "Snack: " + (m.fedSnack ? "done" : "missing") + "  |  Drink: " + (m.fedDrink ? "done" : "missing")),
                    "Where is the Galley?", "!room:GALLEY", "Where is the Lounge?", "!room:LOUNGE");
        });
        dyn("algo.trip", p -> {
            Mission m = MissionManager.activeFor(p);
            if (m == null) return node("O Algo", L("..."));
            if (m.keyDone) return node("O Algo", L("My vault is open! You're the best. Don't tell anyone what's inside. Hahaha!"));
            if (MissionManager.hasItem(p, ModContent.SAFE_KEY)) return node("O Algo", L("Is that... MY KEY?! Give it here, give it here!"),
                    "Give him the Safe Key", "!givekey");
            return node("O Algo",
                    L("I lost the key to my safe! It has to be in one of the lockers in the Cargo Bay.",
                            "Careful, not every key is the right key! Hahaha!"),
                    "Where is the Cargo Bay?", "!room:CARGO");
        });
        st("joe.trip", "Joe Bartolozzi",
                L("...Oh. It's you.", "Don't mind me. I'm just thinking about how far from home we are.", "And how easily a door can be opened from the inside."),
                "Bye.", "!close");

        // ---------- ship: horror ----------
        st("caseoh.horror", "Case O.", L("Stay behind me and shoot anything that moves. I've got your back."),
                "Where should we go?", "!hint", "Okay.", "!close");
        st("speed.horror", "Darren Watkins Jr.", L("I'm right behind you. Please don't let them get me."), "Okay.", "!close");
        st("generic.silent", "...", L("..."), "Bye.", "!close");
    }

    private static String rootKey(ServerPlayerEntity p, Role role) {
        Mission m = MissionManager.activeFor(p);
        if (m == null) {
            return switch (role) {
                case CASEOH -> "caseoh.root"; case FORREST -> "forrest.root"; case SPEED -> "speed.root";
                case ALGO -> "algo.root"; case JOE -> "joe.root";
            };
        }
        if (m.phase == MissionManager.Phase.TRIP) {
            return switch (role) {
                case CASEOH -> "caseoh.trip"; case FORREST -> "forrest.trip"; case SPEED -> "speed.trip";
                case ALGO -> "algo.trip"; case JOE -> "joe.trip";
            };
        }
        return switch (role) {
            case CASEOH -> "caseoh.horror"; case SPEED -> "speed.horror"; default -> "generic.silent";
        };
    }

    public static void open(ServerPlayerEntity p, CrewMemberEntity npc) {
        show(p, rootKey(p, npc.getRole()));
    }

    /** Case O. greets players who walk into the rocket. */
    public static void greet(ServerPlayerEntity p, CrewMemberEntity caseoh) {
        long now = caseoh.getWorld().getTime();
        Long last = LAST_GREET.get(p.getUuid());
        if (last != null && now - last < 6000) return;
        LAST_GREET.put(p.getUuid(), now);
        show(p, "caseoh.root");
    }

    public static void handle(ServerPlayerEntity p, String key) {
        if (key.startsWith("!")) {
            action(p, key.substring(1));
        } else {
            show(p, key);
        }
    }

    private static void action(ServerPlayerEntity p, String a) {
        if (a.equals("join")) MissionManager.tryStart(p);
        else if (a.equals("decline")) say(p, "Case O.", "No problem. Come back whenever you're ready, just click on me.");
        else if (a.equals("skip")) MissionManager.skipTrip(p);
        else if (a.equals("hint")) MissionManager.hint(p);
        else if (a.equals("givekey")) MissionManager.giveKey(p);
        else if (a.startsWith("guide:")) MissionManager.guide(p, Role.valueOf(a.substring(6)));
        else if (a.startsWith("room:")) MissionManager.guideRoom(p, a.substring(5));
    }

    public static Formatting colorOf(String speaker) {
        return switch (speaker) {
            case "Case O." -> Formatting.GOLD;
            case "Forrest Waldron" -> Formatting.AQUA;
            case "Darren Watkins Jr." -> Formatting.GREEN;
            case "O Algo" -> Formatting.YELLOW;
            case "Joe Bartolozzi" -> Formatting.DARK_PURPLE;
            case "The Key", "Keys" -> Formatting.DARK_RED;
            default -> Formatting.WHITE;
        };
    }

    public static void say(ServerPlayerEntity p, String speaker, String line) {
        MutableText t = Text.literal("<").formatted(Formatting.GRAY)
                .append(Text.literal(speaker).formatted(colorOf(speaker)))
                .append(Text.literal("> ").formatted(Formatting.GRAY))
                .append(Text.literal(line).formatted(Formatting.WHITE));
        p.sendMessage(t, false);
    }

    public static void show(ServerPlayerEntity p, String key) {
        Function<ServerPlayerEntity, Node> f = NODES.get(key);
        if (f == null) return;
        Node n = f.apply(p);
        for (String line : n.lines()) say(p, n.speaker(), line);
        for (Opt o : n.opts()) {
            MutableText b = Text.literal("   [ " + o.label() + " ]").styled(s -> s
                    .withColor(Formatting.GREEN)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/jupiter2011 dialog " + o.next()))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Text.literal("Click to answer"))));
            p.sendMessage(b, false);
        }
    }
}
