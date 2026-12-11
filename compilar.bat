@echo off
rem Compila o Ligar Rápido e copia o APK para a pasta Transferências do telemóvel.
chcp 65001 >nul
setlocal
cd /d "%~dp0"

set "JAVA_HOME=C:\Program Files\Android\Android Studio1\jbr"
set "PATH=%JAVA_HOME%\bin;%PATH%"
if not defined ANDROID_HOME set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
set "ADB=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"
rem Versão release: otimizada e muito mais fluida do que a de debug.
set "APK=app\build\outputs\apk\release\app-release.apk"

echo A compilar o Ligar Rápido...
call gradlew.bat assembleRelease
if errorlevel 1 goto erro_compilar

echo.
echo A copiar o APK para o telemóvel...
rem No Xiaomi o "adb install" dá INSTALL_FAILED_USER_RESTRICTED, por isso copia-se o APK
rem e instala-se depois pelo gestor de ficheiros.
"%ADB%" push "%APK%" /sdcard/Download/LigarRapido.apk
if errorlevel 1 goto erro_copiar

echo.
echo Instala o LigarRapido.apk que está em Transferências
echo.
echo Depois de instalar, carrega numa tecla para otimizar a app no telemóvel.
echo Fica fluida logo desde a primeira vez. Se preferires, fecha esta janela: o Android otimiza sozinho com o tempo.
pause >nul
echo A otimizar...
"%ADB%" shell cmd package compile -m speed -f pt.joao.ligarrapido
if errorlevel 1 goto erro_otimizar
echo.
echo Pronto. Já podes abrir o Ligar Rápido.
pause
exit /b 0

:erro_otimizar
echo.
echo Não foi possível otimizar agora. A app já está instalada? O Android otimiza-a sozinho com o tempo.
pause
exit /b 0

:erro_compilar
echo.
echo A compilação falhou. Vê os erros acima.
pause
exit /b 1

:erro_copiar
echo.
echo Não foi possível copiar o APK. O telemóvel está ligado por USB com a depuração USB ativa?
echo O APK ficou em: %CD%\%APK%
pause
exit /b 1
