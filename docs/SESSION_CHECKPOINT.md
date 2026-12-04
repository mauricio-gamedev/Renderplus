# Renderplus session checkpoint

Updated: 2026-12-04

## Product target
An Android-first creative studio for 3D modeling, animation, scene composition, and complete game creation. The main differentiator is a beginner-friendly workflow that still allows advanced editing.

## Repository
- Repository: `mauricio-gamedev/Renderplus`
- Default branch: `main`
- Development branch: `feat/android-editor-foundation`
- Pull request: #1 — https://github.com/mauricio-gamedev/Renderplus/pull/1 (draft)
- The repository was initially empty. `AGENTS.md` is the working agreement.
- Never develop directly on `main`.

## Implemented editor UX — version 0.4.0
- App main activity is fixed to landscape orientation.
- Compose root now applies safe-drawing system insets so status notifications/status bar and the landscape navigation area do not overlap the editor.
- Main workspace uses responsive dock sizing based on available width; toolbar, shelf, labels, and control rows were compacted to prevent clipping and wrapping.
- The previous portrait single-column screen has been replaced by a professional, touch-first editor workspace.
- Top application bar: project name, save state, view reset, reload, and save.
- Left creation shelf: functional cube, sphere, cylinder, plane, cone, and torus creation plus camera reset.
- Central viewport: uses the majority of available width and is no longer a square preview card.
- Right dock: selectable Outliner and Properties panel with visibility toggles, transform controls, duplication, reset transform, and object deletion.
- Direct viewport taps select the projected scene object; tapping blank viewport space clears selection.
- Focus action moves the viewport target to the selected object.
- Transform properties now include position X/Y/Z, rotation X/Y/Z, uniform size, and independent scale X/Y/Z.
- OpenGL ES viewport now draws a ground grid and colored world axes.
- Touch controls: one-finger orbit, two-finger pan, pinch zoom, and camera reset.
- Project persistence retains the existing scene format and transform data.
- App version updated to `0.4.0`, versionCode 4.
- Scene document format updated to version 3; old project files load with defaults for the newly added per-axis scale and visibility fields.
- Added unit tests for all six primitives, object duplication, and visibility toggling.
- The bottom animation timeline and asset/preset browser are not implemented yet and are intentionally not represented by fake controls.

## Product requirements
- Guided and advanced workflows for the same editable content.
- Preset library across animation, models, materials, scenes/environments, game logic, and UI.
- Presets must be previewable, non-destructive, editable after application, undoable, and work offline for built-in starter content.
- Animation presets must declare rig compatibility, root-motion and loop/one-shot behavior. Do not apply unsupported animation to an arbitrary skeleton.
- Full specification: `docs/PRESET_LIBRARY_SPEC.md`.

## UI specification
- The current layout follows the landscape workspace direction in `docs/EDITOR_UX_SPEC.md`.
- It is inspired by Blender's workspace organization but intentionally adapted to Android touch input and smaller displays.
- A physical-device landscape screenshot review is still required before considering the UI milestone accepted.

## Technology direction
- Kotlin + Jetpack Compose for Android.
- Google Filament is the planned production rendering engine. The current viewport remains an early OpenGL ES implementation.
- Project/domain model and persistence remain separate from rendering and UI.
- GLB/glTF is the planned 3D interchange format.
- Godot is the first planned external game-engine target.
- GitHub Actions is the build/test source of truth.

## Build configuration and validation
- Stable API 36 toolchain: AGP 8.13.2, Kotlin/Compose compiler plugin 2.5.0, Gradle 8.14.3, Compose BOM 2026.06.01, Activity Compose 1.12.4, Lifecycle Runtime Compose 2.10.0, JDK 17.
- The prior code state (commit `49919c1`) passed unit tests and debug APK assembly in GitHub Actions.
- The landscape editor code is in commit `55cf8f5b12a85e5e929a3dad4194e0b2e7cd32de`; the two-finger centroid return fix is in commit `554fa908de8bfcb7ee00f97a8d947dc57449cbe6`.
- CI for the 0.3.0 landscape implementation (commit `554fa908de8bfcb7ee00f97a8d947dc57449cbe6`) passed.
- Version 0.4.0 implementation is commit `861acc75673c0ea488a725626670f74cba20e316`. Its first CI run failed at Kotlin compilation because `WindowInsets.safeDrawing` was used without importing the extension; unit tests and APK assembly did not start. The missing import was added in commit `f198bda74613a44cebfb8a1d61d394140c18e08e`. A new CI run is queued; do not claim the APK is verified until unit tests pass, APK assembly succeeds, and the `renderplus-debug-apk` artifact is confirmed.
- A successful CI build does not replace installation and interaction testing on a physical Android device.

## Known limitations
- Filament is not integrated yet; the viewport still uses OpenGL ES.
- Object selection currently happens through the Outliner, not direct tap-to-select in the viewport.
- Six primitives are available: cube, sphere, cylinder, plane, cone, and torus.
- Transform properties currently expose position X/Y/Z, uniform scale, and Y rotation; axis-specific scale and X/Z rotations can follow.
- No editable mesh topology, UVs, PBR material editor, rigging, animation timeline, animation presets, physics, visual scripting, in-app game runtime, GLB export, or Godot export yet.
- Preset library is specified but its runtime catalog is not implemented.
- No new 0.4.0 physical-device screenshot review has been completed. Responsive sizing and insets are validated by source/CI, but need device verification.

## Exact next steps
1. Inspect CI for commit `f198bda74613a44cebfb8a1d61d394140c18e` after the safeDrawing import fix; fix any remaining compile/test/build errors and verify the APK artifact.
2. Install 0.4.0 and review safe insets, label clipping, dock sizing, selection accuracy, and gesture behavior on a physical landscape Android device.
3. Add direct transform gizmos and undo/redo.
4. Integrate Filament behind the rendering boundary.
5. Add working model/material presets, then build the rig/skeleton and animation timeline before exposing animation presets.
6. Continue toward physics, visual logic, game runtime, GLB/glTF export, and Godot export.
