# Ender IO: P0 soul-cache lifecycle

**IMPLEMENTED / BUILD_PENDING**. Base: `e4198616e73c4be68a01e7f69d8ef04b37dafbd1`.
Exact upstream comparator: [v9.0.8-alpha / a45fc6c](https://github.com/Team-EnderIO/EnderIO/tree/v9.0.8-alpha) ([release](https://modrinth.com/mod/enderio/version/PobkdAts)). The release fixed empty binding in upstream's Soul contract, but all three tick paths still update only via `Optional.ifPresent` and use a toggled sync flag.

## Root cause and lifecycle

* `EnderIO.addReloadListeners` registers the server listeners. Their `apply` rebuilds the table by the **entity identifier**, not the filename, from JSON at `eio_soul/{farm,solar,engine}`.
* The old machines toggled a static boolean in `OnDatapackSyncEvent` subscribers for **every** event, including individual joins, and checked it on tick. In addition to unrelated refreshes, two notifications before a machine tick could cancel each other. When a refresh did happen, `ifPresent` kept the old result on a miss. Solar generated before even attempting to refresh.
* The server listener now publishes a server-only snapshot and advances a generation on each apply, independently of player sync. The client-sync map remains available for existing consumers, without letting queued client packets overwrite the machine snapshot in an integrated JVM. The same listener also serves Spawner Soul, but no spawner logic or payload format changes.
* Each machine caches both a hit and a miss. A mismatch does at most one lookup for a nonempty bound soul and assigns null on miss; an unchanged generation only costs a primitive comparison. Binding refreshes immediately and preserves the empty guard, Solar validation/dirty mark, and Farm/Engine validation semantics. A removed mapping does **not** clear the bound soul, so restoration needs neither block replacement nor a rebind.
* NBT and item components continue to carry only soul identity, not derived data. Load/component application invalidates the cache; an absent soul decodes to EMPTY. Chunk on-load invalidates as well. Farm and Engine refresh before machine work; Solar refreshes inside the server generation-rate read; Engine's server fluid intake refreshes before filtering. The existing tank's contents, burn progress, state rules and all generation formulas are intentionally untouched. The patch does not change policy for fluid already in the tank when the required fuel changes.

## Dot evidence

| Check | Result |
|---|---|
| `JAVA_HOME=<JDK25> python3 scripts/test-soul-binding-sync.py` | 36/36: 12 binding and 24 lifecycle checks. Extracts the actual binding, refresh and listener apply bodies, with contract stubs. |
| Negative control in disposable copies | Restoring stale-on-miss semantics fails with “removed mapping clears only cache”. |
| `git diff --cached --check` | PASS. No Chemical Conduits, models, datagen or balance changes. |
| Wrapper: `./gradlew --no-daemon :enderio:compileJava :enderio:compileGametestJava` | BLOCKED before compilation: JVM network unreachable while downloading Gradle 9.4.1. |
| Local Gradle 9.9.4: same tasks with `--offline` | BLOCKED before compilation: Foojay resolver 1.0.0 missing from offline cache. |
| GameTests, command-level reload, save/restart, JAR, runtime | Not run on Dot; no client or VPS connection. |

## VPS handoff (do not deploy)

Use Java 25 and the exact NeoForge/artifact set of the current RC. Before any transfer, check the actual local candidate SHA; the reported `b5cbe0671` is a sibling of the old public fix, not an ancestor of this branch. Compare its four production files with the public base and confirm whether it has the original empty guard and equivalent lifecycle changes. Preserve any RC-only edits and the existing JAR. In a disposable detached RC worktree:

```bash
git fetch https://github.com/MehanikTMYT/EnderIO refs/heads/sync/dot-enderio-soul-cache-20261215
patch_sha=$(git rev-parse FETCH_HEAD)
git worktree add --detach ../enderio-soul-cache-qa "$(git rev-parse b5cbe0671^{commit})"
cd ../enderio-soul-cache-qa
git cherry-pick "$patch_sha"
python3 scripts/test-soul-binding-sync.py
./gradlew --no-daemon :enderio:compileJava :enderio:compileGametestJava :enderio:runGameTestServer
```

If cherry-pick conflicts, abort the trial and port the changes into the actual RC code, preserving its fixes. If the RC lacks the earlier empty guard, confirm all three resulting bind methods and short-circuit validation before running the harness. Record both input SHAs, the resulting SHA, test XML and output JAR hash if built. Do not copy the QA JAR over the production JAR.

Three tests under `machines.soul_cache` use real blocks, real `bindSoul`, the production listener `apply`, and machine ticks. They exercise initial mapping, removal, restoration after two updates before a tick, replacement, empty, and rebind. The test only reads the derived private field reflectively; it restores the original mapping in a `finally` block in the same server-thread callback. These are not command-level JSON reload tests.

**Dedicated command-level follow-up.** In a disposable world, bind Villager (Farm), Phantom (Solar), and Blaze (Engine). If needed, enable the Farming Station feature pack in that test world. Create two isolated higher-priority datapacks that override the same three stock files under `data/enderio/eio_soul` (`farm/minecraft_villager.json`, `solar/minecraft_phantom.json`, `engine/minecraft_blaze.json`). Use the pack metadata supported by the running 26.1.2 server. In one pack change only `entity` in each file to a registered entity not otherwise mapped there, so the bound entity's row disappears without invalid JSON. In the other pack keep `entity` and change a machine-specific parameter. Enable only one override at a time; use real `/reload`, confirm logs, and compare the same placed blocks before/removal/restoration/change. Observe baseline crop bonuses, Solar output (control for daylight and sky), Engine intake/generation with a supported test fluid, and that souls remain bound. Repeat with no connected player via console; then unload/reload the chunks and save/stop/restart with the removal pack still enabled. Restore the stock entries again without replacing any blocks. Run the existing RC regression suite separately and keep the chemical/H₂ controls separate from the soul-cache result.
