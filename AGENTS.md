# Repository working agreement

## Before changing code
1. Read this file and `docs/SESSION_CHECKPOINT.md`.
2. Inspect the current branch, recent commits, project structure, and relevant implementation.
3. Keep changes on a focused feature or fix branch. Never develop directly on `main`.
4. Preserve existing behavior unless the task explicitly changes it.

## Implementation standards
- Android-first, touch-first UX. Optimize for discoverability before exposing advanced controls.
- Keep UI, scene/domain models, persistence, and rendering separated.
- Do not block the main thread with file IO or rendering work.
- Keep rendering lifecycle-aware and release native resources.
- Prefer small, reviewable commits and avoid speculative dependencies.
- Do not add generated binaries, API keys, signing secrets, or user data to the repository.
- Keep user-facing copy concise and accessible.

## Validation and delivery
- Run unit tests and a debug APK build through GitHub Actions for meaningful Android changes.
- Inspect CI results and fix failures before opening a PR as ready.
- Never claim a feature is complete or a build passed unless there is evidence.
- Update `docs/SESSION_CHECKPOINT.md` with implemented work, validation, known gaps, and the exact next step.
- Open a PR into `main`; do not merge without explicit user direction.

## Product constraints
- Renderplus is a complete creation platform target: 3D assets, animation, scenes, and game-authoring workflows.
- The default workflow must work for people with no prior 3D modeling or animation experience.
- The advanced path must remain possible; beginner-friendly must not mean permanently limited.
- GLB/glTF is the planned interchange format. Godot is the first planned external game-engine target.
