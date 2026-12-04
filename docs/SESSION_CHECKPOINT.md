# Renderplus session checkpoint

Updated: 2026-12-03

## Product target
An Android-first creative studio for 3D modeling, animation, scene composition, and complete game creation. The main differentiator is a beginner-friendly workflow that still allows advanced editing.

## Repository
- Repository: `mauricio-gamedev/Renderplus`
- Default branch: `main`
- Development branch: `feat/android-editor-foundation`
- Pull request: #1 — https://github.com/mauricio-gamedev/Renderplus/pull/1 (draft)
- The repository was initially empty. `AGENTS.md` is the working agreement.
- Never develop directly on `main`.

## New UI requirement — landscape Blender-inspired editor
- The main editor must be landscape-first, not the current portrait single-column screen.
- The central 3D viewport must dominate the workspace and be clearly wider than tall.
- Use a left tool shelf, right Outliner/Properties dock, top application bar, and collapsible bottom Timeline/Asset Browser.
- Design for Android touch and beginner clarity; take inspiration from Blender's workspace organization without copying its desktop UI.
- Add grid/world axes, clear selection, viewport orbit/pan/zoom/focus, and practical transform tools as the renderer supports them.
- Modeling, material, lighting, camera, asset, animation, and game-creation tools should live in organized contextual panels. Do not show nonfunctional controls.
- Full UI specification: `docs/EDITOR_UX_SPEC.md`. This is a requirement; current APK remains portrait until implemented.

## Product requirements
- Guided and advanced workflows for the same editable content.
- Preset library across animation, models, materials, scenes/environments, game logic, and UI.
- Presets must be previewable, non-destructive, editable after application, undoable, and work offline for built-in starter content.
- Animation presets must declare rig compatibility, root-motion and loop/one-shot behavior. Do not apply unsupported animation to an arbitrary skeleton.
- Full specification: `docs/PRESET_LIBRARY_SPEC.md`.

## Technology direction
- Kotlin + Jetpack Compose for Android.
- Google Filament is the planned production rendering engine. A small OpenGL ES renderer currently provides the early viewport while Filament is not yet integrated.
- Project/domain model and persistence remain separate from rendering and UI.
- GLB/glTF is the planned 3D interchange format.
- Godot is the first planned external game-engine target.
- GitHub Actions is the build/test source of truth.

## Implemented now
- Android application package: `io.astromg01.renderplus`.
- Dark, touch-first Compose editor UI.
- OpenGL ES viewport with cube, sphere, and cylinder meshes.
- One-finger orbit camera controls and two-finger pinch zoom, plus camera reset.
- Selectable scene object list.
- Add cube, sphere, and cylinder objects.
- Editable position X/Y/Z, uniform scale, and Y rotation controls.
- Delete selected object.
- Versioned local JSON save/load, preserving primitive types and transforms while reading older files with cube defaults.
- Unit tests for scene creation, adding primitives, transforms, and deletion.
- Preset library requirements and detailed specification are documented; runtime presets are not implemented yet.

## Build configuration and validation history
- Kotlin Gradle Plugin 2.5.0 requires the typed `compilerOptions` DSL and Gradle 8.14 or newer.
- The initial use of Compose BOM 2026.11.01 pulled Compose/AndroidX artifacts requiring API 37 and AGP 9.1+; the hosted SDK Manager could not locate API 37 even on preview channel.
- Build has therefore been pinned back to a stable API 36 compatible stack: AGP 8.13.2, Kotlin/Compose compiler plugin 2.5.0, Gradle 8.14.3, Compose BOM 2026.06.01, Activity Compose 1.12.4, Lifecycle Runtime Compose 2.10.0, JDK 17.
- CI is configured to install stable Android API 36 and build-tools 36.0.0, run unit tests, assemble a debug APK, and upload `renderplus-debug-apk`.
- Earlier CI attempts failed in toolchain/SDK setup. Do not claim the build is fixed until the latest run reports success and the APK artifact exists.

## Known limitations
- The viewport is an early OpenGL ES implementation, not yet Filament.
- Object selection currently happens through the scene list, not direct tap-to-select in the viewport.
- Only three primitive mesh types are available.
- Transforms currently expose position X/Y/Z, uniform scale, and Y rotation; axis-specific scale and X/Z rotations can follow.
- No editable mesh topology, UVs, PBR material editor, rigging, animation timeline, animation presets, physics, visual scripting, in-app game runtime, GLB export, or Godot export yet.
- Preset library is specified but its runtime catalog is not implemented.

## Exact next steps
1. Verify the newest CI run for dependency resolution, Kotlin compilation, unit tests, and APK packaging.
2. Fix all source/build errors and repeat CI until successful.
3. Verify the `renderplus-debug-apk` artifact exists and provide the exact Actions link for installation testing.
4. Replace/extend the prototype renderer with Filament behind the rendering boundary.
5. Add working model/material presets that apply editable project objects.
6. Implement rig/skeleton and timeline before exposing animation presets.
7. Add direct viewport selection, transform gizmos, and undo/redo.
