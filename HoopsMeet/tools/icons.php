<?php
// HoopsMeet — genera le icone PNG dell'app (192, 512, maskable) e l'immagine di anteprima social con GD.
// Uso: php tools/icons.php   © Roberto Di Flumeri
declare(strict_types=1);

function draw_logo(int $size, bool $maskable = false): GdImage
{
    $s = 4; // disegno 4 volte più grande e poi riduco: bordi morbidi
    $W = $size * $s;
    $im = imagecreatetruecolor($W, $W);
    imagesavealpha($im, true);
    imagefill($im, 0, 0, imagecolorallocatealpha($im, 0, 0, 0, 127));
    $navy = imagecolorallocate($im, 11, 18, 48);
    $blue = imagecolorallocate($im, 27, 42, 107);
    $orange = imagecolorallocate($im, 255, 122, 26);
    $dark = imagecolorallocate($im, 58, 26, 5);
    $gold = imagecolorallocate($im, 255, 178, 26);

    // Sfondo: quadrato pieno per maskable, arrotondato per le icone normali.
    $r = $maskable ? 0 : (int) ($W * 0.23);
    for ($y = 0; $y < $W; $y++) {
        $c = imagecolorallocate($im, (int) (27 - 16 * $y / $W), (int) (42 - 24 * $y / $W), (int) (107 - 59 * $y / $W));
        imageline($im, 0, $y, $W - 1, $y, $c);
    }
    if ($r) {
        $clear = imagecolorallocatealpha($im, 0, 0, 0, 127);
        imagealphablending($im, false);
        foreach ([[0, 0], [$W - $r, 0], [0, $W - $r], [$W - $r, $W - $r]] as [$cx, $cy]) {
            for ($y = 0; $y < $r; $y++) for ($x = 0; $x < $r; $x++) {
                $ox = $cx ? $x : $r - 1 - $x; $oy = $cy ? $y : $r - 1 - $y;
                if ($ox * $ox + $oy * $oy > $r * $r) imagesetpixel($im, $cx + $x, $cy + $y, $clear);
            }
        }
        imagealphablending($im, true);
    }
    $k = $maskable ? 0.78 : 1.0; // area sicura per le icone maskable
    $o = ($W - $W * $k) / 2;
    $p = fn (float $v) => (int) ($o + $v / 64 * $W * $k);   // posizione
    $d = fn (float $v) => (int) ($v / 64 * $W * $k);        // dimensione
    // Pallone
    imagefilledellipse($im, $p(27), $p(27), $d(32), $d(32), $orange);
    imagesetthickness($im, max(2, $d(1.8)));
    imageline($im, $p(11), $p(27), $p(43), $p(27), $dark);
    imageline($im, $p(27), $p(11), $p(27), $p(43), $dark);
    imagearc($im, $p(5), $p(27), $d(26), $d(34), -38, 38, $dark);
    imagearc($im, $p(49), $p(27), $d(26), $d(34), 142, 218, $dark);
    // Segnaposto
    imagefilledellipse($im, $p(46), $p(39), $d(18), $d(18), $gold);
    imagefilledpolygon($im, [$p(38.5), $p(43), $p(53.5), $p(43), $p(46), $p(54)], $gold);
    imagefilledellipse($im, $p(46), $p(39), $d(7), $d(7), $navy);

    $out = imagecreatetruecolor($size, $size);
    imagesavealpha($out, true);
    imagealphablending($out, false);
    imagecopyresampled($out, $im, 0, 0, 0, 0, $size, $size, $W, $W);
    return $out;
}

$dir = __DIR__ . '/../assets/icons';
imagepng(draw_logo(192), "$dir/icon-192.png");
imagepng(draw_logo(512), "$dir/icon-512.png");
imagepng(draw_logo(512, true), "$dir/icon-maskable.png");

// Anteprima per i social (1200x630) e copertina per la vetrina AIForge (1600x900).
function banner(int $W, int $H): GdImage
{
    $k = $W / 1200;
    $im = imagecreatetruecolor($W, $H);
    for ($y = 0; $y < $H; $y++) imageline($im, 0, $y, $W - 1, $y, imagecolorallocate($im, (int) (27 - 16 * $y / $H), (int) (42 - 24 * $y / $H), (int) (107 - 59 * $y / $H)));
    $logo = (int) (300 * $k);
    $top = (int) (($H - $logo) / 2);
    imagecopy($im, draw_logo($logo), (int) (90 * $k), $top, 0, 0, $logo, $logo);
    $font = null;
    foreach (['C:/Windows/Fonts/segoeuib.ttf', 'C:/Windows/Fonts/arialbd.ttf', '/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'] as $f) if (is_file($f)) { $font = $f; break; }
    if ($font) {
        $white = imagecolorallocate($im, 238, 242, 255);
        $orange = imagecolorallocate($im, 255, 122, 26);
        $muted = imagecolorallocate($im, 154, 168, 214);
        $x = (int) (440 * $k);
        $y0 = $top + (int) (135 * $k);
        imagettftext($im, 76 * $k, 0, $x, $y0, $white, $font, 'Hoops');
        $box = imagettfbbox(76 * $k, 0, $font, 'Hoops');
        imagettftext($im, 76 * $k, 0, $x + $box[2] - $box[0], $y0, $orange, $font, 'Meet');
        imagettftext($im, 30 * $k, 0, $x + (int) (4 * $k), $y0 + (int) (65 * $k), $white, $font, 'Trova, organizza e gioca a basket');
        imagettftext($im, 30 * $k, 0, $x + (int) (4 * $k), $y0 + (int) (110 * $k), $white, $font, 'nella tua zona!');
        imagettftext($im, 20 * $k, 0, $x + (int) (4 * $k), $y0 + (int) (180 * $k), $muted, $font, 'Un progetto AIForge  ·  © Roberto Di Flumeri');
    }
    return $im;
}
imagepng(banner(1200, 630), "$dir/og.png");
imagepng(banner(1600, 900), "$dir/cover.png");
echo "Icone create in assets/icons\n";
