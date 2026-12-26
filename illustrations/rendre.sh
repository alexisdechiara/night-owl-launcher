#!/bin/bash
# Rend les illustrations (Windows : Edge + PowerShell). Usage : ./rendre.sh dossier_de_travail [noms...], par exemple fond_port_n.
# Chaque dessin donne un fond dans res/drawable-nodpi, ses calques et ses mouvements dans assets/scenes.
set -e
cd "$(dirname "$0")"; D=${1:-../build/illustrations}; shift || true; mkdir -p "$D" ../res/drawable-nodpi ../assets/scenes; D=$(cygpath -m "$(realpath "$D")")
export PYTHONDONTWRITEBYTECODE=1
python lundiz.py "$D/lundiz_salon_n"; python scenes.py "$D"; python fonds.py "$D"; python mondes.py "$D"; cp ../assets/bricolage.ttf "$D/bri.ttf"
E="/c/Program Files (x86)/Microsoft/Edge/Application/msedge.exe"
rendre() {
    local h=$(grep -om1 'height="[0-9]*"' "$D/$1.svg" | head -1 | tr -dc 0-9)
    { echo '<meta charset="utf-8"><style>@font-face{font-family:Bri;src:url(bri.ttf);font-weight:200 800}body{margin:0;background:transparent}svg{display:block}</style>'; cat "$D/$1.svg"; } > "$D/$1.html"
    timeout 60 "$E" --headless=new --disable-gpu --allow-file-access-from-files --default-background-color=00000000 --user-data-dir="$D/edge-$1" --hide-scrollbars --window-size=2560,$((h + 120)) --screenshot="$D/$1.png" "file:///$D/$1.html" >/dev/null 2>&1
}
L=($@); [ ${#L[@]} -gt 0 ] || L=($(cd "$D"; ls *.txt | sed 's/\.txt$//'))
for ((i = 0; i < ${#L[@]}; i += 4)); do for n in "${L[@]:i:4}"; do rendre $n & done; wait; done
for n in "${L[@]}"; do rm -rf "$D/edge-$n"; done
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "$(cygpath -m "$PWD/decouper.ps1")" "$D" "$(cygpath -m "$(realpath ../res/drawable-nodpi)")" "$(cygpath -m "$(realpath ../assets/scenes)")" "$(IFS=,; echo "${L[*]}")"
