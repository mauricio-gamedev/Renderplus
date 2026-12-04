# Renderplus AI Creator and Native Film Director

## Purpose
The AI is an operator of the editor, not a script generator. It receives a creation request, inspects the registered native tool catalog and a limited summary of the current scene, prepares structured actions, and lets Renderplus validate and execute those actions through its own scene systems.

The model response is data only. Renderplus never executes model-generated source code, scripts, shaders, shell commands, or arbitrary API calls.

## Creation flow
1. The user opens AI Create from the editor top bar or tool shelf and enters a natural-language request.
2. Renderplus sends the prompt and a bounded inventory of the current scene to the configured OpenAI-compatible endpoint. The inventory contains selected object metadata such as IDs, names, primitive types, visibility, transforms, material colors, modifiers, and animation-clip metadata. It does not upload mesh data or project files.
3. The AI receives a catalog generated from the current native enums and registered tool descriptions, including exact names for known kit parts.
4. The model returns a strict JSON plan with at most 24 operations. Unknown operations and unsupported enum values are not executed.
5. NativeToolExecutor resolves existing object IDs/names and kit aliases, applies safe value bounds, then calls Renderplus's existing scene, modifier, material, object-animation, camera-animation, timeline, and film-builder functions.
6. The editor shows an execution report. When the plan creates object or camera motion, playback starts automatically. The resulting scene and keyframes remain editable and can be saved using the regular project workflow.
7. The AI Create dialog keeps its action bar pinned while the prompt and generated plan area scroll independently, so Execute remains reachable on short landscape screens.

## Registered native actions
- `create_primitive`: add an editable Cube, Sphere, Cylinder, Plane, Cone, Torus, Icosphere, Pyramid, Octahedron, or Capsule mesh.
- `add_resource_kit`: add an editable PSX Room, Corridor, Forest, Abandoned Lab, Crypt, or Night Street kit. A kit can be referenced by alias and each known child part can be targeted by name, for example `lab/Reactor Core`.
- `duplicate_object`, `rename_object`, `delete_object`: manage existing scene objects.
- `transform_object`: change position, rotation, and scale.
- `set_material`: use one of the implemented PSX palette colors.
- `set_material_color`: assign a validated editable six-digit hex base color (`#RRGGBB`) to the viewport material tint.
- `set_visibility`: show or hide an object.
- `set_modifier`: toggle the existing Mirror X or Array X modifier.
- `apply_animation`: apply an existing editable whole-object motion preset.
- `set_transform_keyframe`: write an editable object transform keyframe with LINEAR, EASE_IN_OUT, or CONSTANT interpolation. Multiple calls define custom whole-object motion on a timeline clip.
- `set_camera_keyframe`: write an editable preview-camera keyframe with yaw, pitch, distance, target, and interpolation. This works on ordinary animation clips as well as film clips.
- `configure_animation_clip`: set an editable clip's FPS, start/end frame, and loop mode.
- `build_film`: create a 3–8 shot editable storyboard using native scene kits, Icosphere hero placeholders, existing object-animation presets, and camera keyframes. This action must be the only action in its plan.

## Film constraints
- Environment kits: Room, Corridor, Forest Clearing, Abandoned Lab, Crypt, and Night Street.
- Palette values: Default, Stone, Sand, Moss, Water, Crimson, Violet, and Gold.
- Object animation presets: PSX Idle, 360 Turn, Hover, Reveal, Slide In, and Bounce.
- Camera moves: Static, Push In, Pull Out, Orbit, Pan, Tilt, and Track.
- Film shot durations are limited to 3–12 seconds at 24 fps.
- Every environment-kit component and placeholder is a regular scene object, not a baked picture.

## Connection and privacy
- OpenRouter is the default HTTPS endpoint. Another OpenAI-compatible HTTPS endpoint and model ID can be entered.
- The API key is encrypted using Android Keystore AES-GCM and stored in app-private preferences. It is never committed to the repository.
- The prompt and limited scene-object metadata are sent to the configured provider so the model can plan changes against the current scene. Meshes, local project files, and API keys are not included in the request body.
- Provider usage may incur charges under the user's provider account. Renderplus does not bundle API credits.

## Honest current limits
- The AI can only operate actions explicitly registered in NativeToolCatalog and implemented in NativeToolExecutor.
- New resource kits are primitive-based blockouts. They are editable components, not detailed finished assets.
- The current film builder creates Icosphere hero placeholders, not complete human/creature meshes, armatures, skeletal rigs, facial animation, or walk/run cycles.
- Custom animation keyframes currently animate whole-object transforms and the preview camera. Bone animation, mesh deformation, and shape keys are not available yet.
- The editor still lacks full mesh edit/sculpt/topology tools, bevel/subdivision/boolean modifiers, curves, UV editing, texture painting, material nodes, real light objects, physics, F-curve graph editor, compositing, audio tracks, video sequencing, final MP4 export, and GLB/glTF or Godot export.
- Camera keyframes control the current preview camera; this is not yet a full cinematic camera/lens system with depth of field or motion blur.
- Requests requiring missing capabilities must be reported as limited; the AI must not claim that those resources or results were created.
