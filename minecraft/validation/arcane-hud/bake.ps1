$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
Add-Type -ReferencedAssemblies System.Drawing -TypeDefinition @'
using System;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Drawing.Imaging;

public static class ArcaneAtlas {
    static Color C(int rgb) { return Color.FromArgb(unchecked((int)0xff000000) | rgb); }
    static Color Gold = C(0xd9bd82), Bright = C(0xf5dda4), Bronze = C(0x6d5334);
    static Color Violet = C(0x8365c4), Obsidian = C(0x101019);

    static void Polygon(Graphics g, Color color, params int[] xy) {
        var points = new Point[xy.Length / 2];
        for (int i = 0; i < points.Length; i++) points[i] = new Point(xy[2*i], xy[2*i+1]);
        using (var brush = new SolidBrush(color)) g.FillPolygon(brush, points);
    }
    static void Line(Graphics g, Color c, int x, int y, int xx, int yy) {
        using (var pen = new Pen(c, 1)) g.DrawLine(pen, x, y, xx, yy);
    }
    static void Crystal(Graphics g, int x, int y, int size) {
        Polygon(g, Bronze, x, y-size, x+size, y, x, y+size, x-size, y);
        Polygon(g, Violet, x, y-size+1, x+size-1, y, x, y+size-1, x-size+1, y);
        Polygon(g, C(0xd6adeb), x, y-size+1, x, y+1, x-size+1, y);
        Polygon(g, C(0x4d386f), x+size-1, y, x, y+size-1, x, y+1);
    }
    static void Slot(Graphics g, int x, bool selected) {
        var metal = selected ? Bright : Bronze;
        var inside = selected ? C(0x30233e) : Obsidian;
        Polygon(g, Color.FromArgb(245, Obsidian), x+3,16,x+19,16,x+22,19,x+22,35,x+19,38,x+3,38,x,35,x,19);
        using (var b = new LinearGradientBrush(new Rectangle(x+2,18,18,18), inside, C(0x090911), 90))
            g.FillRectangle(b,x+2,18,18,18);
        Line(g,metal,x+4,16,x+17,16); Line(g,metal,x+4,37,x+17,37);
        Line(g,metal,x,21,x,32); Line(g,metal,x+21,21,x+21,32);
        Line(g,metal,x+1,19,x+4,16); Line(g,metal,x+20,19,x+17,16);
        Line(g,metal,x+1,34,x+4,37); Line(g,metal,x+20,34,x+17,37);
        if (selected) {
            Line(g,Violet,x+4,18,x+17,18); Line(g,Violet,x+4,35,x+17,35);
            Line(g,Gold,x+2,21,x+2,24); Line(g,Gold,x+19,21,x+19,24);
        }
    }
    public static void Bake(string path) {
        using (var bitmap = new Bitmap(128,128,PixelFormat.Format32bppArgb))
        using (var g = Graphics.FromImage(bitmap)) {
            g.Clear(Color.Transparent);
            Polygon(g, Color.FromArgb(244,Obsidian), 3,0,9,0,12,3,12,9,9,12,3,12,0,9,0,3);
            Polygon(g, C(0x22212e), 4,1,8,1,11,4,11,8,8,11,4,11,1,8,1,4);
            Line(g,Gold,3,0,8,0); Line(g,Bronze,3,11,8,11);
            Line(g,Gold,0,3,0,8); Line(g,Bronze,11,3,11,8);
            Line(g,Gold,0,3,3,0); Line(g,Gold,8,0,11,3);
            Line(g,Bronze,0,8,3,11); Line(g,Bronze,8,11,11,8);
            Line(g,C(0x4e3b54), 3,10,8,10);

            var stops = new[]{0xfbfbfb,0xe4e4e4,0xbcbcbc,0x9d9d9d,0x808080,0x606060};
            for (int i=0; i<stops.Length; i++) Line(g,C(stops[i]),16,i,23,i);
            Crystal(g,107,4,4);
            Slot(g,24,false);
            Slot(g,48,true);

            g.SmoothingMode = SmoothingMode.AntiAlias;
            using (var b = new LinearGradientBrush(new Rectangle(83,19,42,42), C(0x423155), Obsidian, 90))
                g.FillEllipse(b,83,19,42,42);
            using (var p = new Pen(Bronze, 2)) g.DrawEllipse(p,83.5f,19.5f,41,41);
            using (var p = new Pen(Gold, 1)) g.DrawEllipse(p,85,21,38,38);
            using (var p = new Pen(C(0x5f4f78), 1)) g.DrawEllipse(p,88,24,32,32);
            using (var p = new Pen(Bright, 1)) {
                g.DrawArc(p,83,19,42,42,198,40);
                g.DrawArc(p,83,19,42,42,302,40);
            }
            Crystal(g,104,36,9);
            Crystal(g,83,40,3); Crystal(g,125,40,3);
            Polygon(g, Obsidian, 91,52,95,49,113,49,117,52,113,61,95,61);
            Line(g, Bronze,95,49,113,49); Line(g,Bronze,95,61,113,61);
            g.SmoothingMode = SmoothingMode.None;

            var white = Color.White;
            Polygon(g,white, 0,67,2,65,4,65,5,67,6,65,8,65,10,67,9,69,5,73,1,69);
            Polygon(g,white, 12,66,17,64,22,66,21,70,17,74,13,70);
            Line(g,C(0x777777),17,66,17,71);
            Polygon(g,white, 25,70,27,66,31,65,34,68,32,72,27,73);
            Line(g,C(0x777777),27,70,31,67);
            Polygon(g,white, 41,64,45,70,44,72,41,74,38,72,37,70);
            Line(g,C(0x888888),40,68,39,71);
            Polygon(g,white, 53,64,56,69,53,74,50,69);
            Polygon(g,white, 65,64,70,73,60,73);
            Line(g,C(0x444444),65,67,65,70);
            Polygon(g,white, 73,69,77,65,81,69,77,73);
            Polygon(g,C(0x444444), 75,69,77,67,79,69,77,71);
            bitmap.Save(path,ImageFormat.Png);
        }
    }
}
'@
$target = Join-Path $PSScriptRoot '../../src/main/resources/assets/towerofentropy/textures/gui/arcane_hud.png'
[ArcaneAtlas]::Bake([IO.Path]::GetFullPath($target))
