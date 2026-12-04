# Renderplus session checkpoint

Updated: 2026-12-03

## Product target
An Android-first creative studio that combines 3D modeling, animation, scene composition, and a path toward complete game creation. The primary differentiator is an approachable workflow for people with no modeling or animation background, with advanced controls available as they grow.

## Repository state
- Repository: `mauricio-gamedev/Renderplus`
- Default branch: `main`
- Development branch: `feat/android-editor-foundation`
- The repository was empty before this bootstrap. There was no previous source code, `AGENTS.md`, or checkpoint to preserve.
- Initial implementation is being added as a feature branch and must be reviewed through a pull request.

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
- [x] Add a minimal scene model and local save/load.
- [ ] Run CI and produce a verified debug APK artifact.
- [ ] Test installation and viewport behavior on a physical Android device.

## Implemented in this branch
To be updated after CI results.

## Known limitations
- The current viewport is a prototype renderer displaying cube primitives only.
- No mesh editing, UVs, materials editor, skeleton/rigging, animation timeline, physics, visual scripting, or in-app game runtime yet.
- GLB export and Godot project export are not implemented.
- Touch orbit/zoom and full editor selection/manipulation are future viewport tasks.

## Exact next steps
1. Verify the GitHub Actions build and unit tests.
2. Fix every CI failure before marking the branch ready.
3. Inspect the generated APK artifact and provide the user with the direct Actions link.
4. After device testing, replace or extend the prototype renderer behind the rendering boundary with Filament and start the primitive/transform tool workflow.
