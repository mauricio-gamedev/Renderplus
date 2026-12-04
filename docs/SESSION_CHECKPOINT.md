# Renderplus session checkpoint

Updated: 2026-12-04

## Product target
Renderplus is an Android-first creation studio for 3D modeling, animation, scene composition, short-film production, and game authoring. The first production goal is a well-composed short film with PS1/PSX-inspired low-poly graphics and atmosphere.

## Repository and workflow
- Repository: https://github.com/mauricio-gamedev/Renderplus
- Default branch: main
- Development branch: feat/android-editor-foundation
- Pull request: #1 (draft): https://github.com/mauricio-gamedev/Renderplus/pull/1
- Never develop directly on main.
- Keep UI, scene/domain models, persistence, and rendering separated.
- Do not merge the PR without explicit user direction.
- GitHub Actions is the source of truth for tests and debug APK generation.

## Verified 0.4.0 baseline
- CI run 47252093318 passed unit tests and debug APK assembly.
- Artifact renderplus-debug-apk exists for that successful run; it is a debug APK, not a signed release.
- The device-tested 0.4.0 editor includes landscape docking, six primitives, transforms, visibility, duplication, selection, and local save/reload.
- The preview renderer is still OpenGL ES; Filament is not integrated.

## 0.5.0 implementation in this change
- Persistent animation clips with fps, frame range, loop state, object-transform keyframes, and LINEAR / EASE_IN_OUT / CONSTANT interpolation.
- Real-time preview evaluates keyframed transforms into the OpenGL viewport without overwriting the base scene objects.
- Timeline supports scrubbing, playback, keyframe create/remove, additional takes, and editable presets.
- Animation presets: PSX Idle, 360 Turn, Hover, Dramatic Reveal, Slide In, and Bounce.
- Quick Build resource kits: PSX Room, PSX Corridor, and PSX Forest Clearing. Each kit creates regular editable scene objects.
- Project JSON format advances to version 4 and loads earlier version-3 scenes with a default empty Take 01.
- Adaptive landscape workspace adds a width-based dock layout, automatic scale and user scale controls.
- New tests cover transform capture/replacement, interpolation, presets, track cleanup, preview sampling, and procedural blockout kits.

## Honest scope boundaries
- The first animation implementation animates whole-object transforms. It is not bone/armature rigging, facial animation, mesh deformation, or camera keyframing.
- Quick Build creates primitive-based blockouts, not finished detailed or textured art.
- PSX affine texture warping, fog, vertex wobble, low-resolution framebuffer, material/palette authoring, audio sync, shot cuts, compositing, final video rendering, GLB/glTF export, and Godot export remain future work.
- A successful CI build still requires install and interaction testing on a physical Android device.

## Exact next steps
1. Initial 0.5.0 CI run 47255788587 failed during Kotlin compilation because RenderplusStudioScreen did not import the addResourcePreset extension. The import is corrected in the follow-up commit. Unit tests and APK assembly were skipped on the failed run; rerun CI and verify both before distributing the APK.
2. Test playback, scrubbing, keyframe add/remove, presets, save/reload, Quick Build kits, and UI scale on a physical landscape phone.
3. Tune actual device density, typography, dock widths, timeline height, and safe insets from screenshots.
4. Add per-object materials and PSX renderer controls (fog, vertex wobble, low internal resolution, nearest filtering).
5. Implement camera paths/keyframes, then skeletal rigs, bone animation, and rig-compatible motion presets.
6. Add shot/scene editing, audio tracks, exportable animation data, GLB/glTF, and final video rendering.
7. Continue game-authoring: components, physics, visual logic, in-app runtime, and Godot project export.
