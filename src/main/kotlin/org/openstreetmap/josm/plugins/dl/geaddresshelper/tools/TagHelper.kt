package org.openstreetmap.josm.plugins.dl.geaddresshelper.tools

import org.openstreetmap.josm.plugins.dl.geaddresshelper.settings.io.TagSettingsReader

class TagHelper {
    companion object {
        fun isOverwriteEnabled(key: String, oldValue: String): Boolean {
            val forceAddressOverwrite = TagSettingsReader.OVERWRITE_ADDRESS.get()
            return when (key) {
                BUILDING_TAG -> if (oldValue == "yes") return true else false
                ADDR_HOUSENUMBER_TAG -> if (forceAddressOverwrite) return true else false
                ADDR_STREET_TAG -> if (forceAddressOverwrite) return true else false
                "addr:place" -> if (forceAddressOverwrite) return true else false
                NAME_TAG,NAME_RU_TAG,NAME_EN_TAG,NAME_KA_TAG -> if (forceAddressOverwrite) return true else false
                else -> {
                    false
                }
            }
        }

    }
}