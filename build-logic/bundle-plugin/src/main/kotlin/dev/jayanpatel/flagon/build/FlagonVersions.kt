package dev.jayanpatel.flagon.build

import java.util.Properties

object FlagonVersions {
    private val versions = Properties().apply {
        FlagonVersions::class.java.getResourceAsStream("versions.properties")!!.use(::load)
    }

    val flagon: String = versions.getProperty("flagon")

    val teavm: String = versions.getProperty("teavm")
}
