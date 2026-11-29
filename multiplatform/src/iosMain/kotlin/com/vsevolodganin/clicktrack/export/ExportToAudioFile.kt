package com.vsevolodganin.clicktrack.export

import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.player.toPlayerEvents
import com.vsevolodganin.clicktrack.primitiveaudio.PrimitiveAudioMonoRenderer
import com.vsevolodganin.clicktrack.soundlibrary.SoundSourceProvider
import com.vsevolodganin.clicktrack.soundlibrary.UserSelectedSounds
import com.vsevolodganin.clicktrack.utils.log.Logger
import dev.zacsweers.metro.Inject
import kotlin.coroutines.coroutineContext
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.MemScope
import kotlinx.cinterop.UIntVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.get
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.sizeOf
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import platform.AudioToolbox.AudioConverterRefVar
import platform.AudioToolbox.AudioConverterSetProperty
import platform.AudioToolbox.ExtAudioFileCreateWithURL
import platform.AudioToolbox.ExtAudioFileDispose
import platform.AudioToolbox.ExtAudioFileGetProperty
import platform.AudioToolbox.ExtAudioFileRef
import platform.AudioToolbox.ExtAudioFileRefVar
import platform.AudioToolbox.ExtAudioFileSetProperty
import platform.AudioToolbox.ExtAudioFileWrite
import platform.AudioToolbox.kAudioConverterEncodeBitRate
import platform.AudioToolbox.kAudioFileFlags_EraseFile
import platform.AudioToolbox.kAudioFileM4AType
import platform.AudioToolbox.kExtAudioFileProperty_AudioConverter
import platform.AudioToolbox.kExtAudioFileProperty_ClientDataFormat
import platform.AudioToolbox.kExtAudioFileProperty_ConverterConfig
import platform.CoreAudioTypes.AudioBufferList
import platform.CoreAudioTypes.AudioStreamBasicDescription
import platform.CoreAudioTypes.kAudioFormatFlagIsFloat
import platform.CoreAudioTypes.kAudioFormatFlagIsPacked
import platform.CoreAudioTypes.kAudioFormatLinearPCM
import platform.CoreAudioTypes.kAudioFormatMPEG4AAC
import platform.CoreFoundation.CFPropertyListRefVar
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFURLRef
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL

