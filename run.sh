#!/usr/bin/env bash
# Video Link Watcher - by Radin (Linux launcher)
cd "$(dirname "$0")" || exit 1

echo "=========================================="
echo "   Video Link Watcher  -  by Radin"
echo "=========================================="
echo

# 1) Check Python
if ! command -v python3 >/dev/null 2>&1; then
  echo "[ERROR] python3 not found. Run: sudo apt install python3 python3-venv python3-pip"
  exit 1
fi

# 2) Virtual environment (first run only)
if [ ! -f venv/bin/activate ]; then
  echo "[1/4] Creating virtual environment..."
  python3 -m venv venv || { echo "[ERROR] Run: sudo apt install python3-venv"; exit 1; }
fi
# shellcheck disable=SC1091
source venv/bin/activate

# 3) Install packages (first run only)
if [ ! -f venv/.installed ]; then
  echo "[2/4] Installing packages, please wait..."
  pip install --quiet --upgrade pip
  pip install --quiet -r requirements.txt || { echo "[ERROR] Install failed."; exit 1; }
  touch venv/.installed
fi

# 4) Find Chrome / Chromium
CHROME=""
for c in google-chrome google-chrome-stable chromium chromium-browser; do
  if command -v "$c" >/dev/null 2>&1; then CHROME="$c"; break; fi
done
if [ -z "$CHROME" ]; then
  echo "[ERROR] Chrome/Chromium not found."
  exit 1
fi

echo "[3/4] Starting $CHROME in debug mode..."
nohup "$CHROME" --remote-debugging-port=9222 --user-data-dir=/tmp/chrome-debug >/dev/null 2>&1 &
sleep 4

# 5) Run the script
echo "[4/4] Running watch_video.py ..."
echo
python watch_video.py
