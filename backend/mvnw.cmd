@ECHO OFF
SETLOCAL
PUSHD "%~dp0"

FOR /F "usebackq delims=" %%M IN (`powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0.mvn\wrapper\resolve-maven.ps1"`) DO (
    SET "MVN_CMD=%%M"
)

POPD

IF NOT DEFINED MVN_CMD (
    ECHO Failed to resolve Maven binary via Maven Wrapper. 1>&2
    EXIT /B 1
)

CALL "%MVN_CMD%" %*
SET "ERR=%ERRORLEVEL%"
ENDLOCAL & EXIT /B %ERR%
