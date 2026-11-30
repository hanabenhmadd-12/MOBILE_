#!/usr/bin/env bash
# Enregistre une démonstration de UniConnect FSS sur l'émulateur (coordonnées pour un écran 1080x2400).
# Prérequis : app installée, émulateur démarré, base peuplée (node tools/seed/seed.mjs).
# Usage : bash tools/demo/record_demo.sh [fichier_sortie.mp4]
set -u
export MSYS_NO_PATHCONV=1
ADB="${ANDROID_HOME:-$HOME/AppData/Local/Android/Sdk}/platform-tools/adb.exe"
OUT="${1:-demo/uniconnect_demo.mp4}"
PKG=com.example.myapplication
PASS='Demo1234!'
mkdir -p "$(dirname "$OUT")"

tap()   { "$ADB" shell input tap "$1" "$2"; sleep "${3:-2}"; }
text()  { "$ADB" shell input text "$1"; sleep 1; }
back()  { "$ADB" shell input keyevent 4; sleep "${1:-1.5}"; }
swipe() { "$ADB" shell input swipe 540 1900 540 800 700; sleep 1.5; }

login() { # $1 email
  tap 540 936 1; text "$1"; tap 500 1140 1; text "$PASS"; back 1; tap 540 1546 6
}

"$ADB" shell pm clear $PKG >/dev/null
"$ADB" shell rm -f /sdcard/demo.mp4
"$ADB" shell screenrecord --size 540x1200 --bit-rate 4000000 --time-limit 175 /sdcard/demo.mp4 &
REC=$!
sleep 2
"$ADB" shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 7                                    # écran de connexion

# ---------- Étudiant ----------
login "etudiant01@uniconnect.test"; sleep 2
tap 540 684 5; swipe; swipe; back          # Cours et TP
tap 540 866 5; back                        # Notes
tap 540 1236 4; tap 540 948 4              # Messagerie -> conversation
tap 360 2238 1; text "Bonjour%sProfesseur,%sla%ssalle%sde%sTP%sest-elle%sdisponible%s?"
tap 882 2238 3; back; back; back 2         # retour accueil
tap 540 1451 3                             # Déconnexion

# ---------- Enseignant ----------
login "slim.amor@uniconnect.test"; sleep 2
tap 540 1236 6; swipe; "$ADB" shell input swipe 540 800 540 1900 500; sleep 1   # Comptes rendus
tap 415 462 2                              # filtre « À corriger »
tap 834 1084 2                             # Évaluer / Noter
tap 540 1068 1; text "15.5"; back 1
tap 540 1500 1; text "Bon%stravail,%scontinuez%sainsi."; back 1
tap 742 1721 4                             # Enregistrer la note
back 2; tap 540 1636 3                     # Déconnexion
sleep 2

"$ADB" shell pkill -2 screenrecord 2>/dev/null; wait $REC 2>/dev/null; sleep 3
"$ADB" pull /sdcard/demo.mp4 "$OUT"
echo "Vidéo : $OUT"
