/*
package org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.actions

import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.openstreetmap.josm.command.Command
import org.openstreetmap.josm.command.DeleteCommand
import org.openstreetmap.josm.command.SequenceCommand
import org.openstreetmap.josm.data.UndoRedoHandler
import org.openstreetmap.josm.data.coor.EastNorth
import org.openstreetmap.josm.data.osm.DataSet
import org.openstreetmap.josm.data.osm.Node
import org.openstreetmap.josm.data.osm.OsmDataManager
import org.openstreetmap.josm.data.osm.OsmPrimitive
import org.openstreetmap.josm.gui.Notification
import org.openstreetmap.josm.gui.PleaseWaitRunnable
import org.openstreetmap.josm.plugins.dl.geaddresshelper.GeAddressHelperPlugin
import org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.api.RawNaprDto
import org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.matching.StreetNameMatcher
import org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.parsers.MainParser
import org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.parsers.ResultAnalyzer
import org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.parsers.dto.Address
import org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.parsers.dto.ParseResult
import org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.parsers.getAddrBuildings
import org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.parsers.getBuildingsFiltered
import org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.result.strategy.ResultStrategy
import org.openstreetmap.josm.plugins.dl.geaddresshelper.settings.io.EgrnSettingsReader
import org.openstreetmap.josm.plugins.dl.geaddresshelper.settings.io.MassActionSettingsReader
import org.openstreetmap.josm.plugins.dl.geaddresshelper.settings.io.ValidationSettingsReader.Companion.DISTANCE_FOR_STREET_WAY_SEARCH
import org.openstreetmap.josm.plugins.dl.geaddresshelper.tools.ADDR_HOUSENUMBER_TAG
import org.openstreetmap.josm.plugins.dl.geaddresshelper.tools.FIXME_TAG
import org.openstreetmap.josm.plugins.dl.geaddresshelper.tools.GeometryHelper
import org.openstreetmap.josm.plugins.dl.geaddresshelper.tools.REMOVE_ME
import org.openstreetmap.josm.plugins.dl.geaddresshelper.tools.funs.getNamedStreets
import org.openstreetmap.josm.plugins.dl.geaddresshelper.validation.N_ValidationRecord
import org.openstreetmap.josm.tools.Geometry
import org.openstreetmap.josm.tools.I18n
import org.openstreetmap.josm.tools.Logging
import org.openstreetmap.josm.tools.Shortcut
import java.awt.event.ActionEvent
import java.awt.event.KeyEvent
import java.util.concurrent.atomic.AtomicBoolean
import javax.swing.JOptionPane
import kotlin.coroutines.cancellation.CancellationException

class SelectAction-OLD :
    BaseSelectAction(
        ACTION_NAME,
        ICON_NAME,
        "Get NAPR data for selected buildings",
        Shortcut.registerShortcut(
            "data:napr_selected",
            I18n.tr("Data: {0}", I18n.tr(ACTION_NAME)),
            KeyEvent.KEY_LOCATION_UNKNOWN,
            Shortcut.NONE,
        ),
        false,
    ) {
    companion object {
        val ACTION_NAME = I18n.tr("For selected")
        const val ICON_NAME = "g_select.svg"
    }

    private val naprService = GeAddressHelperPlugin.naprService

    override fun actionPerformed(e: ActionEvent?) {
        val dataSet: DataSet = OsmDataManager.getInstance().editDataSet ?: return
        val selected = dataSet.selected

        var selectedBuildings = selected.getBuildingsFiltered(MassActionSettingsReader.EGRN_MASS_ACTION_FILTER_LIST.get())

        // режим запроса при уже существующем адресе. работает когда выделены только здания
        val isOverridingMode: Boolean = selectedBuildings.size == selected.size && selectedBuildings.isNotEmpty()

        if (!isOverridingMode) {
            selectedBuildings = selectedBuildings.filter { !it.hasKey(ADDR_HOUSENUMBER_TAG, "*") }
        }

        if (selectedBuildings.isEmpty()) {
            val msg = I18n.tr("All selected buildings are not eligible for request!")
            Notification(msg).setIcon(JOptionPane.WARNING_MESSAGE).show()
            return
        }

        if (selectedBuildings.size > EgrnSettingsReader.REQUEST_LIMIT_PER_SELECTION.get()) {
            selectedBuildings =
                selectedBuildings.dropLast(selectedBuildings.size - EgrnSettingsReader.REQUEST_LIMIT_PER_SELECTION.get())
            val msg =
                I18n.tr("Selected more than set limit buildings, only first %s will be processed")
                    .format(EgrnSettingsReader.REQUEST_LIMIT_PER_SELECTION.get().toString())
            Notification(msg).setIcon(JOptionPane.WARNING_MESSAGE).show()
        }

        val centerToBuilding: List<Pair<EastNorth, OsmPrimitive>> =
            selectedBuildings.map { osmPrimitive -> Pair(GeometryHelper.getPointIntoPolygon(osmPrimitive), osmPrimitive) }

        object : PleaseWaitRunnable(I18n.tr("Fetching data from napr.gov.ge...")) {
            private val fetchingJob: Job = SupervisorJob()
            private val cancelledByUser = AtomicBoolean(false)

            var naprResults: List<Triple<EastNorth, OsmPrimitive, RawNaprDto>> = emptyList()

            override fun realRun() {
                naprResults = fetchData(centerToBuilding, fetchingJob)
                */
