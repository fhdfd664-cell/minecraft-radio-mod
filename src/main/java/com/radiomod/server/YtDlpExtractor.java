package com.radiomod.server;

import com.radiomod.RadioMod;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Серверный модуль для извлечения прямого аудио потока с YouTube через yt-dlp.
 *
 * Требования на сервере:
 *   - yt-dlp установлен и доступен в PATH (https://github.com/yt-dlp/yt-dlp)
 *   - ffmpeg опционально для лучшей совместимости
 *
 * Установка yt-dlp на Linux:
 *   pip install yt-dlp
 *   или
 *   curl -L https://github.com/yt-dlp/yt-dlp/releases/latest/download/yt-dlp -o /usr/local/bin/yt-dlp
 *   chmod a+rx /usr/local/bin/yt-dlp
 */
public class YtDlpExtractor {

    // Пул потоков для асинхронного запуска yt-dlp (не блокируем главный поток сервера)
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r, "RadioMod-YtDlp");
        t.setDaemon(true);
        return t;
    });

    // Путь к yt-dlp (можно переопределить в конфиге)
    private static String YT_DLP_PATH = "yt-dlp";

    /**
     * Асинхронно извлечь прямой URL аудио потока с YouTube.
     *
     * @param youtubeUrl  URL видео или плейлиста YouTube
     * @param onSuccess   Callback с прямым URL потока (строка)
     * @param onError     Callback с сообщением об ошибке
     */
    public static void extractAsync(String youtubeUrl,
                                    Consumer<String> onSuccess,
                                    Consumer<String> onError) {
        EXECUTOR.submit(() -> {
            try {
                String url = extract(youtubeUrl);
                if (url != null && !url.isEmpty()) {
                    onSuccess.accept(url);
                } else {
                    onError.accept("yt-dlp вернул пустой URL");
                }
            } catch (Exception e) {
                RadioMod.LOGGER.error("YtDlpExtractor ошибка: " + e.getMessage());
                onError.accept(e.getMessage());
            }
        });
    }

    /**
     * Синхронное извлечение URL (блокирует поток!)
     * Используй extractAsync() вместо этого.
     */
    public static String extract(String youtubeUrl) throws Exception {
        RadioMod.LOGGER.info("Запуск yt-dlp для: " + youtubeUrl);

        ProcessBuilder pb = new ProcessBuilder(
            YT_DLP_PATH,
            "--get-url",            // только вернуть URL потока
            "-f", "bestaudio",      // только аудио без видео
            "--no-playlist",        // не скачивать весь плейлист
            "--no-warnings",        // без предупреждений
            "--no-check-certificates",
            youtubeUrl
        );

        pb.redirectErrorStream(false);

        Process process = pb.start();

        // Читаем stdout — там будет прямой URL
        BufferedReader stdout = new BufferedReader(
            new InputStreamReader(process.getInputStream())
        );

        // Читаем stderr для логов ошибок
        BufferedReader stderr = new BufferedReader(
            new InputStreamReader(process.getErrorStream())
        );

        String streamUrl = stdout.readLine();

        // Читаем ошибки если есть
        StringBuilder errorBuilder = new StringBuilder();
        String errLine;
        while ((errLine = stderr.readLine()) != null) {
            errorBuilder.append(errLine).append("\n");
        }

        int exitCode = process.waitFor();

        if (exitCode != 0) {
            String errMsg = errorBuilder.length() > 0
                ? errorBuilder.toString()
                : "yt-dlp завершился с кодом " + exitCode;
            throw new RuntimeException(errMsg);
        }

        if (streamUrl == null || streamUrl.trim().isEmpty()) {
            throw new RuntimeException("yt-dlp не вернул URL потока");
        }

        RadioMod.LOGGER.info("yt-dlp успешно: получен URL длиной " + streamUrl.length() + " символов");
        return streamUrl.trim();
    }

    /**
     * Проверить что yt-dlp установлен и работает
     */
    public static boolean isAvailable() {
        try {
            Process p = new ProcessBuilder(YT_DLP_PATH, "--version").start();
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String version = r.readLine();
            int code = p.waitFor();
            if (code == 0 && version != null) {
                RadioMod.LOGGER.info("yt-dlp найден: версия " + version);
                return true;
            }
        } catch (Exception e) {
            RadioMod.LOGGER.warn("yt-dlp не найден в PATH. Установите: https://github.com/yt-dlp/yt-dlp");
        }
        return false;
    }

    /**
     * Установить путь к yt-dlp (если не в PATH)
     */
    public static void setYtDlpPath(String path) {
        YT_DLP_PATH = path;
    }

    /**
     * Остановить пул потоков при выключении сервера
     */
    public static void shutdown() {
        EXECUTOR.shutdownNow();
    }
}
