$e=@("${env:ProgramFiles(x86)}\Microsoft\Edge\Application\msedge.exe","$env:ProgramFiles\Google\Chrome\Application\chrome.exe") | ? { Test-Path $_ } | select -First 1
$names='1-blackout','2-chrome','3-liquid-glass','4-red-room','5-morning','6-bauhaus','7-hi-fi','8-manga'
$u=([Uri]"$PSScriptRoot\themes.html").AbsoluteUri
foreach($b in @(0..3),@(4..7)){ $ps=foreach($i in $b){ Start-Process $e -PassThru -WindowStyle Hidden -ArgumentList '--headless=new','--disable-gpu','--hide-scrollbars','--no-first-run',"--user-data-dir=`"$env:TEMP\tbmock$i`"",'--window-size=1024,600','--virtual-time-budget=5000',"--screenshot=`"$PSScriptRoot\$($names[$i]).png`"","`"$u`?t=$($i+1)`"" }; $ps | Wait-Process -Timeout 40 }
Add-Type -AssemblyName System.Drawing
$s=New-Object Drawing.Bitmap 2088,2520; $g=[Drawing.Graphics]::FromImage($s); $g.Clear([Drawing.Color]::Gray)
0..7 | % { $im=[Drawing.Image]::FromFile("$PSScriptRoot\$($names[$_]).png"); "$($names[$_]) $($im.Width)x$($im.Height)"; $g.DrawImage($im,($_%2)*1048+8,[math]::Floor($_/2)*630,1024,600); $im.Dispose() }
$s.Save("$PSScriptRoot\all-themes.png"); $g.Dispose(); $s.Dispose()
