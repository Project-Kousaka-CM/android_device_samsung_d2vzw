# Kousaka GmsCore patches

The ROM uses the Project Kousaka GmsCore fork at `external/GmsCore`, based on
upstream v0.3.18.252432 (commit
`f686900c68aa84d1605b52304f6615f3593c6f50`). The local manifest pins the fork
revision, whose Kousaka changes are preserved as separate commits. It is
rebuilt by `scripts/build-microg-gmscore.sh 0.3.18`; the Android build signs the
APK with the ROM platform key. The previous 0.3.3 API-14-compatible snapshot is
preserved under `microg/fallback-0.3.3/` and remains buildable.

The fork's Android 4.0 compatibility changes include:

- `microg: guard GmsCore ABI lookups on ICS`: use `Build.CPU_ABI` for
  Conscrypt and VTM Maps JNI loading before Android 5.0, when
  `ApplicationInfo.primaryCpuAbi` does not exist.
- `microg: restore ICS MCS internet-condition reporting`: report successful
  GCM/MCS connectivity to CM9 ConnectivityService and clear the state on
  teardown, using reflection for the hidden Android 4.0 API. It requests
  CM9's signature-or-system `STATUS_BAR` permission, which that API enforces.
- `microg: use BeaconDB for integrated GmsCore network location`: replace the
  retired Mozilla endpoint, avoid unsupported CDMA records, and permit the
  backend's documented IP fallback for CDMA-only observations.
- `microg: restore OkHttp startup on API 14-20`: OkHttp 5.3.2's Android
  `PlatformRegistry` throws before GmsCore can start on API 15. Substitute a
  pinned Kousaka AAR that selects OkHttp's common socket/TLS platform below
  API 21 while retaining upstream Android platform selection on newer systems.
- `microg: skip Exposure Notification maintenance on ICS`: the API-21-only
  Nearby Exposure Notification cleanup receiver otherwise tries to open its
  database at boot and crashes on API 15. The receiver now returns before
  starting that unsupported maintenance path.
- `microg: improve account login WebView compatibility on ICS`: use the
  platform `WebViewClient` callbacks supported by API 15, enable DOM storage
  and viewport metadata for Google's current sign-in page, and restore touch
  focus behavior. This is a compatibility attempt; successful sign-in still
  needs on-device verification.
- `microg: retain the native ICS WebView user agent for account login`:
  experimental follow-up to the API-15 WebKit testing. This did not make the
  embedded sign-in page interactive; the direct text fields remained untappable.
- `microg: wire and trace ICS embedded login actions`: align the ICS login
  state with the skipped API-21 confirmation screen, forward the native Next
  action as Enter to the focused WebView field, and connect Google’s primary
  and secondary action label/enabled callbacks to the assistant buttons. Add
  privacy-limited WebView console, native touch, and form-focus diagnostics to
  identify any remaining ICS WebKit interaction failures. Touch logging records
  coordinates and element tag/type only; it never records field contents.
- `microg: follow KitKat Google Login Service browser handoff`: inspection of
  Open GApps ARM 4.4.4-1227136's `GoogleLoginService.apk` showed that its
  browser stage loads `https://accounts.google.com/o/android/auth`, then reads
  the `oauth_token` cookie from each finished page and returns that access token
  to the native account-add task. This replaces the `EmbeddedSetup` start URL
  and adds the same cookie-on-page-finish handoff to microG, while preserving
  microG's existing access-token exchange. Verified on the SCH-I535 running
  Kousaka CM9 build `kousaka-9-20261201-EXPERIMENTAL-d2vzw-Tsundere-kitkat-auth`:
  the `/o/android/auth` sign-in page was fully interactive, the user completed
  the 2FA flow without difficulty, and the account appeared in the Android
  account list. Further testing confirmed microG account-management pages open
  already authenticated, demonstrating that the login cookie carries into
  other microG functions. Those pages still render/interact poorly in the ICS
  WebView; that is a separate UI compatibility issue.

The CM9 system-provider adapter is maintained separately under
`microg/networklocation/` because upstream GmsCore v0.3.18 exports only the
Android v2/v3 provider actions, not CM9's legacy provider action/binder.

The v0.3.18 ICS adaptation keeps the dependency manifest floor installable on API 14, uses a native account-resolution screen instead of Compose for login, and guards or replaces Android APIs used by account, GServices, GCM, profile, and common settings paths. Specifically, it guards API-16 lock-screen state and API-17 `PendingIntent.creatorPackage`, uses UID package lookup instead of API-19 `ContentProvider.getCallingPackage`, uses `WebView.loadUrl("javascript:...")` before API 19, and explicitly closes people-database objects. OkHttp's Android initializer is patched separately to prevent a fatal API-15 class-initialization exception.

API 16-19 references remain in optional Wallet, Folsom secure-box/device-management, and semantic location-history features; those are unsupported on ICS and separate from network geolocation. Full lint reports 21 API findings in those optional paths and 38 RTL layout findings. Release vital lint passes. The earlier API 14 backport also restores `getAccountsByTypeForPackage` behavior, uses `TextUtils.htmlEncode` in place of API-16 `Html.escapeHtml`, and supplies left/right layout fallbacks before API 17.
