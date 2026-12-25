set -e
. ./env.sh
javac -cp '../../rv5/check/lib/*' Extract.java Isolate.java
java -cp '.:../../rv5/check/lib/*' Extract "$1"
java -cp 'rv.jar:.:../../rv5/check/lib/*' Isolate
javac android/*/*.java com/shilapi/xcertplay/*/*.java Probe.java
java Probe
