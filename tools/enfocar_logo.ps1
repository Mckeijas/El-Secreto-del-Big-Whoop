param([string]$Origen, [string]$Destino, [int]$Factor = 3, [double]$Cantidad = 0.9)
Add-Type -ReferencedAssemblies System.Drawing -TypeDefinition @'
using System;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Drawing.Imaging;
using System.Runtime.InteropServices;

public static class Enfoque {
    static byte[] Bytes(Bitmap b, out BitmapData d) {
        d = b.LockBits(new Rectangle(0, 0, b.Width, b.Height), ImageLockMode.ReadWrite, PixelFormat.Format32bppArgb);
        var px = new byte[b.Width * b.Height * 4];
        Marshal.Copy(d.Scan0, px, 0, px.Length);
        return px;
    }

    // Desenfoque de caja horizontal + vertical, radio r, sobre canales premultiplicados por alfa.
    static float[] Desenfocar(float[] c, int w, int h, int r) {
        var t = new float[c.Length]; var o = new float[c.Length];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            float s = 0; int n = 0;
            for (int k = -r; k <= r; k++) { int xx = x + k; if (xx < 0 || xx >= w) continue; s += c[y*w+xx]; n++; }
            t[y*w+x] = s / n;
        }
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            float s = 0; int n = 0;
            for (int k = -r; k <= r; k++) { int yy = y + k; if (yy < 0 || yy >= h) continue; s += t[yy*w+x]; n++; }
            o[y*w+x] = s / n;
        }
        return o;
    }

    public static Bitmap Ampliar(Bitmap src, int factor, double cantidad) {
        int w = src.Width * factor, h = src.Height * factor;
        var b = new Bitmap(w, h, PixelFormat.Format32bppArgb);
        using (var g = Graphics.FromImage(b)) {
            g.InterpolationMode = InterpolationMode.HighQualityBicubic;
            g.PixelOffsetMode = PixelOffsetMode.HighQuality;
            g.CompositingQuality = CompositingQuality.HighQuality;
            var at = new ImageAttributes(); at.SetWrapMode(WrapMode.TileFlipXY);
            g.DrawImage(src, new Rectangle(0, 0, w, h), 0, 0, src.Width, src.Height, GraphicsUnit.Pixel, at);
        }
        BitmapData d; var px = Bytes(b, out d);
        int n = w * h;
        // Máscara de desenfoque en color (premultiplicado) y en alfa: borde más definido sin halos de color.
        for (int canal = 0; canal < 4; canal++) {
            var c = new float[n];
            for (int i = 0; i < n; i++) c[i] = canal == 3 ? px[i*4+3] : px[i*4+canal] * px[i*4+3] / 255f;
            var bl = Desenfocar(c, w, h, factor);
            for (int i = 0; i < n; i++) c[i] = (float)Math.Max(0, Math.Min(255, c[i] + cantidad * (c[i] - bl[i])));
            if (canal == 3) { for (int i = 0; i < n; i++) px[i*4+3] = (byte)c[i]; }
            else { for (int i = 0; i < n; i++) px[i*4+canal] = (byte)c[i]; } // aún premultiplicado
        }
        for (int i = 0; i < n; i++) {
            int a = px[i*4+3];
            for (int k = 0; k < 3; k++) px[i*4+k] = a == 0 ? (byte)0 : (byte)Math.Min(255, px[i*4+k] * 255 / a);
        }
        Marshal.Copy(px, 0, d.Scan0, px.Length);
        b.UnlockBits(d);
        return b;
    }
}
'@
$src = [System.Drawing.Bitmap]::FromFile($Origen)
$r = [Enfoque]::Ampliar($src, $Factor, $Cantidad)
$r.Save($Destino, [System.Drawing.Imaging.ImageFormat]::Png)
"$($r.Width)x$($r.Height)"
