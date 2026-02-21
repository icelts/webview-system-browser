# Android WebView 浏览器开发完整指南

> **项目目标**：基于Android原生WebView开发一个浏览器，集成Discord OAuth2 Token自动获取功能，支持UI自动化定位和复制Token。
> 
> **适用场景**：云手机环境（1台云手机对应1个Discord账号）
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

✅ **Discord OAuth2集成**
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

:: 安装NDK（可选，如需使用原生代码）
sdkmanager "ndk;25.2.9519653"
```

### 2.3 安装VS Code插件

推荐安装以下VS Code扩展：

1. **Extension Pack for Java**
   - 提供Java语言支持、调试、智能提示

2. **Gradle for Java**
   - 提供Gradle构建支持

3. **Android i18n / XML 工具**（可选）
   - 提供XML文件编辑支持

4. **Java Code Generators**（可选）
   - 提供代码生成功能

### 2.4 验证环境

```cmd
:: 检查Java
java -version

:: 检查Android SDK
adb version

:: 检查Gradle（会自动下载）
gradle --version
```

---

## 3. 项目结构

### 3.1 完整目录结构

```
webview/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/example/discordwebview/
│   │   │   │   ├── MainActivity.java              # 主Activity
│   │   │   │   ├── DiscordWebViewClient.java       # WebView客户端
│   │   │   │   ├── TokenManager.java              # Token管理器
│   │   │   │   ├── TokenDialog.java               # Token展示对话框
│   │   │   │   └── utils/
│   │   │   │       ├── OAuthHelper.java           # OAuth辅助类
│   │   │   │       └── ClipboardHelper.java       # 剪贴板辅助类
│   │   │   ├── res/
│   │   │   │   ├── layout/
│   │   │   │   │   ├── activity_main.xml          # 主界面布局
│   │   │   │   │   └── dialog_token_panel.xml     # Token面板布局
│   │   │   │   ├── values/
│   │   │   │   │   ├── colors.xml                # 颜色资源
│   │   │   │   │   ├── strings.xml                # 字符串资源
│   │   │   │   │   ├── styles.xml                 # 样式资源
│   │   │   │   │   └── themes.xml                 # 主题资源
│   │   │   │   └── drawable/
│   │   │   │       └── ic_token_icon.xml          # Token图标
│   │   │   └── AndroidManifest.xml                # 应用清单
│   │   └── test/
│   │       └── java/
│   │           └── com/example/discordwebview/
│   └── build.gradle                               # 模块构建文件
├── gradle/
│   └── wrapper/
│       ├── gradle-wrapper.properties
│       └── gradle-wrapper.jar
├── build.gradle                                    # 项目构建文件
├── settings.gradle                                # 项目设置
├── gradle.properties                               # Gradle属性
├── gradlew.bat                                     # Gradle包装器（Windows）
├── gradlew                                         # Gradle包装器（Linux/Mac）
└── README.md                                       # 项目说明
```

### 3.2 核心文件说明

| 文件 | 说明 |
|------|------|
| `MainActivity.java` | 应用主入口，初始化UI和WebView |
| `DiscordWebViewClient.java` | WebView客户端，处理页面加载和OAuth回调拦截 |
| `TokenManager.java` | Token存储和管理，单例模式 |
| `TokenDialog.java` | Token展示对话框，支持UI自动化定位 |
| `OAuthHelper.java` | OAuth2流程辅助类 |
| `ClipboardHelper.java` | 剪贴板操作辅助类 |
| `activity_main.xml` | 主界面布局文件 |
| `dialog_token_panel.xml` | Token面板布局文件 |
| `AndroidManifest.xml` | 应用配置和权限声明 |

---

## 4. 详细实现步骤

### 步骤1：创建项目基础结构

#### 4.1.1 创建根目录文件

**文件：`build.gradle`**

```groovy
// Top-level build file where you can add configuration options common to all sub-projects/modules.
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

