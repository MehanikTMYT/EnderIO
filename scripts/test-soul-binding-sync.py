#!/usr/bin/env python3
"""Exercise extracted bind, cache refresh, and listener apply methods with Java 25.

This checks the lookup and assignment control flow, not game integration or Ender IO's compilation.
"""
import os
from pathlib import Path
import re
import subprocess
import tempfile

root = Path(__file__).resolve().parents[1]
machines = {
    "farming_station": ("FarmingStationBlockEntity", "FarmSoul", False),
    "solar_panel": ("SolarPanelBlockEntity", "SolarSoul", True),
    "soul_engine": ("SoulEngineBlockEntity", "EngineSoul", False),
}
java_home = os.environ.get("JAVA_HOME")
javac = str(Path(java_home) / "bin/javac") if java_home else "javac"
java = str(Path(java_home) / "bin/java") if java_home else "java"
cases = []
for directory, (cls, soul_table, marks_changed) in machines.items():
    path = root / "enderio/src/main/java/com/enderio/enderio/content/machines" / directory / (cls + ".java")
    text = path.read_text()
    match = re.search(r"    public void bindSoul\(Soul newSoul\) \{\n(.*?)\n    }", text, re.S)
    if not match:
        raise SystemExit(f"Cannot extract exact bindSoul method: {path}")
    refresh = re.search(r"    private void refreshSoulData\(\) \{\n(.*?)\n    }", text, re.S)
    if not refresh:
        raise SystemExit(f"Cannot extract exact refreshSoulData method: {path}")
    cases.append(f"""
    static class {cls} extends Fixture {{
        public void bindSoul(Soul newSoul) {{
{match[1]}
        }}
        void refresh() {{
{refresh[1]}
        }}
    }}
    """)
