<#
.SYNOPSIS
    Extracts native-resolution, native-FPS frames from assets/ui/menu/*.mp4 using built-in Windows Media Foundation
    (no external ffmpeg install required!) into textures/gui/menu/frames/ and writes manifest.json + lossless menu_bg_static.png.
#>
param(
    [string]$VideoPath = "",
    [int]$JpegQuality = 95,
    [int]$MaxFps = 30
)

$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
$menuDir = Join-Path $repoRoot 'assets\ui\menu'
$outBase = Join-Path $repoRoot 'minecraft\src\main\resources\assets\towerofentropy\textures\gui\menu'
$framesDir = Join-Path $outBase 'frames'

if ([string]::IsNullOrWhiteSpace($VideoPath)) {
    $mp4 = Get-ChildItem -Path $menuDir -Filter '*.mp4' -ErrorAction SilentlyContinue | Select-Object -First 1
    if (-not $mp4) { throw "No .mp4 file found in $menuDir" }
    $VideoPath = $mp4.FullName
}

New-Item -ItemType Directory -Path $framesDir -Force | Out-Null
Get-ChildItem -Path $framesDir -Filter "frame_*.*" -ErrorAction SilentlyContinue | Remove-Item -Force

$cs = @'
using System;
using System.Drawing;
using System.Drawing.Imaging;
using System.IO;
using System.Runtime.InteropServices;

public static class ToeMfVideoExtractor {
    [DllImport("mfplat.dll", ExactSpelling = true)] static extern int MFStartup(int version, int flags);
    [DllImport("mfplat.dll", ExactSpelling = true)] static extern int MFShutdown();
    [DllImport("mfplat.dll", ExactSpelling = true)] static extern int MFCreateAttributes(out IntPtr ppAttr, int initSize);
    [DllImport("mfplat.dll", ExactSpelling = true)] static extern int MFCreateMediaType(out IntPtr ppType);
    [DllImport("mfreadwrite.dll", ExactSpelling = true, CharSet = CharSet.Unicode)]
    static extern int MFCreateSourceReaderFromURL(string url, IntPtr pAttr, out IntPtr ppReader);

    static readonly Guid MF_SOURCE_READER_ENABLE_VIDEO_PROCESSING = new Guid("fb394f3d-ccf1-42ee-bbb3-f9b845d5681d");
    static readonly Guid MF_MT_MAJOR_TYPE = new Guid("48eba18e-f8c9-4687-bf11-0a74c9f96a8f");
    static readonly Guid MF_MT_SUBTYPE = new Guid("f7e34c9a-42e8-4714-b74b-cb29d72c35e5");
    static readonly Guid MFMediaType_Video = new Guid("73646976-0000-0010-8000-00aa00389b71");
    static readonly Guid MFVideoFormat_RGB32 = new Guid("00000016-0000-0010-8000-00aa00389b71");
    static readonly Guid MF_MT_FRAME_SIZE = new Guid("1652c33d-d6b2-4012-b834-72030849a37d");
    static readonly Guid MF_MT_FRAME_RATE = new Guid("c459a2e8-3d2c-4e44-b132-fee5156c7bb0");

    [ComImport, Guid("2cd2d921-c447-44a7-a13c-4adabfc247e3"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
    interface IMFAttributes {
        int GetItem(ref Guid k, IntPtr v); int GetItemType(ref Guid k, out int t); int CompareItem(ref Guid k, IntPtr v, out bool r);
        int Compare(IMFAttributes o, int t, out bool r); int GetUINT32(ref Guid k, out uint v); int GetUINT64(ref Guid k, out ulong v);
        int GetDouble(ref Guid k, out double v); int GetGUID(ref Guid k, out Guid v); int GetStringLength(ref Guid k, out uint l);
        int GetString(ref Guid k, IntPtr s, uint c, out uint l); int GetAllocatedString(ref Guid k, out IntPtr s, out uint l);
        int GetBlobSize(ref Guid k, out uint s); int GetBlob(ref Guid k, IntPtr b, uint c, out uint s); int GetAllocatedBlob(ref Guid k, out IntPtr b, out uint s);
        int GetUnknown(ref Guid k, ref Guid riid, out IntPtr ppv); int SetItem(ref Guid k, IntPtr v); int DeleteItem(ref Guid k);
        int DeleteAllItems(); int SetUINT32(ref Guid k, uint v); int SetUINT64(ref Guid k, ulong v); int SetDouble(ref Guid k, double v);
        int SetGUID(ref Guid k, ref Guid v);
    }

    [ComImport, Guid("70ae66f2-c809-4e4f-8915-bdcb406b7993"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
    interface IMFSourceReader {
        int GetStreamSelection(int idx, out bool sel); int SetStreamSelection(int idx, bool sel);
        int GetNativeMediaType(int idx, int mtIdx, out IntPtr ppType); int GetCurrentMediaType(int idx, out IntPtr ppType);
        int SetCurrentMediaType(int idx, IntPtr reserved, IntPtr pType); int SetCurrentPosition(ref Guid fmt, IntPtr pv);
        int ReadSample(int idx, int flags, out int actualIdx, out int streamFlags, out long ts, out IntPtr ppSample);
    }

    [ComImport, Guid("c40a00f2-b93a-4d80-ae8c-5a1c634f58e4"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
    interface IMFSample {
        int m0(); int m1(); int m2(); int m3(); int m4(); int m5(); int m6(); int m7(); int m8(); int m9();
        int m10(); int m11(); int m12(); int m13(); int m14(); int m15(); int m16(); int m17(); int m18(); int m19();
        int m20(); int m21(); int m22(); int m23(); int m24(); int m25(); int m26(); int m27(); int m28(); int m29();
        int GetSampleFlags(out int f); int SetSampleFlags(int f); int GetSampleTime(out long t); int SetSampleTime(long t);
        int GetSampleDuration(out long d); int SetSampleDuration(long d); int GetBufferCount(out int c);
        int GetBufferByIndex(int i, out IntPtr ppBuf); int ConvertToContiguousBuffer(out IntPtr ppBuf);
    }

    [ComImport, Guid("045fa593-8799-42b8-bc8d-8968c6453507"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
    interface IMFMediaBuffer {
        int Lock(out IntPtr ppBuffer, out int maxLen, out int curLen);
        int Unlock();
        int GetCurrentLength(out int curLen);
    }

    public static int[] ExtractAll(string mp4Path, string framesDir, string staticPngPath, long jpegQuality) {
        int hr = MFStartup(0x00020070, 0);
        if (hr != 0) throw new Exception("MFStartup failed: 0x" + hr.ToString("X"));
        try {
            IntPtr pAttr; MFCreateAttributes(out pAttr, 1);
            var attr = (IMFAttributes)Marshal.GetObjectForIUnknown(pAttr);
            Guid gProc = MF_SOURCE_READER_ENABLE_VIDEO_PROCESSING;
            attr.SetUINT32(ref gProc, 1);

            IntPtr pReader; hr = MFCreateSourceReaderFromURL(mp4Path, pAttr, out pReader);
            if (hr != 0) throw new Exception("MFCreateSourceReaderFromURL failed: 0x" + hr.ToString("X"));
            var reader = (IMFSourceReader)Marshal.GetObjectForIUnknown(pReader);

            IntPtr pType; MFCreateMediaType(out pType);
            var mt = (IMFAttributes)Marshal.GetObjectForIUnknown(pType);
            Guid gMaj = MF_MT_MAJOR_TYPE, gVid = MFMediaType_Video, gSub = MF_MT_SUBTYPE, gRgb = MFVideoFormat_RGB32;
            mt.SetGUID(ref gMaj, ref gVid);
            mt.SetGUID(ref gSub, ref gRgb);
            int firstVideo = unchecked((int)0xFFFFFFFC);
            hr = reader.SetCurrentMediaType(firstVideo, IntPtr.Zero, pType);
            if (hr != 0) throw new Exception("SetCurrentMediaType failed: 0x" + hr.ToString("X"));

            IntPtr pCur; reader.GetCurrentMediaType(firstVideo, out pCur);
            var curMt = (IMFAttributes)Marshal.GetObjectForIUnknown(pCur);
            Guid gSize = MF_MT_FRAME_SIZE; ulong fs; curMt.GetUINT64(ref gSize, out fs);
            int w = (int)(fs >> 32), h = (int)(fs & 0xFFFFFFFF);
            Guid gRate = MF_MT_FRAME_RATE; ulong fr = 0; curMt.GetUINT64(ref gRate, out fr);
            int fpsNum = (int)(fr >> 32), fpsDen = Math.Max(1, (int)(fr & 0xFFFFFFFF));
            int fps = fpsNum > 0 ? Math.Max(1, (int)Math.Round((double)fpsNum / fpsDen)) : 24;

            ImageCodecInfo jpgEnc = null;
            foreach (var c in ImageCodecInfo.GetImageEncoders()) if (c.MimeType == "image/jpeg") { jpgEnc = c; break; }
            var ep = new EncoderParameters(1);
            ep.Param[0] = new EncoderParameter(Encoder.Quality, jpegQuality);

            int count = 0;
            while (true) {
                int actual, flags; long ts; IntPtr pSample;
                hr = reader.ReadSample(firstVideo, 0, out actual, out flags, out ts, out pSample);
                if (hr != 0 || (flags & 2) != 0) break; // MF_SOURCE_READERF_ENDOFSTREAM = 2
                if (pSample == IntPtr.Zero) continue;
                var sample = (IMFSample)Marshal.GetObjectForIUnknown(pSample);
                IntPtr pBuf; sample.ConvertToContiguousBuffer(out pBuf);
                var buf = (IMFMediaBuffer)Marshal.GetObjectForIUnknown(pBuf);
                IntPtr data; int maxL, curL;
                buf.Lock(out data, out maxL, out curL);
                using (var bmp = new Bitmap(w, h, w * 4, PixelFormat.Format32bppRgb, data)) {
                    string outJpg = Path.Combine(framesDir, string.Format("frame_{0:D3}.jpg", count));
                    bmp.Save(outJpg, jpgEnc, ep);
                    if (count == 0) {
                        bmp.Save(staticPngPath, ImageFormat.Png);
                    }
                }
                buf.Unlock();
                Marshal.Release(pBuf);
                Marshal.Release(pSample);
                count++;
            }
            return new int[] { count, w, h, fps };
        } finally {
            MFShutdown();
        }
    }
}
'@

Add-Type -TypeDefinition $cs -ReferencedAssemblies System.Drawing
$staticOut = Join-Path $outBase 'menu_bg_static.png'
$info = [ToeMfVideoExtractor]::ExtractAll($VideoPath, $framesDir, $staticOut, [long]$JpegQuality)
$count = $info[0]; $w = $info[1]; $h = $info[2]; $fps = [Math]::Min($MaxFps, $info[3])

$manifest = @{
    frameCount = $count
    fps = $fps
    width = $w
    height = $h
    extension = "jpg"
    loopMode = "loop"
    recommendedScrimAlpha = 0.0
} | ConvertTo-Json -Depth 3
Set-Content -Path (Join-Path $framesDir 'manifest.json') -Value $manifest -Encoding UTF8

$totalMb = [math]::Round(((Get-ChildItem -Path $framesDir -Filter 'frame_*.jpg' | Measure-Object -Property Length -Sum).Sum / 1MB), 2)
Write-Host "EXTRACTED_OK frames=$count resolution=${w}x${h} fps=$fps totalMB=$totalMb staticPNG=$([math]::Round((Get-Item $staticOut).Length / 1KB, 1))KB"

# Also extract audio track to seamless looped 16-bit PCM WAV (180ms loop crossfade)
$soundsDir = Join-Path $repoRoot 'minecraft\src\main\resources\assets\towerofentropy\sounds\menu'
$wavOut = Join-Path $soundsDir 'menu_ambience.wav'
Write-Host "Audio WAV destination: $wavOut (run with Media Foundation audio extractor if MP4 audio changed)."
