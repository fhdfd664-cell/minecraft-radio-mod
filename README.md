# YouTube Radio Mod — Инструкция по сборке и установке

## Структура проекта
```
radiomod/
├── build.gradle
├── src/main/java/com/radiomod/
│   ├── RadioMod.java                    — главный класс мода
│   ├── proxy/
│   │   ├── CommonProxy.java             — серверный прокси
│   │   └── ClientProxy.java             — клиентский прокси
│   ├── block/
│   │   ├── BlockRadio.java              — блок радио
│   │   └── TileEntityRadio.java         — хранит состояние, запускает yt-dlp
│   ├── network/
│   │   ├── RadioPacketHandler.java      — реестр пакетов
│   │   ├── PacketRequestPlay.java       — клиент->сервер: запрос воспроизведения
│   │   ├── PacketRequestStop.java       — клиент->сервер: запрос остановки
│   │   ├── PacketSettingsChange.java    — клиент->сервер: настройки
│   │   ├── PacketPlayRadio.java         — сервер->клиент: URL потока
│   │   ├── PacketStopRadio.java         — сервер->клиент: остановка
│   │   ├── PacketVolumeChange.java      — сервер->клиент: громкость
│   │   └── PacketRadioError.java        — сервер->клиент: ошибка
│   ├── server/
│   │   └── YtDlpExtractor.java          — запуск yt-dlp на сервере
│   └── client/
│       ├── RadioAudioManager.java       — VLC аудио движок
│       ├── GuiRadio.java                — GUI: ввод URL, слайдеры
│       ├── RadioGuiHandler.java         — открытие GUI
│       └── RadioClientEventHandler.java — 3D звук тик, отключение
└── src/main/resources/
    └── mcmod.info
```

---

## Требования

### На сервере (обязательно):
1. **yt-dlp** — для извлечения аудио потока с YouTube

   Linux:
   ```bash
   pip install yt-dlp
   # или
   curl -L https://github.com/yt-dlp/yt-dlp/releases/latest/download/yt-dlp \
     -o /usr/local/bin/yt-dlp
   chmod +x /usr/local/bin/yt-dlp
   ```

   Windows:
   ```
   Скачать yt-dlp.exe с https://github.com/yt-dlp/yt-dlp/releases
   Положить в папку рядом с server.jar
   Или добавить в PATH
   ```

2. **Java 8**

### На клиенте (обязательно):
1. **VLC Media Player** — https://www.videolan.org/vlc/
   - Windows: установить VLC x64
   - Linux: `sudo apt install vlc`
   - macOS: установить из сайта

2. **Minecraft 1.12.2 + Forge 14.23.5.2860**

---

## Сборка

### 1. Скачать Forge MDK
```
https://files.minecraftforge.net/net/minecraftforge/forge/index_1.12.2.html
Скачать: forge-1.12.2-14.23.5.2860-mdk.zip
```

### 2. Распаковать MDK и скопировать файлы
```bash
unzip forge-1.12.2-14.23.5.2860-mdk.zip -d forge-mdk
# Скопировать папку src/ и build.gradle из radiomod/ в forge-mdk/
cp -r radiomod/src forge-mdk/
cp radiomod/build.gradle forge-mdk/
```

### 3. Настроить gradle wrapper
```bash
cd forge-mdk
./gradlew setupDecompWorkspace   # загружает исходники Minecraft (10-20 мин)
./gradlew build                  # собирает мод
```

Windows:
```cmd
cd forge-mdk
gradlew.bat setupDecompWorkspace
gradlew.bat build
```

### 4. Найти готовый JAR
```
forge-mdk/build/libs/radiomod-1.0.0.jar
```

---

## Установка мода

### Клиент:
1. Поставить Forge 1.12.2
2. Поставить VLC x64
3. Скопировать `radiomod-1.0.0.jar` в папку `.minecraft/mods/`

### Сервер:
1. Установить Forge сервер 1.12.2
2. Установить yt-dlp (см. выше)
3. Скопировать `radiomod-1.0.0.jar` в папку `mods/`

---

## Использование в игре

### Крафт блока Радио:
```
[Железо] [Золото]  [Железо]
[Камень] [Камень]  [Камень] 
[Железо] [Железо]  [Железо]
```
Точный рецепт: железный слиток + золотой слиток + редстоун + камень в форме 3x3

### Использование:
1. Поставить блок радио
2. ПКМ по блоку — открыть GUI
3. Вставить YouTube ссылку в поле (например: https://www.youtube.com/watch?v=XJw6Yah5ALk)
4. Нажать "Играть" или Enter
5. Сервер запустит yt-dlp, получит прямой URL аудио потока
6. URL отправится всем клиентам в радиусе
7. VLC на каждом клиенте воспроизведёт поток

### Настройки в GUI:
- **Громкость** — слайдер 0-100%
- **Радиус** — слайдер 4-128 блоков (чем дальше — тише)
- **Повтор** — кнопка вкл/выкл

---

## Схема работы

```
[Клиент] → ПКМ по блоку → открывает GUI
[Клиент] → вводит YouTube URL → нажимает Play
[Клиент] → PacketRequestPlay → отправляет на сервер

[Сервер] → получает PacketRequestPlay
[Сервер] → запускает yt-dlp асинхронно
[Сервер] → yt-dlp возвращает прямой URL (googlevideo.com)
[Сервер] → PacketPlayRadio → отправляет URL всем клиентам в радиусе

[Клиент] → получает PacketPlayRadio
[Клиент] → VLC (VLCJ) открывает HTTP поток напрямую
[Клиент] → каждые 5 тиков рассчитывает 3D громкость по расстоянию
[Клиент] → слышит звук который затихает при удалении от блока
```

---

## Возможные проблемы

| Проблема | Решение |
|----------|---------|
| Нет звука на клиенте | Установить VLC x64 |
| "yt-dlp не найден" | Установить yt-dlp на сервер, добавить в PATH |
| "Ошибка воспроизведения" | VLC URL устарел (истёк ~6 часов), нажать Play снова |
| Лаги при запуске | yt-dlp работает 3-5 секунд, это нормально |
| Не компилируется | Использовать Java 8, не Java 11/17 |
