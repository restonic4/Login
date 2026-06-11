package com.restonic4.login.network;

import com.restonic4.login.Constants;
import com.restonic4.login.Login;
import net.minecraft.resources.ResourceLocation;

public class PacketIds {
    public static final ResourceLocation HANDSHAKE = Login.id("handshake");
    public static final ResourceLocation HANDSHAKE_ACK = Login.id("handshake_ack");
    public static final ResourceLocation OPEN_LOGIN = Login.id("open_login");
    public static final ResourceLocation OPEN_CREATE_PASSWORD = Login.id("open_create_password");
    public static final ResourceLocation LOGIN_ATTEMPT = Login.id("login_attempt");
    public static final ResourceLocation CREATE_PASSWORD = Login.id("create_password");
    public static final ResourceLocation AUTH_RESULT = Login.id("auth_result");
    public static final ResourceLocation KICK = Login.id("kick");
}