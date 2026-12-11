package org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.result.strategy

import org.openstreetmap.josm.command.AddCommand
import org.openstreetmap.josm.command.Command
import org.openstreetmap.josm.data.osm.DataSet
import org.openstreetmap.josm.data.osm.OsmDataManager
import org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.OsmPrimitiveHelper
import org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.parsers.dto.Address
import org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.parsers.dto.ParseResult

class DoubleAddrStrategy : BaseResultStrategy {

    override fun createCommand(result: ParseResult): List<Command> {
        val tags = createTags(result)
        val node = OsmPrimitiveHelper.createNode(result.eastNorth, tags)
        val dataSet: DataSet = OsmDataManager.getInstance().editDataSet ?: throw IllegalStateException("No DataSet")
        return listOf(AddCommand(dataSet, node))
    }

    override fun setFlags(result: ParseResult) {}        //do nothing

    override val additionalTagsFunction: (String?) -> Map<String, String> =
        { matchStreet ->
            if (matchStreet != null) mapOf(
                "addr:street" to matchStreet,
                "napr:warn" to "DUPLICATE ADDRESS"
            )
            else mapOf("napr:warn" to "DUPLICATE ADDRESS")
        }

    override val tagCreationFunction: (List<String>, Address?, Map<String, String>) -> Map<String, String> = forNodeFunction

}