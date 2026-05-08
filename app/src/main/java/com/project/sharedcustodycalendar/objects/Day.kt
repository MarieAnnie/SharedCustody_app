package com.project.sharedcustodycalendar.objects

import com.project.sharedcustodycalendar.model.CalendarDayData
import com.project.sharedcustodycalendar.model.DraftTransferGroup
import com.project.sharedcustodycalendar.model.SessionContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

enum class CalendarTypes {
    OFFICIAL, MODIFIED
}

class Day(
    val date: LocalDate,
    var endingParentID: Int
) {
    val transfers: MutableList<TransferEvent> = mutableListOf()
    val pendingChanges: MutableList<PendingChange> = mutableListOf()

    fun toJson(): JSONObject {
        val json = JSONObject()
        json.put("date", date.toString())
        json.put("endingParentID", endingParentID.toString())

        val transfersArray = JSONArray()
        for (transfer in transfers) {
            transfersArray.put(transfer.toJson())  // Assuming PendingChanges has toJson()
        }
        json.put("transfers", transfersArray)

        val changesArray = JSONArray()
        for (change in pendingChanges) {
            changesArray.put(change.toJson())  // Assuming PendingChanges has toJson()
        }
        json.put("pendingChanges", changesArray)

        return json
    }

    companion object {
        fun fromJson(json: JSONObject): Day {
            val day = Day(
                endingParentID = json.getInt("endingParent"),
                date = LocalDate.parse(json.getString("date"))
            )

            val changesArray = json.optJSONArray("pendingChanges")
            if (changesArray != null) {
                for (i in 0 until changesArray.length()) {
                    day.pendingChanges.add(PendingChange.fromJson(changesArray.getJSONObject(i)))
                }
            }

            val transfersArray = json.optJSONArray("transfers")
            if (transfersArray != null) {
                for (i in 0 until transfersArray.length()) {
                    day.transfers.add(TransferEvent.fromJson(transfersArray.getJSONObject(i)))
                }
            }

            return day
        }
    }

    fun setTransfersFromApprovedChanges(groupID: String) {
        val changes = getApprovedBlockToApply(groupID)

        if (changes.isEmpty()) return

        transfers.clear() // delete all current transfers

        // Case 1 : transfer for that day are all cancelled
        if (changes.first().cancelTransfers) {
            endingParentID = changes.first().toParentID
            changes.first().applied = true
            return
        }

        // CASE 2: normal transfers
        val sorted = changes.sortedBy { it.time }

        for (change in sorted) {
            val transfer = TransferEvent(
                time = change.time,
                toParentID = change.toParentID
            )
            transfers.add(transfer)
        }
        changes.forEach { it.applied = true }
        endingParentID = changes.last().toParentID
    }

    fun setPendingChangedFromDraft(groupID: String, drafts: List<DraftTransferGroup.DraftTransfer>) {
        val sorted = drafts.sortedBy { it.time }

        val newChanges = mutableListOf<PendingChange>()
        val user = SessionContext.requireCurrentParentID()

        for (draft in sorted) {
            val change = PendingChange(
                date = date,
                time = draft.time,
                toParentID = draft.toParentID,
                proposedByParentID = user,
                groupID = groupID
            )

            newChanges.add(change)
        }

        removePendingChangesOfUser(user)
        pendingChanges.addAll(newChanges)
    }

    fun removePendingChangesOfUser(user: Int) {
        pendingChanges.removeAll {
            it.isProposedParent(user) && it.isPending()
        }
    }

    fun canBeModified(): Boolean {
        val parentID = SessionContext.requireCurrentParentID()
        var canBeModified = true
        for (change in pendingChanges) {
            if (!change.isProposedParent(parentID) && change.isPending()) {
                canBeModified = false
                break
            } else if (change.isProposedParent(parentID) && (change.isApproved() || change.isRejected())) {
                canBeModified = false
                break
            }
        }
        return canBeModified
    }

    fun getCalendarData(calendarType: CalendarTypes): CalendarDayData {
        when (calendarType) {
            CalendarTypes.OFFICIAL -> return getOfficialCalendarData()
            CalendarTypes.MODIFIED -> return getModifiedCalendarData()
        }
    }

    fun getModifiedCalendarData(): CalendarDayData {
        val data = getCurrentPendingBlock()
        val groupID = data.first
        val changes = data.second

        if (changes.isEmpty()) {
            return getOfficialCalendarData()
        }

        val hasActiveTransfers = changes.any { !it.cancelTransfers }

        val first = changes.first()
        val last = changes.last()

        return CalendarDayData(
            index = date.dayOfMonth - 1,
            eveningParentID = last.toParentID,
            transfers = hasActiveTransfers,
            changesID = groupID
        )
    }

    fun getOfficialCalendarData(): CalendarDayData {
        val data = CalendarDayData(
            index = date.dayOfMonth - 1,
            eveningParentID = endingParentID,
            transfers = transfers.isNotEmpty()
        )
        return data
    }

    fun getApprovedBlockToApply(groupID: String) =
        pendingBlockOfGroupID(groupID).filter { it.isApproved() && !it.applied }

    fun getRejectedBlock(groupID: String) =
        pendingBlockOfGroupID(groupID).filter { it.isRejected() }

    fun getApprovedBlockWasApplied(groupID: String) =
        pendingBlockOfGroupID(groupID).filter { it.isApproved() && it.applied }

    fun pendingBlockOfGroupID(groupID: String): List<PendingChange> {
        return pendingChanges.filter { it.groupID == groupID }
    }

    fun getCurrentPendingBlock(): Pair<String, List<PendingChange>> {
        val currentParent = SessionContext.requireCurrentParentID()

        val changes = pendingChanges
            .filter { it.isPending() && it.isProposedParent(currentParent) }
            .sortedBy { it.time }

        if (changes.isEmpty()) return "" to emptyList()

        val id = changes.first().groupID

        require(changes.all { it.groupID == id }) {
            "Pending changes are not all from the same group"
        }
        return id to changes
    }

    fun cleanPendingChanges() {
        pendingChanges.removeAll { it.isAcknowledged() }
    }

    fun removePendingChanges(){
        pendingChanges.clear()
    }
}