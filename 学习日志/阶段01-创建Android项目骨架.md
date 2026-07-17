# 阶段 01：创建 Android 项目骨架

## 这阶段做了什么

这一阶段确认项目已经具备一个最小 Android App 骨架：

- 有 Gradle Wrapper。
- 有 `app` 模块。
- 有 `MainActivity`。
- 有 Jetpack Compose 空页面。
- 能成功构建 debug APK。

本阶段没有加入记账功能。

## 涉及到的知识点

- Android 项目结构。
- Gradle Wrapper。
- `settings.gradle.kts`。
- `build.gradle.kts`。
- `MainActivity`。
- Jetpack Compose。
- debug APK。

## 用人话理解

Android App 不是只有一个 Kotlin 文件，它需要一套工程结构。

可以把它理解成：

- Gradle 负责“怎么把代码打包成 App”。
- `app` 模块是真正的手机应用。
- `MainActivity` 是打开 App 后进入的第一个页面。
- Compose 是用 Kotlin 写界面的方式。
- debug APK 是开发阶段可以安装到手机上的 App 包。

## 本阶段需要记住的关键词

- `gradlew.bat`
- `assembleDebug`
- `app`
- `MainActivity`
- `setContent`
- `@Composable`
- APK

## 对应代码位置

- `settings.gradle.kts`
- `build.gradle.kts`
- `app/build.gradle.kts`
- `app/src/main/AndroidManifest.xml`
- `app/src/main/java/com/q2511/walletassistant/MainActivity.kt`

## 关键代码怎么理解

`MainActivity` 里最关键的是：

```kotlin
setContent {
    WalletAssistantTheme {
        Scaffold {
            Greeting("Android")
        }
    }
}
```

可以简单理解为：

- `setContent`：告诉 Android 这个页面要显示 Compose UI。
- `WalletAssistantTheme`：给界面套上主题。
- `Scaffold`：提供一个基础页面容器。
- `Greeting`：当前显示的文本组件。

## 验收方式

运行：

```powershell
.\gradlew.bat :app:assembleDebug
```

验收结果：

- 构建成功。
- 生成 `app/build/outputs/apk/debug/app-debug.apk`。

## 可以动手试的小练习

把 `MainActivity.kt` 里的：

```kotlin
Greeting("Android")
```

临时改成：

```kotlin
Greeting("钱包管理小助手")
```

再运行构建，观察页面文字是否会变化。

练习后是否保留这个修改，可以等阶段 2 做导航时一起处理。

## 下一阶段预习

下一阶段是建立基础导航结构。

需要学习：

- 什么是页面。
- 什么是底部导航。
- Compose 里如何根据选中的菜单显示不同页面。