task clean(type: Delete) {
    delete rootProject.buildDir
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

rootProject.name = "DiscordWebView"
include ':app'
```

**文件：`gradle.properties`**

```properties
# Project-wide Gradle settings.
org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
android.useAndroidX=true
android.enableJetifier=true
```

**文件：`gradle/wrapper/gradle-wrapper.properties`**

```properties
distributionBase=GRADLE_USER_HOME
distributionPath=wrapper/dists
distributionUrl=https\://services.gradle.org/distributions/gradle-8.4-bin.zip
networkTimeout=10000
validateDistributionUrl=true
zipStoreBase=GRADLE_USER_HOME
zipStorePath=wrapper/dists
```

#### 4.1.2 创建应用模块文件

**文件：`app/build.gradle`**

```groovy
plugins {
    id 'com.android.application'
}

android {
    namespace 'com.example.discordwebview'
    compileSdk 34

    defaultConfig {
        applicationId "com.example.discordwebview"
        minSdk 29
        targetSdk 34
        versionCode 1
        versionName "1.0"
    }

    buildTypes {
        release {
            minifyEnabled false
            proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
        }
    }

    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }
}

dependencies {
    implementation 'androidx.appcompat:appcompat:1.6.1'
    implementation 'com.google.android.material:material:1.11.0'
    implementation 'androidx.constraintlayout:constraintlayout:2.1.4'
}
```

**文件：`app/src/main/AndroidManifest.xml`**

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <!-- 网络权限 -->
    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />

    <application
        android:allowBackup="true"
        android:dataExtractionRules="@xml/data_extraction_rules"
        android:fullBackupContent="@xml/backup_rules"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:supportsRtl="true"
        android:theme="@style/Theme.DiscordWebView"
        android:usesCleartextTraffic="true"
        tools:targetApi="31">
        
        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:configChanges="orientation|screenSize">
            
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
            
            <!-- OAuth回调Intent过滤 -->
            <intent-filter>
                <action android:name="android.intent.action.VIEW" />
                <category android:name="android.intent.category.DEFAULT" />
                <category android:name="android.intent.category.BROWSABLE" />
                <!-- 替换为你的OAuth回调scheme，例如：discordwebview://oauth/callback -->
                <data android:scheme="discordwebview" 
                      android:host="oauth" 
                      android:path="/callback" />
            </intent-filter>
        </activity>
    </application>

</manifest>
```

### 步骤2：创建资源文件

#### 4.2.1 字符串资源

**文件：`app/src/main/res/values/strings.xml`**

```xml
<resources>
    <string name="app_name">Discord WebView</string>
    <string name="url_hint">输入网址或搜索</string>
    <string name="go">Go</string>
    <string name="back">返回</string>
    <string name="forward">前进</string>
    <string name="refresh">刷新</string>
    <string name="token_button">获取Token</string>
    <string name="token_dialog_title">Discord OAuth Token</string>
    <string name="copy_token">复制</string>
    <string name="close">关闭</string>
    <string name="copy_success">Token已复制到剪贴板</string>
    <string name="no_token">未检测到Token，请先登录Discord</string>
    <string name="token_updated">Token已更新</string>
    <string name="loading">加载中...</string>
    <string name="error_loading">加载失败</string>
</resources>
```

#### 4.2.2 颜色资源

**文件：`app/src/main/res/values/colors.xml`**

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="purple_200">#FFBB86FC</color>
    <color name="purple_500">#FF6200EE</color>
    <color name="purple_700">#FF3700B3</color>
    <color name="teal_200">#FF03DAC5</color>
    <color name="teal_700">#FF018786</color>
    <color name="black">#FF000000</color>
    <color name="white">#FFFFFFFF</color>
    <color name="discord_primary">#FF5865F2</color>
    <color name="discord_dark">#FF23272A</color>
    <color name="token_background">#FFE8E8E8</color>
</resources>
```

#### 4.2.3 样式资源

**文件：`app/src/main/res/values/styles.xml`**

```xml
<resources>
    <!-- Base application theme. -->
    <style name="Base.Theme.DiscordWebView" parent="Theme.Material3.DayNight.NoActionBar">
        <!-- Customize your light theme here. -->
        <item name="colorPrimary">@color/discord_primary</item>
        <item name="colorPrimaryVariant">@color/discord_dark</item>
    </style>

    <style name="Theme.DiscordWebView" parent="Base.Theme.DiscordWebView" />
