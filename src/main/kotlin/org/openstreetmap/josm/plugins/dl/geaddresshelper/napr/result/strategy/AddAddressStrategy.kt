package org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.result.strategy

import org.openstreetmap.josm.command.Command
import org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.parsers.ParsingFlag
import org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.parsers.dto.Address
import org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.parsers.dto.ParseResult
import org.openstreetmap.josm.plugins.dl.geaddresshelper.tools.CommandHelper

class AddAddressStrategy : BaseResultStrategy {

    override fun createCommand(result: ParseResult): List<Command> {
        val tags = createTags(result)
        return CommandHelper.toChangeCommands(tags, result.osmPrimitive)
    }

    override fun setFlags(result: ParseResult) {
        val address: Address? = if (result.parsedAddressList.size == 1) result.parsedAddressList[0] else null
        requireNotNull(address) { "ParsedAddress cannot be null while creating building's tags" }
        if (result.matchStreet != address.street.extractedName) {
            address.street.flags.add(ParsingFlag.STREET_NAME_FUZZY_MATCH)
        }
    }

    override val additionalTagsFunction: (String?) -> Map<String, String> =
        { matchStreet ->
            if (matchStreet != null) mapOf("addr:street" to matchStreet) else emptyMap()
        }

    override val tagCreationFunction: (List<String>, Address?, Map<String, String>) -> Map<String, String> = forBuildingFunction

}