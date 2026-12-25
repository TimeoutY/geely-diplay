set -e
unzip -p ../DiPlay-rv2.apk classes2.dex > base.dex
java -cp '../rv5/lib/*' org.jf.baksmali.Main disassemble --api 19 -o original base.dex
javac -cp '../rv5/lib/*' Merge.java
python3 audio.py
java -cp '../rv5/lib/*' org.jf.smali.Main assemble --api 19 -o audio.dex modified
java -cp '.:../rv5/lib/*' Merge base.dex
cd check
bash check.sh ../classes2.dex >green.log 2>&1 || { head -14 green.log; exit 1; }
tail -1 green.log
