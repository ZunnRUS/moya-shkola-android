# Сборка Android-приложения

## Автоматическая сборка

GitHub Actions запускает workflow **Android build** при каждом push в `main`, для pull request в `main` и вручную через вкладку Actions.

Успешная сборка публикует артефакт `moya-shkola-debug-apk`. Его можно скачать на странице конкретного запуска workflow в разделе Artifacts. Это debug APK для тестирования, не релизная подписанная версия.

## Локальная сборка

Требования:
- JDK 17
- Android SDK Platform 36
- Android Build Tools 36.0.0

В корне проекта выполните:

```bash
# Linux / macOS
./gradlew --version
./gradlew --no-daemon assembleDebug

# Windows
gradlew.bat --version
gradlew.bat --no-daemon assembleDebug
```

Gradle Wrapper автоматически скачает закреплённую версию Gradle 9.6.0. Не нужно отдельно устанавливать Gradle.

APK появится здесь:

```
app/build/outputs/apk/debug/app-debug.apk
```

## Установка на телефон

Передавайте APK только с доверенного источника. На Android разрешите установку из выбранного источника и установите APK. Не публикуйте release signing keystore или его пароли в репозитории.

Debug APK предназначен для тестирования. Для публикации в Google Play потребуется отдельная release-сборка и собственная подпись приложения.