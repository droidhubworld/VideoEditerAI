# `:timeline` — दोबारा इस्तेमाल होने वाला video timeline editor (Compose Multiplatform)

App के `Engine`, भाषा या `reel.json` पर कोई निर्भरता नहीं।

## दूसरी app में लगाना
1. `timeline/` folder लाओ (या इस repo को Gradle composite build से जोड़ो), `include(":timeline")`, `implementation(project(":timeline"))`।
2. `TimelineHost` बनाओ: clip का path, frame, preview frames, आवाज़, media list, file chooser।
3. अपने data को `Timeline`/`Clip`/`TextItem` में बदलो; अपना बाक़ी data `extra` में रखो।
4. ```kotlin
   var history by remember { mutableStateOf(History(timeline)) }
   TimelineHeader("My video", history, onSave = { })
   TimelineEditor(history, { history = it }, host, onExport = { })
   ```
5. वैकल्पिक: `LocalEditorLabels` से भाषा; `PreviewSound.create` से आवाज़ का player।

नमूना: `app/shared/.../videomaker/timeline/` (`ReelAdapter`, `AppTimelineHost`, `EditorStrings`)।

## अभी सीमा
रंग library में तय हैं; Android preview: app में `jniLibs/arm64-v8a/libffmpeg.so` हो (`scripts/build-ffmpeg-android.sh`) तो हल्की preview files उससे बनती हैं, नहीं तो Media3 से; 600dp से तंग screen पर mobile layout; Android पर अपना player (`NativePlayer`), बाकी platform पर JPEG frames; export host करता है।
