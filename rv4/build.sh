set -e
unzip -p ../DiPlay-rv3.apk classes2.dex > base.dex
java -cp '../rv5/lib/*' org.jf.baksmali.Main disassemble --api 19 -o original base.dex
X=original/com/shilapi/xcertplay python3 modify.py
java -cp '../rv5/lib/*' org.jf.smali.Main assemble --api 19 -o changes.dex modified
javac -cp '../rv5/lib/*' Merge.java
java -cp '.:../rv5/lib/*' Merge base.dex
cd test
bash run.sh ../classes2.dex
