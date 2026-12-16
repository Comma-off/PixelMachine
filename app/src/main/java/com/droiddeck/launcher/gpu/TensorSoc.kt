package com.droiddeck.launcher.gpu

/** The Google Tensor chips, by the names Pixels report (`ro.soc.model`, else `ro.board.platform`). */
enum class TensorSoc(val label: String, val gpu: String, val powerVr: Boolean, private val models: Set<String>, private val platform: String) {
    G1("Google Tensor", "Mali-G78", false, setOf("TENSOR", "GS101"), "gs101"),
    G2("Google Tensor G2", "Mali-G710", false, setOf("TENSOR G2", "GS201"), "gs201"),
    G3("Google Tensor G3", "Mali-G715", false, setOf("TENSOR G3", "ZUMA"), "zuma"),
    G4("Google Tensor G4", "Mali-G715", false, setOf("TENSOR G4", "ZUMA PRO", "ZUMAPRO"), "zumapro"),
    G5("Google Tensor G5", "PowerVR DXT-48-1536", true, setOf("TENSOR G5", "LAGUNA"), "laguna"),
    G6("Google Tensor G6", "PowerVR CXTP-48-1536", true, setOf("TENSOR G6"), "");

    /** Steam's interface runs well drawn by this GPU; seen on a Pixel 11 Pro. The Tensor G5 is not checked yet. */
    val drawsSteam: Boolean get() = this == G6

    /** The rate a session's frames are held to, above which the PowerVR Tensors heat up for nothing; null for no limit. */
    fun refreshMax(): Int? = if (powerVr) 60 else null

    companion object {
        fun of(model: String, platform: String = ""): TensorSoc? {
            val name = SocNames.normalizedModel(model)
            return if (name.isNotEmpty()) entries.firstOrNull { name in it.models }
            else platform.trim().lowercase().ifEmpty { null }?.let { p -> entries.firstOrNull { it.platform == p } }
        }

        fun current(): TensorSoc? = of(SocNames.model(), GpuInfo.systemProperty("ro.board.platform"))
    }
}
