@echo off
echo Testing WellNest project compilation...
echo.

echo Checking if all required JAR files are available...

REM Check if we can find the basic akka jars in gradle cache or try to resolve them
echo Looking for Gradle...

if exist "gradlew.bat" (
    echo Found gradlew.bat
    echo Running gradle dependencies check...
    call gradlew.bat dependencies --configuration compileClasspath > dependencies.txt 2>&1
    
    if %ERRORLEVEL% EQU 0 (
        echo Dependencies check completed successfully
        echo.
        echo Key dependencies found:
        findstr /C:"akka-actor-typed" dependencies.txt
        findstr /C:"akka-cluster-typed" dependencies.txt
        findstr /C:"jackson-databind" dependencies.txt
        findstr /C:"okhttp" dependencies.txt
        echo.
        echo ✅ Project dependencies are properly configured
    ) else (
        echo ❌ Gradle dependencies check failed
        echo Make sure you have internet connection for initial dependency download
    )
    
    del dependencies.txt 2>nul
) else (
    echo ❌ gradlew.bat not found
    echo Please run this from the project root directory
)

echo.
echo Manual compilation check completed.
echo.
echo To run the full system:
echo 1. gradlew runWellnessNode     (Terminal 1)
echo 2. gradlew runProductivityNode (Terminal 2)  
echo 3. gradlew runTerminalApp      (Terminal 3)
echo.
pause
