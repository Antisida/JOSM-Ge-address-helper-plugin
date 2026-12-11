package org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.actions

import org.openstreetmap.josm.actions.mapmode.MapMode
import org.openstreetmap.josm.command.AddCommand
import org.openstreetmap.josm.command.Command
import org.openstreetmap.josm.command.SequenceCommand
import org.openstreetmap.josm.data.UndoRedoHandler
import org.openstreetmap.josm.data.coor.EastNorth
import org.openstreetmap.josm.gui.MainApplication
import org.openstreetmap.josm.gui.MapFrame
import org.openstreetmap.josm.gui.Notification
import org.openstreetmap.josm.gui.util.KeyPressReleaseListener
import org.openstreetmap.josm.plugins.dl.geaddresshelper.dictionary.StreetDictionary
import org.openstreetmap.josm.plugins.dl.geaddresshelper.dictionary.StreetTranslation
import org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.OsmPrimitiveHelper
import org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.api.NaprClient
import org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.api.RawNaprDto
import org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.parsers.MainParser
import org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.parsers.dto.Address
import org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.result.strategy.forNodeFunction
import org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.result.strategy.forStreetFunction
import org.openstreetmap.josm.plugins.dl.geaddresshelper.tools.CommandHelper
import org.openstreetmap.josm.plugins.dl.geaddresshelper.tools.NAME_EN_TAG
import org.openstreetmap.josm.plugins.dl.geaddresshelper.tools.NAME_KA_TAG
import org.openstreetmap.josm.plugins.dl.geaddresshelper.tools.NAME_RU_TAG
import org.openstreetmap.josm.plugins.dl.geaddresshelper.tools.NAME_TAG
import org.openstreetmap.josm.plugins.dl.geaddresshelper.tools.funs.containsStreetsOnly
import org.openstreetmap.josm.plugins.dl.geaddresshelper.tools.funs.getStreets
import org.openstreetmap.josm.tools.I18n
import org.openstreetmap.josm.tools.ImageProvider
import org.openstreetmap.josm.tools.Shortcut
import java.awt.Cursor
import java.awt.event.KeyEvent
import java.awt.event.MouseEvent
import javax.swing.JOptionPane
import javax.swing.SwingUtilities

