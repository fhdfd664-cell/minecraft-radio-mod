package com.radiomod.client;

import com.radiomod.block.TileEntityRadio;
import com.radiomod.network.PacketRequestPlay;
import com.radiomod.network.PacketRequestStop;
import com.radiomod.network.PacketSettingsChange;
import com.radiomod.network.RadioPacketHandler;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;

/**
 * GUI радио блока:
 * - Поле ввода YouTube URL
 * - Кнопки Play / Stop
 * - Слайдер громкости (0-100%)
 * - Слайдер радиуса (4-128 блоков)
 * - Чекбокс повтора
 * - Индикатор статуса (Загрузка... / Играет / Остановлено / Ошибка)
 */
@SideOnly(Side.CLIENT)
public class GuiRadio extends GuiScreen {

    private final TileEntityRadio tileEntity;
    private final BlockPos pos;

    // Элементы GUI
    private GuiTextField urlField;
    private GuiButton    btnPlay;
    private GuiButton    btnStop;
    private GuiButton    btnRepeat;

    // Слайдеры (реализованы вручную т.к. в MC нет готового)
    private float volume;
    private int   radius;
    private boolean isDraggingVolume = false;
    private boolean isDraggingRadius = false;

    // Прямоугольники слайдеров
    private int sliderVolumeX, sliderVolumeY, sliderWidth = 200, sliderHeight = 12;
    private int sliderRadiusX, sliderRadiusY;

    // ID кнопок
    private static final int BTN_PLAY   = 0;
    private static final int BTN_STOP   = 1;
    private static final int BTN_REPEAT = 2;

    public GuiRadio(TileEntityRadio te) {
        this.tileEntity = te;
        this.pos        = te.getPos();
        this.volume     = te.getVolume();
        this.radius     = te.getRadius();
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);

        int centerX = width  / 2;
        int centerY = height / 2;
        int panelW  = 320;
        int panelX  = centerX - panelW / 2;

        // Поле ввода URL
        urlField = new GuiTextField(0, fontRenderer, panelX + 10, centerY - 70, panelW - 20, 20);
        urlField.setMaxStringLength(512);
        urlField.setFocused(true);
        urlField.setText(tileEntity.getYoutubeUrl());
        urlField.setCanLoseFocus(false);

        // Кнопка Play
        btnPlay = new GuiButton(BTN_PLAY, panelX + 10, centerY - 40, 95, 20, "Играть");
        buttonList.add(btnPlay);

        // Кнопка Stop
        btnStop = new GuiButton(BTN_STOP, panelX + 115, centerY - 40, 95, 20, "Стоп");
        buttonList.add(btnStop);

        // Кнопка Повтор
        btnRepeat = new GuiButton(BTN_REPEAT, panelX + 220, centerY - 40, 90, 20,
            "Повтор: " + (tileEntity.isRepeat() ? "ВКЛ" : "ВЫКЛ")
        );
        buttonList.add(btnRepeat);

