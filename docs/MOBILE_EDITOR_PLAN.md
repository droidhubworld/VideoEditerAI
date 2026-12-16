# Mobile video editor: UI plan (अभी बना नहीं)

## Layout (portrait)

```
┌────────────────────────────┐
│ ✕   Project      9:16  [Export] │
│                                 │
│           PREVIEW               │
│                                 │
│ 00:05 / 00:31    ↶  ↷  ▶  ⛶    │
├──────────────┬──────────────────┤
│   [ text ][ text  ]│[ text ]    │
│   [ clip1 ][ clip2 │ ][ clip3 ][＋]│
│   [ ♪ music ───────│──────]     │
│                    ▲ playhead बीच में स्थिर
├─────────────────────────────────┤
│ ＋Add  T Text  ♪ Music  ▭ Format │
└─────────────────────────────────┘
```

## नीचे की पट्टी (चुनाव के हिसाब से बदलती है)
- कुछ न चुना: Add, Text, Music, Format
- Clip चुनी: Split, लंबाई, Speed, Motion, Replace, Duplicate, Delete
- Text चुना: लिखो, रंग, Animation, Size, Delete

हर tool नीचे से उठने वाली sheet में खुले; preview दिखता रहे।

## इशारे
tap = चुनो · दबाकर खींचो = क्रम बदलो · किनारे खींचो = लंबाई · timeline सरकाओ = scrub · दो उंगली = zoom

## चरण
1. Screen + बीच वाले playhead की timeline; Scene editor के card से खुले
2. नीचे की पट्टी + sheets (कटाई, speed, text, music), undo/redo, save
3. Playback: Media3 ExoPlayer (Transformer के साथ पहले से download है), clip की आवाज़ + music
4. Export: मौजूदा Make reel + process screen
5. सुधार: waveform, pinch zoom, text animation का preview

## Code का दोबारा इस्तेमाल
साझा: `TimelineModel`, `History`, `PreviewPane`, `rememberFrame`, `EditorTheme` icons।
नया: `MobileEditorScreen`, `MobileTimeline`, `ContextToolbar`, `EditSheet`, Android player।
