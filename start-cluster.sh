#!/bin/bash

echo "Starting WellNest Cluster..."
echo

echo "Starting Wellness Node on port 2551..."
gnome-terminal -- bash -c "./gradlew runWellnessNode; exec bash" 2>/dev/null || \
xterm -e "./gradlew runWellnessNode" 2>/dev/null || \
osascript -e 'tell application "Terminal" to do script "./gradlew runWellnessNode"' 2>/dev/null || \
echo "Please run './gradlew runWellnessNode' in a new terminal"

echo "Waiting 3 seconds..."
sleep 3

echo "Starting Productivity Node on port 2552..."
gnome-terminal -- bash -c "./gradlew runProductivityNode; exec bash" 2>/dev/null || \
xterm -e "./gradlew runProductivityNode" 2>/dev/null || \
osascript -e 'tell application "Terminal" to do script "./gradlew runProductivityNode"' 2>/dev/null || \
echo "Please run './gradlew runProductivityNode' in a new terminal"

echo "Waiting 3 seconds..."
sleep 3

echo "Starting Terminal App..."
echo "You can now interact with WellNest!"
echo
./gradlew runTerminalApp