</resources>
```

#### 4.2.4 主题资源

**文件：`app/src/main/res/values/themes.xml`**

```xml
<resources xmlns:tools="http://schemas.android.com/tools">
    <!-- Base application theme. -->
    <style name="Theme.DiscordWebView" parent="Theme.Material3.DayNight.NoActionBar">
        <!-- Primary brand color. -->
        <item name="colorPrimary">@color/discord_primary</item>
        <item name="colorPrimaryVariant">@color/discord_dark</item>
        <!-- Secondary brand color. -->
        <item name="colorSecondary">@color/teal_200</item>
        <item name="colorSecondaryVariant">@color/teal_700</item>
        <!-- Status bar color. -->
        <item name="android:statusBarColor">@color/discord_primary</item>
        <!-- Customize your theme here. -->
    </style>
</resources>
```

### 步骤3：创建布局文件

#### 4.3.1 主界面布局

**文件：`app/src/main/res/layout/activity_main.xml`**

```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.constraintlayout.widget.ConstraintLayout xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    xmlns:tools="http://schemas.android.com/tools"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@color/white"
    tools:context=".MainActivity">

    <!-- 顶部工具栏 -->
    <LinearLayout
        android:id="@+id/top_bar"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="horizontal"
        android:padding="8dp"
        android:gravity="center_vertical"
        android:background="@color/discord_primary"
        app:layout_constraintTop_toTopOf="parent"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintEnd_toEndOf="parent">

        <!-- 返回按钮 -->
        <ImageButton
            android:id="@+id/btn_back"
            android:layout_width="48dp"
            android:layout_height="48dp"
            android:src="@android:drawable/ic_media_rew"
            android:background="?attr/selectableItemBackgroundBorderless"
            android:contentDescription="@string/back"
            android:tint="@color/white" />

        <!-- 前进按钮 -->
        <ImageButton
            android:id="@+id/btn_forward"
            android:layout_width="48dp"
            android:layout_height="48dp"
            android:src="@android:drawable/ic_media_ff"
            android:background="?attr/selectableItemBackgroundBorderless"
            android:contentDescription="@string/forward"
            android:tint="@color/white" />

        <!-- 刷新按钮 -->
        <ImageButton
            android:id="@+id/btn_refresh"
            android:layout_width="48dp"
            android:layout_height="48dp"
            android:src="@android:drawable/ic_menu_rotate"
            android:background="?attr/selectableItemBackgroundBorderless"
            android:contentDescription="@string/refresh"
            android:tint="@color/white" />

        <!-- 地址栏 -->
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
            android:textColorHint="@color/teal_200"
            android:maxLines="1"
            android:imeOptions="actionGo" />

        <!-- Go按钮 -->
        <Button
            android:id="@++id/btn_go"
            android:layout_width="60dp"
            android:layout_height="48dp"
            android:text="@string/go"
            android:textColor="@color/white"
            android:background="@color/discord_primary" />
    </LinearLayout>

    <!-- WebView显示区域 -->
    <WebView
        android:id="@+id/webview"
        android:layout_width="0dp"
        android:layout_height="0dp"
        app:layout_constraintTop_toBottomOf="@id/top_bar"
        app:layout_constraintBottom_toBottomOf="parent"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintEnd_toEndOf="parent" />

    <!-- 浮动按钮 -->
    <com.google.android.material.floatingactionbutton.FloatingActionButton
        android:id="@+id/fab_token"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_margin="16dp"
        android:src="@android:drawable/ic_menu_info_details"
        android:contentDescription="@string/token_button"
        app:layout_constraintBottom_toBottomOf="parent"
        app:layout_constraintEnd_toEndOf="parent"
        app:backgroundTint="@color/discord_primary"
        app:tint="@color/white" />

</androidx.constraintlayout.widget.ConstraintLayout>
```

#### 4.3.2 Token面板布局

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

    <!-- 标题 -->
    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="@string/token_dialog_title"
        android:textSize="18sp"
        android:textStyle="bold"
        android:textColor="@color/discord_primary"
        android:paddingBottom="12dp" />

    <!-- Token内容显示区域 -->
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
            android:padding="8dp"
            android:lineSpacingExtra="4dp" />
    </ScrollView>

    <!-- 按钮区域 -->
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
            app:backgroundTint="@color/discord_primary" />
    </LinearLayout>

</LinearLayout>
```

