package com.camstudio.media.camera

import android.media.MediaCodec
import android.media.MediaFormat
import android.view.Surface
import android.media.MediaCodecInfo

class VideoEncoder(
    private val width: Int = 1280,
    private val height: Int = 720,
    private val bitrate: Int = 6_000_000,
    private val fps: Int = 30
) {
    private var surface: Surface? = null

    private var codec: MediaCodec? = null
    private var running = false
    private var configBuffer: ByteArray? = null

    val inputSurface: Surface
        get() = surface
            ?: throw IllegalStateException("Encoder no iniciado")

    fun start(
        onEncodedData: (
            data: ByteArray,
            presentationTimeUs: Long,
            flags: Int
        ) -> Unit
    ) {

        if (running) {
            return
        }

        val format = MediaFormat.createVideoFormat(
            MediaFormat.MIMETYPE_VIDEO_AVC,
            width,
            height
        ).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1) // Enviar I-Frame cada 1 segundo para streaming fluido
        }

        format.setInteger(
            MediaFormat.KEY_COLOR_FORMAT,
            MediaCodecInfo.CodecCapabilities
                .COLOR_FormatSurface
        )

        format.setInteger(
            MediaFormat.KEY_BIT_RATE,
            bitrate
        )

        format.setInteger(
            MediaFormat.KEY_FRAME_RATE,
            fps
        )

        format.setInteger(
            MediaFormat.KEY_I_FRAME_INTERVAL,
            2
        )

        val encoder = MediaCodec.createEncoderByType(
            MediaFormat.MIMETYPE_VIDEO_AVC
        )

        encoder.configure(
            format,
            null,
            null,
            MediaCodec.CONFIGURE_FLAG_ENCODE
        )

        surface = encoder.createInputSurface()
        encoder.start()

        codec = encoder
        running = true

        Thread {

            val bufferInfo = MediaCodec.BufferInfo()

            while (running) {

                try {

                    val outputIndex =
                        encoder.dequeueOutputBuffer(
                            bufferInfo,
                            10_000
                        )

                    when {

                        outputIndex >= 0 -> {

                            val outputBuffer =encoder.getOutputBuffer(
                                    outputIndex
                                )


                            if (outputBuffer != null &&
                                bufferInfo.size > 0
                            ) {

                                val data = ByteArray(
                                    bufferInfo.size
                                )

                                outputBuffer.position(
                                    bufferInfo.offset
                                )

                                outputBuffer.limit(
                                    bufferInfo.offset +
                                            bufferInfo.size
                                )

                                outputBuffer.get(data)
                                val annexBData = convertToAnnexB(data, bufferInfo.flags)
                                val hexPreview = data.take(12).joinToString(" ") { String.format("%02X", it) }

                                if (outputBuffer != null && bufferInfo.size > 0) {
                                    val innerData = ByteArray(bufferInfo.size)
                                    outputBuffer.position(bufferInfo.offset)
                                    outputBuffer.limit(bufferInfo.offset + bufferInfo.size)
                                    outputBuffer.get(innerData)

                                    val processedData = convertToAnnexB(innerData, bufferInfo.flags)

                                    // SI ES PAQUETE DE CONFIGURACIÓN (SPS/PPS / Flag 2), LO GUARDAMOS EN MEMORIA
                                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                                        configBuffer = processedData
                                        println("VideoEncoder: SPS/PPS guardado (${processedData.size} bytes)")
                                    }

                                    onEncodedData(
                                        processedData,
                                        bufferInfo.presentationTimeUs,
                                        bufferInfo.flags
                                    )
                                }


                            }

                            encoder.releaseOutputBuffer(
                                outputIndex,
                                false
                            )
                        }

                        outputIndex ==
                                MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {

                            println(
                                "VideoEncoder: output format = " +
                                        encoder.outputFormat
                            )
                        }
                    }

                } catch (e: Exception) {

                    if (running) {
                        e.printStackTrace()
                    }

                    break
                }

            }

        }.start()
    }

    fun stop() {

        if (!running) {
            return
        }



        try {
            codec?.stop()
        } catch (_: Exception) {
        }

        try {
            codec?.release()
        } catch (_: Exception) {
        }
        try {
            surface?.release()
            surface = null
        } catch (_: Exception) {
        }



        running = false
        codec = null
    }
    private fun convertToAnnexB(data: ByteArray, flags: Int): ByteArray {
        val startCode = byteArrayOf(0x00, 0x00, 0x00, 0x01)

        // Si es un paquete CODEC_CONFIG (SPS/PPS) y no tiene Start Code, se lo agregamos
        if ((flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
            return if (!hasStartCode(data)) startCode + data else data
        }

        // Para tramas de video normal (IDR o P-Frame), reescritura de AVCC length header a Annex B
        var offset = 0
        val outList = mutableListOf<ByteArray>()

        while (offset + 4 <= data.size) {
            // Leemos el entero de 4 bytes que representa la longitud del NAL
            val nalLength = ((data[offset].toInt() and 0xFF) shl 24) or
                    ((data[offset + 1].toInt() and 0xFF) shl 16) or
                    ((data[offset + 2].toInt() and 0xFF) shl 8) or
                    (data[offset + 3].toInt() and 0xFF)

            offset += 4

            if (nalLength > 0 && offset + nalLength <= data.size) {
                val nalUnit = ByteArray(nalLength)
                System.arraycopy(data, offset, nalUnit, 0, nalLength)
                outList.add(startCode + nalUnit)
                offset += nalLength
            } else {
                // Si la estructura ya tenía Start Codes
                return if (!hasStartCode(data)) startCode + data else data
            }
        }

        // Concatenar NAL units convertidas
        val totalSize = outList.sumOf { it.size }
        val result = ByteArray(totalSize)
        var currentOffset = 0
        for (array in outList) {
            System.arraycopy(array, 0, result, currentOffset, array.size)
            currentOffset += array.size
        }

        return if (result.isNotEmpty()) result else data
    }

    private fun hasStartCode(data: ByteArray): Boolean {
        if (data.size < 4) return false
        return data[0] == 0.toByte() && data[1] == 0.toByte() &&
                ((data[2] == 0.toByte() && data[3] == 1.toByte()) || data[2] == 1.toByte())
    }
    fun getConfigBuffer(): ByteArray? = configBuffer
}