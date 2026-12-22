# Renders the theme layers used by the app into res\drawable-nodpi
param([int[]]$Themes=1..8)
$e="${env:ProgramFiles(x86)}\Microsoft\Edge\Application\msedge.exe"
$r="$PSScriptRoot\res\drawable-nodpi"; $u=([Uri]"$(Split-Path $PSScriptRoot)\themes\themes.html").AbsoluteUri
$jobs=foreach($t in $Themes){foreach($p in 'a','b','s'){"$t$p"}}
for($i=0;$i -lt $jobs.Count;$i+=4){ $ps=foreach($j in $jobs[$i..($i+3)]){ Start-Process $e -PassThru -WindowStyle Hidden -ArgumentList '--headless=new','--disable-gpu','--hide-scrollbars','--no-first-run','--default-background-color=00000000',"--user-data-dir=`"$env:TEMP\tbmock$($i%4)$j`"",'--window-size=1024,600','--virtual-time-budget=5000',"--screenshot=`"$r\t$j.png`"","`"$u`?t=$($j[0])&part=$($j[1])`"" }; $ps | Wait-Process -Timeout 40 }
Add-Type -AssemblyName System.Drawing
$Themes | % { $f="$r\t$($_)s.png"; $im=[Drawing.Bitmap]::FromFile($f); $c=$im.Clone((New-Object Drawing.Rectangle 0,0,1012,248),$im.PixelFormat); $im.Dispose(); $c.Save($f); $c.Dispose() }
