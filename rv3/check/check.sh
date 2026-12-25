set -e
export CLASSPATH=".:rv.jar:../../rv5/check/lib/*"
javac -cp '../../rv5/check/lib/*' Extract.java Isolate.java android/*/*.java com/shilapi/xcertplay/*/*.java
java -cp '../../rv5/check/lib/*:.' Extract "$1"
java -cp "rv.jar:.:../../rv5/check/lib/*" Isolate
javac Recovery.java
java -cp "$CLASSPATH:$ANDROID_HOME/platforms/android-36/android.jar" Recovery
