---
name: Wand Lighter
description: A night-lit wand-shop catalog for casting and documenting effects.
colors:
  fascia: "#0F2A22"
  surface: "#163A2F"
  gilt: "#C9A54A"
  gilt-text: "#1B1A17"
  ivory: "#F1EADA"
  ink: "#1B1A17"
  oxblood: "#7A1E27"
  muted: "#B8C2B4"
  rule: "#2B4A3F"
  secondary-container: "#2E4A3E"
  on-secondary-container: "#E2C46F"
typography:
  fascia:
    fontFamily: "Bodoni Moda, serif"
    fontSize: "24sp"
    fontWeight: 700
    letterSpacing: "0.08em"
  spell-name:
    fontFamily: "Bodoni Moda, serif"
    fontSize: "26sp"
    fontWeight: 700
  ticket-number:
    fontFamily: "Bodoni Moda, serif"
    fontSize: "15sp"
    fontWeight: 500
    letterSpacing: "0.18em"
  effect-label:
    fontFamily: "Old Standard TT, serif"
    fontSize: "17sp"
    fontWeight: 400
    fontStyle: italic
  section-label:
    fontFamily: "Bodoni Moda, serif"
    fontSize: "17sp"
    fontWeight: 700
    letterSpacing: "0.06em"
  body:
    fontFamily: "Roboto, sans-serif"
    fontSize: "Material 3 body scale"
    fontWeight: 400
rounded:
  fascia: "3dp"
  ticket-paper: "5dp"
  ticket-rule-outer: "2dp"
  ticket-rule-inner: "1dp"
spacing:
  screen-horizontal: "20dp"
  screen-top: "14dp"
  list-gap: "18dp"
  card-content: "14dp"
  ticket-inset: "20dp"
  ticket-content-horizontal: "12dp"
  ticket-content-vertical: "14dp"
  min-touch-target: "48dp"
components:
  button-surprise:
    backgroundColor: "{colors.oxblood}"
    textColor: "{colors.ivory}"
    height: "52dp minimum"
  button-change:
    backgroundColor: "{colors.fascia}"
    textColor: "{colors.gilt}"
    rounded: "Material 3 OutlinedButton default"
    height: "52dp minimum"
  ticket:
    backgroundColor: "{colors.ivory}"
    textColor: "{colors.ink}"
    rounded: "{rounded.ticket-paper}"
    padding: "12dp 14dp"
  card-list:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ivory}"
    padding: "14dp"
---

# Design System: Wand Lighter

## Overview

**Creative North Star: “Escaparate de noche” (The Night Shop Window)**

Wand Lighter reads as a small, lit magic-shop catalog after dark. The fascia is bottle-green with gilt title and subtitle lettering: “Catalog of spells · community edition” (localized to Spanish), followed by a double horizontal gilt rule. The central ivory ticket is outlined by two thin bottle-green rules. The seeded effect is “Pattern with vibration” / “Patrón con vibración,” with a light-pattern-and-vibration note. After a confirmed cast, a gilt time stamp appears on that same ticket.

The interface is an Operate surface. Keep Material 3 navigation, buttons, fields, dialogs, and settings familiar and legible, while the custom palette and restrained bookish typography give the shop its identity. Casual use stays focused on casting; advanced controls and raw protocol details appear only when requested. This is an independent community tool: do not borrow franchise names, marks, signature colors, or spell names.

**Key Characteristics:**
- Bottle-green fascia with gilt type and a double horizontal gilt rule.
- Ivory ticket inset with two bottle-green outline rules as the signature component.
- Bodoni Moda signage and spell names; Old Standard TT italic for the effect label; Roboto for utility UI.
- Native Material 3 patterns preserve clear states and touch behavior.

## Colors

The palette pairs dark green shop surfaces and warm ivory paper with small, purposeful gilt and oxblood accents.

### Primary
- **Oxblood action**: the primary action color for the surprise-cast button; keep it distinct from the physical NFC cast action.

### Secondary
- **Flat gilt**: fascia lettering, its double horizontal rule, selected accents, custom text/outlined action labels, selected radio indicators, and the confirmed-cast stamp. It is a solid signwriting color; never add a gradient or glow.
- **Bottle-green ticket rules**: the two fine inner outlines on the ivory ticket use the same bottle-green as the screen ground.

### Neutral
- **Bottle fascia**: the full-screen night ground and Material background/surface.
- **Deep green counter**: cards and the elevated tonal surface container.
- **Warm ivory paper**: ticket stock and high-contrast text on dark surfaces.
- **Ink**: text on gilt and ivory.
- **Soft sage**: supporting text on dark green.
- **Green rule**: subtle dividers and outline variants.
- **Deep green container / pale gilt text**: Material secondary-container pair.

### Named Rules
**The Flat Gilt Rule.** Gilt stays opaque and unglowing. Its role is framing and signage, not ambient decoration.

**The Ticket Truth Rule.** A ticket may show a launched stamp only after chip confirmation; never use success styling to imply an unconfirmed cast.

## Typography

**Display Font:** Bodoni Moda (bundled; serif fallback)
**Body Font:** Roboto (Material 3 default sans-serif)
**Label Font:** Old Standard TT (bundled; serif fallback)

**Character:** Bodoni Moda gives the fascia and effect names a printed catalog voice. Old Standard TT italic marks the short “Efecto.” label; Roboto carries instructions, controls, and status messages without sacrificing scan speed.

