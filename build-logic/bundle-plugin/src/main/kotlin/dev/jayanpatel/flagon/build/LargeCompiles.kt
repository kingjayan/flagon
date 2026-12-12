package dev.jayanpatel.flagon.build

import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters

abstract class LargeCompiles : BuildService<BuildServiceParameters.None> {
    companion object {
        const val NAME = "largeTeavmCompiles"
        const val THRESHOLD = 2048
    }
}
