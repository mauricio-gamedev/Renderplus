# Renderplus Blender-Inspired Engine Roadmap

This roadmap describes native editor capabilities, not UI placeholders. Each feature is considered delivered only after its domain model, native execution path, persistence, editor interaction, preview behavior, and tests are implemented.

## 0.10 — Material, lighting, and surface foundation
- Implemented: per-face normals, generated planar UVs, procedural GLSL texture patterns, built-in surface shader modes, roughness/metallic/emission controls, directional/point/spot lights, ambient lighting, distance fog, and PSX vertex wobble.
- Remaining: imported image textures, editable UV maps, texture painting, material node graph, shadow maps, HDR image-based lighting, and full PBR rendering.

## 0.11 — Editable mesh and modifier workspace
- Implemented in the 0.12 base: persisted polygon topology for Cube, Plane, Pyramid and Octahedron; all/individual face selection; real face extrusion and inset; polygon fan triangulation; custom-mesh viewport rendering; save/reload; and matching AI native actions.
- Remaining mesh editing: vertex and edge selection/manipulation, edge-loop tools, vertex/edge extrusion, merge/weld, dissolve, bridge, loop cut, knife, normals recalculation, proportional editing and transform gizmos. Current extrusion is region-aware; current inset is one selected face at a time.
- Remaining modifiers: real parameterized Bevel, Catmull-Clark Subdivision Surface, Solidify, Mirror, Array and supported Boolean operations. Each must evaluate actual geometry and persist in an editable modifier stack.
- Bezier/NURBS curve objects, curve editing, bevel profiles, and conversion to meshes.
- Expand topology conversion to all built-in primitives with geometry validation and round-trip tests. This first milestone is a real mesh data foundation, not a complete Blender-equivalent modeling workspace.

## 0.12 — Scene organization and cinematography
- Collections/groups, parent-child hierarchy, local/world transform display, parenting/unparenting, object constraints, visibility/lock controls, and collection-level operations.
- Camera objects with focal length, sensor size, aperture, focus distance, clipping planes, and camera rigs.
- F-curve Graph Editor for object and camera channels, editable handles/interpolation, dope sheet, and timeline markers.

## 0.13 — Character and deformation animation
- Native multipart character assembly from named editable objects is an interim step; complete character creation then adds armature objects, editable bones, parented bone hierarchy, skin weights, bind/unbind, inverse kinematics constraints, and pose mode.
- Keyframed bone transforms, reusable walk/run/idle cycles, retargetable animation clips, shape keys, facial controls, and mesh deformation.
- Character tools are not considered complete until the skinned mesh deforms correctly in the actual renderer and saves/reloads intact.

## 0.14 — Physics and simulation
- Rigid-body objects, mass, collision shapes, gravity, friction, restitution, constraints, deterministic preview bake/cache, and editable simulation settings.
- Particle systems for simple debris/dust/sparks, with bounded mobile performance controls.
- Simulation remains optional and resource-bounded on Android devices.

## 0.15 — Cinematic rendering and post-production
- Shadow maps and soft-shadow options, post-process stack, color grading, bloom, depth of field, motion blur, fog volumes, and PSX-specific dithering/affine texture options.
- Compositing nodes/layers, render passes, shot markers, audio tracks, synchronization, and video sequencing.
- Offline final-frame renderer and MP4 export with resolution/frame-rate presets and progress/cancel support.

## 0.16 — Asset and engine interchange
- GLB/glTF import/export with mesh, UV, material, animation, hierarchy, and supported camera/light preservation.
- Godot project export with scene hierarchy, meshes, materials, animations, cameras, lights, and resource files mapped into native Godot-compatible structures.
- Round-trip tests verify that exported content can be opened and edited in the target tool.

## AI Director integration rule
At every stage, NativeToolCatalog must expose only completed editor operations. The AI may orchestrate only the same functions a human can use in the editor. Unsupported modeling, texturing, rigging, physics, camera, compositing, or export requests must be reported honestly rather than simulated by generated scripts.