### 步骤4：创建Java源代码文件

#### 4.4.1 Token管理器

**文件：`app/src/main/java/com/example/discordwebview/TokenManager.java`**

```java
package com.example.discordwebview;

import java.util.Date;

/**
 * Token管理器 - 单例模式
 * 用于存储和管理Discord OAuth Access Token
 */
public class TokenManager {
    private static TokenManager instance;
    
    private String accessToken;
    private String refreshToken;
    private long tokenUpdateTime;
    private long tokenExpiryTime;
    
    private TokenManager() {
        // 私有构造函数
    }
    
    /**
     * 获取单例实例
     */
    public static synchronized TokenManager getInstance() {
        if (instance == null) {
            instance = new TokenManager();
        }
        return instance;
    }
    
    /**
     * 更新Access Token
     * @param token 访问令牌
     * @param expiresIn 过期时间（秒）
     */
    public synchronized void updateToken(String token, int expiresIn) {
        this.accessToken = token;
        this.tokenUpdateTime = System.currentTimeMillis();
        this.tokenExpiryTime = System.currentTimeMillis() + (expiresIn * 1000L);
    }
    
    /**
     * 更新Access Token（默认过期时间1小时）
     * @param token 访问令牌
     */
    public synchronized void updateToken(String token) {
        updateToken(token, 3600); // 默认1小时过期
    }
    
    /**
     * 更新Refresh Token
     * @param token 刷新令牌
     */
    public synchronized void updateRefreshToken(String token) {
        this.refreshToken = token;
    }
    
    /**
     * 获取Access Token
     * @return 访问令牌，如果不存在或已过期返回null
     */
    public synchronized String getToken() {
        if (accessToken == null || isTokenExpired()) {
            return null;
        }
        return accessToken;
    }
    
    /**
     * 获取Refresh Token
     * @return 刷新令牌
     */
    public synchronized String getRefreshToken() {
        return refreshToken;
    }
    
    /**
     * 检查Token是否已过期
     * @return true表示已过期
     */
    public synchronized boolean isTokenExpired() {
        if (tokenExpiryTime == 0) {
            return false; // 没有设置过期时间，默认未过期
        }
        return System.currentTimeMillis() >= tokenExpiryTime;
    }
    
    /**
     * 获取Token更新时间
     * @return 更新时间的时间戳
     */
    public synchronized long getTokenUpdateTime() {
        return tokenUpdateTime;
    }
    
    /**
     * 获取Token过期时间
     * @return 过期时间的时间戳
     */
    public synchronized long getTokenExpiryTime() {
        return tokenExpiryTime;
    }
    
    /**
     * 清除所有Token
     */
    public synchronized void clearTokens() {
        this.accessToken = null;
        this.refreshToken = null;
        this.tokenUpdateTime = 0;
        this.tokenExpiryTime = 0;
    }
    
    /**
     * 获取Token状态信息
     * @return 状态描述字符串
     */
    public synchronized String getTokenStatus() {
        if (accessToken == null) {
            return "未获取Token";
        }
        
        if (isTokenExpired()) {
            return "Token已过期";
        }
        
        long remainingTime = (tokenExpiryTime - System.currentTimeMillis()) / 1000;
        if (remainingTime > 60) {
            return "Token有效，剩余 " + (remainingTime / 60) + " 分钟";
        } else {
            return "Token有效，剩余 " + remainingTime + " 秒";
        }
    }
}
```

#### 4.4.2 OAuth辅助类

**文件：`app/src/main/java/com/example/discordwebview/utils/OAuthHelper.java`**

