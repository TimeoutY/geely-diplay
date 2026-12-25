# RV5 增量补丁

输入为上级目录的 DiPlay-rv4.apk，package.py 校验 SHA-256。这里保留三个 Java 类和三处 DEX 调用修改，旧版 KitKat 工程的修改直接保存在原项目里。请在本地临时副本中构建，保留上级目录的 RV4 包。不要上传 APK、解包结果或签名材料。

本机使用 JDK 21、Android SDK 36、Build Tools 36.1.0、Python 3。设置 ANDROID_HOME 并将 Build Tools 加入 PATH。用 Gradle 的 libs 任务分别准备两个目录内的依赖。签名脚本使用本机原有 Android 调试签名，换签名无法覆盖安装。

```sh
../gradlew libs
../gradlew -p check libs
unzip -p ../DiPlay-rv4.apk classes2.dex > base.dex
java -cp 'lib/*' org.jf.baksmali.Main disassemble --api 19 -o base base.dex
bash build.sh base base.dex
(cd check && bash run.sh ../packed.dex)
```

check 运行新增的 50 项检查。测试用 ASM 模拟系统接口，真实 UDP 回环仅通过本机 lo0 发送 5 字节测试数据。模拟占用时仅拒绝首次通配地址绑定，后续由系统执行真实组播地址绑定和收发。旧版滑动、音频恢复的回归结果见上级测试记录。
