# Kousaka GmsCore patches

The primary snapshot is upstream GmsCore v0.3.0.233515. It is rebuilt from the
pinned source by `scripts/build-microg-gmscore.sh 0.3.0`; the Android build
then signs the APK with the ROM platform key.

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
`microg/networklocation/` because upstream GmsCore v0.3.0 exports only the
Android v2/v3 provider actions, not CM9's legacy provider action/binder.