```java
package com.example.discordwebview.utils;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * OAuth2辅助类
 * 提供PKCE（Proof Key for Code Exchange）相关功能
 */
public class OAuthHelper {
    
    // Discord OAuth配置
    private static final String CLIENT_ID = "YOUR_CLIENT_ID"; // 替换为你的Client ID
    private static final String REDIRECT_URI = "discordwebview://oauth/callback";
    private static final String[] SCOPES = {"identify", "guilds"};
    
    private String codeVerifier;
    private String codeChallenge;
    private String state;
    
    public OAuthHelper() {
        generateCodeVerifier();
        generateCodeChallenge();
        generateState();
    }
    
    /**
     * 生成Code Verifier
     */
    private void generateCodeVerifier() {
        SecureRandom random = new SecureRandom();
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        this.codeVerifier = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
    
    /**
     * 生成Code Challenge（Code Verifier的SHA256哈希）
     */
    private void generateCodeChallenge() {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(codeVerifier.getBytes("UTF-8"));
            this.codeChallenge = Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate code challenge", e);
        }
    }
    
    /**
     * 生成随机State（防止CSRF攻击）
     */
    private void generateState() {
        SecureRandom random = new SecureRandom();
        byte[] bytes = new byte[16];
        random.nextBytes(bytes);
        this.state = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
    
    /**
     * 生成OAuth授权URL
     * @return 完整的授权URL
     */
    public String generateAuthorizationUrl() {
        StringBuilder url = new StringBuilder();
        url.append("https://discord.com/oauth2/authorize");
        url.append("?client_id=").append(CLIENT_ID);
        url.append("&redirect_uri=").append(urlEncode(REDIRECT_URI));
        url.append("&response_type=code");
        url.append("&scope=").append(urlEncode(String.join(" ", SCOPES)));
        url.append("&code_challenge=").append(codeChallenge);
        url.append("&code_challenge_method=S256");
        url.append("&state=").append(state);
        return url.toString();
    }
    
    /**
     * 获取Code Verifier（用于交换Token）
     * @return Code Verifier
     */
    public String getCodeVerifier() {
        return codeVerifier;
    }
    
    /**
     * 获取State（用于验证回调）
     * @return State
     */
    public String getState() {
        return state;
    }
    
    /**
     * URL编码
     */
    private String urlEncode(String s) {
        try {
            return java.net.URLEncoder.encode(s, "UTF-8");
        } catch (Exception e) {
            throw new RuntimeException("URL encoding failed", e);
        }
    }
}
```

#### 4.4.3 剪贴板辅助类

**文件：`app/src/main/java/com/example/discordwebview/utils/ClipboardHelper.java`**

```java
package com.example.discordwebview.utils;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;

/**
 * 剪贴板操作辅助类
 */
public class ClipboardHelper {
    
    /**
     * 复制文本到剪贴板
     * @param context 上下文
     * @param(label 标签
     * @param text 要复制的文本
     */
    public static void copyToClipboard(Context context, String label, String text) {
        ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            ClipData clip = ClipData.newPlainText(label, text);
            clipboard.setPrimaryClip(clip);
        }
    }
    
    /**
     * 从剪贴板获取文本
     * @param context 上下文
     * @return 剪贴板中的文本，如果没有返回null
     */
    public static String getTextFromClipboard(Context context) {
        ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null && clipboard.hasPrimaryClip()) {
            ClipData clip = clipboard.getPrimaryClip();
            if (clip != null && clip.getItemCount() > 0) {
                return clip.getItemAt(0).getText().toString();
            }
        }
        return null;
    }
    
    /**
     * 检查剪贴板是否有内容
     * @param context 上下文
     * @return true表示有内容
     */
    public static boolean hasText(Context context) {
        ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        return clipboard != null && clipboard.hasPrimaryClip();
    }
}
```

#### 4.4.4 Token对话框

**文件：`app/src/main/java/com/example/discordwebview/TokenDialog.java`**

