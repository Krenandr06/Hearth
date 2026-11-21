#!/usr/bin/env bash
# Builds emulator-only "stand-in" apps for the TV's streaming apps that can't run on the arm64 emulator
# (the backup APKs are 32-bit armeabi-v7a). Each stand-in has the real package name, label and TV banner
# (read from the backup APK) and a one-screen activity, so Hearth's home screen looks like the real TV.
#
# Reads tv-backup-2026-11-21/ only; writes build/standins/ (gitignored). Never install these on the TV.
#
# Usage: tools/emulator-standins.sh [--install]   (--install targets emulator-5554 only)
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
BACKUP="$ROOT/tv-backup-2026-11-21/apks"
OUT="$ROOT/build/standins"
SDK="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
BT="$SDK/build-tools/36.0.0"
JAR="$SDK/platforms/android-35/android.jar"
[ -f "$JAR" ] || JAR="$(ls -d "$SDK"/platforms/android-3*/android.jar | tail -1)"
KEYSTORE="$HOME/.android/debug.keystore"
EMU="emulator-5554"

# package|label   (apps the TV has but the backup can't provide get no banner: icon-only tiles)
APPS=(
  "com.netflix.ninja|Netflix"
  "com.google.android.youtube.tv|YouTube"
  "com.amazon.amazonvideo.livingroom|Prime Video"
  "com.disney.disneyplus|Disney+"
  "com.hulu.livingroomplus|Hulu"
  "com.spotify.tv.android|Spotify"
  "com.apple.atve.androidtv.appletv|Apple TV"
  "com.wbd.stream|HBO Max"
  "com.peacocktv.peacockandroid|Peacock TV"
  "com.cbs.ott|Paramount+"
  "tv.pluto.android|Pluto TV"
  "com.tubitv|Tubi"
  "com.crunchyroll.crunchyroid|Crunchyroll"
  "com.bydeluxe.d3.android.program.starz|STARZ"
  "com.cw.fullepisodes.android|The CW"
  "com.disney.datg.videoplatforms.android.abcf|Freeform"
  "com.moviesanywhere.goo|Movies Anywhere"
  "com.pureflix|PureFlix"
  "com.angel.tv|Angel"
  "net.comeandsee.ott.thechosen|The Chosen"
)

rm -rf "$OUT" && mkdir -p "$OUT/common"

# One shared activity class, dexed once and reused by every stand-in.
mkdir -p "$OUT/common/src/hearth/standin"
cat > "$OUT/common/src/hearth/standin/StandInActivity.java" <<'JAVA'
package hearth.standin;
public class StandInActivity extends android.app.Activity {
    @Override protected void onCreate(android.os.Bundle b) {
        super.onCreate(b);
        android.widget.TextView t = new android.widget.TextView(this);
        t.setText(getApplicationInfo().loadLabel(getPackageManager()) + "\n(emulator stand-in, press Back)");
        t.setTextSize(32); t.setGravity(android.view.Gravity.CENTER); t.setTextColor(0xFFFFFFFF);
        t.setBackgroundColor(0xFF202430);
        setContentView(t);
    }
}
JAVA
javac -source 8 -target 8 -nowarn -bootclasspath "$JAR" -d "$OUT/common/classes" "$OUT/common/src/hearth/standin/StandInActivity.java" 2>/dev/null
"$BT/d8" --min-api 28 --lib "$JAR" --output "$OUT/common" $(find "$OUT/common/classes" -name '*.class')

# Picks the best raster banner inside an APK: the badging banner if raster, else an xhdpi file named *banner*.
pick_banner() {
  local apk="$1" b
  b="$("$BT/aapt2" dump badging "$apk" 2>/dev/null | sed -n "s/^application:.* banner='\([^']*\)'.*/\1/p")"
  if [[ "$b" =~ \.(png|webp)$ ]]; then
    local hi="${b/-mdpi-/-xhdpi-}"; hi="${hi/-hdpi-/-xhdpi-}"
    unzip -l "$apk" | awk '{print $4}' | grep -qx "$hi" && b="$hi"
    echo "$b"; return
  fi
  unzip -l "$apk" | awk '{print $4}' | grep -E '^res/(drawable|mipmap)[^/]*/[^/]*banner[^/]*\.(png|webp)$' \
    | grep -v '\.9\.png$' | grep -E 'xhdpi|nodpi|/mipmap/' | head -1
}

built=()
for entry in "${APPS[@]}"; do
  pkg="${entry%%|*}"; label="${entry#*|}"
  dir="$OUT/$pkg"; mkdir -p "$dir/res/drawable-nodpi"
  banner_attr=""
  base="$(find "$BACKUP/$pkg" -name base.apk 2>/dev/null | head -1 || true)"
  if [ -n "$base" ]; then
    b="$(pick_banner "$base" || true)"
    if [ -n "$b" ]; then
      ext="${b##*.}"
      unzip -p "$base" "$b" > "$dir/res/drawable-nodpi/banner.$ext"
      banner_attr='android:banner="@drawable/banner"'
    fi
  fi
  cat > "$dir/AndroidManifest.xml" <<XML
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="$pkg">
  <uses-sdk android:minSdkVersion="28" android:targetSdkVersion="35" />
  <application android:label="$label" $banner_attr android:theme="@android:style/Theme.DeviceDefault.NoActionBar">
    <activity android:name="hearth.standin.StandInActivity" android:exported="true">
      <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LEANBACK_LAUNCHER" />
      </intent-filter>
    </activity>
  </application>
</manifest>
XML
  rm -f "$dir/res.zip"
  if [ -n "$banner_attr" ]; then "$BT/aapt2" compile --dir "$dir/res" -o "$dir/res.zip"; fi
  "$BT/aapt2" link -I "$JAR" --manifest "$dir/AndroidManifest.xml" $( [ -f "$dir/res.zip" ] && echo "$dir/res.zip" ) -o "$dir/unsigned.apk"
  (cd "$OUT/common" && zip -q "$dir/unsigned.apk" classes.dex)
  "$BT/zipalign" -f 4 "$dir/unsigned.apk" "$dir/aligned.apk"
  "$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass pass:android --key-pass pass:android --out "$OUT/$pkg.apk" "$dir/aligned.apk"
  built+=("$pkg")
  printf '%-45s %s\n' "$pkg" "$([ -n "$banner_attr" ] && echo banner || echo 'icon only')"
done

if [ "${1:-}" = "--install" ]; then
  ADB="$SDK/platform-tools/adb"
  "$ADB" -s "$EMU" get-state >/dev/null   # fails (and stops) if the emulator is not running
  for pkg in "${built[@]}"; do
    # A failure (e.g. the emulator already has the real app as a system app) skips that one stand-in.
    printf '%-45s %s\n' "$pkg" "$("$ADB" -s "$EMU" install -r "$OUT/$pkg.apk" 2>&1 | tail -1 || true)"
  done
fi
