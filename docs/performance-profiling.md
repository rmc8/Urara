# Performance Profiling

How to measure startup, frame timing, and Jetpack Compose composition on Urara
Android. All numbers from debug builds on an emulator are directional only;
judge performance in release builds (R8 enabled) on a physical device.

## Phase and frame traces (Perfetto)

Use the Android profiler `record_android_trace` helper with `sched`, `gfx`,
`wm`, `am`, and `view` data sources. Include `-a com.rmc8.android.urara` so
app slices (`Compose:recompose`, `AndroidOwner:measureAndLayout`, etc.) are
captured.

```bash
# Start recording before launching the app.
record_android_trace -o trace.perfetto-trace -t 12s -b 64mb \
  sched gfx wm am view -a com.rmc8.android.urara &
sleep 3
adb shell am force-stop com.rmc8.android.urara
adb shell am start -W -n com.rmc8.android.urara/.MainActivity
sleep 13
```

Analyze with Perfetto `trace_processor`:

```sql
-- Cold start duration.
INCLUDE PERFETTO MODULE android.startup.startups;
SELECT package, dur / 1e6 AS ms
FROM android_startups
WHERE package = 'com.rmc8.android.urara';

-- Startup breakdown by reason.
INCLUDE PERFETTO MODULE android.startup.startups;
INCLUDE PERFETTO MODULE android.startup.startup_breakdowns;
SELECT b.reason, ROUND(SUM(b.dur) / 1e6, 1) AS ms, COUNT(*) AS n
FROM android_startup_opinionated_breakdown AS b
JOIN android_startups AS s ON s.startup_id = b.startup_id
WHERE s.package = 'com.rmc8.android.urara'
GROUP BY b.reason
ORDER BY ms DESC;

-- App-caused janky frames.
SELECT ts, ROUND(dur / 1e6, 1) AS ms, jank_type
FROM actual_frame_timeline_slice
WHERE jank_type GLOB '*App Deadline Missed*'
ORDER BY ts;

-- Compose phase self time on the main thread.
INCLUDE PERFETTO MODULE slices.self_dur;
SELECT s.name, COUNT(*) AS n, ROUND(SUM(sd.self_dur) / 1e6, 1) AS ms,
       ROUND(MAX(s.dur) / 1e6, 1) AS max_ms
FROM slice AS s
JOIN slice_self_dur AS sd ON sd.id = s.id
JOIN thread_track AS tt ON tt.id = s.track_id
JOIN thread AS t ON t.utid = tt.utid
JOIN process AS p ON p.upid = t.upid
WHERE p.name = 'com.rmc8.android.urara'
  AND t.name LIKE '%android.urara%'
GROUP BY s.name
ORDER BY ms DESC
LIMIT 20;
```

`jank_type` frames labelled only `Buffer Stuffing`, `Prediction Error`, or
`Display HAL` are not caused by app code. Only `App Deadline Missed` frames
are app-attributable.

## Per-composable composition tracing (debug only)

`androidx.compose.runtime:runtime-tracing` is on the debug classpath
(`debugImplementation` in `app/build.gradle.kts`). It is not part of release
builds.

Compose 1.13's runtime-tracing uses the AndroidX connected profiler, not
regular atrace: start a tracing session with a broadcast, run the app, flush
the recorded ring buffer to a file, then pull it.

```bash
# 1. Start the session (this starts the app process if it is not running).
adb shell am force-stop com.rmc8.android.urara
adb shell am broadcast \
  -a androidx.tracing.profiler.action.START \
  -n com.rmc8.android.urara/androidx.tracing.profiler.ConnectedProfilerTracingReceiver

# 2. Launch and drive the app.
adb shell am start -W -n com.rmc8.android.urara/.MainActivity
sleep 4

# 3. Flush traces and copy them off device.
adb shell am broadcast \
  -a androidx.tracing.profiler.action.FLUSH_TRACES_GET_PATH \
  -n com.rmc8.android.urara/androidx.tracing.profiler.ConnectedProfilerTracingReceiver
adb pull /storage/emulated/0/Android/media/com.rmc8.android.urara/perfetto_traces/

# 4. Stop the session.
adb shell am broadcast \
  -a androidx.tracing.profiler.action.STOP \
  -n com.rmc8.android.urara/androidx.tracing.profiler.ConnectedProfilerTracingReceiver
```

