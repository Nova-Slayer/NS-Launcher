/*
 * NS Launcher
 * Copyright (C) 2027 Nova Slayer
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.movtery.zalithlauncher.game.renderer.renderers

import com.movtery.zalithlauncher.game.renderer.RendererInterface

/**
 * Large Thin Wrapper (LTW) from MojoLauncher/LTW (LGPL-3.0).
 * Thin OpenGL Core → OpenGL ES 3 wrapper bundled for arm64-v8a at build time.
 */
object LTWRenderer : RendererInterface {
    override fun getRendererId(): String = "opengles3_ltw"

    override fun getUniqueIdentifier(): String = "c4b0e9d2-7f8a-4e21-9b34-1d6c5a8f0e22"

    override fun supportsSfpewByDefault(): Boolean = true

    override fun getRendererName(): String = "LTW (Lightweight)"

    override fun getRendererSummary(): String = "OpenGL 3.3 Core → GLES 3 · Fast & light"

    override fun getMaxMCVersion(): String = "26.3-snapshot-3"

    override fun getDisplayMaxMCVersion(): String = "26.2"

    override fun getRendererEnv(): Lazy<Map<String, String>> = lazy {
        mapOf(
            "LIBGL_ES" to "3",
            "LIBGL_NOERROR" to "1",
            "MESA_GL_VERSION_OVERRIDE" to "3.3",
            "LTW_COHERENT_DYNAMIC_STORAGE" to "1",
            "LTW_NEVER_FLUSH_BUFFERS" to "1"
        )
    }

    override fun getDlopenLibrary(): Lazy<List<String>> = lazy { emptyList() }

    override fun getRendererLibrary(): String = "libltw.so"

    override fun getRendererEGL(): String = "libltw.so"
}
