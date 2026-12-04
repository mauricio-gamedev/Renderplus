# Preset Library — Product and Technical Specification

## Purpose

Renderplus must help people create without requiring them to already know modeling, rigging, animation, materials, lighting, or game logic. Presets are a core creation workflow, not a secondary asset-store feature.

A preset is an editable starting point. Applying one must create normal project content that the user can inspect, change, combine, save, and reuse. A preset must never become a locked result that prevents learning or customization.

## Core experience

1. The user opens **Presets** from the relevant workspace (Animation, Model, Materials, Scene, Game Logic, or UI).
2. The library offers clear categories, search, beginner-friendly descriptions, difficulty labels, and compatibility indicators.
3. The user previews the preset before applying it. Animation previews must play in a preview stage where supported.
4. The user chooses where to apply it: create a new item, add to the current scene, or apply to a selected compatible object. Destructive replacement is never the default.
5. A short guided panel exposes a few understandable controls first (for example speed, height, duration, color, scale, or intensity). Advanced parameters remain available separately.
6. The user applies it, then receives editable native content: keyframes, objects, materials, scene nodes, or visual-logic blocks.
7. Undo must reverse the application as one coherent action. The original source asset must remain untouched unless the user explicitly edits it.

## Preset families

### Animation presets
Starter groups:
- **Locomotion:** idle, walk, run, sprint, crouch, turn in place.
- **Jump and movement:** jump, fall, land, double jump, climb, slide.
- **Actions:** attack, block, dodge, interact, pick up, carry, push, pull, open door.
- **Emotes:** wave, dance, celebrate, point, sit, look around.
- **Camera motion:** smooth orbit, push in, pull back, follow, pan, shake.

Presets must state whether they are looping or one-shot, their intended duration, required rig profile, and whether root motion is used. The preview should communicate the movement before the user commits.

### Model presets
- Primitive starting objects and editable shape combinations.
- Beginner character bases and modular body parts.
- Props such as furniture, tools, containers, doors, pickups, and simple vehicles.
- Modular environment pieces such as walls, floors, stairs, platforms, and fences.
- Style-oriented starting sets such as low-poly, stylized, and simple realistic forms.

Model presets must be editable geometry or clearly documented source assets, not flattened images.

### Material presets
- Wood, stone, concrete, metal, glass, plastic, fabric, leather, and simple skin-like material starting points.
- Stylized palettes such as painted, toon, emissive, and worn surfaces.
- Easy controls for color, roughness, metallic response, transparency, and texture scale.

### Scene and environment presets
- Empty starter layouts, rooms, corridors, forests, small outdoor areas, platforming spaces, and simple test arenas.
- Lighting and camera setups for preview, gameplay, and presentation.
- Each preset should explain its object count and approximate performance cost before insertion.

### Game logic presets
- Character movement starter, camera follow, interactable object, pickup, door, checkpoint, health/damage, basic enemy patrol, trigger zone, simple dialogue, and save point.
- The first implementation should produce editable visual-logic blocks and explain required inputs and connections.
- Presets must declare required components and dependencies, and show missing requirements before applying.

### UI presets
- Main menu, pause menu, settings panel, health bar, inventory slot, interaction prompt, dialogue box, and mobile touch controls.
- Layouts must be touch-first and responsive, with editable text, colors, spacing, and actions.

## Beginner and advanced paths

- **Guided mode:** a small number of visible options, plain-language labels, live preview, and a short explanation of what each control changes.
- **Advanced mode:** full parameter access, timeline/keyframe editing, node/component settings, and explicit compatibility information.
- Switching modes must not discard user changes.
- Tooltips and contextual help should explain specialist terms without interrupting the workflow.

## Animation rig compatibility

Animation presets cannot be blindly applied to arbitrary skeletons. Each animation preset must declare a rig profile and bone mapping requirements. The system should:
- Detect whether the selected object has a compatible skeleton.
- Explain missing or differently named bones in plain language.
- Offer a supported retargeting/mapping workflow when possible.
- Never silently produce a broken animation.
- Keep the original rig and source animation safe during retargeting.

The first humanoid profile should define a documented canonical bone map and root-motion convention. Additional profiles (for example quadruped or stylized non-human rigs) can be added later.

## Preset data model

Every built-in or user-created preset should have a manifest with:
- Stable ID and schema version.
- Display name, category, description, tags, and difficulty.
- Preview reference and optional preview media.
- Content type and required application/editor capability.
- Compatibility requirements (rig profile, object type, engine/runtime version, or required components).
- Parameters with defaults, ranges, units, and beginner-facing labels.
- Dependencies and approximate performance footprint where relevant.
- Provenance, license, author, and attribution metadata.
- A deterministic application operation and a validation step.

Preset content should be versioned independently from the app where practical. Invalid, incompatible, or unsupported manifests must fail safely with an actionable explanation.

## Offline, custom presets, and safety

- The initial built-in preset library should work offline and ship with the app.
- Users should be able to save their own editable project content as a custom preset.
- Importing third-party presets must validate file structure, references, sizes, dependencies, and declared capabilities before use.
- Preset application must not execute arbitrary scripts or code.
- Downloadable libraries can be added later, but core starter presets must not require an account or network connection.

## Quality and acceptance criteria

A preset feature is not complete until:
- The user can find a preset by category or search.
- Preview and compatibility information are visible before application.
- Applying a preset creates editable project content.
- The original object/project data is preserved unless replacement is explicitly requested.
- The application is undoable as one action.
- Guided controls work and advanced mode preserves the same content.
- Missing dependencies and incompatible rigs produce helpful explanations.
- Built-in starter presets work offline.
- Automated tests cover manifest validation, compatibility checks, deterministic application, and undo behavior.

## Delivery order

1. Define the manifest schema and preset catalog service alongside the project/asset model.
2. Implement model and material presets first because they can use the initial primitive and material workflows.
3. Add scene templates after object insertion and scene save/load are stable.
4. Add the rig profile and animation preview/application pipeline before exposing animation presets.
5. Add visual-logic presets after the game-logic graph exists.
6. Add custom preset authoring and optional downloadable catalogs after import validation is in place.

Do not ship fake buttons or showcase preset names as functioning features before the underlying content and application operations exist.
