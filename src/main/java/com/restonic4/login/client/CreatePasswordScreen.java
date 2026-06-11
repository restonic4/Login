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
public class CreatePasswordScreen extends Screen {
    private static final Component TITLE = Component.translatable("login.screen.title.create");
    private static final Component PASSWORD_LABEL = Component.translatable("login.screen.password");
    private static final Component CONFIRM_LABEL = Component.translatable("login.screen.password.confirm");
    private static final Component CREATE_BUTTON = Component.translatable("login.screen.button.create");

    private EditBox passwordBox;
    private EditBox confirmBox;
    private Button createButton;
    private Component errorMessage;

    public CreatePasswordScreen() {
        super(TITLE);
    }

    @Override
    protected void init() {
        super.init();

        passwordBox = new EditBox(font, width / 2 - 100, height / 2 - 50, 200, 20, PASSWORD_LABEL);
        passwordBox.setFormatter((text, cursorPos) -> {
            String masked = "*".repeat(text.length());
            return FormattedCharSequence.forward(masked, Style.EMPTY);
        });
        passwordBox.setMaxLength(128);
        passwordBox.setResponder(s -> updateButton());
        addRenderableWidget(passwordBox);

        confirmBox = new EditBox(font, width / 2 - 100, height / 2 + 0, 200, 20, CONFIRM_LABEL);
        confirmBox.setFormatter((text, cursorPos) -> {
            String masked = "*".repeat(text.length());
            return FormattedCharSequence.forward(masked, Style.EMPTY);
        });
        confirmBox.setMaxLength(128);
        confirmBox.setResponder(s -> updateButton());
        addRenderableWidget(confirmBox);

        createButton = Button.builder(CREATE_BUTTON, b -> attemptCreate())
                .pos(width / 2 - 100, height / 2 + 40)
                .size(200, 20)
                .build();
        addRenderableWidget(createButton);

        setInitialFocus(passwordBox);
        updateButton();
    }

    @Override
    public void tick() {
        super.tick();
        if (passwordBox != null) {
            passwordBox.tick();
        }
        if (confirmBox != null) {
            confirmBox.tick();
        }
    }

    private void updateButton() {
        if (createButton != null) {
            createButton.active = passwordBox != null && confirmBox != null
                    && !passwordBox.getValue().isEmpty()
                    && !confirmBox.getValue().isEmpty();
        }
    }

    public void showError(Component message) {
        this.errorMessage = message;
    }

    @Override
    public void resize(Minecraft minecraft, int w, int h) {
        String p = passwordBox != null ? passwordBox.getValue() : "";
        String c = confirmBox != null ? confirmBox.getValue() : "";
        super.resize(minecraft, w, h);
        if (passwordBox != null) {
            passwordBox.setValue(p);
        }
        if (confirmBox != null) {
            confirmBox.setValue(c);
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
        renderBackground(graphics);

        // Title moved up to avoid collision with password label
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 95, 0xFFFFFF);
        // Password label moved up with proper gap from title
        graphics.drawString(font, PASSWORD_LABEL, width / 2 - 100, height / 2 - 65, 0xAAAAAA);
        // Confirm label moved down to avoid clipping into password box
        graphics.drawString(font, CONFIRM_LABEL, width / 2 - 100, height / 2 - 15, 0xAAAAAA);

        super.render(graphics, mouseX, mouseY, partialTick);

        if (errorMessage != null) {
            graphics.drawCenteredString(font, errorMessage, width / 2, height / 2 + 70, 0xFF5555);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == InputConstants.KEY_TAB) {
            if (passwordBox != null && confirmBox != null) {
                if (passwordBox.isFocused()) {
                    passwordBox.setFocused(false);
                    confirmBox.setFocused(true);
                    setFocused(confirmBox);
                } else {
                    confirmBox.setFocused(false);
                    passwordBox.setFocused(true);
                    setFocused(passwordBox);
                }
            }
            return true;
        }
        if (keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER) {
            if (createButton != null && createButton.active) {
                attemptCreate();
            }
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void attemptCreate() {
        String password = passwordBox.getValue();
        String confirm = confirmBox.getValue();
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeUtf(password);
        buf.writeUtf(confirm);
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(PacketIds.CREATE_PASSWORD, buf);
    }
}