# Kousaka GmsCore patches

The primary snapshot is upstream GmsCore v0.3.18.252432 (commit
`f686900c68aa84d1605b52304f6615f3593c6f50`). It is rebuilt from the pinned
source by `scripts/build-microg-gmscore.sh 0.3.18`; the Android build signs the
APK with the ROM platform key. The previous 0.3.3 API-14-compatible snapshot is
preserved under `microg/fallback-0.3.3/` and remains buildable.

Kousaka modifications in the device-tree history:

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

The CM9 system-provider adapter is maintained separately under
`microg/networklocation/` because upstream GmsCore v0.3.3 exports only the
Android v2/v3 provider actions, not CM9's legacy provider action/binder.

The v0.3.18 ICS adaptation keeps the dependency manifest floor installable on API 14, uses a native account-resolution screen instead of Compose for the login flow, and guards or replaces Android APIs used by account, GServices, GCM, and common settings paths. API 16-19 APIs remain in optional modern features (Folsom device management, Wallet, and location-history backup); those are not supported on ICS. Full lint also reports RTL-only layout errors; release vital lint passes. The upstream snapshot also includes compatibility edits from the earlier API 14 backport: the Android 4.0 fallback around `getAccountsByTypeForPackage`, `TextUtils.htmlEncode` in place of API-16 `Html.escapeHtml`, and left/right layout fallbacks for pre-API-17 devices.
