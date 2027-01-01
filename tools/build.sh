set -e
rm -rf out; mkdir -p out/gen out/cls
sed 's|<manifest |<manifest package="com.study.dashboard" |' $P/AndroidManifest.xml > out/AndroidManifest.xml
aapt2 compile --dir $P/res -o out/res.zip
aapt2 link -o out/u.apk -I android.jar --manifest out/AndroidManifest.xml --java out/gen --min-sdk-version 31 --target-sdk-version 33 --version-code 31 --version-name 5.1 -A $P/assets out/res.zip
javac -nowarn --release 8 -d out/cls out/gen/com/study/dashboard/R.java
$K/bin/kotlinc $P/java -classpath android.jar:out/cls -jvm-target 1.8 -Xlambdas=class -Xsam-conversions=class -Xstring-concat=inline -d out/cls
unzip -qo $K/lib/kotlin-stdlib.jar -d out/cls -x 'META-INF/*' 'module-info.class'
if javap -c -p $(find out/cls/com/study -name "*.class") | grep -E "invokedynamic|ComparisonsKt\.(compareBy:\(\[|then|reversed|nulls)|kotlin/streams/|kotlin/uuid"; then echo UNSAFE; exit 1; fi
dalvik-exchange --dex --min-sdk-version=26 --output=out/classes.dex out/cls
(cd out && zip -q u.apk classes.dex)
zipalign -f 4 out/u.apk out/a.apk
[ -f debug.jks ] || keytool -genkeypair -keystore debug.jks -storepass android -keypass android -alias d -keyalg RSA -validity 10000 -dname CN=Debug
mkdir -p /mnt/user-data/outputs
apksigner sign --ks debug.jks --ks-pass pass:android --out /mnt/user-data/outputs/StudyDashboard-debug.apk out/a.apk
apksigner verify /mnt/user-data/outputs/StudyDashboard-debug.apk && echo SIGNED
