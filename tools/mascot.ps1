# Draws the assistant's mascot from a hand-written pixel map: M.I.C.A, as the owner wants her.
# Usage: powershell -File tools/mascot.ps1 [-Out path] [-Preview path]
# Each map row is 32 characters (the left half, mirrored to the right) or 64 characters (the whole row).
param(
	[string]$Out = (Join-Path $PSScriptRoot '..\src\main\resources\assets\civilcraft\textures\font\mascot.png'),
	[string]$Preview = ''
)
Add-Type -AssemblyName System.Drawing

$palette = New-Object 'System.Collections.Generic.Dictionary[string,string]'
$colours = @(
	'O #3b1f3d', 'H #e79ad6', 'h #b86bb0', 'd #86407f', 'L #fbd3f1', 'S #ffe6d8', 's #f0b3a3',
	'p #ff9db5', 'K #2a1630', 'k #9c1450', 'E #ff2e7e', 'e #ff8db8', 'W #ffffff', 'N #0d0d14',
	'T #ff7a9a', 'B #4b4b58', 'b #6c6c7e', 'G #a6a6b6', 'g #85859a', 'w #e9e9f2', 'Z #dfe3ee',
	'z #9aa1b5'
)
foreach ($entry in $colours) { $palette.Add($entry.Substring(0, 1), $entry.Substring(2)) }

# Head and shoulders, 80 rows. Each row is the left half (32 characters), mirrored to the right.
# Long orchid-pink hair with a fringe, soft red eyes, a closed smile with one fang, a dark stitched collar and a black bow with a silver bell. No horns.
# The overlays below put the lights in both eyes on the same side and leave one fang and a small drip at the lip.
$map = @'
................................
................................
................................
.........................OOOOOOO
......................OOOHHHHHHh
....................OOHHHHHHHHHh
..................OOHHHHHHHHHHHh
.................OHHHHHHHHHHHHHh
................OHHHHLLLLHHHHHHh
...............OHHLLLLLLLLHHLLLH
..............OhHLLLLLLLLHHLLLLH
.............OhHHHLLLLLHHHHHLLHH
............OhHHHHHHHHHHHHHHHHHH
............OhHHHHHHHHHHHHHHhHHH
...........OhHHHHHHHHHHHHHHHhHHH
...........OhHHHHHHHHHhHHHHHhHHH
..........OhHHHHHHHHHHhHHHHHhHHH
..........OhHHHHHHHHHHhHHHHHhHHH
.........OhHHHHHHHHHHHhHHHHHhHHH
.........OhHHHHHHHHHHHhHHHHhHHHH
.........OhHHHHHHHHHHhHHHHHhHHHH
.........OhHHHHHHHHHHhHHHHHhHHHH
.........OhHHHHHHHHHHhHHHHHhHHHH
........OhHHHHHHHHHHHhHHHHHhHHHH
........OhHHHHHHHHHHHhHHHHHhHHHH
........OhHHHHHHHHHHHhHHHHHhHHHH
........OhHHHHHHHHHHHhHHHHHSSHHH
........OhHHHHHHHHHHHsHHHHHSSHHH
........OhHHHHHHHHHHHSHHHHsSSHHH
........OhHHHHHHHHHHHSshhsSSSHHH
........OhHHHhHHHHHHsSSssSSSSsHH
.........OhHHhHHHHHsSKKKKKKKSSHH
.........OhHHhHHHhsKKKKKKKKKKSsh
.........OhHHhHHhsKKwkkkkkkkwSSs
.........OhHHhHHhSSWWkWWEEEkWSSS
.........OhHHhHHhSSWWEWWNNEEWSSS
.........OhHHhHHhSSWWEEENNEEWSSS
........OhHHHhLHhSSSWeEENNEeSSSS
........OhHHHhLHhSSSSeeEEEWeSSSS
........OhHHHhLHhSSSSSeeeeeSSSSS
........OhHHHhLHhSSSKKsssssSSSSS
........OhHHHhLHhSSSSSSSSSSSSSSS
........OhHHHhLHhSSppppppSSSSSSS
.......OhHHHHhLHhSSSppppSSSSSSSS
.......OhhHHHhLHhdSSSSSSSSSSSSSs
.......OhhHHHhLHhdSSSSSSSSSSSSSS
.......OhhHHHhHHhddSSSSSSSKSSSSS
.......OhhHHHhHHhdddsSSSSSSKKKKK
.......OhhHHHhHHhddddsSSSSSSWSSS
........OhhHHhHHhdddddsSSSSSSSss
........OhhLHhHHhddddddsSSSSSSSS
........OhhLHhHHhdddddddsSSSSSSS
........OhhLHhHHhdddddddddsSSSSS
........OhhLHhHHhdddddddddddsSSS
......OhhHHLHhHHhddddddddddssssS
......OhhHHLHhHHhddddddddddsssss
......OhhHHLHhHHhddddddddddsSSSS
......OhhHHLhhHHhdddddddNNNsSSSS
......OhhHHLhhHHHHHHHNBNNNNNNSSS
......OhhHHLhhHHHHHNBBNNbbNNNNNN
......OhhHHLhHHHHNBBBBNbNNNNbNNN
.......OhhHHhHHHNBBBBBNNNNNbNNNN
.......OhhHHhHHNwBBBBBBNNNNNNGNN
.......OhhHHhHNBBBBBBwBBNNNgNGGN
.......OhhHHhNBBBBwBwwwBBNgNNGZZ
.......OhhHHhNBBBBBBBwBBNgNNGZWZ
.....OhhHHHHhNBBBBBBwBBNgGNNGZZZ
.....OhhHHHHhNBBBBBBBBNgGGNGGzzN
.....OhhHHHHhNBBBBBBBNwGGGGGGGzN
.....OhhHHHHhNBBBBBBBNgGGGGGGGGg
.....OhhHHHHhNBBBBBBBNgGGGGGGGGN
.....OhhHHHHhNBBBBBBBNgGGGGGGGGN
.....OhhHHHHhNBBwBBBBNgGGGGGGGGg
....OhhHHHHHhNBwwwBBBNgGGGGGGGGg
....OhhHHHHHhNBBwBBBBNgGGGGGGGGg
....OhhHHHHHhNBBBBBBBNgGGGGGGGGg
....OhhHHHHHhNBBBBBBBNgGGGGGGGGN
....OhhHHHHHhNBBBBBBBNgGGGGGGGGN
....OhhHHHHHhNBBBBBBBNgGGGGGGGGg
....OhhHHHHHhNBBBBBBBNgGGGGGGGGg
'@

# Overlays (rect row col row col letter). Mirrored ones are drawn on both halves.
$mirrored = @()
$plain = @(
	'rect 34 40 35 41 E', 'rect 34 37 35 38 W', 'rect 38 37 38 37 E', 'rect 38 41 38 41 W', 'rect 48 35 48 35 S', 'rect 48 36 49 36 N'
)

$rows = $map -split "`r?`n" | Where-Object { $_ -ne '' }
$width = 64
$height = $rows.Count
$grid = New-Object 'char[,]' $height, $width
for ($y = 0; $y -lt $height; $y++) {
	$row = $rows[$y]
	if ($row.Length -eq ($width / 2)) {
		$row = $row + (-join $row.ToCharArray()[($row.Length - 1)..0])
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
	$scale = 6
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
