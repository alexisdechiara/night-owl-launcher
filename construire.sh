#!/bin/bash
# Construit l'appli sans Gradle : aapt2, javac, d8, apksigner. Marche sous Linux et Git Bash.
set -e
cd "$(dirname "$0")"
SDK=${SDK:-${ANDROID_HOME:?Indique le SDK Android dans ANDROID_HOME}}; SDK=${SDK//\\//}
BT=${BT:-$(ls -d "$SDK"/build-tools/* | sort -V | tail -1)}; JAR=$SDK/platforms/android-35/android.jar
JDK=""; [ -z "$JAVA_HOME" ] || JDK="${JAVA_HOME//\\//}/bin/"
CLE=${CLE:-accueil-cle.jks}
[ -f "$CLE" ] || { echo "Clé $CLE absente : sans elle, l'appli installée ne peut pas être mise à jour." >&2; exit 1; }
# Mot de passe de la clé : dans CLE_MDP, sinon dans le fichier accueil-cle.mdp (jamais publié).
[ -n "$CLE_MDP" ] || CLE_MDP=$(tr -d '\r\n' < accueil-cle.mdp) || { echo "Mot de passe absent : remplis CLE_MDP ou accueil-cle.mdp." >&2; exit 1; }
export CLE_MDP
unset JAVA_TOOL_OPTIONS
rm -rf build; mkdir -p build/gen build/classes build/dex
"$BT/aapt2" compile --dir res -o build/res.zip
# Sans sous-dossier : sous Windows, aapt2 écrit « scenes\\x », qu'Android ne retrouve pas.
mkdir -p build/assets && cp assets/*.ttf assets/scenes/* build/assets/
"$BT/aapt2" link -o build/base.apk -I "$JAR" --manifest AndroidManifest.xml --java build/gen -A build/assets --auto-add-overlay build/res.zip
"${JDK}javac" -nowarn -Xlint:-options -encoding UTF-8 -source 11 -target 11 -classpath "$JAR" -d build/classes $(find src build/gen -name '*.java')
"${JDK}java" -cp "$BT/lib/d8.jar" com.android.tools.r8.D8 --release --min-api 30 --lib "$JAR" --output build/dex $(find build/classes -name '*.class')
"${JDK}jar" -uMf build/base.apk -C build/dex classes.dex
"$BT/zipalign" -f 4 build/base.apk build/aligne.apk
"${JDK}java" -jar "$BT/lib/apksigner.jar" sign --ks "$CLE" --ks-pass env:CLE_MDP --key-pass env:CLE_MDP --out NightOwlLauncher.apk build/aligne.apk
rm -f NightOwlLauncher.apk.idsig
ls -l NightOwlLauncher.apk
