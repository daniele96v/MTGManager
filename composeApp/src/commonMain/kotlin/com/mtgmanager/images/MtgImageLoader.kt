package com.mtgmanager.images

import coil3.ImageLoader
import coil3.PlatformContext

expect fun buildMtgImageLoader(context: PlatformContext): ImageLoader