class ClickAction :
    MapMode(
        ACTION_NAME,
        ICON_NAME,
        "Get NAPR data for click location",
        Shortcut.registerShortcut(
            "data:napr_click",
            I18n.tr("Data: {0}", I18n.tr(ACTION_NAME)),
            KeyEvent.KEY_LOCATION_UNKNOWN,
            Shortcut.NONE,
        ),
        ImageProvider.getCursor("crosshair", "create_note"),
    ),
    KeyPressReleaseListener {

    companion object {
        val ACTION_NAME = I18n.tr("NAPR click")
        const val ICON_NAME = "g_click.svg"
    }

    override fun enterMode() {
        super.enterMode()
        val map = MainApplication.getMap()
        map.mapView.addMouseListener(this)
        map.keyDetector.addKeyListener(this)
    }

    override fun exitMode() {
        super.exitMode()
        val map = MainApplication.getMap()
        map.mapView.removeMouseListener(this)
        map.keyDetector.removeKeyListener(this)
    }

    override fun updateEnabledState() {
        isEnabled =
            MainApplication.isDisplayingMapView() &&
                    MainApplication.getMap().mapView.isActiveLayerDrawable
    }

    override fun mouseClicked(event: MouseEvent) {
        if (!SwingUtilities.isLeftMouseButton(event)) return

        val map: MapFrame = MainApplication.getMap()
        map.selectMapMode(map.mapModeSelect)

        val mapView = map.mapView
        if (!mapView.isActiveLayerDrawable) return

        mapView.setNewCursor(Cursor(Cursor.WAIT_CURSOR), this)

        val dataSet = layerManager.editDataSet
        val mouseEastNorth = mapView.getEastNorth(event.x, event.y)

        val naprDto: RawNaprDto? = executeRequest(mouseEastNorth)

        val dataString = naprDto?.getDataString()
        if (!dataString.isNullOrEmpty()) {
            val usefulString = naprDto.getUsefulString()
            val parsedAddresses: List<Address> = MainParser.parse(usefulString)//.singleOrNull()
            //todo тут приходят несколько адресов и их надо обрабатывать все, только нахрена?
            val commands: MutableList<Command> = mutableListOf()

            //create node
            val fullAddresses = parsedAddresses.filter { it.isSuccess }
            val tags = forNodeFunction.invoke(naprDto.getDataString(), fullAddresses.singleOrNull(), emptyMap())
            val node = OsmPrimitiveHelper.createNode(mouseEastNorth, tags)
            val sequenceCommand = SequenceCommand(I18n.tr("Node added"), AddCommand(dataSet, node))
            commands.add(sequenceCommand)

            //пытаемся присвоить улице имя
            var streetSuccess = false
            if (dataSet.selected.containsStreetsOnly()) {
                val distinctByName = parsedAddresses.distinctBy { it.street.extractedName }
                if (distinctByName.size == 1) {
                    val streets = dataSet.selected.getStreets()
                    val extractedName = distinctByName[0].street.extractedName
                    val found: StreetTranslation? = StreetDictionary.getByNameOrNull(extractedName)
                    val tagsForApply = mutableMapOf<String, String>()
                    if (found != null) {
                        //если улица нашлась в словаре - ставим теги
                        tagsForApply.put(NAME_KA_TAG, found.nameKa)
                        tagsForApply.put(NAME_EN_TAG, found.nameEn)
                        tagsForApply.put(NAME_RU_TAG, found.nameRu)
                    } else {
                        //если не нашлась. Ставим теги name и name:ka. И удаляем теги name:en и name:ru если старое название не равно полученному.
                        tagsForApply.put(NAME_KA_TAG, extractedName)
                        for (street in streets) {
                            if (street[NAME_TAG] != extractedName) {
                                val deleteTagsCommands =
                                    CommandHelper.toRemoveTagCommands(listOf(NAME_KA_TAG, NAME_EN_TAG, NAME_RU_TAG), listOf(street))
                                commands.addAll(deleteTagsCommands)
                            }
                        }
                    }
                    val tags = forStreetFunction.invoke(naprDto.getDataString(), distinctByName[0], tagsForApply)

                    val applyTagsCommands = CommandHelper.toChangeCommandsSimple(tags, streets)

//                    if (nameTagsForDelete.isNotEmpty()) {
//                        val deleteTagsCommands = CommandHelper.toRemoveTagCommands(nameTagsForDelete, streets)
//                    }
//todo добавить в валидатор. Валидатор: если произошла перезапись названия улицы, то проверять наличие названий на других языках и подсвечивать если они еть
                    commands.addAll(applyTagsCommands)

                    streetSuccess = true
                } else {
                    val joinStreetNames = distinctByName.joinToString(separator = "\n", prefix = "\n") { it.street.extractedName }
                    val msg = I18n.tr("Ambiguity: $joinStreetNames")
                    Notification(msg).setIcon(JOptionPane.WARNING_MESSAGE).show()
                }
            }

            if (commands.isNotEmpty()) {
                val command: Command = SequenceCommand(I18n.tr("Added by GeorgiaAddressHelper"), commands)
                UndoRedoHandler.getInstance().add(command)
            }

            if (streetSuccess) dataSet.setSelected(dataSet.selected.getStreets())
            else dataSet.setSelected(node)
        }

        mapView.setNewCursor(Cursor(Cursor.DEFAULT_CURSOR), this)
    }

    override fun doKeyPressed(e: KeyEvent) {
        if (e.keyCode == KeyEvent.VK_ESCAPE) {
            val map = MainApplication.getMap()
            map.selectMapMode(map.mapModeSelect)
        }
    }

    override fun doKeyReleased(e: KeyEvent?) {
        // Do nothing
    }

    private fun executeRequest(mouseEastNorth: EastNorth): RawNaprDto? {
        try {
            return NaprClient.executeRequest(mouseEastNorth)
        } catch (_: Throwable) {
            return null
        }
    }
}
