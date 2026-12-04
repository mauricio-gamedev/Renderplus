# Renderplus AI Creator and Native Film Director

## Purpose
The AI is an operator of the editor, not a script generator. It receives a creation request, inspects the registered native tool catalog and a limited summary of the current scene, prepares structured actions, and lets Renderplus validate and execute those actions through its own scene systems.

The model response is data only. Renderplus never executes model-generated source code, scripts, shaders, shell commands, or arbitrary API calls.

## Creation flow
1. The user opens AI Create from the editor top bar or tool shelf and enters a natural-language request.
2. Renderplus sends the prompt and a bounded inventory of the current scene to the configured OpenAI-compatible endpoint. The inventory contains object IDs, names, primitive types, visibility, transforms, material and texture presets, shader mode, roughness/metallic values, modifiers, lights, render settings, and animation-clip metadata. It does not upload mesh data or project files.
3. The AI receives a catalog generated from the current native enums and registered tool descriptions, including exact names for known kit parts.
4. The model returns a strict JSON plan with at most 24 operations. Unknown operations and unsupported enum values are not executed.
5. NativeToolExecutor resolves existing object IDs/names and kit aliases, applies safe value bounds, then calls Renderplus's own scene, modifier, material, light, environment, object-animation, camera-animation, timeline, and film-builder functions.
6. The editor shows an execution report. When the plan creates object or camera motion, playback starts automatically. The resulting scene, materials, lights, and keyframes remain editable and can be saved through the regular project workflow.

## Provider response handling and progress
- Provider JSON is parsed defensively through `JSONTokener`; root `null`, empty content, invalid JSON, unsupported response envelopes, and missing operations produce readable errors instead of the Android JSONObject conversion exception.
- Null optional fields, null action entries, null shot entries, and `arguments: null` are handled safely. When arguments are null, the parser uses operation-level parameters as a compatibility fallback. Stringified JSON arguments and message-level parsed JSON are supported.
- The planner displays an animated progress indicator and descriptive phases for request validation, scene inventory, provider request/wait, response parsing and plan validation.
- Execution displays the completed/total native operation count and the current operation description. Scene state is committed after native execution completes.

## Editable polygon mesh foundation (0.12)
- Cube, Plane, Pyramid and Octahedron can be converted into persisted polygon vertex/face topology.
- The editor supports select-all faces, cycle through individual faces, extrude, inset and triangulate selected polygons; selected faces are highlighted in the viewport.
- AI can convert objects, select exact zero-based face indices, extrude, inset and triangulate through the same NativeToolExecutor and scene operations.
- Editable topology is persisted in scene JSON schema version 9 and rendered as custom mesh geometry after reload.
- Other primitive conversions are explicitly rejected until their topology conversion is implemented. Character requests are currently assembled from multiple separately editable primitive objects; this is not bone rigging or skinning.

## Registered native actions
- `create_primitive`: add an editable Cube, Sphere, Cylinder, Plane, Cone, Torus, Icosphere, Pyramid, Octahedron, or Capsule mesh.
- `add_resource_kit`: add an editable PSX Room, Corridor, Forest, Abandoned Lab, Crypt, or Night Street kit. A kit can be referenced by alias and each known child part can be targeted by name.
- `duplicate_object`, `rename_object`, `delete_object`: manage existing scene objects.
- `transform_object`: change position, rotation, and scale.
- `set_material`, `set_material_color`: use PSX palette or validated custom base colors.
- `configure_material`: set a procedural UV texture preset, built-in shader mode, texture scale/strength, roughness, metallic response, emission, and per-object vertex wobble.
- `add_light`, `update_light`, `delete_light`: create and edit directional, point, and spot lights. The current real-time preview evaluates up to four enabled lights.
- `configure_render_settings`: configure scene ambient lighting, distance fog, and PSX vertex wobble.
- `set_visibility`: show or hide an object.
- `make_editable_mesh`: convert a supported primitive to editable polygon topology.
- `select_mesh_faces`: select explicit zero-based polygon face indices.
- `extrude_mesh`, `inset_mesh`, `subdivide_mesh`: change geometry on selected polygons. `subdivide_mesh` currently means fan triangulation, not Catmull-Clark subdivision.
- `set_modifier`: toggle the existing Mirror X or Array X modifier.
- `apply_animation`: apply an existing editable whole-object motion preset.
- `set_transform_keyframe`: write an editable object transform keyframe with LINEAR, EASE_IN_OUT, or CONSTANT interpolation.
- `set_camera_keyframe`: write an editable preview-camera keyframe with yaw, pitch, distance, target, and interpolation.
- `configure_animation_clip`: set an editable clip's FPS, start/end frame, and loop mode.
- `build_film`: create a 3–8 shot editable storyboard using native scene kits, Icosphere hero placeholders, existing object-animation presets, and camera keyframes. It must be the first action in a plan; later actions may finish materials, lights, camera and animation on the created scene.

## Material and lighting engine (0.10)
- Mesh vertices now carry per-face normals and automatically generated planar UV coordinates.
- The OpenGL ES preview shader supports procedural patterns: PSX checker, brick, stone, rust, wood grain, concrete, grime, and coarse fabric.
- Built-in shader styles: Standard diffuse/specular, Unlit, Toon, Emissive, PSX Dither, and Rim highlight.
- Surface controls: roughness, metallic response, base color, emission color/strength, texture scale/strength.
- Directional, point, and spot light calculations run per fragment. Up to four enabled lights are evaluated in a frame.
- Scene ambient lighting, distance fog, and PSX-style vertex wobble are applied by the same renderer.
- The selected surface and scene-light properties are persisted in scene schema version 8.

## Preview renderer compatibility
- The renderer queries the GPU's fragment-uniform budget at startup.
- It tries the four-light profile at 32 or more fragment uniform vectors, the two-light profile at 24–31, and a no-dynamic-light compatibility profile below 24.
- When an advanced shader fails to compile/link, the next compatibility profile is attempted. A minimal geometry/material-tint shader is the final fallback.
- GPU renderer name, GLES version, uniform budget, and shader failures are logged under `RenderplusGL`.
- The basic final fallback preserves editor launch and geometry preview but does not provide procedural textures or scene lighting. A successful CI build does not substitute for physical-device shader verification.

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
- The texture system currently creates procedural surface patterns in GLSL. It does not yet import image files, paint textures, provide a UV unwrap/editor, or create user-defined material node graphs.
- Built-in GLSL styles are fixed native shader modes; the model does not generate or compile custom shader source. The surface response is a real-time diffuse/specular approximation, not a complete physically based renderer.
- Lights affect per-fragment shading, but shadow mapping, soft shadows, volumetric lighting, HDR environment maps, and advanced cinematic lighting are not implemented.
- Resource kits are primitive-based blockouts, not detailed finished assets. The current film builder still creates Icosphere hero placeholders.
- Character mesh authoring, armatures, skin weights, skeletal/facial animation, mesh deformation, shape keys, sculpt/edit topology, bevel/subdivision/boolean modifiers, curves, physics, F-curve Graph Editor, compositing, audio tracks, video sequencing, final MP4 export, and GLB/glTF or Godot export remain future work.
- Camera keyframes control the current preview camera; this is not yet a full lens system with depth of field or motion blur.
- Requests requiring missing capabilities must be reported as limited; the AI must not claim those resources or results were created.