@OptIn(ExperimentalForeignApi::class)
@Inject
class ExportToAudioFile(
    primitiveAudioMonoRendererFactory: PrimitiveAudioMonoRenderer.Factory,
    private val userSelectedSounds: UserSelectedSounds,
    private val logger: Logger,
) {
    private val primitiveAudioMonoRenderer = primitiveAudioMonoRendererFactory.create(SAMPLE_RATE)

    suspend fun export(clickTrack: ClickTrack): NSURL? = withContext(Dispatchers.Default) {
        val outputUrl = outputUrl(clickTrack.name)
        try {
            write(clickTrack, outputUrl)
            outputUrl
        } catch (t: Throwable) {
            NSFileManager.defaultManager.removeItemAtURL(outputUrl, error = null)
            ensureActive()
            logger.logError(TAG, "Failed to export track", t)
            null
        }
    }

    private suspend fun write(clickTrack: ClickTrack, outputUrl: NSURL) = memScoped {
        val outputFormat = alloc<AudioStreamBasicDescription> {
            mSampleRate = SAMPLE_RATE.toDouble()
            mFormatID = kAudioFormatMPEG4AAC
            mChannelsPerFrame = CHANNEL_COUNT.toUInt()
        }
        val clientFormat = alloc<AudioStreamBasicDescription> {
            mSampleRate = SAMPLE_RATE.toDouble()
            mFormatID = kAudioFormatLinearPCM
            mFormatFlags = kAudioFormatFlagIsFloat or kAudioFormatFlagIsPacked
            mBitsPerChannel = (Float.SIZE_BYTES * 8).toUInt()
            mChannelsPerFrame = CHANNEL_COUNT.toUInt()
            mFramesPerPacket = 1u
            mBytesPerFrame = (Float.SIZE_BYTES * CHANNEL_COUNT).toUInt()
            mBytesPerPacket = (Float.SIZE_BYTES * CHANNEL_COUNT).toUInt()
        }

        val fileRef = alloc<ExtAudioFileRefVar>()
        val cfUrl: CFURLRef = CFBridgingRetain(outputUrl)!!.reinterpret()
        try {
            ExtAudioFileCreateWithURL(cfUrl, kAudioFileM4AType, outputFormat.ptr, null, kAudioFileFlags_EraseFile, fileRef.ptr)
                .check("create file")
        } finally {
            CFRelease(cfUrl)
        }

        try {
            ExtAudioFileSetProperty(
                fileRef.value,
                kExtAudioFileProperty_ClientDataFormat,
                sizeOf<AudioStreamBasicDescription>().toUInt(),
                clientFormat.ptr,
            ).check("set client format")

            setBitRate(fileRef.value)

            val soundSourceProvider = SoundSourceProvider(userSelectedSounds.get())
            val bufferList = alloc<AudioBufferList>()
            primitiveAudioMonoRenderer.renderToMonoSamples(clickTrack.toPlayerEvents(), soundSourceProvider)
                .chunked(CHUNK_LENGTH_IN_FRAMES, List<Float>::toFloatArray)
                .forEach { samples ->
                    coroutineContext.ensureActive()
                    samples.usePinned { pinned ->
                        bufferList.mNumberBuffers = 1u
                        bufferList.mBuffers[0].apply {
                            mNumberChannels = CHANNEL_COUNT.toUInt()
                            mDataByteSize = (samples.size * Float.SIZE_BYTES).toUInt()
                            mData = pinned.addressOf(0)
                        }
                        ExtAudioFileWrite(fileRef.value, samples.size.toUInt(), bufferList.ptr).check("write samples")
                    }
                }
        } finally {
            ExtAudioFileDispose(fileRef.value).check("close file")
        }
    }

    private fun MemScope.setBitRate(file: ExtAudioFileRef?) {
        val converter = alloc<AudioConverterRefVar>()
        val converterSize = alloc<UIntVar> { value = sizeOf<AudioConverterRefVar>().toUInt() }
        ExtAudioFileGetProperty(file, kExtAudioFileProperty_AudioConverter, converterSize.ptr, converter.ptr).check("get converter")
        val bitRate = alloc<UIntVar> { value = BIT_RATE.toUInt() }
        AudioConverterSetProperty(converter.value, kAudioConverterEncodeBitRate, sizeOf<UIntVar>().toUInt(), bitRate.ptr)
            .check("set bit rate")
        val converterConfig = alloc<CFPropertyListRefVar>()
        ExtAudioFileSetProperty(file, kExtAudioFileProperty_ConverterConfig, sizeOf<CFPropertyListRefVar>().toUInt(), converterConfig.ptr)
            .check("apply converter config")
    }

    private fun outputUrl(clickTrackName: String): NSURL {
        val directory = NSURL.fileURLWithPath(NSTemporaryDirectory()).URLByAppendingPathComponent(EXPORT_DIRECTORY, isDirectory = true)!!
        NSFileManager.defaultManager.createDirectoryAtURL(directory, withIntermediateDirectories = true, attributes = null, error = null)
        val fileName = clickTrackName.replace(FORBIDDEN_FILE_NAME_CHARACTERS, "_").ifBlank { DEFAULT_FILE_NAME }
        return directory.URLByAppendingPathComponent("$fileName.m4a", isDirectory = false)!!
    }

    private fun Int.check(action: String) {
        if (this != NO_ERROR) throw IllegalStateException("Failed to $action, status = $this")
    }

    private companion object {
        const val TAG = "ExportToAudioFile"
        const val NO_ERROR = 0
        const val SAMPLE_RATE = 44100
        const val CHANNEL_COUNT = 1
        const val BIT_RATE = 96 * 1024
        const val CHUNK_LENGTH_IN_FRAMES = 8192
        const val EXPORT_DIRECTORY = "export"
        const val DEFAULT_FILE_NAME = "Click Track"
        val FORBIDDEN_FILE_NAME_CHARACTERS = Regex("[/:\\\\]")
    }
}
