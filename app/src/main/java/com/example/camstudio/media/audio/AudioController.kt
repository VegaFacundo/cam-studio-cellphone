package com.example.camstudio.media.audio

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import com.example.camstudio.model.AudioSource

class AudioController(
    private val context: Context
) {

    fun getAvailableMicrophones(): List<AudioSource> {

        val audioManager =
            context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

        val devices =
            audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)

        val microphones = mutableListOf<AudioSource>()

        for (device in devices) {

            val name = when (device.type) {

                AudioDeviceInfo.TYPE_BUILTIN_MIC ->
                    "builtin_microphone"

                AudioDeviceInfo.TYPE_BLUETOOTH_SCO ->
                    "bluetooth"

                AudioDeviceInfo.TYPE_WIRED_HEADSET ->
                    "wired_headset"

                AudioDeviceInfo.TYPE_USB_DEVICE ->
                    "usb"

                else -> null
            }
             if (name != null) {
                microphones.add(
                    AudioSource(
                        id = device.id,
                        name = name,
                        type = device.type
                    )
                )
            }
        }

        return microphones
    }

    fun startMicrophone(microphone: AudioSource) {
        // posteriormente
    }

    fun stopMicrophone(microphone: AudioSource) {
        // posteriormente
    }
}