package com.yorunoken.speakNoBlocks.client.gui;

import com.yorunoken.speakNoBlocks.client.SpeakNoBlocksClient;
import com.yorunoken.speakNoBlocks.client.util.VoskDownloader;
import com.yorunoken.speakNoBlocks.client.util.VoskHandler;
import com.yorunoken.speakNoBlocks.config.ModConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class SettingsScreen extends Screen {

    private final Screen parent;
    private Button downloadBtn;
    private Button toggleBtn;
    private Button radiusDownBtn;
    private Button radiusUpBtn;
    private Button allPlayersBtn;
    private Button clearInventoryBtn;

    public SettingsScreen(Screen parent) {
        super(Component.literal("Speak No Blocks Configuration"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int buttonWidth = 200;
        int buttonHeight = 20;
        int centerX = this.width / 2 - buttonWidth / 2;
        int startY = 45;

        this.toggleBtn = Button.builder(Component.literal("Start Voice"), button -> {
                    VoskHandler handler = SpeakNoBlocksClient.speechHandler;
                    if (handler.isActive()) {
                        handler.stop();
                    } else {
                        handler.start();
                    }
                    this.updateButtons();
                })
                .bounds(centerX, startY, buttonWidth, buttonHeight)
                .build();
        this.addRenderableWidget(toggleBtn);

        this.radiusDownBtn = Button.builder(Component.literal("-"), button -> {
                    ModConfig config = ModConfig.get();
                    config.radius = Math.max(1, config.radius - 1);
                    ModConfig.save();
                })
                .bounds(centerX, startY + 43, 40, buttonHeight)
                .build();
        this.addRenderableWidget(radiusDownBtn);

        this.radiusUpBtn = Button.builder(Component.literal("+"), button -> {
                    ModConfig config = ModConfig.get();
                    config.radius = Math.min(128, config.radius + 1);
                    ModConfig.save();
                })
                .bounds(centerX + buttonWidth - 40, startY + 43, 40, buttonHeight)
                .build();
        this.addRenderableWidget(radiusUpBtn);

        this.allPlayersBtn = Button.builder(Component.empty(), button -> {
                    ModConfig config = ModConfig.get();
                    config.affectAllPlayers = !config.affectAllPlayers;
                    ModConfig.save();
                    this.updateButtons();
                })
                .bounds(centerX, startY + 70, buttonWidth, buttonHeight)
                .build();
        this.addRenderableWidget(allPlayersBtn);

        this.clearInventoryBtn = Button.builder(Component.empty(), button -> {
                    ModConfig config = ModConfig.get();
                    config.clearInventory = !config.clearInventory;
                    ModConfig.save();
                    this.updateButtons();
                })
                .bounds(centerX, startY + 97, buttonWidth, buttonHeight)
                .build();
        this.addRenderableWidget(clearInventoryBtn);

        this.downloadBtn = Button.builder(Component.literal("Download English + Dutch Models (79 MB)"), button -> {
                    button.active = false;
                    if (SpeakNoBlocksClient.speechHandler.isActive()) {
                        SpeakNoBlocksClient.speechHandler.stop();
                    }
                    this.updateButtons();

                    VoskDownloader.startDownload(() -> {
                        if (this.minecraft != null) {
                            this.minecraft.execute(() -> {
                                button.active = true;
                                this.updateButtons();
                            });
                        }
                    });
                })
                .bounds(centerX, startY + 124, buttonWidth, buttonHeight)
                .build();
        this.addRenderableWidget(downloadBtn);

        this.addRenderableWidget(Button.builder(Component.literal("Done"), button -> this.onClose())
                .bounds(centerX, this.height - 30, buttonWidth, buttonHeight)
                .build());

        this.updateButtons();
    }

    private void updateButtons() {
        boolean voiceActive = SpeakNoBlocksClient.speechHandler.isActive();
        if (this.toggleBtn != null) {
            this.toggleBtn.setMessage(voiceActive ? Component.literal("Stop Voice") : Component.literal("Start Voice"));
        }

        if (this.downloadBtn != null) {
            if (VoskDownloader.isDownloading) {
                this.downloadBtn.active = false;
                this.downloadBtn.setMessage(Component.literal("Downloading..."));
            } else {
                if (!this.downloadBtn.active) {
                    this.downloadBtn.active = true;
                    this.downloadBtn.setMessage(Component.literal("Download English + Dutch Models (79 MB)"));
                }
            }

            ModConfig config = ModConfig.get();
            if (this.allPlayersBtn != null) {
                this.allPlayersBtn.setMessage(Component.literal("Affect all players: " + (config.affectAllPlayers ? "On" : "Off")));
            }
            if (this.clearInventoryBtn != null) {
                this.clearInventoryBtn.setMessage(Component.literal("Clear matching inventory items: " + (config.clearInventory ? "On" : "Off")));
            }
        }
    }

    @Override
    public void tick() {
        this.updateButtons();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);

        context.centeredText(this.font, this.title, this.width / 2, 20, 0xFFFFFFFF);

        String voiceStatus = VoskHandler.status;
        int voiceColor = voiceStatus.equals("Listening") ? 0xFF55FF55 : (voiceStatus.startsWith("Error") ? 0xFFFF5555 : 0xFFAAAAAA);
        context.centeredText(this.font, Component.literal("Voice Status: " + voiceStatus), this.width / 2, this.toggleBtn.getY() + 22, voiceColor);
        context.centeredText(this.font, Component.literal("Block radius: " + ModConfig.get().radius), this.width / 2, this.radiusDownBtn.getY() + 6, 0xFFFFFFFF);

        String dlStatus = VoskDownloader.status;
        int dlColor = dlStatus.startsWith("Done") ? 0xFF55FF55 : (dlStatus.startsWith("Error") ? 0xFFFF5555 : 0xFFFFFFFF);
        context.centeredText(this.font, Component.literal("Model Status: " + dlStatus), this.width / 2, this.downloadBtn.getY() + 22, dlColor);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreenAndShow(this.parent);
        }
    }
}