### Hierarchy
- **Fascia** (bold, 24sp, 0.08em): app name in the gilt header.
- **Spell name** (bold, 26sp): the dominant title on the ivory ticket.
- **Ticket number** (medium, 15sp, 0.18em): spaced catalog identifier above the name.
- **Effect label** (regular italic, 17sp): short editorial label on the ticket.
- **Section label** (bold, 17sp, 0.06em): collection headings such as “Por describir”.
- **Body and controls** (Roboto, Material 3 defaults): status, descriptions, settings, and actions.
- **Protocol log** (monospace, Material 3 body-small): raw command and response rows, advanced mode only.

**The Two-Voice Rule.** Reserve the bundled serif faces for catalog identity and named effects; keep utility copy in the Material 3 sans-serif system.

## Layout

The casting screen is a single scrollable column with 20dp horizontal insets, 14dp top inset, 18dp item spacing, and 24dp bottom breathing room. The order is fascia and status, ticket, two side-by-side actions, undescribed effects, then the optional advanced log. This keeps the main actions near the bottom half while one hand holds the wand. Settings and first-use safety screens scroll vertically; settings use 20dp horizontal padding and 14dp section gaps. The app uses a Material 3 bottom navigation bar with Cast, Catalog, and Favorites destinations; Catalog and Favorites currently lead to “Coming soon” placeholders.

Keep touch targets at least 48dp high. Casting actions and bottom navigation use platform components; preserve system insets and let long content scroll rather than compressing safety instructions.

## Elevation & Depth

Depth is primarily tonal, not shadow-driven: the fascia ground, deep-green cards, and warm ivory ticket separate content through color. The ticket uses two thin bottle-green inset outline rules on ivory stock. Avoid glow, gradients, and decorative shadow effects. Material 3 may retain its standard state/elevation behavior where provided by components.

## Shapes

The overall language is rectilinear and printed, with only small corner softening: fascia corners are 3dp and the ivory ticket surface has 5dp corners. Inside it, two nested bottle-green strokes (2dp outer, 1dp inner) create the double rule. Standard Material 3 controls keep their native shapes; do not round custom surfaces into generic pill cards.

## Components

### Buttons
- **Surprise cast:** Material 3 filled button in oxblood, minimum 52dp high; ivory label. It is the most prominent on-screen action.
- **Change effect:** Material 3 outlined button, minimum 52dp high, with gilt text and a 1dp gilt border on the fascia background; sits beside Surprise cast.
- **Text actions:** Material 3 text buttons for describe, copy, clear, and dialog actions; maintain at least a 48dp target.
- **Focus and disabled states:** preserve Material 3 state handling and disabled contrast; do not replace state feedback with decorative effects.

### Fascia
- The top sign uses the fascia green ground with gilt lettering: the app title uses Bodoni Moda and the subtitle uses Old Standard TT italic. Keep the subtitle “Catalog of spells · community edition” in English and its Spanish localization.
- Below the sign, use two flat gilt horizontal rules against the bottle-green ground: 2dp then 1dp with a narrow gap.

### Custom Material actions
- On dark fascia/surface backgrounds, set text and outlined action content to gilt for contrast. Keep the outlined control border gilt as well; the Change action uses gilt text on the fascia background.
- Selected RadioButton indicators use gilt; unselected indicators use muted sage. Preserve Material 3 touch and state behavior.

### Ticket
- **Silhouette:** full-width ivory stock with 5dp corners and two nested bottle-green outline rules, 2dp then 1dp, inset within the paper.
- **Content:** centered number, spell name, italic effect label, and effect description; use 12dp horizontal and 14dp vertical content padding inside the rules, with 9dp vertical rhythm. The seeded code 10 entry is “Pattern with vibration” (Spanish: “Patrón con vibración”), described as a light pattern with vibration.
- **Confirmed state:** add the gilt “Lanzado” time stamp only when the status is confirmed. The ticket settles with a brief spring motion; honor reduced-animation settings.

### Cards and list rows
- Use deep-green Material 3 cards for undescribed effects and advanced logs. Keep labels ivory, supporting copy muted, and content padding around 14dp. Advanced log actions include Copy and Clear.
- Avoid inventing community counts or effect data. Empty and unknown states should say what is unknown.

### Navigation
- Use the Material 3 bottom NavigationBar with three destinations and familiar icons: Cast, Catalog, Favorites (localized in Spanish). Keep the selected state legible against the dark scheme. Catalog and Favorites are “Coming soon” placeholders, not implemented galleries or saved-item lists yet.

### Inputs and dialogs
- Use Material 3 OutlinedTextField, RadioButton, Switch, Checkbox, AlertDialog, and ModalBottomSheet. Hex-only fields use an ASCII keyboard and uppercase input; keep protocol fields within advanced or settings flows.
- The risk acknowledgement uses a checkbox before enabling its continue action. Never weaken that gating in visual restyling.

## Do's and Don'ts

- Do keep the casting status explicit and honest: ready, casting, confirmed, blocked, rejected, or unconfirmed.
- Do keep one-hand actions reachable and controls comfortably touchable.
- Do let casual users choose named effects without exposing bytes; advanced mode may reveal HI/LO, logs, sweep, and diagnostics.
- Do preserve the visible safety notice and diagnostic-only read behavior.
- Don't use franchise names, crests, signature marks, recognizable franchise spell names, or official-app visual cues.
- Don't add glow, gradients, sparkles, faux parchment texture, or ornamental wizard imagery.
- Don't claim a cast succeeded without confirmation or fabricate community discoveries.
