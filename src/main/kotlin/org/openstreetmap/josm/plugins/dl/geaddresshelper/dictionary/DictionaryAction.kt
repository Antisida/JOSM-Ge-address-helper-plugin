package org.openstreetmap.josm.plugins.dl.geaddresshelper.dictionary

import org.openstreetmap.josm.actions.JosmAction
import org.openstreetmap.josm.command.Command
import org.openstreetmap.josm.command.SequenceCommand
import org.openstreetmap.josm.data.UndoRedoHandler
import org.openstreetmap.josm.data.osm.DataSet
import org.openstreetmap.josm.data.osm.OsmDataManager
import org.openstreetmap.josm.data.osm.OsmPrimitive
import org.openstreetmap.josm.data.osm.OsmPrimitiveType
import org.openstreetmap.josm.gui.MainApplication
import org.openstreetmap.josm.plugins.dl.geaddresshelper.tools.NAME_EN_TAG
import org.openstreetmap.josm.plugins.dl.geaddresshelper.tools.NAME_KA_TAG
import org.openstreetmap.josm.plugins.dl.geaddresshelper.tools.NAME_RU_TAG
import org.openstreetmap.josm.plugins.dl.geaddresshelper.tools.NAME_TAG
import org.openstreetmap.josm.plugins.dl.geaddresshelper.tools.CommandHelper
import org.openstreetmap.josm.plugins.dl.geaddresshelper.tools.NAME_ETYMOLOGY_WIKIDATA_TAG
import org.openstreetmap.josm.tools.I18n
import org.openstreetmap.josm.tools.Shortcut
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.awt.event.ActionEvent
import java.awt.event.InputEvent
import java.awt.event.KeyEvent

class DictionaryAction :
    JosmAction(
        ACTION_NAME,
        ICON_NAME,
        "Set the 'name:ka', 'name:ru','name:en' for streets from the dictionary",
        Shortcut.registerShortcut(
            "data:napr_dict",
            I18n.tr("Data: {0}", I18n.tr(ACTION_NAME)),
            KeyEvent.KEY_LOCATION_UNKNOWN,
            Shortcut.NONE
        ),
        false
    ) {
    companion object {
        val ACTION_NAME = I18n.tr("From dictionary")
        const val ICON_NAME = "g_dict.svg"
    }

    override fun updateEnabledState() {
        isEnabled =
            MainApplication.isDisplayingMapView() &&
                    MainApplication.getMap().mapView.isActiveLayerDrawable
    }

    private fun shiftPressed(e: ActionEvent?): Boolean {
        if (e == null) return false
        return ((e.modifiers and ActionEvent.SHIFT_MASK) != 0 || (e.modifiers and InputEvent.SHIFT_DOWN_MASK) != 0)
    }

    override fun actionPerformed(e: ActionEvent?) {
        if (shiftPressed(e)) copyAllStreetNameToClipboard()

        val dataSet: DataSet = OsmDataManager.getInstance().editDataSet ?: return
        val selectedStreets = dataSet.selected.filter { p ->
            p.type == OsmPrimitiveType.WAY
                    && p.hasKey("highway")
                    && (p.hasKey(NAME_TAG) || p.hasKey(NAME_KA_TAG) || p.hasKey(NAME_RU_TAG) || p.hasKey(NAME_EN_TAG))
        }
        val commands: MutableList<Command> = mutableListOf()
        val changed: MutableList<OsmPrimitive> = mutableListOf()
        for (street in selectedStreets) {
            val name: String? = street.get(NAME_TAG)
            val nameKa: String? = street.get(NAME_KA_TAG)
            val nameEn: String? = street.get(NAME_EN_TAG)
            val nameRu: String? = street.get(NAME_RU_TAG)
            val etymologyWikidata: String? = street.get(NAME_ETYMOLOGY_WIKIDATA_TAG)

            val tags = mutableMapOf<String, String>()
            val found = StreetDictionary.getFirstNotNullOrNull(name, nameKa, nameRu, nameEn)
            if (found != null) {
                if (name != found.nameKa) tags.put(NAME_TAG, found.nameKa)
                if (nameKa != found.nameKa) tags.put(NAME_KA_TAG, found.nameKa)
                if (nameEn != found.nameEn) tags.put(NAME_EN_TAG, found.nameEn)
                if (nameRu != found.nameRu) tags.put(NAME_RU_TAG, found.nameRu)
                if (!found.etymologyWikidata.isNullOrEmpty() && etymologyWikidata != found.etymologyWikidata) tags.put(
                    NAME_ETYMOLOGY_WIKIDATA_TAG,
                    found.etymologyWikidata
                )
            }
            if (tags.isNotEmpty()) {
                val changeBuildingCommands = CommandHelper.toChangeCommands(tags, street)
                commands.addAll(changeBuildingCommands)
                changed.add(street)
            }
        }
        if (commands.isNotEmpty()) {
            val command: Command = SequenceCommand(I18n.tr("Added by GeorgiaAddressHelper"), commands)
            UndoRedoHandler.getInstance().add(command)
            dataSet.setSelected(changed)
        }
    }

    private fun copyAllStreetNameToClipboard() {
        val dataSet: DataSet = OsmDataManager.getInstance().editDataSet ?: return
        val goodStreets: Collection<OsmPrimitive> =
            dataSet.getPrimitives { street ->
                val name: String? = street.get(NAME_TAG)
                val nameKa: String? = street.get(NAME_KA_TAG)
                val nameEn: String? = street.get(NAME_EN_TAG)
                val nameRu: String? = street.get(NAME_RU_TAG)
                street.type == OsmPrimitiveType.WAY
                        && street.hasKey("highway")
                        && (name != null && nameRu != null && nameEn != null)
                        && StreetDictionary.getFirstNotNullOrNull(name, nameKa, nameRu, nameEn) == null
            }

        val result = goodStreets
            .distinctBy { Triple(it[NAME_TAG], it[NAME_EN_TAG], it[NAME_RU_TAG]) }
            .sortedBy { it[NAME_TAG] }
            .joinToString("\n", "", "") {
                listOf(it.get(NAME_TAG), it.get(NAME_EN_TAG), it.get(NAME_RU_TAG)).joinToString(",", "", "")
            }

        copyToClipboard(result)
    }

    private fun copyToClipboard(text: String) {
        val clipboard = Toolkit.getDefaultToolkit().systemClipboard
        clipboard.setContents(StringSelection(text), null)
    }

}