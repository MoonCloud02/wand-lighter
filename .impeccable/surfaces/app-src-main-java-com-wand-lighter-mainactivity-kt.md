---
version: 1
slug: "app-src-main-java-com-wand-lighter-mainactivity-kt"
primary_target: "app/src/main/java/com/wand/lighter/MainActivity.kt"
related_targets: []
---

# Surface brief: Wand Lighter app (all screens)

## Scope and mode
The whole Android app UI (Jetpack Compose + Material 3). Mode: **Operate**. Screens: Lanzar (home), Catálogo, Favoritos, Describir (bottom sheet), Ajustes / Contraseña y seguridad, Aviso de primer uso; advanced mode adds Laboratorio (barrido + registro) and Diagnóstico (solo lectura).

## Audience, job, constraints
Casual owners pick a spell and tap the wand; tinkerers map codes. One hand holds the wand, so primary controls stay within thumb reach. The safety invariants in PRODUCT.md are visible in the UI. **IP guardrail:** no franchise names, crests, house colours, logo typeface, lightning motif or franchise spell names; must never read as the official park app.

## Chosen direction and memorable moment
User-pinned (2026-11-28): "catálogo de tienda de magia con aire de tienda de varitas victoriana", rendition **M · Escaparate de noche**. Memorable moment: a successful cast stamps the ivory ticket.

## Unresolved decisions
- Light scheme: candidate is rendition N (catálogo impreso: grey-green paper, Didone numerals, dotted leaders) as the light variant of the same world.
- How each spell gets a colour or image of its own.
- Community server UX (accounts, moderation, sync).

## Direction contract
THESIS: Wand Lighter is a lit magic-shop window at night, and every effect is a numbered catalog ticket you cast with the wand. It refuses both the generic dark "magic" app (glows, parchment, sparkles) and the stock Material utility.
OWN-WORLD: Bottle-green fascia ground #0F2A22 with surface #163A2F; flat gilt signwriting #C9A54A with no gradient or glow; ivory tickets #F1EADA framed by a double rule; oxblood primary action #7A1E27. Bodoni Moda caps set signage and spell names, Old Standard TT italic sets "Efecto.", and Roboto sets the UI. Material Symbols; standard Material 3 components and navigation.
STORY: The visitor sees which spell will be cast, taps the wand, and the ticket confirms it. Unnamed codes wait in a gilt "Por describir" list until "Describir" turns them into named spells.
FIRST VIEWPORT: Top: gilt WAND LIGHTER fascia with a double rule and the italic "Catálogo de hechizos" line, settings at the right. Below it: a status row (contactless icon, "Acerca la varita para lanzarlo"). Centre: the ivory ticket Nº 10 with name, Efecto line and stats. Then oxblood "Hechizo sorpresa" and gilt-outlined "Cambiar". Then the "Por describir" rows. Bottom: navigation bar Lanzar · Catálogo · Favoritos. The primary action is the physical tap; the on-screen primary action is Hechizo sorpresa.
FORM: User-pinned world rendered as M · Escaparate de noche (not from the rolled list). Signature interaction: on a confirmed ACK the ticket gets a gilt "Lanzado 21:19" stamp line and settles like a hung shop tag in ≤300 ms; state changes happen in place (por describir → descrito); under reduced motion the change is instant. seed: a1f7ba9a52a29a3e
FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance
