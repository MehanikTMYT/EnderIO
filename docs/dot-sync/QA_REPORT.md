# Fleet 2026-12-15: Ender IO, crash guard for an empty soul

**IMPLEMENTED / BUILD_PENDING** on the confirmed public fleet base `3c7cf28ff615301aa85742c323e2fdb03f52fb46` (see the actual parent in Git; the verified full SHA in the commit and fleet report is authoritative). This is a focused adaptation of [upstream c2acf557e3ced82a5e91c48f96e6f2146ea5dcd7](https://github.com/Team-EnderIO/EnderIO/commit/c2acf557e3ced82a5e91c48f96e6f2146ea5dcd7). Upstream LICENSE.txt at the source tip identifies the Unlicense. The file tree exposed no CONTRIBUTING or AI policy file; no upstream PR was opened. No textures, models, or third-party assets changed.

The upstream change replaces an unconditional Optional.get with a nullable result. The fleet port still uses the per-machine RELOAD_LISTENER and its own Soul.entityTypeId() throws when the soul is empty. Therefore this adaptation first short-circuits the empty case, then uses orElse(null) for a non-empty soul with no data entry. The existing preconditions and dirty-state calls are unchanged. The previously integrated validation fix `bd3bc39421912e915fd9bcf3ad58919cbfffee2b` remains in the fork. Three existing Java methods changed; no new API, imports, registry IDs, config, network, recipes, JEI/JEMI/REI, chemical conduits or build changes.

## Checks

- `git diff --cached --check` and staged changed-path audit passed.
- `python3 scripts/test-soul-binding-sync.py` with Java 25: 12 checks passed. The script compiles actual extracted method bodies against minimal contract stubs. It checks a matching soul, clearing a cached mapping without looking up an empty soul, an absent mapping for a valid ID and the existing solar dirty-state behavior. No Minecraft integration test is implied.
- The existing code's data users/tick paths were reviewed for nullable soul data; the soul engine tick guards the call into generation and its fluid validation already handles absent data.
- The fleet's one shared Gradle probe stopped before compilation: the wrapper could not download Gradle (`Network is unreachable`). No claim of Ender IO compilation, server QA or client QA. The official and previously packaged server results concern other SHAs.

## DE regression queue

Build the exact branch in a separate worktree with Java 25, pinned SEMI and the fleet dependencies. Run the above script, current Ender IO `check`, the existing root and modded-conduits suites on .126, then the same scope on .130 without changing the branch default. On a disposable world verify valid/empty/unmapped soul behavior and state after save/reopen, then repeat the established chemical-flow control. Do not mix the separate tank and alloy-smelter upstream fixes into this branch.
