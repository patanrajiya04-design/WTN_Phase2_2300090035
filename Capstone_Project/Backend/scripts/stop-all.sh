#!/bin/bash
# Stops only the processes that start-all.sh started.
cd "$(dirname "$0")/.." || exit 1
[ -f logs/pids ] || { echo "Nothing to stop."; exit 0; }
while read -r pid; do kill "$pid" 2>/dev/null; done < logs/pids
rm logs/pids
echo "Backend stopped."
