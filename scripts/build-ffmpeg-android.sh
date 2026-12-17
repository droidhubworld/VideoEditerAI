#!/bin/sh
# Android (arm64) ke liye chhota LGPL ffmpeg: timeline editor ki preview files isse banti hain.
# Source khud download karo (https://ffmpeg.org/releases/ffmpeg-8.1.4.tar.xz), kholo, aur chalao:
#   sh scripts/build-ffmpeg-android.sh /path/to/ffmpeg-8.1.4
set -e
SRC=$(cd "$1" && pwd)
ROOT=$(cd "$(dirname "$0")/.." && pwd)
NDK=${ANDROID_NDK_HOME:-$HOME/Library/Android/sdk/ndk/29.0.14206865}
TC=$NDK/toolchains/llvm/prebuilt/darwin-x86_64/bin
OUT=$ROOT/app/androidApp/src/main/jniLibs/arm64-v8a
BUILD=${BUILD_DIR:-$SRC/build-android}
mkdir -p "$BUILD" "$OUT" && cd "$BUILD"
"$SRC/configure" \
  --target-os=android --arch=aarch64 --cpu=armv8-a --enable-cross-compile \
  --cc="$TC/aarch64-linux-android24-clang" --cxx="$TC/aarch64-linux-android24-clang++" \
  --nm="$TC/llvm-nm" --ar="$TC/llvm-ar" --ranlib="$TC/llvm-ranlib" --strip="$TC/llvm-strip" \
  --enable-static --disable-shared --enable-pic --enable-small \
  --disable-doc --disable-debug --disable-autodetect --disable-network --disable-everything \
  --disable-ffprobe --disable-ffplay --enable-ffmpeg --enable-zlib --enable-jni --enable-mediacodec \
  --enable-protocol=file,pipe \
  --enable-demuxer=mov,matroska,aac,mp3,image2,concat \
  --enable-muxer=mp4,mov \
  --enable-parser=h264,hevc,aac,vp9,mpeg4video,mjpeg,png \
  --enable-decoder=h264,hevc,vp9,mpeg4,aac,mp3,mjpeg,png,pcm_s16le \
  --enable-encoder=h264_mediacodec,mpeg4,aac \
  --enable-bsf=h264_mp4toannexb,hevc_mp4toannexb,aac_adtstoasc,extract_extradata,h264_metadata \
  --enable-filter=scale,fps,format,setpts,transpose,hflip,vflip,rotate,null,trim,aresample,aformat,anull,atrim,reverse,areverse,highpass,afftdn,lowpass,volume,asetrate,atempo,aecho,afftfilt \
  --extra-ldflags="-Wl,-z,max-page-size=16384"
make -j"$(sysctl -n hw.ncpu)" ffmpeg
"$TC/llvm-strip" -o "$OUT/libffmpeg.so" ffmpeg
ls -l "$OUT/libffmpeg.so"
