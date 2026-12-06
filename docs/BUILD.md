# Сборка Android-приложения

## Автоматическая сборка

GitHub Actions запускает workflow **Android build** при каждом push в `main`, для pull request в `main` и вручную через вкладку Actions.

Успешная сборка публикует артефакт `moya-shkola-debug-apk`. Его можно скачать на странице конкретного запуска workflow в разделе Artifacts. Это debug APK для тестирования, не релизная подписанная версия.

## Локальная сборка

Требования:
- JDK 17
- Android SDK Platform 36
- Android Build Tools 36.0.0
- Gradle 9.6.0

В корне проекта выполните:

```bash
gradle --version
gradle --no-daemon assembleDebug
```

APK появится здесь:

```
app/build/outputs/apk/debug/app-debug.apk
```

> В репозитории есть `gradle-wrapper.properties`, но исполняемые файлы Gradle Wrapper (`gradlew`, `gradlew.bat`, `gradle-wrapper.jar`) пока не добавлены. Поэтому CI использует Gradle, установленный действием `gradle/actions/setup-gradle`, а локально требуется установленный Gradle 9.6.0 либо создание wrapper через команду `gradle wrapper --gradle-version 9.6.0`.

## Установка на телефон

Передавайте APK только с доверенного источника. На Android разрешите установку из выбранного источника и установите APK. Не публикуйте release signing keystore или его пароли в репозитории.