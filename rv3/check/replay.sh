set -e
export CLASSPATH=".:rv.jar:../../rv5/check/lib/*:$ANDROID_HOME/platforms/android-36/android.jar"
javac Replay.java
ffmpeg -loglevel error -ss 13 -i "${1:?input video path required}" -t 1.1 -ar 48000 -ac 2 -f s16le - | java Replay
