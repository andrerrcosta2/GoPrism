package lab.synktactics.extensions.goprism.config

import com.intellij.openapi.extensions.CustomLoadingExtensionPointBean
import com.intellij.util.xmlb.annotations.Attribute
import lab.synktactics.extensions.goprism.ux.GoStructUxContributor

class StructUxContributorBean : CustomLoadingExtensionPointBean<GoStructUxContributor>() {
    // The XML parser needs these to be public or have public setters
    @Attribute("implementation")
    @JvmField // Helps the XML serializer access the field directly
    var implementationClass: String? = null

    @Attribute("priority")
    @JvmField
    var priority: Int = 0

    @Attribute("disabled")
    @JvmField
    var disabled: Boolean = false

    override fun getImplementationClassName(): String? = implementationClass
}