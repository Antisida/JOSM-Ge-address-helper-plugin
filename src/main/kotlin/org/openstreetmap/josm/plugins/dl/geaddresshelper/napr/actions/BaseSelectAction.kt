package org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.actions

import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.openstreetmap.josm.actions.JosmAction
import org.openstreetmap.josm.command.Command
import org.openstreetmap.josm.command.DeleteCommand
import org.openstreetmap.josm.command.SequenceCommand
import org.openstreetmap.josm.data.UndoRedoHandler
import org.openstreetmap.josm.data.coor.EastNorth
import org.openstreetmap.josm.data.osm.OsmPrimitive
import org.openstreetmap.josm.gui.MainApplication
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
import org.openstreetmap.josm.plugins.dl.geaddresshelper.napr.result.strategy.ResultStrategy
import org.openstreetmap.josm.plugins.dl.geaddresshelper.settings.io.EgrnSettingsReader
import org.openstreetmap.josm.plugins.dl.geaddresshelper.settings.io.MassActionSettingsReader
import org.openstreetmap.josm.plugins.dl.geaddresshelper.settings.io.ValidationSettingsReader.Companion.DISTANCE_FOR_STREET_WAY_SEARCH
import org.openstreetmap.josm.plugins.dl.geaddresshelper.tools.GeometryHelper
import org.openstreetmap.josm.plugins.dl.geaddresshelper.tools.funs.getNamedStreets
import org.openstreetmap.josm.plugins.dl.geaddresshelper.validation.N_ValidationRecord
import org.openstreetmap.josm.tools.Geometry
import org.openstreetmap.josm.tools.I18n
import org.openstreetmap.josm.tools.Logging
import org.openstreetmap.josm.tools.Shortcut
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean
import javax.swing.JOptionPane
import kotlin.coroutines.cancellation.CancellationException

abstract class BaseSelectAction(
    name: String?,
    iconName: String,
    toolTip: String,
    shortcut: Shortcut,
    registerInToolbar: Boolean
) : JosmAction(name, iconName, toolTip, shortcut, registerInToolbar) {

    private val naprService = GeAddressHelperPlugin.naprService

    override fun updateEnabledState() {
        isEnabled =
            MainApplication.isDisplayingMapView() &&
                    MainApplication.getMap().mapView.isActiveLayerDrawable
    }

    fun execute(processedBuildings: List<OsmPrimitive>, allOsmPrimitives: Collection<OsmPrimitive>, nodesForRemove : List<OsmPrimitive>) {
        var processed = processedBuildings

        if (processed.isEmpty()) {
            val msg = I18n.tr("All selected buildings are not eligible for request!")
            Notification(msg).setIcon(JOptionPane.WARNING_MESSAGE).show()
            return
        }

        if (processed.size > EgrnSettingsReader.REQUEST_LIMIT_PER_SELECTION.get()) {
            processed = processed.dropLast(processed.size - EgrnSettingsReader.REQUEST_LIMIT_PER_SELECTION.get())
            val msg =
                I18n.tr("Selected more than set limit buildings, only first %s will be processed")
                    .format(EgrnSettingsReader.REQUEST_LIMIT_PER_SELECTION.get().toString())
            Notification(msg).setIcon(JOptionPane.WARNING_MESSAGE).show()
        }

        val centerToBuilding: List<Pair<EastNorth, OsmPrimitive>> =
            processed.map { osmPrimitive -> Pair(GeometryHelper.getPointIntoPolygon(osmPrimitive), osmPrimitive) }

        object : PleaseWaitRunnable(I18n.tr("Fetching data from napr.gov.ge...")) {
            private val fetchingJob: Job = SupervisorJob()
            private val cancelledByUser = AtomicBoolean(false)

            var naprResults: List<Triple<EastNorth, OsmPrimitive, RawNaprDto>> = emptyList()

            override fun realRun() {
                naprResults = fetchData(centerToBuilding, fetchingJob)
            }

            override fun finish() {
                if (cancelledByUser.get() || fetchingJob.isCancelled) return

                val parsingResults: List<ParseResult> = parse(naprResults, allOsmPrimitives.getNamedStreets())

                val analyzer = ResultAnalyzer(
                    allOsmPrimitives.getAddrBuildings(MassActionSettingsReader.FILTER_LIST_ADDR.get()),
                    parsingResults.filter { it.parsedAddressList.size == 1 }
                )

                val commands: MutableList<Command> = mutableListOf()
                for (result: ParseResult in parsingResults) {
                    val strategy: ResultStrategy = analyzer.defineStrategy(result)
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
                if (nodesForRemove.isNotEmpty()) {
                    commands.add(DeleteCommand(nodesForRemove))
                }

                val primitivesToValidate = GeAddressHelperPlugin.cache.responses.keys.filter { !it.isDeleted }
                if (primitivesToValidate.isNotEmpty()) {
                    GeAddressHelperPlugin.runValidation(primitivesToValidate)
                    Logging.info("finish validate: $primitivesToValidate")
                }

                if (commands.isNotEmpty()) {
                    val command: Command = SequenceCommand(I18n.tr("Added node from GeorgiaAddressHelper"), commands)
                    UndoRedoHandler.getInstance().add(command)
                }
            }

            override fun cancel() {
                cancelledByUser.set(true)
                fetchingJob.cancel()
                Logging.info("Запрос был отменен пользователем.")
            }
        }.run()

    }

    private fun isThreadInterrupted(ex: Throwable): Boolean =
        ex is InterruptedException ||
                (ex is IOException && ex.cause is InterruptedException) ||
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