The trace contains per-composable slices named `Class.method (File.kt:line)`.
Rank by self time:

```sql
INCLUDE PERFETTO MODULE slices.self_dur;
SELECT s.name, COUNT(*) AS n, ROUND(SUM(sd.self_dur) / 1e6, 2) AS self_ms,
       ROUND(MAX(s.dur) / 1e6, 2) AS max_ms
FROM slice AS s
JOIN slice_self_dur AS sd ON sd.id = s.id
WHERE s.name GLOB 'com.rmc8.android.urara.*(*.kt:*)'
GROUP BY s.name
ORDER BY self_ms DESC
LIMIT 25;
```

Notes:

- The connected profiler records composition only. It has no frame timeline or
  layout/draw phase slices; combine it with the Perfetto phase trace above.
- Because the dependency adds `ConnectedProfilerTracingInitializer` to startup,
  debug cold-start traces show roughly 45 ms for that initializer. Exclude it
  when comparing against a build without `runtime-tracing`.
- The ring buffer is bounded; capture right after the interaction of interest.

## Release-build measurement

1. Build a release APK (`./gradlew assembleRelease`) and install it on a
   physical device. Keep R8 and resource shrinking enabled.
2. Record the same cold-start and interaction sequences with
   `record_android_trace`. Per-composable slices are absent in release builds
   (that is what `runtime-tracing` is debug-only for); use the phase slices,
   frame timeline, and `postAndWait` vs main-thread Running shares instead.
3. Compare debug vs release before and after a change. Do not use emulator or
   debug frame times as release SLOs.

## Baseline Profiles (follow-up)

No Baseline Profile is checked in yet. Before adding one:

1. Generate on a physical device (the Benchmark Macrobenchmark library rejects
   emulators by default).
2. Add the Baseline Profile Gradle plugin (`androidx.baselineprofile`), a
   `:baselineprofile` `com.android.test` module with a `BaselineProfileRule`
   test that starts the activity and scrolls the timeline, and a
   `benchmark` (non-debuggable, debug-signed) build type for startup
   measurement.
3. Measure startup and first-scroll with and without the profile under
   `MacrobenchmarkRule`. The startup profile should cut the first-frame
   `Compose:initializeView` / `Compose:recompose` time and any JIT cost.
4. Commit the generated `baseline-prof.txt` only after the before/after
   measurement confirms a win.

## Findings log

### 2026-12-18 (debug, emulator API 37)

- Cold start: 603 ms. `bind_application` 319 ms (53%), first
  `choreographer_do_frame` 202 ms (34%). First frame: `Compose:recompose`
  98 ms, `Compose:initializeView` 56 ms.
- `App Deadline Missed`: 7 of 799 frames, 5 of them in the first ~1 s after
  launch. Largest: 201 ms (first frame), 176 ms (auth shell composition),
  237 ms (`AndroidOwner:measureAndLayout` 210 ms).
- Per-composable trace: post-login shell composition was 80 ms, with
  `UraraDrawerSheet` costing 39 ms even while the drawer was closed
  (Material `ModalNavigationDrawer` always invokes `drawerContent`). Fix:
  compose the drawer sheet only after it is opened or dragged, keeping it
  mounted once opened. Verified 0 drawer starts during cold start.
- Remaining follow-ups: attribute the 210 ms `measureAndLayout` on the first
  feed layout with release-build traces; evaluate Baseline Profiles on a
  physical device for startup and first-scroll.
