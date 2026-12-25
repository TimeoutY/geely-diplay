set -eo pipefail
export CLASSPATH=".:rv.jar:lib/*:$ANDROID_HOME/platforms/android-36/android.jar"
javac -cp 'lib/*' Extract.java Isolate.java android/*/*.java
java -cp '.:lib/*' Extract "$1" >extract.log 2>&1
java -cp 'rv.jar:.:lib/*' Isolate
javac Test.java Port.java Discovery.java
java Test | tee test.log
grep -q "failed=0$" test.log
if [ -d mock ]; then mv mock "$(mktemp -d ./previous.XXXXXX)/mock"; fi
java Port setup
java -cp "mock:$CLASSPATH" Port | tee port.log
if grep -q "^FAIL" port.log; then exit 1; fi
java Discovery setup
java -cp "mock:$CLASSPATH" Discovery
javac Loopback.java
java -Djava.net.preferIPv4Stack=true Loopback
java -Djava.net.preferIPv4Stack=true -DsimulateWildcardConflict=true -cp "mock:$CLASSPATH" Loopback
java Loopback
java -DsimulateWildcardConflict=true -cp "mock:$CLASSPATH" Loopback
