# Renders the idle clock layers: t#c.png (background) and t#f.png (dial + hands). -Mock writes previews to $env:TEMP\tt instead
param([switch]$Mock,[int[]]$Themes=1..8)
$e="${env:ProgramFiles(x86)}\Microsoft\Edge\Application\msedge.exe"
$r="$PSScriptRoot\res\drawable-nodpi"; $u=([Uri]"$(Split-Path $PSScriptRoot)\themes\idle.html").AbsoluteUri
$jobs=@(foreach($t in $Themes){ if($Mock){ ,@("$u`?t=$t","$env:TEMP\tt\m$t.png") } else { foreach($p in 'c','f'){ ,@("$u`?t=$t&part=$p","$r\t$t$p.png") } } })
for($i=0;$i -lt $jobs.Count;$i+=4){ $k=0; $ps=foreach($j in $jobs[$i..([math]::Min($i+3,$jobs.Count-1))]){ Start-Process $e -PassThru -WindowStyle Hidden -ArgumentList '--headless=new','--disable-gpu','--hide-scrollbars','--no-first-run','--default-background-color=00000000',"--user-data-dir=`"$env:TEMP\tbidle$k`"",'--window-size=1024,600','--virtual-time-budget=5000',"--screenshot=`"$($j[1])`"","`"$($j[0])`""; $k++ }; $ps | Wait-Process -Timeout 40 }
