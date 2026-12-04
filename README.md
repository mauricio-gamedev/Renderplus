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
- OpenGL ES for the current preview renderer; Google Filament remains a future renderer evaluation, not an integrated dependency.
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

The active Android editor includes a landscape 3D viewport, editable Cube, Sphere, Cylinder, Plane, Cone, Torus, Icosphere, Pyramid, Octahedron, and Capsule meshes, transforms, procedural UV surface patterns, built-in GLSL shader styles, roughness/metallic/emission controls, directional/point/spot lights, ambient lighting, distance fog, PSX vertex wobble, animation clips and keyframes, configurable timeline playback, camera keyframes, Mirror X and Array X modifiers, and local scene persistence.

The AI Create workflow uses a defensive null-safe provider parser and shows animated planning/execution progress with the current phase and completed native-operation count. The AI Create workflow uses OpenRouter or another OpenAI-compatible HTTPS endpoint. It receives a catalog of implemented Renderplus operations and a limited scene-object inventory, returns a validated action plan, and executes approved operations through native scene functions. It does not generate or execute scripts. Current AI actions include primitive creation, editable environment kits with per-part aliases, object management and transforms, palette or custom hex materials, procedural texture and shader selection, surface response, scene lights, ambient/fog/vertex-wobble settings, visibility, existing modifiers, preset animation, custom object and camera keyframes, timeline configuration, editable polygon conversion/face selection/extrude/inset/triangulation, and short-film blockout construction. Executing a plan with motion starts the preview automatically.

The current six starter environments are Room, Corridor, Forest Clearing, Abandoned Lab, Crypt, and Night Street. They are editable primitive blockouts rather than finished assets. The first editable-mesh workspace supports conversion of Cube, Plane, Pyramid and Octahedron to persisted polygon topology, all/individual face selection, region-aware extrusion, single-face inset, and triangulation of selected polygons. Those operations are available to the human editor and AI. The AI is instructed to assemble requested creatures from separate named native objects and animate their whole-object transforms, without claiming skeletal rigging. This is an initial topology foundation, not a full vertex/edge modeling or sculpting suite. UV unwrap/paint and imported image texture libraries, Bezier/NURBS curves, real Bevel/Catmull-Clark/Solidify/Boolean modifiers, armatures, skinning, IK, skeletal/facial animation, shape keys, physics, shadow maps, compositor, audio/video sequencing, final MP4 export, GLB/glTF import/export and Godot project export remain on the engine roadmap. The current procedural texture and GLSL surface system is not a complete PBR or node-material system.

The preview renderer queries the GPU fragment-uniform limit and selects a 4-light, 2-light, no-dynamic-light, or basic-safe shader profile. Shader compilation/link failures are logged with GPU and GLES details instead of immediately terminating the renderer. See [docs/SESSION_CHECKPOINT.md](docs/SESSION_CHECKPOINT.md).

The active implementation checkpoint, test status, known gaps, and next steps are recorded in [docs/SESSION_CHECKPOINT.md](docs/SESSION_CHECKPOINT.md). A feature is not considered complete until implemented and verified.
