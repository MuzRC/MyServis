#!/data/data/com.termux/files/usr/bin/bash
set -e

cd "$(dirname "$0")"

MSG="$*"
if [ -z "$MSG" ]; then
  read -r -p "Mesej commit (kosong = kemaskini automatik): " MSG
  if [ -z "$MSG" ]; then
    MSG="Kemaskini MyServis $(date '+%Y-%m-%d %H:%M')"
  fi
fi

echo ">> Memeriksa perubahan remote (version.json / GitHub)..."
git fetch origin main 2>/dev/null || true

git add -A

if git diff --cached --quiet; then
  echo ">> Tiada perubahan fail baharu untuk di-commit."
else
  echo ">> Commit perubahan: $MSG"
  git commit -m "$MSG"
fi

if git rev-parse --verify origin/main >/dev/null 2>&1; then
  echo ">> Menyelaras (rebase) dengan origin/main..."
  git pull --rebase --autostash origin main
fi

echo ">> Menghantar kod ke GitHub (MuzRC/MyServis)..."
git push -u origin main

echo ">> SELESAI! Buka tab Actions di GitHub untuk jalankan 'Build MyServis Release APK'."
