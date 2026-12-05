$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
Add-Type -ReferencedAssemblies System.Drawing -TypeDefinition @'
using System;
using System.Drawing;
using System.Drawing.Imaging;
using System.IO;

public static class ReferenceSprites {
    static void Crop(Bitmap source, string root, string name, int sx, int sy, int w, int h,
                     Func<int,int,Color,bool> mask) {
        bool center = name=="wings" || name=="shield" || name=="backpack"
            || name=="sword" || name=="pickaxe" || name=="axe" || name=="shovel" || name=="hoe";
        using (var sprite = new Bitmap(w,h,PixelFormat.Format32bppArgb)) {
            int left=w, top=h, right=-1, bottom=-1;
            for (int y=0; y<h; y++) for (int x=0; x<w; x++) {
                Color color = source.GetPixel(sx+x,sy+y);
                if (!mask(x,y,color)) continue;
                sprite.SetPixel(x,y,color);
                left=Math.Min(x,left); top=Math.Min(y,top);
                right=Math.Max(x,right); bottom=Math.Max(y,bottom);
            }
            if (center && right>=left) {
                using (var aligned = new Bitmap(w,h,PixelFormat.Format32bppArgb)) {
                    int dx=(w-(right-left+1))/2-left, dy=(h-(bottom-top+1))/2-top;
                    for (int y=top;y<=bottom;y++) for (int x=left;x<=right;x++) {
                        aligned.SetPixel(x+dx,y+dy,sprite.GetPixel(x,y));
                    }
                    aligned.Save(Path.Combine(root,name+".png"),ImageFormat.Png);
                }
            } else {
                sprite.Save(Path.Combine(root,name+".png"),ImageFormat.Png);
            }
        }
    }

    static bool Gold(Color c) { return c.R >= 55 && c.R > c.B * 1.18 && c.G > c.B * 1.08; }
    static bool Cut(int x,int y,int w,int h,int corner) {
        int dx=Math.Min(x,w-1-x), dy=Math.Min(y,h-1-y);
        return dx+dy >= corner;
    }

    public static void Bake(string input, string output) {
        using (var source = new Bitmap(input)) {
            if (source.Width != 1672 || source.Height != 941) throw new ArgumentException("Unexpected reference size");
            Crop(source,output,"inventory_rail",315,140,1042,598,(x,y,c) =>
                (x<36 || x>=1006 || y<39 || y>=574) && Gold(c));
            Crop(source,output,"portrait_rail",455,208,180,283,(x,y,c) =>
                (x<15 || x>=165 || y<16 || y>=267) && Gold(c));
            Crop(source,output,"character_landscape",1086,577,226,94,(x,y,c) => Gold(c));
            Crop(source,output,"character_header",1060,220,270,65,(x,y,c) =>
                Gold(c) && (y<10 || y>=53 || x<37 || x>=233));
            Crop(source,output,"slot",664,464,54,55,(x,y,c) => Cut(x,y,54,55,12));
            Crop(source,output,"selected",677,841,60,60,(x,y,c) => Cut(x,y,60,60,11));
            Crop(source,output,"hotbar_rail",633,829,405,85,(x,y,c) =>
                (x<49 || x>=355 || y<13 || y>=72) && Gold(c));
            Crop(source,output,"compass_finial",480,24,35,37,(x,y,c) => Gold(c));
            Crop(source,output,"compass_finial_right",1156,24,35,37,(x,y,c) => Gold(c));
            Crop(source,output,"compass_rail",513,21,647,43,(x,y,c) =>
                (x<12 || x>=635 || y<5 || y>=38) && Gold(c));
            Crop(source,output,"compass_center",827,12,19,20,(x,y,c) => Gold(c));
            Crop(source,output,"map_rail",1405,30,240,222,(x,y,c) =>
                (x<18 || x>=222 || y<15 || y>=207) && Gold(c)
                && !(x>=100 && x<=143 && (y<13 || y>=209))
                && !(y>=92 && y<=127 && (x<11 || x>=232)));
            Crop(source,output,"cardinal_rail",1507,17,40,36,(x,y,c) =>
                Cut(x,y,40,36,9) && (x<4 || x>=36 || y<4 || y>=32 || x+y<12
                    || x+35-y<12 || 39-x+y<12 || 74-x-y<12));
            Crop(source,output,"map_arrow",1513,125,29,29,(x,y,c) =>
                c.R>=105 && c.R>c.G*1.06 && c.G>c.B*1.19);
            Crop(source,output,"craft_arrow",869,292,33,38,(x,y,c) => Gold(c));
            Crop(source,output,"stat_health",1081,301,34,33,(x,y,c) => c.R>72 && c.R>c.G*1.38);
            Crop(source,output,"stat_armor",1081,357,34,34,(x,y,c) => Gold(c));
            Crop(source,output,"stat_level",1080,410,34,35,(x,y,c) => Gold(c));
            Crop(source,output,"stat_xp",1080,466,34,34,(x,y,c) => Gold(c));
            Crop(source,output,"hunger",19,870,40,35,(x,y,c) => Gold(c));
            var inventory = Path.Combine(Path.GetDirectoryName(input),"TOE_UI_Referencia_Inventario.png");
            if (File.Exists(inventory)) using (var wings = new Bitmap(inventory))
                Crop(wings,output,"wings",545,554,54,48,(x,y,c) => c.R>95 && Gold(c));
            string[] tools={"sword","shield","backpack","pickaxe","axe","shovel","hoe"};
            int[] tx={390,479,566,380,445,511,575};
            int[] ty={550,550,550,622,622,622,622};
            for (int i=0;i<tools.Length;i++) Crop(source,output,tools[i],tx[i],ty[i],47,45,(x,y,c) => c.R>95&&Gold(c));
        }
    }
}
'@
$root = Resolve-Path (Join-Path $PSScriptRoot '../..')
$ref = Join-Path $root 'docs/references/ui/Tower_of_Entropy_UI_Referencia_Oficial.png'
$out = Join-Path $root 'src/main/resources/assets/towerofentropy/textures/gui/reference'
New-Item -ItemType Directory -Force -Path $out | Out-Null
[ReferenceSprites]::Bake($ref,$out)
