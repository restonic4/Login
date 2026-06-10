package com.restonic4.login.network;

import com.restonic4.login.Constants;
import net.minecraft.resources.ResourceLocation;

public class PacketIds {
    public static final ResourceLocation HANDSHAKE = Constants.id("handshake");
    public static final ResourceLocation HANDSHAKE_ACK = Constants.id("handshake_ack");
    public static final ResourceLocation OPEN_LOGIN = Constants.id("open_login");
    public static final ResourceLocation OPEN_CREATE_PASSWORD = Constants.id("open_create_password");
    public static final ResourceLocation LOGIN_ATTEMPT = Constants.id("login_attempt");
    public static final ResourceLocation CREATE_PASSWORD = Constants.id("create_password");
    public static final ResourceLocation AUTH_RESULT = Constants.id("auth_result");
    public static final ResourceLocation KICK = Constants.id("kick");
}