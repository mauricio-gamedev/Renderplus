# Renderplus

Renderplus is an Android-first creative studio for building 3D assets, animations, scenes, and eventually complete games from a touch-first workflow.

The product is designed for beginners first without blocking advanced workflows as users grow.

## Product direction

- **3D creation:** primitives, mesh editing, materials, textures, and asset organization.
- **Animation:** assisted rigging, reusable motions, keyframes, and timeline editing.
- **Scene building:** cameras, lighting, environment composition, and reusable objects.
- **Game creation:** scene logic, physics, collisions, visual scripting, playtesting, and export.
- **Interoperability:** GLB/glTF asset exchange and Godot project export as the first game-engine target.

## Android technology direction

- Kotlin and Jetpack Compose for the touch-first application UI.
- Google Filament for real-time 3D rendering.
- GLB/glTF as the primary interchange format for 3D assets.
- A modular application architecture, introduced when module boundaries are useful and testable.
- GitHub Actions for repeatable builds and automated checks.

## Beginner-friendly preset library

Renderplus will include editable starter presets across animation, models, materials, environments, game logic, and UI. Users will be able to preview a preset, apply it safely, and continue editing the resulting native project content. Built-in starter presets are planned to work offline. See [docs/PRESET_LIBRARY_SPEC.md](docs/PRESET_LIBRARY_SPEC.md) for the product and technical specification.

## Development principles

1. Make the common path discoverable for users without 3D experience.
2. Keep advanced controls available without overwhelming the default interface.
3. Treat the 3D viewport, project model, and file format as core foundations.
4. Preserve project data and make destructive operations reversible.
5. Keep rendering and other expensive work away from the main UI thread.
6. Validate every meaningful change with automated checks and a device-installable build.

## Current status

The repository has been bootstrapped. The active implementation checkpoint is in [docs/SESSION_CHECKPOINT.md](docs/SESSION_CHECKPOINT.md).

## Planned first milestone

An Android editor shell with a responsive 3D viewport, basic scene objects, selection and transforms, project saving, and GLB export. These capabilities will be delivered incrementally; a feature is not considered complete until implemented and verified.
