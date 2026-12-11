package org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.result.strategy

import org.openstreetmap.josm.command.Command
import org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.parsers.dto.ParseResult

interface ResultStrategy {

    fun createCommand(result: ParseResult): List<Command>
    fun setFlags(result: ParseResult)

}