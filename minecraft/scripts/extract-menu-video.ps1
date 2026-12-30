<#
.SYNOPSIS
    Extracts native-resolution, native-FPS frames AND synchronized looped 16-bit PCM WAV audio
    from assets/ui/menu/*.mp4 using built-in Windows Media Foundation (no external ffmpeg required).
    Defaults to trimming the first 2.0 seconds (48 frames @ 24 FPS -> 192 frames / ~8.0s loop).
#>
param(
    [string]$VideoPath = "",
    [double]$TrimStartSeconds = 2.0,
    [int]$JpegQuality = 95,
    [int]$MaxFps = 30
)

$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
$menuDir = Join-Path $repoRoot 'assets\ui\menu'
$outBase = Join-Path $repoRoot 'minecraft\src\main\resources\assets\towerofentropy\textures\gui\menu'
$framesDir = Join-Path $outBase 'frames'
$soundsDir = Join-Path $repoRoot 'minecraft\src\main\resources\assets\towerofentropy\sounds\menu'

if ([string]::IsNullOrWhiteSpace($VideoPath)) {
    $mp4 = Get-ChildItem -Path $menuDir -Filter '*.mp4' -ErrorAction SilentlyContinue | Select-Object -First 1
    if (-not $mp4) { throw "No .mp4 file found in $menuDir" }
    $VideoPath = $mp4.FullName
}

New-Item -ItemType Directory -Path $framesDir -Force | Out-Null
New-Item -ItemType Directory -Path $soundsDir -Force | Out-Null
Get-ChildItem -Path $framesDir -Filter "frame_*.*" -ErrorAction SilentlyContinue | Remove-Item -Force

$cs = @'
using System;
using System.Drawing;
using System.Drawing.Imaging;
using System.IO;
using System.Runtime.InteropServices;

public static class ToeMfMediaExtractor {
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
    static readonly Guid MFMediaType_Audio = new Guid("73647561-0000-0010-8000-00aa00389b71");
    static readonly Guid MFVideoFormat_RGB32 = new Guid("00000016-0000-0010-8000-00aa00389b71");
    static readonly Guid MFAudioFormat_PCM = new Guid("00000001-0000-0010-8000-00aa00389b71");
    static readonly Guid MF_MT_FRAME_SIZE = new Guid("1652c33d-d6b2-4012-b834-72030849a37d");
    static readonly Guid MF_MT_FRAME_RATE = new Guid("c459a2e8-3d2c-4e44-b132-fee5156c7bb0");
    static readonly Guid MF_MT_AUDIO_NUM_CHANNELS = new Guid("37e48bf5-645e-4c5b-89de-ada9e29b696a");
    static readonly Guid MF_MT_AUDIO_SAMPLES_PER_SECOND = new Guid("5faeeae7-0290-4c31-9e8a-c534f68d9dba");
    static readonly Guid MF_MT_AUDIO_BITS_PER_SAMPLE = new Guid("f2deb57f-40fa-4764-aa33-ed4f2d1ff669");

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

    public static string ExtractVideoAndAudio(string mp4Path, string framesDir, string staticPngPath, string wavOut,
                                              double trimStartSec, long jpegQuality) {
        int hr = MFStartup(0x00020070, 0);
        if (hr != 0) throw new Exception("MFStartup failed: 0x" + hr.ToString("X"));
        try {
            // --- 1. VIDEO FRAMES ---
            IntPtr pAttr; MFCreateAttributes(out pAttr, 1);
            var attr = (IMFAttributes)Marshal.GetObjectForIUnknown(pAttr);
            Guid gProc = MF_SOURCE_READER_ENABLE_VIDEO_PROCESSING;
            attr.SetUINT32(ref gProc, 1);

            IntPtr pVReader; hr = MFCreateSourceReaderFromURL(mp4Path, pAttr, out pVReader);
            if (hr != 0) throw new Exception("Video CreateReader failed: 0x" + hr.ToString("X"));
            var vReader = (IMFSourceReader)Marshal.GetObjectForIUnknown(pVReader);

            IntPtr pVType; MFCreateMediaType(out pVType);
            var vMt = (IMFAttributes)Marshal.GetObjectForIUnknown(pVType);
            Guid gMaj = MF_MT_MAJOR_TYPE, gVid = MFMediaType_Video, gSub = MF_MT_SUBTYPE, gRgb = MFVideoFormat_RGB32;
            vMt.SetGUID(ref gMaj, ref gVid);
            vMt.SetGUID(ref gSub, ref gRgb);
            int firstVideo = unchecked((int)0xFFFFFFFC);
            hr = vReader.SetCurrentMediaType(firstVideo, IntPtr.Zero, pVType);
            if (hr != 0) throw new Exception("Video SetCurrentMediaType failed: 0x" + hr.ToString("X"));

            IntPtr pVCur; vReader.GetCurrentMediaType(firstVideo, out pVCur);
            var vCur = (IMFAttributes)Marshal.GetObjectForIUnknown(pVCur);
            Guid gSize = MF_MT_FRAME_SIZE; ulong fs; vCur.GetUINT64(ref gSize, out fs);
            int w = (int)(fs >> 32), h = (int)(fs & 0xFFFFFFFF);
            Guid gRate = MF_MT_FRAME_RATE; ulong fr = 0; vCur.GetUINT64(ref gRate, out fr);
            int fpsNum = (int)(fr >> 32), fpsDen = Math.Max(1, (int)(fr & 0xFFFFFFFF));
            int fps = fpsNum > 0 ? Math.Max(1, (int)Math.Round((double)fpsNum / fpsDen)) : 24;
            int skipFrames = Math.Max(0, (int)Math.Round(trimStartSec * fps));

            ImageCodecInfo jpgEnc = null;
            foreach (var c in ImageCodecInfo.GetImageEncoders()) if (c.MimeType == "image/jpeg") { jpgEnc = c; break; }
            var ep = new EncoderParameters(1);
            ep.Param[0] = new EncoderParameter(Encoder.Quality, jpegQuality);

            int rawIdx = 0, kept = 0;
            while (true) {
                int actual, flags; long ts; IntPtr pSample;
                hr = vReader.ReadSample(firstVideo, 0, out actual, out flags, out ts, out pSample);
                if (hr != 0 || (flags & 2) != 0) break;
                if (pSample == IntPtr.Zero) continue;
                if (rawIdx >= skipFrames) {
                    var sample = (IMFSample)Marshal.GetObjectForIUnknown(pSample);
                    IntPtr pBuf; sample.ConvertToContiguousBuffer(out pBuf);
                    var buf = (IMFMediaBuffer)Marshal.GetObjectForIUnknown(pBuf);
                    IntPtr data; int maxL, curL;
                    buf.Lock(out data, out maxL, out curL);
                    using (var bmp = new Bitmap(w, h, w * 4, PixelFormat.Format32bppRgb, data)) {
                        string outJpg = Path.Combine(framesDir, string.Format("frame_{0:D3}.jpg", kept));
                        bmp.Save(outJpg, jpgEnc, ep);
                        if (kept == 0) bmp.Save(staticPngPath, ImageFormat.Png);
                    }
                    buf.Unlock();
                    Marshal.Release(pBuf);
                    kept++;
                }
                Marshal.Release(pSample);
                rawIdx++;
            }

            // --- 2. SYNCHRONIZED AUDIO TRACK (trimmed by exact trimStartSec + 180ms loop crossfade) ---
            IntPtr pAReader; hr = MFCreateSourceReaderFromURL(mp4Path, IntPtr.Zero, out pAReader);
            if (hr != 0) throw new Exception("Audio CreateReader failed: 0x" + hr.ToString("X"));
            var aReader = (IMFSourceReader)Marshal.GetObjectForIUnknown(pAReader);
            int firstAudio = unchecked((int)0xFFFFFFFD);
            IntPtr pAType; MFCreateMediaType(out pAType);
            var aMt = (IMFAttributes)Marshal.GetObjectForIUnknown(pAType);
            Guid gAud = MFMediaType_Audio, gPcm = MFAudioFormat_PCM, gBits = MF_MT_AUDIO_BITS_PER_SAMPLE;
            aMt.SetGUID(ref gMaj, ref gAud);
            aMt.SetGUID(ref gSub, ref gPcm);
            aMt.SetUINT32(ref gBits, 16);
            aReader.SetCurrentMediaType(firstAudio, IntPtr.Zero, pAType);

            IntPtr pACur; aReader.GetCurrentMediaType(firstAudio, out pACur);
            var aCur = (IMFAttributes)Marshal.GetObjectForIUnknown(pACur);
            Guid gCh = MF_MT_AUDIO_NUM_CHANNELS, gSr = MF_MT_AUDIO_SAMPLES_PER_SECOND;
            uint ch = 2, sr = 48000, bps = 16;
            aCur.GetUINT32(ref gCh, out ch);
            aCur.GetUINT32(ref gSr, out sr);
            aCur.GetUINT32(ref gBits, out bps);

            var pcm = new MemoryStream();
            while (true) {
                int actual, flags; long ts; IntPtr pSample;
                hr = aReader.ReadSample(firstAudio, 0, out actual, out flags, out ts, out pSample);
                if (hr != 0 || (flags & 2) != 0) break;
                if (pSample == IntPtr.Zero) continue;
                var sample = (IMFSample)Marshal.GetObjectForIUnknown(pSample);
                IntPtr pBuf; sample.ConvertToContiguousBuffer(out pBuf);
                var buf = (IMFMediaBuffer)Marshal.GetObjectForIUnknown(pBuf);
                IntPtr data; int maxL, curL;
                buf.Lock(out data, out maxL, out curL);
                byte[] chunk = new byte[curL];
                Marshal.Copy(data, chunk, 0, curL);
                pcm.Write(chunk, 0, curL);
                buf.Unlock();
                Marshal.Release(pBuf);
                Marshal.Release(pSample);
            }

            byte[] rawAudio = pcm.ToArray();
            int bytesPerFrame = (int)ch * 2;
            int totalAudioFrames = rawAudio.Length / bytesPerFrame;
            int trimAudioFrames = Math.Min(totalAudioFrames / 2, Math.Max(0, (int)Math.Round(trimStartSec * sr)));
            int trimmedFrames = totalAudioFrames - trimAudioFrames;

            short[] samples = new short[trimmedFrames * (int)ch];
            Buffer.BlockCopy(rawAudio, trimAudioFrames * bytesPerFrame, samples, 0, trimmedFrames * bytesPerFrame);

            // Smooth 180ms loop crossfade (blend tail into head so loop seam has zero click)
            int xfadeFrames = (int)(sr * 0.18);
            int outFrames = trimmedFrames;
            if (trimmedFrames > xfadeFrames * 3) {
                outFrames = trimmedFrames - xfadeFrames;
                for (int f = 0; f < xfadeFrames; f++) {
                    double t = (double)f / xfadeFrames;
                    for (int c = 0; c < (int)ch; c++) {
                        int headIdx = f * (int)ch + c;
                        int tailIdx = (outFrames + f) * (int)ch + c;
                        double blended = samples[headIdx] * t + samples[tailIdx] * (1.0 - t);
                        samples[headIdx] = (short)Math.Max(-32768, Math.Min(32767, Math.Round(blended)));
                    }
                }
            }

            int outBytes = outFrames * bytesPerFrame;
            double sumSq = 0; int peak = 0;
            for (int i = 0; i < outFrames * (int)ch; i++) {
                int v = samples[i];
                int av = Math.Abs(v);
                if (av > peak) peak = av;
                double n = v / 32768.0;
                sumSq += n * n;
            }
            double rms = Math.Sqrt(sumSq / Math.Max(1, outFrames * (int)ch));
            double audioDur = (double)outFrames / sr;

            using (var bw = new BinaryWriter(File.Create(wavOut))) {
                bw.Write(System.Text.Encoding.ASCII.GetBytes("RIFF"));
                bw.Write(36 + outBytes);
                bw.Write(System.Text.Encoding.ASCII.GetBytes("WAVEfmt "));
                bw.Write(16);
                bw.Write((short)1);
                bw.Write((short)ch);
                bw.Write((int)sr);
                bw.Write((int)(sr * bytesPerFrame));
                bw.Write((short)bytesPerFrame);
                bw.Write((short)16);
                bw.Write(System.Text.Encoding.ASCII.GetBytes("data"));
                bw.Write(outBytes);
                byte[] outBuf = new byte[outBytes];
                Buffer.BlockCopy(samples, 0, outBuf, 0, outBytes);
                bw.Write(outBuf);
            }

            return string.Format("{0}|{1}|{2}|{3}|{4:F2}|{5:F2}|{6:F3}|{7:F4}",
                kept, w, h, fps, audioDur, (44 + outBytes) / (1024.0 * 1024.0), peak / 32768.0, rms);
        } finally {
            MFShutdown();
        }
    }
}
'@

Add-Type -TypeDefinition $cs -ReferencedAssemblies System.Drawing
$staticOut = Join-Path $outBase 'menu_bg_static.png'
$wavOut = Join-Path $soundsDir 'menu_ambience.wav'
$parts = ([ToeMfMediaExtractor]::ExtractVideoAndAudio($VideoPath, $framesDir, $staticOut, $wavOut, $TrimStartSeconds, [long]$JpegQuality)) -split '\|'
$count = [int]$parts[0]; $w = [int]$parts[1]; $h = [int]$parts[2]; $fps = [Math]::Min($MaxFps, [int]$parts[3])

$manifest = @{
    frameCount = $count
    fps = $fps
    width = $w
    height = $h
    extension = "jpg"
    loopMode = "loop"
    trimStartSeconds = $TrimStartSeconds
    recommendedScrimAlpha = 0.0
} | ConvertTo-Json -Depth 3
Set-Content -Path (Join-Path $framesDir 'manifest.json') -Value $manifest -Encoding UTF8

$totalMb = [math]::Round(((Get-ChildItem -Path $framesDir -Filter 'frame_*.jpg' | Measure-Object -Property Length -Sum).Sum / 1MB), 2)
Write-Host "EXTRACTED_OK frames=$count resolution=${w}x${h} fps=$fps videoDur=$([math]::Round($count/$fps,2))s videoMB=$totalMb audioDur=$($parts[4])s audioMB=$($parts[5]) peak=$($parts[6]) rms=$($parts[7])"
