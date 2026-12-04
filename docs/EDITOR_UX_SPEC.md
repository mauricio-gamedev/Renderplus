# Renderplus — Landscape Editor UX Specification

## Product decision

The main creation workspace is a landscape-first 3D editor. It must not look like a portrait mobile form with a square preview card and controls stacked beneath it. The 3D viewport is the primary workspace and must receive the largest continuous area on screen.

The interface may take inspiration from Blender's editor organization and professional 3D workflows, but it must be designed for Android touch input, smaller displays, and beginner discoverability. Do not copy Blender's desktop UI pixel-for-pixel or compress every panel into one phone screen.

## Landscape workspace structure

The default editing workspace is organized into persistent, dockable regions:

1. **Top application bar**
   - Project name and save state.
   - File/project actions, undo, redo, viewport controls, workspace switching, and play/preview where relevant.
   - Compact labels and icons with touch-sized hit targets.

2. **Left tool shelf**
   - Selection, move, rotate, scale, and transform pivot tools.
   - Create object, mesh edit, sculpt, and other context-aware tools as those systems become real.
   - Keep the active tool visually clear; tooltips/help explain specialist terms.

3. **Central 3D viewport**
   - The largest region of the landscape workspace.
   - Use an expansive, resizable canvas rather than a nearly square card.
   - Show a ground grid, world axes/origin, camera framing, and a clear selected-object state.
   - Support orbit, pan, pinch zoom, tap-to-select, focus selected, frame all, and camera reset.
   - Object geometry must be rendered as actual 3D content. A cube primitive is a mesh, not a flat square UI tile.
   - Viewport overlays must remain subtle and must not obstruct the scene.

4. **Right-side editor dock**
   - **Outliner / Scene hierarchy** at the top: objects, collections/groups, visibility, lock, and active selection.
   - **Properties** below: transform, object data, materials, modifiers, and other context-sensitive settings as those features are implemented.
   - Tabs or collapsible sections prevent the panel from becoming crowded on a phone.

5. **Bottom editor area**
   - Timeline and keyframes when working with animation.
   - Asset browser / preset browser when creating or browsing resources.
   - Context-aware switching between timeline, asset browser, node/logic editor, and other future editors.
   - Panels can collapse or expand to give the viewport more space.

## Android interaction principles

- Landscape is the default orientation for the main editing workspace.
- The editor must use available width intelligently and must not retain the current single-column portrait composition in landscape.
- On narrow landscape displays, secondary docks may collapse into slide-out drawers; keep the viewport central and dominant.
- Support both touch gestures and explicit tool buttons. Do not make critical actions gesture-only.
- Controls must have practical touch target sizes and readable labels.
- Panels should be resizable or collapsible, with sensible saved defaults.
- The user can switch between guided and advanced workflows without losing edits.
- The layout must account for system bars, cutouts, camera islands, and safe insets.

## Resource and tool organization

A professional editor must expose a coherent creation toolset, not just three primitive buttons below the viewport.

Planned resource and creation categories:
- **Objects:** cube, sphere, cylinder, plane, cone, torus, text, and later editable mesh primitives.
- **Modeling:** select, extrude, inset, bevel, loop cut, merge, proportional editing, and mesh selection modes when topology editing exists.
- **Transforms:** move, rotate, scale, axis constraints, numeric entry, pivot/origin controls, and transform gizmos.
- **Materials:** base color, roughness, metallic response, transparency, texture slots, and material presets.
- **Lighting and cameras:** point/spot/directional lights, environment lighting, camera creation and framing.
- **Assets and presets:** built-in offline starter models, materials, environments, UI elements, and editable templates.
- **Animation:** timeline, playhead, keyframes, interpolation, playback controls, rig profiles, and compatible animation presets.
- **Game creation:** scene components, triggers, interaction, visual logic, and export tools as those systems arrive.

Do not show inert or fake controls. A tool appears as available only when its underlying operation exists. Planned categories can be shown as clearly marked future work only if doing so helps the user understand the roadmap; they must never masquerade as functional controls.

## Beginner-friendly experience

- A beginner can add and arrange objects without knowing 3D terminology.
- The active selection and transform are always apparent.
- Guided actions use plain language, small step sequences, presets, and a visible result preview.
- Advanced properties are available in contextual panels without overwhelming the default workspace.
- Presets create editable project content and can be changed after application.

## Responsive layout acceptance criteria

The landscape editor is not ready until:
- The app opens the main editor in landscape orientation.
- The central viewport is visibly wider than it is tall on a landscape phone.
- The viewport gets the majority of available workspace area.
- The tool shelf is separate from the viewport, not a row of only three primitive buttons below it.
- Outliner and properties are in an organized side dock or collapsible drawer.
- The bottom editor can show timeline/keyframes or asset browser when supported.
- Touch controls work without accidental panel interactions.
- The selected object, transforms, and current tool remain clear.
- The layout adapts to smaller landscape widths and safe insets.
- Screenshot review is performed on an actual landscape Android display before accepting the UI milestone.

## Delivery order

1. Replace the current portrait single-column Compose screen with the landscape docked workspace shell.
2. Set landscape orientation for the editor and validate safe insets on phones.
3. Expand the viewport layout and add grid, world axes, focus/frame controls, and object-selection feedback.
4. Move scene hierarchy and transform properties into the right dock.
5. Create collapsible bottom editors for the asset/preset browser and the future animation timeline.
6. Add tools only as corresponding model/rendering operations are implemented.
7. Review screenshots from a real landscape device and refine density, readability, and touch targets.

## Current status

The 0.3.0 implementation now opens in landscape with a left creation shelf, central viewport, right Outliner/Properties dock, ground grid/world axes, one-finger orbit, two-finger pan and pinch zoom, and project save/reload controls. The bottom animation timeline/asset browser, direct viewport selection, transform gizmos, dock resizing, and screenshot review on a physical landscape device remain future work. CI validation for this implementation is pending.
