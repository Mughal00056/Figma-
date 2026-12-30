# PixelForge Studio

A mobile-first UI design editor, auto-layout studio, interactive prototype player, and multi-framework UI-to-code generator built with **Kotlin** and **Jetpack Compose**.

## Architecture

- `core/model` — Unified `DesignDocument` AST (pages, frames, 22+ UI nodes, fills, gradients, shadows, borders, auto layout, constraints, tokens, reusable components, prototype links).
- `core/serialization` — Zero-reflection native `.pfs.json` codec.
- `core/layout` — Recursive Auto Layout (`HORIZONTAL`/`VERTICAL`, `HUG`/`FILL`/`FIXED`, padding, spacing, alignment) & responsive Constraints engine.
- `core/templates` — Built-in templates (*Aether Wallet*, *Sonic Store*, *Forge UI Kit*, *Blank Mobile*).
- `database` — Room persistence (`ProjectEntity`, `AssetEntity`, DAOs, `StudioRepository`).
- `filemanager` — DataStore Preferences, LRU `BitmapMemoryCache` (heap-proportional for 2–4GB RAM devices), zero-permission Photo Picker image import, SVG & custom `.ttf/.otf` font importer.
- `core_ui` & `ui/theme` — Obsidian frosted glass dark theme (`Space Grotesk`, `Inter`, `JetBrains Mono` bundled locally).
- `canvas` — Hardware-accelerated infinite canvas with pinch-to-zoom, pan, rulers, draggable guides, snap-to-grid, smart alignment guides, 8-point resize/rotate handles, and prototype Bezier wiring overlay.
- `layers` / `properties` / `components` / `assets` — Full interactive studio drawers (docked side panels in landscape/tablets, slide-up glass sheets in portrait).
- `codegenerator` — Real AST-driven multi-file UI-to-Code engine for **Jetpack Compose**, **Android XML**, **Flutter Dart**, **HTML5**, **CSS3**, **React JSX**, **React Native**, and **Tailwind CSS**, with syntax highlighting, editing, copy, live regeneration, and ZIP export.
- `prototype` — Full-screen interactive prototype player with transitions, overlays, scrollable frames, and live interactive form controls.
- `export` — Native `android.graphics.Canvas` exporter for **PNG**, **JPG**, **WebP** (1x/2x/3x, optional transparent background), **SVG**, **`.pfs.json`**, and **Project ZIP**.
- `projects` — Projects hub with templates carousel, search, JSON import, live thumbnails, rename/duplicate/delete/export.
- `editor` — `EditorViewModel`, responsive `EditorScreen`, undo/redo stack, auto-save, clipboard, grouping, alignment, and hardware keyboard shortcuts.

## Build Requirements

- Android Studio (AGP 9.1.1+, JDK 11+)
- Min SDK: 24 (supports Android 8.0+ / API 26 seamlessly)
- No broad storage permissions required (uses Android Photo Picker & SAF).
