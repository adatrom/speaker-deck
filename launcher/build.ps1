# Builds SpeakerDeck.apk
$ErrorActionPreference='Stop'
$l=$PSScriptRoot; $t=Join-Path (Split-Path $l) 'build-tools'
if(Test-Path $t){ $jdk=(Get-ChildItem "$t\jdk\x" -Directory)[0].FullName; $bt="$t\bt\x\android-14"; $jar="$t\platform\x\android-9\android.jar" }
else {  # needs JDK 17 and the Android SDK with platform 28 and build-tools 34
  if(-not $env:JAVA_HOME -or -not $env:ANDROID_HOME){ throw 'Set JAVA_HOME (JDK 17) and ANDROID_HOME (Android SDK) first' }
  $jdk=$env:JAVA_HOME; $jar="$env:ANDROID_HOME\platforms\android-28\android.jar"
  $bt=(Get-ChildItem "$env:ANDROID_HOME\build-tools" -Directory | Where-Object Name -like '34.*' | Select-Object -Last 1).FullName
  if(-not $bt -or -not (Test-Path $jar)){ throw 'Install build-tools 34 and platform 28 with the Android SDK manager' }
}
$env:JAVA_HOME=$jdk; $env:PATH="$jdk\bin;$env:PATH"
$o="$l\out"; New-Item -ItemType Directory -Force "$o\classes" | Out-Null
function Assert-Ok($n){ if($LASTEXITCODE -ne 0){ throw "$n failed" } }
& "$bt\aapt2.exe" compile --dir "$l\res" -o "$o\res.zip"; Assert-Ok aapt2-compile
& "$bt\aapt2.exe" link -o "$o\base.apk" -I $jar --manifest "$l\AndroidManifest.xml" "$o\res.zip"; Assert-Ok aapt2-link
& "$jdk\bin\javac.exe" -encoding UTF-8 -nowarn -Xlint:-options -source 8 -target 8 -bootclasspath $jar -d "$o\classes" (Get-ChildItem "$l\src\hub\deck\*.java").FullName; Assert-Ok javac
New-Item -ItemType Directory -Force "$o\test" | Out-Null
& "$jdk\bin\javac.exe" -encoding UTF-8 -nowarn -cp "$o\classes;$jar" -d "$o\test" "$l\test\Check.java"; Assert-Ok javac-check
& "$jdk\bin\java.exe" -cp "$o\classes;$o\test;$jar" hub.deck.Check; Assert-Ok check
$cls=Get-ChildItem "$o\classes" -Recurse -Filter *.class | % { $_.FullName }
& "$jdk\bin\java.exe" -cp "$bt\lib\d8.jar" com.android.tools.r8.D8 --release --min-api 23 --lib $jar --output $o $cls; Assert-Ok d8
& "$jdk\bin\jar.exe" ufM "$o\base.apk" -C $o classes.dex; Assert-Ok jar
& "$bt\zipalign.exe" -f 4 "$o\base.apk" "$l\SpeakerDeck.apk"; Assert-Ok zipalign
if(-not(Test-Path "$l\deck.keystore")){ & "$jdk\bin\keytool.exe" -genkeypair -keystore "$l\deck.keystore" -storepass android -keypass android -alias deck -keyalg RSA -validity 10000 -dname "CN=Speaker Deck"; Assert-Ok keytool }
& "$jdk\bin\java.exe" -jar "$bt\lib\apksigner.jar" sign --ks "$l\deck.keystore" --ks-pass pass:android "$l\SpeakerDeck.apk"; Assert-Ok sign
"Built: $([math]::Round((Get-Item "$l\SpeakerDeck.apk").Length/1KB,1)) KB"