listener_path = root / "enderio/src/main/java/com/enderio/enderio/foundation/souldata/SoulDataReloadListener.java"
listener_source = listener_path.read_text()
apply = re.search(r"    protected void apply\([^\n]*\) \{\n(.*?)\n    }", listener_source, re.S)[1]
server_methods = re.search(r"    public long serverGeneration\(\).*?(?=    public static SoulDataReloadListener)", listener_source, re.S)[0]
fixtures = """
import java.util.*;
public class BindingProbe {
    record Soul(String id) {
        boolean isEmpty() { return id == null; }
        String entityTypeId() {
            if (isEmpty()) throw new IllegalStateException("empty soul");
            return id;
        }
    }
    static class Fixture {
        Soul boundSoul;
        String soulData;
        int marks;
        long soulDataGeneration = -1;
        void refresh() { throw new AssertionError("method not installed"); }
        boolean isSoulValid(Soul soul) { return soul.isEmpty() || "phantom".equals(soul.id()); }
        void setChanged() { marks++; }
        void bindSoul(Soul soul) { throw new AssertionError("method not installed"); }
    }
    static class Preconditions {
        static void checkArgument(boolean value, String message) {
            if (!value) throw new IllegalArgumentException(message);
        }
    }
    record Identifier(String value) {}
    record Datum(Identifier getKey, String value) {}
    static class Listener {
        int calls;
        long serverGeneration;
        final String folderName = "probe";
        Map<Identifier, Datum> map = Map.of();
        Map<Identifier, Datum> serverMap = Map.of();
        static class LOGGER { static void info(String message, Object... args) {} }
        void apply(Map<Identifier, Datum> soulData) {
            __APPLY__
        }
        __SERVER_METHODS__
        Optional<String> countedMatch(String id) {
            calls++;
            return matchesServer(new Identifier(id)).map(Datum::value);
        }
        void install(String id, String value) {
            apply(id == null ? Map.of() : Map.of(new Identifier("file_name"), new Datum(new Identifier(id), value)));
        }
    }
    static class FarmSoul { static final Listener RELOAD_LISTENER = new Listener(); }
    static class SolarSoul { static final Listener RELOAD_LISTENER = new Listener(); }
    static class EngineSoul { static final Listener RELOAD_LISTENER = new Listener(); }

    static void check(boolean valid, String label) {
        if (!valid) throw new AssertionError(label);
    }
    static void exercise(Fixture machine, Listener lookup, boolean solar) {
        Soul match = new Soul("phantom");
        lookup.install("phantom", "data");
        machine.bindSoul(match);
        check(machine.boundSoul == match && "data".equals(machine.soulData), "matched soul");
        Soul empty = new Soul(null);
        int before = lookup.calls;
        machine.bindSoul(empty);
        check(machine.boundSoul == empty && machine.soulData == null && lookup.calls == before, "clear without lookup");
        lookup.install(null, null);
        machine.bindSoul(match);
        check(machine.boundSoul == match && machine.soulData == null && lookup.calls == before + 1, "no datapack entry");
        check(machine.marks == (solar ? 3 : 0), "existing change notification");
    }
    static void lifecycle(Fixture machine, Listener lookup) {
        Soul phantom = new Soul("phantom");
        lookup.install("phantom", "first");
        machine.bindSoul(phantom);
        int before = lookup.calls;
        machine.refresh();
        check("first".equals(machine.soulData) && lookup.calls == before, "valid cached; no lookup on warm tick");

        lookup.install(null, null);
        machine.refresh();
        check(machine.soulData == null && machine.boundSoul == phantom && lookup.calls == before + 1,
            "removed mapping clears only cache");
        machine.refresh();
        check(lookup.calls == before + 1, "cache a miss");

        lookup.install(null, null);
        lookup.install("phantom", "restored");
        machine.refresh();
        check("restored".equals(machine.soulData), "restore after two reloads without rebind");

        lookup.install("phantom", "changed");
        lookup.map = Map.of(new Identifier("phantom"), new Datum(new Identifier("phantom"), "stale client packet"));
        machine.refresh();
        check("changed".equals(machine.soulData), "changed server mapping beats client packet");
        lookup.install("phantom", "changed");
        machine.refresh();
        check("changed".equals(machine.soulData), "repeated reload");

        machine.bindSoul(new Soul(null));
        lookup.install("phantom", "final");
        before = lookup.calls;
        machine.refresh();
        check(machine.soulData == null && lookup.calls == before, "empty guard after reload");
        machine.bindSoul(phantom);
        check("final".equals(machine.soulData), "rebind latest");
    }
    public static void main(String[] args) {
        exercise(new FarmingStationBlockEntity(), FarmSoul.RELOAD_LISTENER, false);
        exercise(new SolarPanelBlockEntity(), SolarSoul.RELOAD_LISTENER, true);
        exercise(new SoulEngineBlockEntity(), EngineSoul.RELOAD_LISTENER, false);
        lifecycle(new FarmingStationBlockEntity(), FarmSoul.RELOAD_LISTENER);
        lifecycle(new SolarPanelBlockEntity(), SolarSoul.RELOAD_LISTENER);
        lifecycle(new SoulEngineBlockEntity(), EngineSoul.RELOAD_LISTENER);
        System.out.println("36 checks passed: 12 binding + 24 cache lifecycle (extracted methods, contract stubs).");
    }
"""
with tempfile.TemporaryDirectory() as work:
    src = Path(work) / "BindingProbe.java"
    src.write_text(
        fixtures.replace("__APPLY__", re.sub(r"\bT\b", "Datum", apply))
        .replace("__SERVER_METHODS__", re.sub(r"\bT\b", "Datum", server_methods))
        + "".join(cases).replace(".matchesServer(", ".countedMatch(") + "\n}\n",
        encoding="utf-8",
    )
    subprocess.run([javac, "--release", "25", "-Xlint:all", "-Werror", str(src)], check=True)
    subprocess.run([java, "-cp", work, "BindingProbe"], check=True)