```java
package com.example.discordwebview;

import android.app.AlertDialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.example.discordwebview.utils.ClipboardHelper;

/**
 * Token展示对话框
 * 提供固定的元素ID，便于UI自动化定位
 */
public class TokenDialog {
    
    /**
     * 显示Token对话框
     * @param context 上下文
     * @param token Token内容
     * @param status Token状态
     */
    public static AlertDialog showTokenDialog(Context context, String token, String status) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        
        // 创建自定义视图
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_token_panel, null);
        
        // 获取Token显示TextView
        TextView tokenTextView = view.findViewById(R.id.tv_oauth_token_content);
        
        // 添加Token状态信息
        StringBuilder displayText = new StringBuilder();
        displayText.append(token);
        displayText.append("\n\n---\n");
        displayText.append("状态: ").append(status);
        displayText.append("\n获取时间: ").append(new java.util.Date(TokenManager.getInstance().getTokenUpdateTime()));
        tokenTextView.setText(displayText.toString());
        
        // 设置对话框视图
        builder.setView(view);
        
        // 创建对话框
        AlertDialog dialog = builder.create();
        dialog.show();
        
        // 获取按钮
        Button copyButton = view.findViewById(R.id.btn_copy_token);
        Button closeButton = view.findViewById(R.id.btn_close);
        
        // 设置复制按钮事件
        copyButton.setOnClickListener(v -> {
            ClipboardHelper.copyToClipboard(context, "Discord OAuth Token", token);
            Toast.makeText(context, R.string.copy_success, Toast.LENGTH_SHORT).show();
        });
        
        // 设置关闭按钮事件
        closeButton.setOnClickListener(v -> {
            dialog.dismiss();
        });
        
        // 点击外部可以关闭
        dialog.setCanceledOnTouchOutside(true);
        
        return dialog;
    }
    
    /**
     * 显示Token对话框（简化版）
     * @param context 上下文
     * @param token Token内容
     */
    public static AlertDialog showTokenDialog(Context context, String token) {
        return showTokenDialog(context, token, TokenManager.getInstance().getTokenStatus());
    }
}
```

#### 4.4.5 WebView客户端

**文件：`app/src/main/java/com/example/discordwebview/DiscordWebViewClient.java`**

```java
package com.example.discordwebview;

import android.content.Context;
import android.net.Uri;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

/**
 * Discord WebView客户端
 * 处理页面加载和OAuth回调拦截
 */
public class DiscordWebViewClient extends WebViewClient {
    
    private Context context;
    private OAuthCallbackListener callbackListener;
    
    // OAuth回调URI
    private static final String OAUTH_CALLBACK_URI = "discordwebview://oauth/callback";
    
    public interface OAuthCallbackListener {
        /**
         * OAuth回调
         * @param code 授权码
         * @param state 状态参数
         */
        void onOAuthCallback(String code, String state);
        
        /**
         * OAuth错误
         * @param error 错误信息
         */
        void onOAuthError(String error);
    }
    
    public DiscordWebViewClient(Context context) {
        this.context = context;
    }
    
    public void setOAuthCallbackListener(OAuthCallbackListener listener) {
        this.callbackListener = listener;
    }
    
    @Override
    public boolean shouldOverrideUrlLoading(WebView view, String url) {
        // 检查是否是OAuth回调
        if (url.startsWith(OAUTH_CALLBACK_URI)) {
            handleOAuthCallback(url);
            return true; // 拦截，不继续加载
        }
        return false; // 继续加载
    }
    
    @Override
    public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
        String url = request.getUrl().toString();
        return shouldOverrideUrlLoading(view, url);
    }
    
    /**
     * 处理OAuth回调
     * @param url 回调URL
     */
    private void handleOAuthCallback(String url) {
        try {
            Uri uri = Uri.parse(url);
            String code = uri.getQueryParameter("code");
            String state = uri.getQueryParameter("state");
            String error = uri.getQueryParameter("error");
            
            if (error != null) {
                // OAuth错误
                String errorDescription = uri.getQueryParameter("error_description");
                if (callbackListener != null) {
                    callbackListener.onOAuthError(error + ": " + errorDescription);
                }
                Toast.makeText(context, "OAuth错误: " + error, Toast.LENGTH_LONG).show();
            } else if (code != null) {
                // 成功获取授权码
                if (callbackListener != null) {
                    callbackListener.onOAuthCallback(code, state);
                }
                Toast.makeText(context, "OAuth授权成功", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(context, "处理OAuth回调失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
    
    @Override
    public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
        super.onPageStarted(view, url, favicon);
        // 页面开始加载
    }
    
    @Override
    public void onPageFinished(WebView view, String url) {
        super.onPageFinished(view, url);
        // 页面加载完成
    }
    
    @Override
    public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
        super.onReceivedError(view, errorCode, description, failingUrl);
        // 加载错误处理
        Toast.makeText(context, "加载错误: " + description, Toast.LENGTH_SHORT).show();
    }
}
```

####
