# Android Hello World (GitHub Actions CI)

极简原生 Android (Java / AndroidX) Hello World 工程骨架。
无需在本地配置 Android Studio、Android SDK 或 Java 开发环境，直接推送到 GitHub 即可利用 GitHub Actions 自动构建生成可安装的 `app-debug.apk`。

## 目录结构
```text
.
├── .github/workflows/build.yml     # Actions 自动编译与上传产物配置
├── app/                            # Android App 核心模块
│   ├── src/main/AndroidManifest.xml
│   ├── src/main/java/com/example/helloworld/MainActivity.java
│   └── build.gradle
├── gradle/wrapper/                 # Gradle Wrapper 运行时配置
├── gradlew                         # Linux/macOS 编译脚本
├── gradlew.bat                     # Windows 编译脚本
├── build.gradle                    # 工程全局构建配置
└── settings.gradle                 # 仓库源与工程名称
```

## 使用方法
1. 解压本压缩包到本地目录：
   ```bash
   git init
   git add .
   git commit -m "feat: init minimal android hello world"
   ```
2. 在 GitHub 新建一个仓库，关联并推送：
   ```bash
   git branch -M main
   git remote add origin <你的GitHub仓库Git地址>
   git push -u origin main
   ```
3. 打开 GitHub 仓库页面，点击 **Actions** 查看构建进度。
4. 构建通过后，在当次运行结果的 **Artifacts** 区域直接下载 `app-debug-apk` 并在安卓手机上安装测试。
