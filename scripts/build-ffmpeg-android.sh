#!/bin/sh
# Android (arm64) ke liye chhota LGPL ffmpeg: timeline editor ki preview files isse banti hain.
# Source khud download karo (https://ffmpeg.org/releases/ffmpeg-8.1.4.tar.xz), kholo, aur chalao:
#   sh scripts/build-ffmpeg-android.sh /path/to/ffmpeg-8.1.4 /path/to/lame-3.100
# LAME (LGPL, MP3 ke liye): https://downloads.sourceforge.net/project/lame/lame/3.100/lame-3.100.tar.gz
set -e
SRC=$(cd "$1" && pwd)
LAME_SRC=$(cd "$2" && pwd)
ROOT=$(cd "$(dirname "$0")/.." && pwd)
NDK=${ANDROID_NDK_HOME:-$HOME/Library/Android/sdk/ndk/29.0.14206865}
TC=$NDK/toolchains/llvm/prebuilt/darwin-x86_64/bin
OUT=$ROOT/app/androidApp/src/main/jniLibs/arm64-v8a
BUILD=${BUILD_DIR:-$SRC/build-android}
LAME=$LAME_SRC/build-android
mkdir -p "$BUILD" "$OUT" "$LAME/work"
if [ ! -f "$LAME/lib/libmp3lame.a" ]; then
  (cd "$LAME/work" && CC="$TC/aarch64-linux-android24-clang" AR="$TC/llvm-ar" RANLIB="$TC/llvm-ranlib" NM="$TC/llvm-nm" CFLAGS="-O2 -fPIC" \
    "$LAME_SRC/configure" --host=aarch64-linux-gnu --prefix="$LAME" --enable-static --disable-shared --disable-frontend --disable-decoder --disable-gtktest \
    && make -j"$(sysctl -n hw.ncpu)" && make install)
fi
cd "$BUILD"
"$SRC/configure" \
  --target-os=android --arch=aarch64 --cpu=armv8-a --enable-cross-compile \
  --cc="$TC/aarch64-linux-android24-clang" --cxx="$TC/aarch64-linux-android24-clang++" \
  --nm="$TC/llvm-nm" --ar="$TC/llvm-ar" --ranlib="$TC/llvm-ranlib" --strip="$TC/llvm-strip" \
  --enable-static --disable-shared --enable-pic --enable-small \
  --disable-doc --disable-debug --disable-autodetect --disable-network --disable-everything \
  --disable-ffprobe --disable-ffplay --enable-ffmpeg --enable-zlib --enable-jni --enable-mediacodec --enable-pixelutils --enable-libmp3lame \
  --enable-protocol=file,pipe \
  --enable-demuxer=mov,matroska,aac,mp3,image2,concat \
  --enable-muxer=mp4,mov,mp3,wav \
  --enable-parser=h264,hevc,aac,vp9,mpeg4video,mjpeg,png \
  --enable-decoder=h264,hevc,vp9,mpeg4,aac,mp3,mjpeg,png,pcm_s16le \
  --enable-encoder=h264_mediacodec,mpeg4,aac,libmp3lame,pcm_s16le \
  --enable-bsf=h264_mp4toannexb,hevc_mp4toannexb,aac_adtstoasc,extract_extradata,h264_metadata \
  --enable-filter=scale,fps,format,setpts,transpose,hflip,vflip,rotate,null,trim,aresample,aformat,anull,atrim,reverse,areverse,highpass,afftdn,lowpass,volume,asetrate,atempo,aecho,afftfilt,deshake,minterpolate,crop \
  --extra-cflags="-I$LAME/include" \
  --extra-ldflags="-L$LAME/lib -Wl,-z,max-page-size=16384"
make -j"$(sysctl -n hw.ncpu)" ffmpeg
"$TC/llvm-strip" -o "$OUT/libffmpeg.so" ffmpeg
ls -l "$OUT/libffmpeg.so"
