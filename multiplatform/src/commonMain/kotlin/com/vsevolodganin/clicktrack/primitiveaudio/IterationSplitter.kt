package com.vsevolodganin.clicktrack.primitiveaudio

class IterationSplitter(private val iterationFrames: Int, startingAtFrame: Int) {
    class Part(val samples: FloatArray, val endsIteration: Boolean)

    private var framesUntilIterationEnd = iterationFrames - startingAtFrame

    init {
        require(iterationFrames > 0) { "Iteration should have at least one frame" }
        require(startingAtFrame in 0..iterationFrames) { "Start should be inside the iteration but was: $startingAtFrame" }
        if (framesUntilIterationEnd == 0) {
            framesUntilIterationEnd = iterationFrames
        }
    }

    fun split(samples: FloatArray): List<Part> = buildList {
        var start = 0
        while (start < samples.size) {
            val size = minOf(samples.size - start, framesUntilIterationEnd)
            framesUntilIterationEnd -= size
            val endsIteration = framesUntilIterationEnd == 0
            if (endsIteration) {
                framesUntilIterationEnd = iterationFrames
            }
            add(Part(samples = samples.copyOfRange(start, start + size), endsIteration = endsIteration))
            start += size
        }
    }
}
