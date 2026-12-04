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
- Android CI configured for API 37 / AGP 9.1.1 / Gradle 9.3.1, Kotlin 2.5.0, and JDK 17.

## Current validation
- Earlier CI attempts exposed three issues in sequence:
  1. Gradle 8.13 was too old for Kotlin Gradle Plugin 2.5.0.
  2. Kotlin 2.5.0 requires the typed `compilerOptions` DSL instead of legacy `kotlinOptions.jvmTarget`.
  3. The selected current Compose BOM resolves AndroidX artifacts requiring AGP 9.1+ and compileSdk 37+.
- Build configuration was upgraded to AGP 9.1.1, Gradle 9.3.1, API 37, and AGP built-in Kotlin. The new code/build must be validated by CI before claiming success.
- No debug APK is considered verified until a successful CI run uploads `renderplus-debug-apk`.

## Known limitations
- The viewport is an early OpenGL ES implementation, not yet Filament.
- Object selection currently happens through the scene list, not direct tap-to-select in the viewport.
- Only three primitive mesh types are available.
- Transforms currently expose position X/Y/Z, uniform scale, and Y rotation; axis-specific scale and X/Z rotations can follow.
- No editable mesh topology, UVs, PBR material editor, rigging, animation timeline, animation presets, physics, visual scripting, in-app game runtime, GLB export, or Godot export yet.
- Preset library is specified but its runtime catalog is not implemented.

## Exact next steps
1. Inspect the newest CI run for compile, unit-test, and APK packaging results; fix all failures.
2. Verify the APK artifact exists and provide its exact Actions link for installation testing.
3. Replace/extend the prototype renderer with Filament behind the existing rendering boundary.
4. Add first working model/material presets that apply editable project objects.
5. Implement the rig/skeleton and timeline pipeline before exposing animation presets.
6. Add direct viewport selection, transform gizmos, and undo/redo.
