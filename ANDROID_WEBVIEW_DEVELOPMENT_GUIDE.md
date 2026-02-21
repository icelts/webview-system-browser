# Android WebView 系统浏览器开发完整指南

> **项目目标**：基于Android原生WebView开发一个系统浏览器，集成OAuth2 Token自动获取功能，支持UI自动化定位和复制Token。
> 
> **适用场景**：云手机环境（1台云手机对应1个账号）
> 
> **最低支持**：Android 10（API Level 29）

---

## 目录

1. [项目概述](#1-项目概述)
2. [环境搭建](#2-环境搭建)
3. [项目结构](#3-项目结构)
4. [详细实现步骤](#4-详细实现步骤)
5. [构建和运行](#5-构建和运行)
6. [UI自动化集成指南](#6-ui自动化集成指南)
7. [常见问题解决](#7-常见问题解决)

---

## 1. 项目概述

### 1.1 功能清单

✅ **基础WebView浏览器功能**
- 地址栏（输入URL）
- 前进/后退/刷新按钮
- WebView显示区域

✅ **OAuth2集成**
- 自动拦截OAuth回调
- 提取授权码（code）
- 存储和管理access token

✅ **浮动按钮**
- App内浮动按钮（无需系统悬浮窗权限）
- 一键显示Token面板

✅ **Token展示面板**
- 显示完整Token内容
- 支持文本选择和复制
- 固定元素ID，便于UI自动化定位
- 一键复制到剪贴板

### 1.2 技术栈

- **开发语言**：Java
- **最低SDK版本**：API 29 (Android 10)
- **目标SDK版本**：API 34 (Android 14)
- **构建工具**：Gradle 8.0+
- **WebView**：Android原生WebView

---

## 2. 环境搭建

### 2.1 安装JDK

1. 下载并安装JDK 17或JDK 11
   - 官方下载：https://adoptium.net/
   
2. 配置环境变量（Windows）：
   ```cmd
   setx JAVA_HOME "C:\Program Files\Eclipse Adoptium\jdk-17.0.x-hotspot"
   setx PATH "%PATH%;%JAVA_HOME%\bin"
   ```

3. 验证安装：
   ```cmd
   java -version
   javac -version
   ```

### 2.2 安装Android SDK

#### 2.2.1 下载Android Command-line Tools

1. 访问：https://developer.android.com/studio#command-tools
2. 下载 "Command line tools only" for Windows
3. 解压到：`C:\Android\cmdline-tools\latest`

#### 2.2.2 配置环境变量

```cmd
setx ANDROID_HOME "C:\Android"
setx ANDROID_SDK_ROOT "C:\Android"
setx PATH "%PATH%;%ANDROID_HOME%\platform-tools"
setx PATH "%PATH%;%ANDROID_HOME%\cmdline-tools\latest\bin"
```

#### 2.2.3 安装必要的SDK组件

打开命令提示符，执行：

```cmd
:: 接受许可
sdkmanager --licenses

:: 安装platform-tools
sdkmanager "platform-tools"

:: 安装构建工具
sdkmanager "build-tools;34.0.0"

:: 安装平台版本
sdkmanager "platforms;android-34"
sdkmanager "platforms;android-29"
```

### 2.3 安装VS Code插件

推荐安装以下VS Code扩展：

1. **Extension Pack for Java**
2. **Gradle for Java**
3. **Android i18n / XML 工具**（可选）

### 2.4 验证环境

```cmd
:: 检查Java
java -version

:: 检查Android SDK
adb version
```

---

## 3. 项目结构

### 3.1 完整目录结构

```
webview/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/example/systemwebview/
│   │  ser│   │   ├── MainActivity.java
│   │   │   │   ├── OAuthWebViewClient.java
│   │   │   │   ├── TokenManager.java
│ser│   │   │   ├── TokenDialog.java
│   │   │   │   └── utils/
│   │   │   │       ├── OAuthHelper.java
│   │   │   │       └── ClipboardHelper.java
│   │   │   ├── res/
│   │   │   │   ├── layout/
│   │   │   │   │   ├── activity_main.xml
│   │   │   │   │   └── dialog_token_panel.xml
│   │   │   │     └── values/
│   │   │   │       ├── colors.xml
│   │   │   │       ├── strings.xml
│   │   │   │       └── styles.xml
│   │   │   └── AndroidManifest.xml
│   │   └── build.gradle
├── build.gradle
├── settings.gradle
├── gradle.properties
└── README.md
```

---

## 4. 详细实现步骤

### 步骤1：创建项目基础文件

**文件：`build.gradle`**

```groovy
buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        classpath 'com.android.tools.build:gradle:8.1.4'
    }
}

allprojects {
    repositories {
        google()
        mavenCentral()
    }
}
```

**文件：`settings.gradle`**

```groovy
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "SystemWebView"
include ':app'
```

**文件：`app/build.gradle`**

```groovy
plugins {
    id 'com.android.application'
}

android {
    namespace 'com.example.systemwebview'
    compileSdk 34

    defaultConfig {
        applicationId "com.example.systemwebview"
        minSdk 29
        targetSdk 34
        versionCode 1
        versionName "1.0"
    }

    buildTypes {
        release {
            minifyEnabled false
        }
    }

    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }
}

dependencies.dependencies {
    implementation 'androidx.appcompat:appcompat:1.6.1'
    implementation 'com.google.android.material:material:1.11.0'
    implementation 'androidx.constraintlayout:constraintlayout:2.1.4'
}
```

**文件：`app/src/main/AndroidManifest.xml`**

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />

    <application
        android:allowBackup="true"
        android:label="@string/app_name"
        android:icon="@mipmap/ic_launcher"
        android:supportsRtl="true"
        android:theme="@style/Theme.SystemWebView"
        android:usesCleartextTraffic="true">
        
        <activity
            android:name=".MainActivity"
            android:exported="true">
            
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
            
            <intent-filter>
                <action android:name="android.intent.action.VIEW" />
                <category android:name="android.intent.category.DEFAULT" />
                <category android:name="android.intent.category.BROWSABLE" />
                <data android:scheme="systemwebview" android:host="oauth" android:path="/callback" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

### 步骤2：创建资源文件

**文件：`app/src/main/res/values/strings.xml`**

```xml
<resources>
    <string name="app_name">系统浏览器</string>
    <string name="url_hint">输入网址或搜索</string>
    <string name="go">Go</string>
    <string name="back">返回</string>
    <string name="forward">前进</string>
    <string name="refresh">刷新</string>
    <string name="token_button">获取Token</string>
    <string name="token_dialog_title">OAuth Token</string>
    <string name="copy_token">复制</string>
    <string name="close">关闭</string>
    <string name="copy_success">Token已复制到剪贴板</string>
    <string name="no_token">未检测到Token</string>
</resources>
```

**文件：`app/src/main/res/values/colors.xml`**

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="black">#FF000000</color>
    <color name="white">#FFFFFFFF</color>
    <color name="primary">#FF5865F2</color>
    <color name="primary_dark">#FF23272A</color>
    <color name="token_background">#FFE8E8E8</color>
</resources>
```

**文件：`app/src/main/res/values/styles.xml`**

```xml
<resources>
    <style name="Theme.SystemWebView" parent="Theme.Material3.DayNight.NoActionBar">
        <item name="colorPrimary">@color/primary</item>
        <item name="colorPrimaryVariant">@color/primary_dark</item>
    </style>
</resources>
```

### 步骤3：创建布局文件

**文件：`app/src/main/res/layout/activity_main.xml`**

```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.constraintlayout.widget.ConstraintLayout 
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@color/white">

    <LinearLayout
        android:id="@+id/top_bar"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="horizontal"
        android:padding="8dp"
        android:gravity="center_vertical"
        android:background="@color/primary"
        app:layout_constraintTop_toTopOf="parent"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintEnd_toEndOf="parent">

        <ImageButton
            android:id="@+id/btn_back"
            android:layout_width="48dp"
            android:layout_height="48dp"
            android:src="@android:drawable/ic_media_rew"
            android:background="?attr/selectableItemBackgroundBorderless"
            android:contentDescription="@string/back"
            android:tint="@color/white" />

        <ImageButton
            android:id="@+id/btn_forward"
            android:layout_width="48dp"
            android:layout_height="48dp"
            android:src="@android:drawable/ic_media_ff"
            android:background="?attr/selectableItemBackgroundBorderless"
            android:contentDescription="@string/forward"
            android:tint="@color/white" />

        <ImageButton
            android:id="@+id/btn_refresh"
            android:layout_width="48dp"
            android:layout_height="48dp"
            android:src="@android:drawable/ic_menu_rotate"
            android:background="?attr/selectableItemBackgroundBorderless"
            android:contentDescription="@string/refresh"
            android:tint="@color/white" />

        <EditText
            android:id="@+id/et_url"
            android:layout_width="0dp"
            android:layout_height="48dp"
            android:layout_weight="1"
            android:hint="@string/url_hint"
            android:inputType="textUri"
            android:background="@android:color/white"
            android:paddingStart="12dp"
            android:paddingEnd="12dp"
            android:textColor="@color/black"
            android:maxLines="1"
            android:imeOptions="actionGo" />

        <Button
            android:id="@+id/btn_go"
            android:layout_width="60dp"
            android:layout_height="48dp"
            android:text="@string/go"
            android:textColor="@color/white"
            android:background="@color/primary" />
    </LinearLayout>

    <WebView
        android:id="@+id/webview"
        android:layout_width="0dp"
        android:layout_height="0dp"
        app:layout_constraintTop_toBottomOf="@id/top_bar"
        app:layout_constraintBottom_toBottomOf="parent"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintEnd_toEndOf="parent" />

    <com.google.android.material.floatingactionbutton.FloatingActionButton
        android:id="@+id/fab_token"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_margin="16dp"
        android:src="@android:drawable/ic_menu_info_details"
        android:contentDescription="@string/token_button"
        app:layout_constraintBottom_toBottomOf="parent"
        app:layout_constraintEnd_toEndOf="parent"
        app:backgroundTint="@color/primary"
        app:tint="@color/white" />

</androidx.constraintlayout.widget.ConstraintLayout>
```

**文件：`app/src/main/res/layout/dialog_token_panel.xml`**

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="vertical"
    android:padding="16dp"
    android:background="@color/white">

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="@string/token_dialog_title"
        android:textSize="18sp"
        android:textStyle="bold"
        android:textColor="@color/primary"
        android:paddingBottom="12dp" />

    <ScrollView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:maxHeight="200dp"
        android:background="@color/token_background"
        android:padding="8dp"
        android:layout_marginBottom="12dp">

        <TextView
            android:id="@+id/tv_oauth_token_content"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:textIsSelectable="true"
            android:textSize="14sp"
            android:fontFamily="monospace"
            android:textColor="@color/black"
            android:contentDescription="oauth_token_content"
            android:padding="8dp" />
    </ScrollView>

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="horizontal"
        android:gravity="end">

        <Button
            android:id="@+id/btn_close"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="@string/close"
            android:layout_marginEnd="8dp"
            style="@style/Widget.Material3.Button.OutlinedButton" />

        <Button
            android:id="@+id/btn_copy_token"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="@string/copy_token"
            app:backgroundTint="@color/primary" />
    </LinearLayout>
</LinearLayout>
```

由于文档较长，完整代码请参考下一部分。文档包含所有必需的Java源代码文件。