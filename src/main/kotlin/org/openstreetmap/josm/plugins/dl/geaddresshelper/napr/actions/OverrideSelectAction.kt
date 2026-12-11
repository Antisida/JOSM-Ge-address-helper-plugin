package org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.actions

import org.openstreetmap.josm.data.osm.DataSet
import org.openstreetmap.josm.data.osm.Node
import org.openstreetmap.josm.data.osm.OsmDataManager
import org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.parsers.getBuildingsFiltered
import org.openstreetmap.josm.plugins.dl.geaddresshelper.settings.io.MassActionSettingsReader
import org.openstreetmap.josm.plugins.dl.geaddresshelper.tools.FIXME_TAG
import org.openstreetmap.josm.plugins.dl.geaddresshelper.tools.REMOVE_ME
import org.openstreetmap.josm.tools.I18n
import org.openstreetmap.josm.tools.Shortcut
import java.awt.event.ActionEvent
import java.awt.event.KeyEvent

class OverrideSelectAction :
    BaseSelectAction(
        ACTION_NAME,
        ICON_NAME,
        "Get NAPR data for selected buildings (overriding mode)",
        Shortcut.registerShortcut(
            "data:napr_override_selected",
            I18n.tr("Data: {0}", I18n.tr(ACTION_NAME)),
            KeyEvent.KEY_LOCATION_UNKNOWN,
            Shortcut.NONE,
        ),
        false,
    ) {
    companion object {
        val ACTION_NAME = I18n.tr("For selected (override)")
        const val ICON_NAME = "g_select_override.svg"
    }


    override fun actionPerformed(e: ActionEvent?) {
        val dataSet: DataSet = OsmDataManager.getInstance().editDataSet ?: return

        val selected = dataSet.selected
        val nodesForRemove = selected.filter { it is Node && it.hasTag(FIXME_TAG, REMOVE_ME) }
        val processedBuildings = selected.getBuildingsFiltered(MassActionSettingsReader.EGRN_MASS_ACTION_FILTER_LIST.get())

        execute(processedBuildings = processedBuildings, allOsmPrimitives = dataSet.allPrimitives(), nodesForRemove = nodesForRemove)

        if (processedBuildings.size != 1) dataSet.clearSelection()
    }

}
