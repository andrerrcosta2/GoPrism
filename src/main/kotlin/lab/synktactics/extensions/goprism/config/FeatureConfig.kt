package lab.synktactics.extensions.goprism.config

object FeatureConfig {
    private val disabledFeatures = mutableSetOf<String>()

    fun setDisabled(implementationClassName: String) {
        disabledFeatures.add(implementationClassName)
    }

    fun isDisabled(implementationClassName: String): Boolean {
        return disabledFeatures.contains(implementationClassName)
    }
}