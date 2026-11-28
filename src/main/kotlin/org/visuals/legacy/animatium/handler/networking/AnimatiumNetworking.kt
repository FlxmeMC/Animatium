/**
 * Animatium
 * The all-you-could-want legacy animations mod for modern minecraft versions.
 * Brings back animations from the 1.7/1.8 era and more.
 * <p>
 * Copyright (C) 2024-2027 lowercasebtw
 * Copyright (C) 2024-2027 mixces
 * Copyright (C) 2024-2027 Contributors to the project retain their copyright
 * <p>
 * Licensed under the PolyForm Shield License 1.0.0.
 * You may obtain a copy of the license at
 * https://polyformproject.org/licenses/shield/1.0.0
 */

package org.visuals.legacy.animatium.handler.networking

import net.fabricmc.fabric.api.client.networking.v1.*
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.client.Minecraft
import org.visuals.legacy.animatium.Animatium
import org.visuals.legacy.animatium.AnimatiumConstants
import org.visuals.legacy.animatium.handler.networking.payloads.InfoPayload
import org.visuals.legacy.animatium.handler.networking.payloads.SetEnabledPayload
import org.visuals.legacy.animatium.handler.networking.payloads.SetServerFeaturesPayload
import org.visuals.legacy.animatium.handler.server_features.ServerFeatureManager

object AnimatiumNetworking {
    private var sentInfoForConnection = false

    private fun resetServerState(client: Minecraft) {
        sentInfoForConnection = false
        client.schedule {
            ServerFeatureManager.ENABLED_SERVER_FEATURES.clear()
            Animatium.setServerDisabled(false)
        }
    }

    fun bootstrap() {
        ClientLoginConnectionEvents.DISCONNECT.register { _, client -> resetServerState(client) }
        ClientConfigurationConnectionEvents.START.register { _, client -> resetServerState(client) }
        ClientConfigurationConnectionEvents.DISCONNECT.register { _, client -> resetServerState(client) }
        ClientPlayConnectionEvents.DISCONNECT.register { _, client -> resetServerState(client) }

        PayloadTypeRegistry.playC2S()
            .register(InfoPayload.TYPE, InfoPayload.STREAM_CODEC)
        ServerPlayNetworking.registerGlobalReceiver(InfoPayload.TYPE) { _, _ -> /* NO-OP */ }
        ClientPlayConnectionEvents.JOIN.register { _, sender, _ ->
            sentInfoForConnection = false
            if (ClientPlayNetworking.canSend(InfoPayload.TYPE)) {
                sentInfoForConnection = true
                sender.sendPacket(AnimatiumConstants.INFO_PAYLOAD)
            }
        }
        C2SPlayChannelEvents.REGISTER.register { _, sender, _, channels ->
            if (!sentInfoForConnection && InfoPayload.TYPE.id in channels && ClientPlayNetworking.canSend(InfoPayload.TYPE)) {
                sentInfoForConnection = true
                sender.sendPacket(AnimatiumConstants.INFO_PAYLOAD)
            }
        }

        PayloadTypeRegistry.configurationS2C()
            .register(SetServerFeaturesPayload.TYPE, SetServerFeaturesPayload.STREAM_CODEC)
        ClientConfigurationNetworking.registerGlobalReceiver(SetServerFeaturesPayload.TYPE) { payload, context ->
            context.client().schedule {
                ServerFeatureManager.ENABLED_SERVER_FEATURES.clear()
                ServerFeatureManager.ENABLED_SERVER_FEATURES.addAll(payload.features)
            }
        }

        PayloadTypeRegistry.playS2C()
            .register(SetServerFeaturesPayload.TYPE, SetServerFeaturesPayload.STREAM_CODEC)
        ClientPlayNetworking.registerGlobalReceiver(SetServerFeaturesPayload.TYPE) { payload, context ->
            context.client().schedule {
                ServerFeatureManager.ENABLED_SERVER_FEATURES.clear()
                ServerFeatureManager.ENABLED_SERVER_FEATURES.addAll(payload.features)
            }
        }

        PayloadTypeRegistry.configurationS2C()
            .register(SetEnabledPayload.TYPE, SetEnabledPayload.STREAM_CODEC)
        ClientConfigurationNetworking.registerGlobalReceiver(SetEnabledPayload.TYPE) { payload, context ->
            context.client().schedule {
                Animatium.setServerDisabled(!payload.enabled)
            }
        }

        PayloadTypeRegistry.playS2C()
            .register(SetEnabledPayload.TYPE, SetEnabledPayload.STREAM_CODEC)
        ClientPlayNetworking.registerGlobalReceiver(SetEnabledPayload.TYPE) { payload, context ->
            context.client().schedule {
                Animatium.setServerDisabled(!payload.enabled)
            }
        }
    }
}