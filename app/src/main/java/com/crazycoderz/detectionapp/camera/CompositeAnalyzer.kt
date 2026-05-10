package com.crazycoderz.detectionapp.camera

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy

/**
 * A composite analyzer that allows multiple analyzers to process the same frame.
 * It ensures the ImageProxy is only closed after all analyzers have finished.
 */
class CompositeAnalyzer(
    private val analyzers: List<ImageAnalysis.Analyzer>
) : ImageAnalysis.Analyzer {

    override fun analyze(image: ImageProxy) {
        val imageWrapper = NonCloseableImageProxy(image)
        
        analyzers.forEachIndexed { index, analyzer ->
            try {
                analyzer.analyze(imageWrapper)
            } catch (e: Exception) {
                // Log error but continue with next analyzer
            }
        }
        
        // Final close of the original image proxy
        image.close()
    }

    /**
     * Internal wrapper to prevent analyzers from closing the image prematurely.
     */
    private class NonCloseableImageProxy(private val delegate: ImageProxy) : ImageProxy by delegate {
        override fun close() {
            // Do nothing, we will close the original image proxy in the composite analyzer
        }
    }
}