/*try {
                    naprResults = runBlocking(fetchingJob) { naprService.fetchData(centerToBuilding) }
                } catch (_: CancellationException) {
                    naprResults = emptyList()
                } catch (e: Throwable) {
                    naprResults = emptyList()
                    if (isThreadInterrupted(e)) {
                        fetchingJob.cancel()
                        Thread.currentThread().interrupt()
                    } else {
                        throw e
                    }
                }*//*

            }

            override fun finish() {
                if (cancelledByUser.get() || fetchingJob.isCancelled) return

                val parsingResults: MutableList<ParseResult> = parse(naprResults, dataSet.getNamedStreets())

                */
/*val namedStreets = dataSet.getNamedStreets()
                for (naprResult in naprResults.filter { it.third.isUseful() }) {
                    val rawNaprDto: RawNaprDto = naprResult.third
                    val usefulNaprStrings = rawNaprDto.getUsefulString()
                    val parsedAddressList: List<Address> = MainParser.parse(usefulNaprStrings)
                    val fullAddresses = parsedAddressList.filter { it.isSuccess }
                    var matchedOsmStreetName: String? = null
                    if (fullAddresses.size == 1) {
                        val filterByDistance: List<OsmPrimitive> = namedStreets
                            .filter { Geometry.getDistance(naprResult.second, it) < DISTANCE_FOR_STREET_WAY_SEARCH.get() }
                        val extractedName = fullAddresses.first().street.extractedName
                        matchedOsmStreetName = StreetNameMatcher.findBestOrNull(filterByDistance, extractedName)
                    }
                    parsingResults.add(
                        ParseResult(
                            naprResult.first,
                            naprResult.second,
                            fullAddresses,
                            rawNaprDto.getDataString(),
                            matchedOsmStreetName,
                        )
                    )
                }*//*


                val resultAnalyzer = ResultAnalyzer(
                    dataSet.allPrimitives().getAddrBuildings(MassActionSettingsReader.FILTER_LIST_ADDR.get()),
                    parsingResults.filter { it.parsedAddressList.size == 1 }
                )

                val commands: MutableList<Command> = mutableListOf()
                for (result: ParseResult in parsingResults) {
                    val strategy: ResultStrategy = resultAnalyzer.defineStrategy(result)
                    val coms = strategy.createCommand(result)
                    commands.addAll(coms)
                    strategy.setFlags(result)

                    if (result.getValidationFlags().isNotEmpty()) {
                        GeAddressHelperPlugin.cache.add(
                            result.osmPrimitive,
                            listOf(N_ValidationRecord(result.eastNorth, result)))
                    }
                }

                // удаление выбранных временных точек при повторных запросах
                val nodesForRemove : List<OsmPrimitive> = selected.filter { it is Node && it.hasTag(FIXME_TAG, REMOVE_ME) }
                if (nodesForRemove.isNotEmpty()) {
                    commands.add(DeleteCommand(nodesForRemove))
                }
                if (commands.isNotEmpty()) {
                    val command: Command = SequenceCommand(I18n.tr("Added node from GeorgiaAddressHelper"), commands)
                    UndoRedoHandler.getInstance().add(command)
                }

                val primitivesToValidate = GeAddressHelperPlugin.cache.responses.keys.filter { !it.isDeleted }
                if (primitivesToValidate.isNotEmpty()) {
                    GeAddressHelperPlugin.runValidation(primitivesToValidate)
                    Logging.info("finish validate: $primitivesToValidate")
                }

                if (selectedBuildings.size != 1) dataSet.clearSelection()
            }

            override fun cancel() {
                cancelledByUser.set(true)
                fetchingJob.cancel()
                Logging.info("Запрос был отменен пользователем.")
            }
        }.run()
    }


    private fun toValidationRecords(
        eastNorth: EastNorth,
        parseResult: ParseResult
    ): List<N_ValidationRecord> {
        return listOf(N_ValidationRecord(eastNorth, parseResult))
    }

    private fun isThreadInterrupted(ex: Throwable): Boolean =
        ex is InterruptedException ||
                (ex is java.io.IOException && ex.cause is InterruptedException) ||
                Thread.currentThread().isInterrupted

    private fun fetchData(
        centerToBuilding: List<Pair<EastNorth, OsmPrimitive>>,
        fetchingJob: Job
    ): List<Triple<EastNorth, OsmPrimitive, RawNaprDto>> {
        try {
            return runBlocking(fetchingJob) { naprService.fetchData(centerToBuilding) }
        } catch (_: CancellationException) {
            return emptyList()
        } catch (e: Throwable) {
            if (isThreadInterrupted(e)) {
                fetchingJob.cancel()
                Thread.currentThread().interrupt()
                return emptyList()
            } else {
                throw e
            }
        }
    }

    private fun parse(
        naprResults: List<Triple<EastNorth, OsmPrimitive, RawNaprDto>>,
        namedStreets: List<OsmPrimitive>
    ): MutableList<ParseResult> {
        val parsingResults: MutableList<ParseResult> = mutableListOf()
        for (naprResult in naprResults.filter { it.third.isUseful() }) {
            val rawNaprDto: RawNaprDto = naprResult.third
            val usefulNaprStrings = rawNaprDto.getUsefulString()

            val parsedAddressList: List<Address> = MainParser.parse(usefulNaprStrings)

            val fullAddresses = parsedAddressList.filter { it.isSuccess }
            val matchedOsmStreetName: String? = if (fullAddresses.size != 1) null else
                getMatchedOsmStreetName(naprResult.second, fullAddresses.first().street.extractedName, namedStreets)
            parsingResults.add(
                ParseResult(
                    naprResult.first,
                    naprResult.second,
                    fullAddresses,
                    rawNaprDto.getDataString(),
                    matchedOsmStreetName,
                )
            )
        }
        return parsingResults
    }

    private fun getMatchedOsmStreetName(building: OsmPrimitive, extractedStreetName: String, namedStreets: List<OsmPrimitive>): String? {
        val filterByDistance: List<OsmPrimitive> = namedStreets
            .filter { Geometry.getDistance(building, it) < DISTANCE_FOR_STREET_WAY_SEARCH.get() }
        return StreetNameMatcher.findBestOrNull(filterByDistance, extractedStreetName)
    }

}
*/
