# Byte Step and Same-Color Navigation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add precise ±1 controls for HI and LO and let advanced users move between HI values whose saved observations have the same color.

**Architecture:** Keep byte arithmetic and color-neighbor selection as pure Kotlin helpers with unit tests. Add compact, accessible controls above each existing slider in the advanced code picker; same-color navigation is available for HI only and uses saved observations with the current LO.

**Tech Stack:** Kotlin, Jetpack Compose Material 3, Android string resources, JUnit.

**Spec:** `PRODUCT.md`, `DESIGN.md`, `.impeccable/design.json`, `.impeccable/surfaces/app-src-main-java-com-wand-lighter-mainactivity-kt.md`, and the user's attached effect observations.

## Global Constraints

- Only page 6 is written; diagnostics only read; authentication is skipped for an unknown chip or nonzero AUTHLIM.
- Keep HI and LO independently editable as bytes in `0x00..0xFF`.
- A color shortcut may use only a saved observed color for a spell with the selected LO; inferred suffix rules remain hypotheses.
- Add UI strings in both `values/` (English) and `values-es/` (Spanish).
- Preserve the “Escaparate de noche” design system and 48dp minimum touch targets.

## Review Focus

- Byte controls at `0x00` and `0xFF` must clamp and disable outward movement rather than wrap.
- Color navigation must skip unknown colors and other LO values, and wrap through multiple observed matches.
- A selected HI with no known color or no other matching entry must not enable color navigation.
- Large font scale must keep every control reachable in the bottom sheet.
- Casual mode must remain unchanged; the controls stay behind advanced mode.

### Task 1: Advanced byte navigation

**Files:**
- Modify: `app/src/main/java/com/wand/lighter/ui/ByteSliderValue.kt`
- Modify: `app/src/test/java/com/wand/lighter/ui/ByteSliderValueTest.kt`
- Modify: `app/src/main/java/com/wand/lighter/ui/screens/SpellDialogs.kt`
- Modify: `app/src/main/res/values/strings.xml`
- Modify: `app/src/main/res/values-es/strings.xml`
- Test: `app/src/test/java/com/wand/lighter/ui/ByteSliderValueTest.kt`

**Interfaces:**
- Produces `stepByte(value: Int, delta: Int): Int`, clamped to the byte range.
- Produces `adjacentSameColorCode(book: SpellBook, code: Int, lo: Int, direction: Int): Int?`, ordered numerically and wrapping among saved same-color observations at that LO.

- [x] **Step 1: Write failing unit tests** for clamping at both byte bounds, ±1 movement, same-color neighbors, wraparound, unknown color, and LO mismatch.
- [x] **Step 2: Run the focused tests** with `./gradlew testDebugUnitTest --tests 'com.wand.lighter.ui.ByteSliderValueTest'`; confirmed they fail on unresolved `stepByte` and `adjacentSameColorCode`.
- [x] **Step 3: Implement the pure byte and color-neighbor helpers** and keep color lookup restricted to saved `Spell.observedColor` values at the selected LO.
- [x] **Step 4: Rerun the focused tests** and confirm they pass.
- [x] **Step 5: Add localized accessible controls above each advanced slider**: decrement/increment by one, plus visibly labeled previous/next saved same-color HI controls. Disable boundary and unavailable color actions; use the existing gilt control color, preserve casual mode, and keep the list lazy. Make the bottom sheet scroll when controls exceed available height.
- [x] **Step 6: Run the full unit suite and assemble the debug APK**; 67 tests pass and `assembleDebug` succeeds.
- [x] **Step 7: Capture the emulator at font scale 1.0 and 1.3, then run the Impeccable finish review**; both captures are saved under `.impeccable/review/` and final review approved.
- [x] **Step 8: Commit only the files in this task** with `feat: add byte step and color navigation controls`.
