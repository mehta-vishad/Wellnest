@echo off
echo Starting WellNest Cluster...
echo OpenAI API key will be loaded from .env file automatically
echo.

echo Starting Wellness Node (port 2551)...
start "WellNest Wellness Node" cmd /k "gradlew.bat runWellnessNode"

timeout /t 5

echo Starting Productivity Node (port 2552)...
start "WellNest Productivity Node" cmd /k "gradlew.bat runProductivityNode"

timeout /t 5

echo Starting Terminal App...
start "WellNest Terminal" cmd /k "gradlew.bat runTerminalApp"

echo.
echo All components started!
echo - Wellness Node: http://localhost:2551
echo - Productivity Node: http://localhost:2552  
echo - Terminal App: Interactive console
echo - OpenAI Integration: Live mode with API key from .env
echo.
echo To stop the cluster, close all opened terminal windows.
pause
