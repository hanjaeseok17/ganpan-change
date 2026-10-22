package com.ganpanchange.app.media

import android.graphics.Bitmap
import com.ganpanchange.domain.port.ScanImage

/**
 * A photo held in memory only (FR-119): never written to app storage or cache. Shared by the scan screen
 * (to show it) and the ML Kit adapter (to read it), so it lives outside both.
 */
class BitmapScanImage(val bitmap: Bitmap) : ScanImage
