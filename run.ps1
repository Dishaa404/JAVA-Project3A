$ErrorActionPreference = "Stop"
New-Item -ItemType Directory -Force -Path out | Out-Null
$sources = Get-ChildItem -Path src -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac -d out $sources
if ($LASTEXITCODE -ne 0) { throw "Compilation failed." }
java -cp out com.hotel.ui.HotelConsoleApp
