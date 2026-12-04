# Renderplus animation and PSX short-film workflow

## Current animation foundation
Each scene stores animation clips with a frame range, frames per second, loop setting, and transform keyframes. A keyframe records one scene object's complete transform: position, rotation, and scale.

Supported interpolation:
- LINEAR for constant-rate movement.
- EASE_IN_OUT for smoother starts and stops.
- CONSTANT for stepped changes.

The timeline previews evaluated transforms without overwriting source object data. Applying a preset replaces only the selected object's track in the active clip. Keyframes remain native, editable project data.

## Built-in first-pass presets
- PSX Idle: subtle repeating bob.
- 360 Turn: constant-speed full rotation.
- Hover: gentle up/down motion.
- Dramatic Reveal: scale from small to full size.
- Slide In: move into frame.
- Bounce: two-stage bounce.

These are rigid-object presets and do not require or imply an armature.

## Resource automation
Quick Build creates editable primitive-based blockouts:
- PSX Room.
- PSX Corridor.
- PSX Forest Clearing.

Generated pieces are regular scene objects and can be selected, transformed, duplicated, hidden, deleted, and animated.

## Recommended short-film workflow
1. Generate a room, corridor, or forest blockout.
2. Arrange props and define the composition.
3. Apply PSX Idle, Hover, Slide In, or Reveal to moving props.
4. Add keyframes at story beats.
5. Use additional takes for alternate motion passes.
6. Save before major revisions.

## Not included yet
Bone/armature rigging, mesh deformation, facial animation, camera keyframes, shot cuts, audio sync, PSX material authoring, fog/dithering controls, GLB/glTF interchange, and final video export are later systems.
