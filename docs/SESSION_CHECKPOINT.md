# Renderplus session checkpoint

Updated: 2026-12-03

## New product requirement — preset library
- The app must provide editable starter presets so beginners can create without already knowing the workflow.
- Preset families: animation, models, materials, scenes/environments, game logic, and UI.
- Users must be able to preview, apply non-destructively, customize beginner-facing controls, switch to advanced settings, undo, and save custom presets.
- Animation presets must declare loop/one-shot behavior, duration, rig compatibility, bone mapping, and root-motion requirements. No silent broken retargeting.
- Built-in starter content must work offline; imported presets must be validated and must not execute arbitrary code.
- Detailed spec: `docs/PRESET_LIBRARY_SPEC.md`.

## Product target
An Android-first creative studio that combines 3D modeling, animation, scene composition, and a path toward complete game creation. The primary differentiator is an approachable workflow for people with no modeling or animation background, with advanced controls available as they grow.

## Repository state
- Repository: `mauricio-gamedev/Renderplus`
- Default branch: `main`
- Development branch: `feat/android-editor-foundation`
- Pull request: #1 — https://github.com/mauricio-gamedev/Renderplus/pull/1 (draft)
- The repository was empty before this bootstrap. There was no previous source code, `AGENTS.md`, or checkpoint to preserve.
- `main` contains the bootstrap README; implementation changes are isolated on the feature branch.

## Technical direction
- Kotlin + Jetpack Compose for the Android application and touch-first interface.
- A dedicated rendering boundary. The first viewport is a lightweight OpenGL ES prototype; Filament is the planned production renderer once its asset/material pipeline is introduced.
- A domain scene document separate from UI and rendering.
- Local project persistence for early milestones.
- GLB/glTF interchange and Godot project export are planned, not yet implemented.
- GitHub Actions is the source of truth for repeatable build and unit-test validation.

## Current milestone
**M0 — Android editor foundation**
- [x] Establish project documentation and contribution rules.
- [x] Create Android app skeleton and CI workflow.
- [x] Add an interactive 3D preview prototype.
- [x] Add a minimal scene model and local JSON save/load.
- [x] Add unit tests for scene document behavior.
- [ ] Pass CI and produce a verified debug APK artifact.
- [ ] Test installation and viewport behavior on a physical Android device.

## Implemented in this branch
- Android application package: `io.astromg01.renderplus`.
- Compose editor shell with a dark visual theme and responsive workspace layout.
- OpenGL ES preview with a rotating 3D cube.
- Add-cube interaction and scene object count/list.
- Scene save/load in app-private storage using a versioned JSON document.
- Unit tests for starter scene, object addition, and empty scenes.
- GitHub Actions workflow for tests, debug APK assembly, and artifact upload.
- Repository working agreement in `AGENTS.md`.

## Validation history
- First CI attempt failed before compilation because Kotlin Gradle Plugin 2.5.0 requires Gradle 8.14 or newer while the workflow initially installed Gradle 8.13.
- Workflow corrected to Gradle 8.14.3 and `actions/setup-java@v5`.
- Rerun for commit `c17fb4e1792bcfcd560a9de7f11a635467793039` was observed in progress at the last check. Do not report the build as passing until a completed successful run and uploaded APK artifact are visible.

## Preset library status
- [x] Product/technical specification created in `docs/PRESET_LIBRARY_SPEC.md`.
- [ ] Preset manifest schema and catalog service.
- [ ] Working model/material presets.
- [ ] Rig profiles, animation previews, and working animation presets.
- [ ] Scene, game-logic, and UI preset families.
- No preset feature is implemented in the current APK yet.

## Known limitations
- The current viewport is a prototype renderer displaying cube primitives only.
- No mesh editing, UVs, materials editor, skeleton/rigging, animation timeline, physics, visual scripting, or in-app game runtime yet.
- GLB export and Godot project export are not implemented.
- Touch orbit/zoom and full editor selection/manipulation are future viewport tasks.
- Filament is not yet a runtime dependency; it is the planned production rendering engine.

## Exact next steps
1. Check the newest GitHub Actions run for the latest feature-branch commit.
2. Fix all compile/test failures and repeat CI until successful.
3. Verify that the `renderplus-debug-apk` artifact was uploaded.
4. Provide the exact Actions artifact link for physical-device testing.
5. After device testing, integrate Filament behind the rendering boundary and implement camera orbit/zoom, object selection, transforms, and additional primitives.
6. Implement the preset catalog/manifest foundation, then ship working model and material presets before animation presets. Animation presets must wait for the rig/skeleton and timeline pipeline.
