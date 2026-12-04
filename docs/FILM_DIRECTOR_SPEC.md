# Renderplus Film Director

## Purpose
Turn a natural-language short-film brief into an editable Renderplus storyboard and native 3D scene. The AI is a director/planner only; it is not permitted to generate executable source code, scripts, shaders, or project files.

## Data flow
1. The user enters a short-film brief in the Director panel.
2. Renderplus sends only that text to the configured OpenAI-compatible Chat Completions endpoint.
3. The response must be JSON describing 3–8 shots. Every action is restricted to enums already implemented in Renderplus.
4. Kotlin validates and clamps the plan, rejecting incomplete shot lists.
5. The native FilmSceneBuilder creates editable primitive blockouts, hero placeholders, materials, object animation keyframes, and camera keyframes.
6. The storyboard and animation data are saved in the Renderplus scene document (schema v7). Shots can be selected to change viewport visibility and seek the timeline.

## Allowed shot data
- Environment: PSX room, corridor, or forest kit.
- Palette: Default, stone, sand, moss, water, crimson, violet, or gold.
- Animation: PSX Idle, 360 Turn, Hover, Reveal, Slide In, or Bounce.
- Camera: static, push-in, pull-out, orbit, pan, tilt, or track.
- Duration: 3–12 seconds at 24 fps.

## Connection and privacy
- OpenRouter is the default HTTPS endpoint; another OpenAI-compatible HTTPS endpoint and model ID can be entered.
- The API key is encrypted by Android Keystore using AES-GCM. It is never committed to the repository.
- Existing scene files and objects are not part of the AI request. Only the written prompt is transmitted.
- Provider usage is charged according to the user's provider account. Renderplus does not bundle credits or an API key.

## Current limits
- The director creates editable scene blockouts and animation/camera tracks, not final artwork.
- The current camera is a keyframed preview camera, not a full cinematic rig with lens, aperture, depth of field, or motion blur.
- Final video, audio, subtitles, transitions, and compositing exports are not implemented yet.
- The model cannot call arbitrary code or arbitrary APIs. Unsupported actions are rejected or mapped to safe built-in defaults.
