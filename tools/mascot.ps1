# Draws the assistant's mascot from a hand-written pixel map: Cara, as the owner wants her.
# Usage: powershell -File tools/mascot.ps1 [-Out path] [-Preview path]
# Each map row is 16 characters (the left half, mirrored to the right) or 32 characters (the whole row).
param(
	[string]$Out = (Join-Path $PSScriptRoot '..\src\main\resources\assets\civilcraft\textures\font\mascot.png'),
	[string]$Preview = ''
)
Add-Type -AssemblyName System.Drawing

$palette = New-Object 'System.Collections.Generic.Dictionary[string,string]'
$colours = @(
	'O #3b1f3d', 'H #ff7eb6', 'h #d94f94', 'L #ffc7e0', 'S #ffe3d2', 's #f0b6a0', 'p #ffa8bd',
	'K #3a2d4d', 'k #7a679a', 'E #ff2f9c', 'e #ff9fd3', 'W #ffffff', 'R #a3214a', 'T #ff7a9a',
	'B #1e1e28', 'b #51516b', 'N #0a0a10', 'Y #ffd23f', 'y #c99a16'
)
foreach ($entry in $colours) { $palette.Add($entry.Substring(0, 1), $entry.Substring(2)) }

# Head and shoulders, 40 rows. Each row is the left half (16 characters), mirrored to the right.
# Long pink hair, two small dark horns, glowing pink eyes, an open smile, a black jacket and a black bow with a bell at the collar.
$map = @'
................
.....k..........
.....KK.........
......KKK.OOOOOO
.......KKOOHHHHH
......OHHHHHLLHh
.....OHHHHHHLLLh
....OHHHHHHHHLLh
....OHHHHHHHHHHh
...OHHHHHHHHHHHh
...OHHHHHHHHHHHH
...OHHHHHHHHHSSS
...OHHHHHHHSSSSS
...OHHHHHHSSSSSS
...OHHHHHSSSSSSS
...OHHHHhSOOOOOS
...OHHHHhSOEWEES
...OHHHHhSOEEEES
...OHHHHhSseEEeS
...OHHHHhSSsssSS
...OHHHHhSpppSSs
...OHHHHHSSSSSSS
...OHHHHHSSSSOOO
...OHHHHHSSSSORR
...OHHHHHSSSSSOT
...OHHHHHHSSSSSO
...OHHHHHHHSSSSS
...OHHHHHHHHssss
...OHHHHHNNNNSNN
...OHHBBBNNbNNNN
...OHHBBBBNNNsNN
..OHHHBBBBBBBWWy
..OHHHBBBBBBBbWY
..OHHHBBBBBBBBYY
..OHHHBBBBBBBBBy
.OHHHHBBBBBBBbBB
.OHHHHBBBBBBbBBB
.OHHHhBBBBBBbBBB
.OHHhhBBBBBBBbBB
.OhhhOBBBBBBBBBB
'@

# Overlays (rect row col row col letter). Mirrored ones are drawn on both halves.
$mirrored = @(
	'rect 7 8 8 9 L', 'rect 25 3 30 3 h', 'rect 28 4 33 4 h', 'rect 12 11 13 11 h'
)
$plain = @()

$rows = $map -split "`r?`n" | Where-Object { $_ -ne '' }
$width = 32
$height = $rows.Count
$grid = New-Object 'char[,]' $height, $width
for ($y = 0; $y -lt $height; $y++) {
	$row = $rows[$y]
	if ($row.Length -eq 16) {
		$row = $row + (-join $row.ToCharArray()[15..0])
	}
	if ($row.Length -ne $width) {
		throw "Map row $y has $($row.Length) characters"
	}
	for ($x = 0; $x -lt $width; $x++) {
		$grid[$y, $x] = $row[$x]
	}
}

function Apply-Rect([string]$spec, [bool]$mirror) {
	$p = $spec.Split(' ')
	$r0 = [int]$p[1]; $c0 = [int]$p[2]; $r1 = [int]$p[3]; $c1 = [int]$p[4]; $ch = $p[5][0]
	for ($y = $r0; $y -le $r1; $y++) {
		for ($x = $c0; $x -le $c1; $x++) {
			$grid[$y, $x] = $ch
			if ($mirror) {
				$grid[$y, ($width - 1 - $x)] = $ch
			}
		}
	}
}
$mirrored | ForEach-Object { Apply-Rect $_ $true }
$plain | ForEach-Object { Apply-Rect $_ $false }

function To-Colour([string]$hex) {
	[System.Drawing.Color]::FromArgb(255, [Convert]::ToInt32($hex.Substring(1, 2), 16), [Convert]::ToInt32($hex.Substring(3, 2), 16), [Convert]::ToInt32($hex.Substring(5, 2), 16))
}

$bitmap = New-Object System.Drawing.Bitmap $width, $height, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
for ($y = 0; $y -lt $height; $y++) {
	for ($x = 0; $x -lt $width; $x++) {
		$ch = [string]$grid[$y, $x]
		if ($ch -eq '.') {
			$bitmap.SetPixel($x, $y, [System.Drawing.Color]::FromArgb(0, 0, 0, 0))
		} elseif ($palette.ContainsKey($ch)) {
			$bitmap.SetPixel($x, $y, (To-Colour $palette[$ch]))
		} else {
			throw "No colour for '$ch' at row $y column $x"
		}
	}
}
$outPath = [System.IO.Path]::GetFullPath($Out)
New-Item -ItemType Directory -Force -Path ([System.IO.Path]::GetDirectoryName($outPath)) | Out-Null
$bitmap.Save($outPath, [System.Drawing.Imaging.ImageFormat]::Png)
if ($Preview -ne '') {
	$scale = 12
	$big = New-Object System.Drawing.Bitmap ($width * $scale), ($height * $scale)
	$g = [System.Drawing.Graphics]::FromImage($big)
	$g.Clear([System.Drawing.Color]::FromArgb(255, 40, 40, 50))
	$g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
	$g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::Half
	$g.DrawImage($bitmap, 0, 0, ($width * $scale), ($height * $scale))
	$big.Save([System.IO.Path]::GetFullPath($Preview), [System.Drawing.Imaging.ImageFormat]::Png)
	$g.Dispose(); $big.Dispose()
}
$bitmap.Dispose()
Write-Output "Wrote $outPath ($width x $height)"