        // Позиции слайдеров
        sliderVolumeX = panelX + 10;
        sliderVolumeY = centerY + 10;
        sliderRadiusX = panelX + 10;
        sliderRadiusY = centerY + 45;
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        // Сохранить настройки на сервер
        RadioPacketHandler.CHANNEL.sendToServer(new PacketSettingsChange(
            pos.getX(), pos.getY(), pos.getZ(),
            volume, radius, tileEntity.isRepeat()
        ));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        switch (button.id) {
            case BTN_PLAY:
                String url = urlField.getText().trim();
                if (!url.isEmpty()) {
                    RadioPacketHandler.CHANNEL.sendToServer(
                        new PacketRequestPlay(pos.getX(), pos.getY(), pos.getZ(), url)
                    );
                    // Показать что ждём
                    btnPlay.displayString = "Загрузка...";
                    btnPlay.enabled = false;
                }
                break;

            case BTN_STOP:
                RadioPacketHandler.CHANNEL.sendToServer(
                    new PacketRequestStop(pos.getX(), pos.getY(), pos.getZ())
                );
                btnPlay.displayString = "Играть";
                btnPlay.enabled = true;
                break;

            case BTN_REPEAT:
                boolean newRepeat = !tileEntity.isRepeat();
                tileEntity.setRepeat(newRepeat);
                btnRepeat.displayString = "Повтор: " + (newRepeat ? "ВКЛ" : "ВЫКЛ");
                break;
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        // Затемнённый фон
        drawDefaultBackground();

        int centerX = width  / 2;
        int centerY = height / 2;
        int panelW  = 320;
        int panelH  = 180;
        int panelX  = centerX - panelW / 2;
        int panelY  = centerY - 90;

        // Фон панели
        drawRect(panelX - 5, panelY - 5, panelX + panelW + 5, panelY + panelH + 5, 0xCC000000);
        drawRect(panelX - 4, panelY - 4, panelX + panelW + 4, panelY + panelH + 4, 0xFF333333);

        // Заголовок
        drawCenteredString(fontRenderer, "YouTube Радио", centerX, panelY + 5, 0xFFFFAA00);

        // Подпись поля
        drawString(fontRenderer, "YouTube URL:", panelX + 10, centerY - 83, 0xFFCCCCCC);

        // Поле ввода
        urlField.drawTextBox();

        // Слайдер громкости
        drawString(fontRenderer, "Громкость: " + (int)(volume * 100) + "%",
            sliderVolumeX, sliderVolumeY - 12, 0xFFCCCCCC);
        drawSlider(sliderVolumeX, sliderVolumeY, sliderWidth, sliderHeight,
            volume, mouseX, mouseY);

        // Слайдер радиуса
        drawString(fontRenderer, "Радиус: " + radius + " блоков",
            sliderRadiusX, sliderRadiusY - 12, 0xFFCCCCCC);
        float radiusFactor = (radius - 4f) / (128f - 4f);
        drawSlider(sliderRadiusX, sliderRadiusY, sliderWidth, sliderHeight,
            radiusFactor, mouseX, mouseY);

        // Статус
        String status;
        int statusColor;
        if (tileEntity.isWaiting()) {
            status = "Загрузка потока...";
            statusColor = 0xFFFFFF00;
        } else if (tileEntity.isPlaying()) {
            status = "Играет";
            statusColor = 0xFF00FF00;
        } else {
            status = "Остановлено";
            statusColor = 0xFFFF4444;
        }
        drawString(fontRenderer, "Статус: " + status, panelX + 10, panelY + panelH - 15, statusColor);

        // Подсказка про VLC
        drawString(fontRenderer, "Требуется VLC Player на клиенте",
            panelX + 10, panelY + panelH + 8, 0xFF666666);

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    /**
     * Нарисовать слайдер
     */
    private void drawSlider(int x, int y, int w, int h, float value, int mouseX, int mouseY) {
        // Фон слайдера
        drawRect(x, y, x + w, y + h, 0xFF555555);
        // Заполненная часть
        int filled = (int)(value * (w - 6));
        drawRect(x + 2, y + 2, x + 2 + filled, y + h - 2, 0xFFFFAA00);
        // Ручка
        int handleX = x + 2 + filled - 3;
        drawRect(handleX, y, handleX + 6, y + h, 0xFFFFFFFF);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws java.io.IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        urlField.mouseClicked(mouseX, mouseY, mouseButton);

        // Проверить клик по слайдеру громкости
        if (isInSlider(mouseX, mouseY, sliderVolumeX, sliderVolumeY)) {
            isDraggingVolume = true;
            volume = getSliderValue(mouseX, sliderVolumeX);
        }
        // Проверить клик по слайдеру радиуса
        if (isInSlider(mouseX, mouseY, sliderRadiusX, sliderRadiusY)) {
            isDraggingRadius = true;
            float f = getSliderValue(mouseX, sliderRadiusX);
            radius = (int)(4 + f * (128 - 4));
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        super.mouseReleased(mouseX, mouseY, state);
        isDraggingVolume = false;
        isDraggingRadius = false;
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        if (isDraggingVolume) {
            volume = getSliderValue(mouseX, sliderVolumeX);
            // Обновить громкость сразу
            RadioPacketHandler.CHANNEL.sendToServer(new PacketSettingsChange(
                pos.getX(), pos.getY(), pos.getZ(), volume, radius, tileEntity.isRepeat()
            ));
        }
        if (isDraggingRadius) {
            float f = getSliderValue(mouseX, sliderRadiusX);
            radius = (int)(4 + f * (128 - 4));
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws java.io.IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(null);
            return;
        }
        // Enter = запустить
        if (keyCode == Keyboard.KEY_RETURN) {
            actionPerformed(btnPlay);
            return;
        }
        urlField.textboxKeyTyped(typedChar, keyCode);
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        urlField.updateCursorCounter();
        // Обновить статус кнопки Play
        if (tileEntity.isPlaying() && !tileEntity.isWaiting()) {
            btnPlay.displayString = "Играет";
        } else if (!tileEntity.isWaiting()) {
            btnPlay.displayString = "Играть";
            btnPlay.enabled = true;
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    // ---- Вспомогательные ----

    private boolean isInSlider(int mx, int my, int sx, int sy) {
        return mx >= sx && mx <= sx + sliderWidth && my >= sy && my <= sy + sliderHeight;
    }

    private float getSliderValue(int mx, int sx) {
        float v = (float)(mx - sx - 2) / (sliderWidth - 6);
        return Math.max(0f, Math.min(1f, v));
    }
}
