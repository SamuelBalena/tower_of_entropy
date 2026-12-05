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
    static void Backpack(Graphics g, int x, int y, Color body, Color strap) {
        Polygon(g, body, x+2,y+4,x+4,y+2,x+8,y+2,x+10,y+4,x+10,y+10,x+2,y+10);
        Line(g,body,x+4,y+1,x+8,y+1);
        Line(g,strap,x+3,y+5,x+9,y+5);
        Line(g,strap,x+6,y+5,x+6,y+8);
        Line(g,strap,x+5,y+8,x+7,y+8);
    }

    public static void BakeItem(string path) {
        using (var bitmap = new Bitmap(16,16,PixelFormat.Format32bppArgb))
        using (var g = Graphics.FromImage(bitmap)) {
            Backpack(g, 2, 2, C(0x96633e), C(0xe7bc75));
            bitmap.Save(path, ImageFormat.Png);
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
            Slot(g,24,false);
            Slot(g,48,true);

            var white = Color.White;
            Polygon(g,white, 0,67,2,65,4,65,5,67,6,65,8,65,10,67,9,69,5,73,1,69);
            Polygon(g,white, 12,66,17,64,22,66,21,70,17,74,13,70);
            Line(g,C(0x777777),17,66,17,71);
            Polygon(g,white, 25,70,27,66,31,65,34,68,32,72,27,73);
            Line(g,C(0x777777),27,70,31,67);
            Polygon(g,white, 41,64,45,70,44,72,41,74,38,72,37,70);
            Line(g,C(0x888888),40,68,39,71);
            Polygon(g,white, 50,72,54,65,57,65,55,70,54,70,53,73);
            Polygon(g,white, 65,64,70,73,60,73);
            Line(g,C(0x444444),65,67,65,70);

            // Sword, shield, pickaxe, axe, hoe and shovel. Each occupies its own 16 px cell.
            Polygon(g,white, 1,89,7,83,10,81,10,85,4,90);
            Line(g,white,1,86,5,90); Line(g,white,1,90,3,88);
            Polygon(g,white, 17,82,22,81,27,82,26,87,22,91,18,87);
            Line(g,C(0x888888),22,83,22,88);
            Line(g,white,33,90,40,83); Line(g,white,34,90,40,84);
            Polygon(g,white, 34,82,38,81,41,82,43,86,39,84,36,83);
            Line(g,white,49,90,56,83); Line(g,white,50,90,56,84);
            Polygon(g,white, 51,82,55,80,59,84,57,86,54,84);
            Line(g,white,65,90,72,83); Line(g,white,66,90,73,84);
            Polygon(g,white, 67,81,73,81,75,84,73,86,72,83,67,83);
            Line(g,white,81,90,87,84); Line(g,white,82,90,87,85);
            Polygon(g,white, 86,83,89,80,92,83,89,86,87,86);
            Backpack(g, 96, 80, white, C(0x777777));
            bitmap.Save(path,ImageFormat.Png);
        }
    }
}
'@
$target = Join-Path $PSScriptRoot '../../src/main/resources/assets/towerofentropy/textures/gui/arcane_hud.png'
[ArcaneAtlas]::Bake([IO.Path]::GetFullPath($target))

$item = Join-Path $PSScriptRoot '../../src/main/resources/assets/towerofentropy/textures/item/backpack.png'
New-Item -ItemType Directory -Path (Split-Path $item -Parent) -Force | Out-Null
[ArcaneAtlas]::BakeItem([IO.Path]::GetFullPath($item))