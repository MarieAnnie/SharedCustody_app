package com.project.sharedcustodycalendar.model

import com.project.sharedcustodycalendar.objects.Day
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

data class DraftTransferGroup(
    var note: String? = null
){
    val groupID: String =  UUID.randomUUID().toString()
    private var listOfDraftTransfer : MutableList<DraftTransfer> = mutableListOf()
    data class DraftTransfer(
        val date: LocalDate,
        var time: LocalTime,
        val toParentID: Int,
        val note: String? = null
    ) {
        fun updateTime(newTime : LocalTime) {
            time = newTime
        }
    }
    fun getAllDraftsByDay(): Map<LocalDate, List<DraftTransfer>> {
        return listOfDraftTransfer
            .groupBy { it.date }
            .mapValues { (_, drafts) ->
                drafts.sortedBy { it.time }
            }
    }

    fun getDraftsForOneDay(date : LocalDate) : List<DraftTransfer>{
        val list = listOfDraftTransfer.filter { it.date == date }.toMutableList()
        return list
    }

    fun addNote(note : String) {
        this.note = note
    }

    fun resolveConflicts(days: List<Day>){

        val resolvedDrafts = mutableListOf<DraftTransfer>()
        val groupedDrafts = getAllDraftsByDay()

        for ((date, drafts) in groupedDrafts) {
            val sortedDrafts = drafts.sortedBy { it.time }
            // Keep all transfers for that day
            resolvedDrafts.addAll(sortedDrafts)

            val lastDraft = sortedDrafts.last()
            val nextDate = date.plusDays(1L)
            // If next day already edited, skip
            if (nextDate in groupedDrafts.keys) continue
            val nextDay = days.firstOrNull { it.date == nextDate } ?: continue
            // If continuity broken, restore official state
            if (nextDay.endingParentID != lastDraft.toParentID) {
                resolvedDrafts.add(
                    DraftTransfer(
                        date = nextDate,
                        time = LocalTime.NOON,
                        toParentID = nextDay.endingParentID
                    )
                )
            }
        }
        listOfDraftTransfer = resolvedDrafts
    }

    fun addDraft(date: LocalDate, toParentID: Int, time: LocalTime) {
        val draftTransfer = DraftTransfer(
            date = date,
            toParentID = toParentID,
            time = time
        )
        listOfDraftTransfer.add(draftTransfer)
    }

    fun resetDraftDay(date: LocalDate, toParentID: Int, time: LocalTime) {
        //TODO : change time
        deleteDraftOfADay(date)
        addDraft(date, toParentID, time)
    }

    fun deleteDraftOfADay(date : LocalDate) {
        listOfDraftTransfer.removeAll { it.date == date }

    }

    // If there is a draft, get the last parent of the day,
    // else get the current approved parent (official)
    fun getLastParentOfDay( officialEndingParent: Int, drafts: List<DraftTransfer>): Int {
        return drafts.maxByOrNull { it.time }?.toParentID ?: officialEndingParent
    }

}