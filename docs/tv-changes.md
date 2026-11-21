# Changes made to the BRAVIA after the 2026-11-21 backup

The debloat itself is logged in `tv-backup-2026-11-21/changes.log` (read-only). Later changes are logged here.

## 2026-11-21: uninstalled at the user's request

```
17:58:21 UNINSTALL tv.pluto.android | Success | still_present=0
17:58:24 UNINSTALL com.disney.datg.videoplatforms.android.abcf | Success | still_present=0
17:58:26 UNINSTALL com.crackle.androidtv | Success | still_present=0
17:58:28 UNINSTALL com.apple.atve.androidtv.appletv | Success | still_present=0
17:58:30 UNINSTALL com.hulu.livingroomplus | Success | still_present=0
17:58:32 UNINSTALL com.bydeluxe.d3.android.program.starz | Success | still_present=0
17:58:37 UNINSTALL com.cw.fullepisodes.android | Success | still_present=0
```

Reinstall one (sign-in is needed again; app data was not backed up):

```bash
adb -s 192.168.50.15:5555 install-multiple $(find tv-backup-2026-11-21/apks/<package> -name "*.apk")
```
