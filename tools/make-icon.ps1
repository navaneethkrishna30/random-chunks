# Draws the mod's icon: nine chunks, each made of one block.
# Usage: make-icon.ps1 <output.png>
param([Parameter(Mandatory)][string]$Out)
Add-Type -ReferencedAssemblies System.Drawing -TypeDefinition @'
using System;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Drawing.Imaging;

public static class ChunkIcon {
    const int N = 1024;

    static Color Shade(Color c, double f) {
        Color to = f <= 1 ? Color.Black : Color.White;
        double t = f <= 1 ? 1 - f : f - 1;
        return Color.FromArgb((int)(c.R + (to.R - c.R) * t), (int)(c.G + (to.G - c.G) * t), (int)(c.B + (to.B - c.B) * t));
    }
    static void Face(Graphics g, Color c, params PointF[] p) {
        using (var b = new SolidBrush(c)) g.FillPolygon(b, p);
        using (var e = new Pen(c, 1.5f)) g.DrawPolygon(e, p);
    }

    public static void Draw(string file) {
        var rnd = new Random(8);
        Color[] c = { Color.FromArgb(96, 176, 62), Color.FromArgb(232, 190, 60), Color.FromArgb(150, 60, 190), Color.FromArgb(214, 66, 52), Color.FromArgb(118, 122, 128), Color.FromArgb(74, 206, 214), Color.FromArgb(178, 128, 76), Color.FromArgb(236, 236, 242), Color.FromArgb(52, 92, 200) };
        int[] h = { 9, 7, 8, 6, 8, 5, 7, 5, 4 };
        double unit = 47, ax = unit * Math.Sqrt(3) / 2, ay = unit / 2;
        using (var big = new Bitmap(N, N, PixelFormat.Format32bppArgb))
        using (var g = Graphics.FromImage(big)) {
            g.SmoothingMode = SmoothingMode.AntiAlias;
            g.PixelOffsetMode = PixelOffsetMode.HighQuality;
            using (var clip = new GraphicsPath()) {
                float d = 400;
                clip.AddArc(0, 0, d, d, 180, 90); clip.AddArc(N - d, 0, d, d, 270, 90);
                clip.AddArc(N - d, N - d, d, d, 0, 90); clip.AddArc(0, N - d, d, d, 90, 90);
                clip.CloseFigure();
                using (var b = new LinearGradientBrush(new Rectangle(0, 0, N, N), Color.FromArgb(52, 66, 108), Color.FromArgb(16, 18, 34), 90f)) g.FillPath(b, clip);
            }
            Func<double, double, double, PointF> P = (x, y, z) => new PointF((float)(512 + (x - y) * ax), (float)(500 + (x + y) * ay - z * unit));
            for (int x = 0; x < 9; x++) for (int y = 0; y < 9; y++) {
                int k = x / 3 * 3 + y / 3;
                double px = x + x / 3 * 0.35, py = y + y / 3 * 0.35;
                for (int z = 0; z < h[k]; z++) {
                    Color o = Shade(c[k], 1 + (rnd.NextDouble() - 0.5) * 0.2);
                    Face(g, o, P(px, py, z + 1), P(px + 1, py, z + 1), P(px + 1, py + 1, z + 1), P(px, py + 1, z + 1));
                    Face(g, Shade(o, 0.74), P(px, py + 1, z + 1), P(px + 1, py + 1, z + 1), P(px + 1, py + 1, z), P(px, py + 1, z));
                    Face(g, Shade(o, 0.52), P(px + 1, py, z + 1), P(px + 1, py + 1, z + 1), P(px + 1, py + 1, z), P(px + 1, py, z));
                }
            }
            using (var small = new Bitmap(512, 512, PixelFormat.Format32bppArgb))
            using (var s = Graphics.FromImage(small)) {
                s.InterpolationMode = InterpolationMode.HighQualityBicubic; s.PixelOffsetMode = PixelOffsetMode.HighQuality;
                s.DrawImage(big, new Rectangle(0, 0, 512, 512));
                small.Save(file, ImageFormat.Png);
            }
        }
    }
}
'@
[ChunkIcon]::Draw($Out)
