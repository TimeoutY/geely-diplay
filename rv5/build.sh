set -e
mkdir -p classes helperdex
javac --release 8 -d classes src/*.java
d8 --min-api 18 --lib "$ANDROID_HOME/platforms/android-36/android.jar" --output helperdex $(find classes -name '*.class')
java -cp 'lib/*' org.jf.baksmali.Main disassemble --api 19 -o modified helperdex/classes.dex
python3 patch.py "$1"
java -cp 'lib/*' org.jf.smali.Main assemble --api 19 -o changes.dex modified
javac -cp 'lib/*' Merge.java
java -cp '.:lib/*' Merge "$2"
bash sign.sh
unzip -p DiPlay-rv5.apk classes2.dex >packed.dex
cmp packed.dex classes2.dex
java -Xmx1400m -cp 'lib/*' org.jf.baksmali.Main disassemble --api 19 --jobs 4 -o packaged packed.dex
diff -qr "$1" packaged |head -12
