#!/usr/bin/env python3
"""Exercise the actual three extracted bindSoul methods under Java 25 with small contract stubs.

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
    if not re.search(r"isSoulValid\(Soul soul\) \{\s+return soul.isEmpty\(\) \|\|", text):
        raise SystemExit(f"The upstream empty validation prerequisite was not found: {path}")
    cases.append(f"""
    static class {cls} extends Fixture {{
        public void bindSoul(Soul newSoul) {{
{match[1]}
        }}
    }}
    """)
fixtures = """
import java.util.Optional;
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
        boolean isSoulValid(Soul soul) { return soul.isEmpty() || "phantom".equals(soul.id()); }
        void setChanged() { marks++; }
        void bindSoul(Soul soul) { throw new AssertionError("method not installed"); }
    }
    static class Preconditions {
        static void checkArgument(boolean value, String message) {
            if (!value) throw new IllegalArgumentException(message);
        }
    }
    static class Listener {
        int calls;
        boolean mapped = true;
        Optional<String> matches(String id) {
            calls++;
            return mapped && "phantom".equals(id) ? Optional.of("data") : Optional.empty();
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
        machine.bindSoul(match);
        check(machine.boundSoul == match && "data".equals(machine.soulData), "matched soul");
        Soul empty = new Soul(null);
        int before = lookup.calls;
        machine.bindSoul(empty);
        check(machine.boundSoul == empty && machine.soulData == null && lookup.calls == before, "clear without lookup");
        lookup.mapped = false;
        machine.bindSoul(match);
        check(machine.boundSoul == match && machine.soulData == null && lookup.calls == before + 1, "no datapack entry");
        check(machine.marks == (solar ? 3 : 0), "existing change notification");
    }
    public static void main(String[] args) {
        exercise(new FarmingStationBlockEntity(), FarmSoul.RELOAD_LISTENER, false);
        exercise(new SolarPanelBlockEntity(), SolarSoul.RELOAD_LISTENER, true);
        exercise(new SoulEngineBlockEntity(), EngineSoul.RELOAD_LISTENER, false);
        System.out.println("12 binding contract checks passed (three exact method bodies, contract stubs).");
    }
"""
with tempfile.TemporaryDirectory() as work:
    src = Path(work) / "BindingProbe.java"
    src.write_text(fixtures + "".join(cases) + "\n}\n", encoding="utf-8")
    subprocess.run([javac, "--release", "25", "-Xlint:all", "-Werror", str(src)], check=True)
    subprocess.run([java, "-cp", work, "BindingProbe"], check=True)
