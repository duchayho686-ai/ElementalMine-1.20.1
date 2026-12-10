# CLAUDE.md

Behavioral guidelines to reduce common LLM coding mistakes. Merge with project-specific instructions as needed.

**Tradeoff:** These guidelines bias toward caution over speed. For trivial tasks, use judgment.

## 1. Think Before Coding

**Don't assume. Don't hide confusion. Surface tradeoffs.**

Before implementing:
- State your assumptions explicitly. If uncertain, ask.
- If multiple interpretations exist, present them - don't pick silently.
- If a simpler approach exists, say so. Push back when warranted.
- If something is unclear, stop. Name what's confusing. Ask.

## 2. Simplicity First

**Minimum code that solves the problem. Nothing speculative.**

- No features beyond what was asked.
- No abstractions for single-use code.
- No "flexibility" or "configurability" that wasn't requested.
- No error handling for impossible scenarios.
- If you write 200 lines and it could be 50, rewrite it.

Ask yourself: "Would a senior engineer say this is overcomplicated?" If yes, simplify.

## 3. Surgical Changes

**Touch only what you must. Clean up only your own mess.**

When editing existing code:
- Don't "improve" adjacent code, comments, or formatting.
- Don't refactor things that aren't broken.
- Match existing style, even if you'd do it differently.
- If you notice unrelated dead code, mention it - don't delete it.

When your changes create orphans:
- Remove imports/variables/functions that YOUR changes made unused.
- Don't remove pre-existing dead code unless asked.

The test: Every changed line should trace directly to the user's request.

## 4. Goal-Driven Execution

**Define success criteria. Loop until verified.**

Transform tasks into verifiable goals:
- "Add validation" → "Write tests for invalid inputs, then make them pass"
- "Fix the bug" → "Write a test that reproduces it, then make it pass"
- "Refactor X" → "Ensure tests pass before and after"

For multi-step tasks, state a brief plan:
```
1. [Step] → verify: [check]
2. [Step] → verify: [check]
3. [Step] → verify: [check]
```

Strong success criteria let you loop independently. Weak criteria ("make it work") require constant clarification.

---

**These guidelines are working if:** fewer unnecessary changes in diffs, fewer rewrites due to overcomplication, and clarifying questions come before implementation rather than after mistakes.

---

## 5. ElementalMine project rules (Forge 1.20.1, Java 17)

These apply on top of sections 1-4 for every change in this repo.

**Performance (TPS & FPS)**
- Client/server split: damage, cooldowns, energy, movement and collision run only on the server (`!level.isClientSide`). Never import or call `net.minecraft.client.*` from server code. Send one small SimpleChannel packet (position, look direction, skill id) to trigger VFX/sound; no per-tick packets.
- No entity spam for effects: use one representative entity or math hit checks (raycast / AABB) on the server; draw the many visual objects client-side only.
- Throttle tick work: wrap `getEntitiesOfClass` and other heavy checks in a tick divider (e.g. `if (player.tickCount % 4 != 0) return;`).
- Cap AABB scans: reasonable radius and at most ~15-20 nearest targets per activation.
- Large block changes go through a per-tick block queue with light update flags (`Block.UPDATE_CLIENTS`, flag 2).
- Batch rendering in `RenderLevelStageEvent`: as few `BufferBuilder.begin()` / `Tesselator.end()` calls as possible; no shader toggling inside loops.
- Pre-compute geometry (sin/cos lookup tables) at init; only apply `PoseStack` transforms per frame.
- Restore `RenderSystem` state after VFX (`enableCull`, `depthMask(true)`, `disableBlend`) for Embeddium/Sodium/shader compatibility.
- Particle cap: 5-15 particles per tick per effect; none when the player is more than 48 blocks away.
- Client VFX lists must expire entries (`age >= maxAge`), cap the total active count, and clear on `ClientPlayerNetworkEvent.LoggingOut`.
- Player data (energy, form, cooldowns) lives in Forge Capabilities with `PlayerEvent.Clone`, never in static Maps.

**Token economy**
- When working on one part, grep/filter to the relevant code and edit only that. Do not read whole source files when a targeted search is enough.
