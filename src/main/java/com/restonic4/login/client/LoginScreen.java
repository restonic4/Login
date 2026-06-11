package com.restonic4.login.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.restonic4.login.network.PacketIds;
import io.netty.buffer.Unpooled;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

@Environment(EnvType.CLIENT)
public class LoginScreen extends Screen {
    private static final Component TITLE = Component.translatable("login.screen.title.login");
    private static final Component PASSWORD_LABEL = Component.translatable("login.screen.password");
    private static final Component LOGIN_BUTTON = Component.translatable("login.screen.button.login");

    private EditBox passwordBox;
    private Button loginButton;
    private Component errorMessage;

    public LoginScreen() {
        super(TITLE);
    }

    @Override
    protected void init() {
        super.init();

        passwordBox = new EditBox(font, width / 2 - 100, height / 2 - 10, 200, 20, PASSWORD_LABEL);
        passwordBox.setFormatter((text, cursorPos) -> {
            String masked = "*".repeat(text.length());
            return FormattedCharSequence.forward(masked, Style.EMPTY);
        });
        passwordBox.setMaxLength(128);
        passwordBox.setResponder(s -> updateLoginButton());
        // CRITICAL FIX: EditBox MUST be added via addRenderableWidget to render its border/background
        addRenderableWidget(passwordBox);

        loginButton = Button.builder(LOGIN_BUTTON, b -> attemptLogin())
                .pos(width / 2 - 100, height / 2 + 25)
                .size(200, 20)
                .build();
        addRenderableWidget(loginButton);

        setInitialFocus(passwordBox);
        updateLoginButton();
    }

    @Override
    public void tick() {
        super.tick();
        if (passwordBox != null) {
            passwordBox.tick();
        }
    }

    private void updateLoginButton() {
        if (loginButton != null) {
            loginButton.active = !passwordBox.getValue().isEmpty();
        }
    }

    public void showError(Component message) {
        this.errorMessage = message;
    }

    @Override
    public void resize(Minecraft minecraft, int w, int h) {
        String value = passwordBox != null ? passwordBox.getValue() : "";
        super.resize(minecraft, w, h);
        if (passwordBox != null) {
            passwordBox.setValue(value);
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Render background first
        renderBackground(graphics);

        // Draw title and labels BEFORE super.render() so widgets render on top
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 60, 0xFFFFFF);
        graphics.drawString(font, PASSWORD_LABEL, width / 2 - 100, height / 2 - 25, 0xAAAAAA);

        // super.render() draws all renderable widgets (EditBox borders, Button, etc.)
        super.render(graphics, mouseX, mouseY, partialTick);

        // Draw error message on top of everything
        if (errorMessage != null) {
            graphics.drawCenteredString(font, errorMessage, width / 2, height / 2 + 55, 0xFF5555);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER) {
            if (loginButton != null && loginButton.active) {
                attemptLogin();
            }
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void attemptLogin() {
        String password = passwordBox.getValue();
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeUtf(password);
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(PacketIds.LOGIN_ATTEMPT, buf);
    }
}