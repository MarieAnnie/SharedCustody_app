package com.project.sharedcustodycalendar.objects

import com.project.sharedcustodycalendar.model.DraftTransferGroup
import java.time.LocalDate

class Month(
    val monthId: Int,
    val year: Int
) {
    val nbDaysInMonth : Int = LocalDate.of(year,monthId,1).lengthOfMonth()
    val days: MutableMap<Int, Day> = mutableMapOf()
    var morningParentID : Int = UNKNOWN_PARENT

    companion object {
        const val UNKNOWN_PARENT = -1
    }

    fun addDayFromFirebase(day: Day) {
        val dayNumber = day.date.dayOfMonth

        if (dayNumber !in 1..nbDaysInMonth) return

        // Optional: detect overwrite
        //if (days[index].startingParentID != UNKNOWN_PARENT) {
            // already filled → possible duplicate from Firebase
        //}

        days[dayNumber] = day
    }

    fun isComplete(): Boolean {
        if (days.size != nbDaysInMonth) return false

        return (1..nbDaysInMonth).all { it in days }
    }

    fun addChange(draftTransferGroup: DraftTransferGroup) {
        val groupID = draftTransferGroup.groupID
        for ((date, drafts) in draftTransferGroup.getAllDraftsByDay()) {
            val day = requireDay(date.dayOfMonth - 1)
            day.setPendingChangedFromDraft(groupID, drafts)
        }

    }

    fun canBeModified () : Boolean {
        return days.values.all { it.canBeModified() }
    }

    fun applyChanges(groupID: String, dayIDs:List<Int>) {
        for (dayInt in dayIDs) {
            val day = requireDay(dayInt)
            day.setTransfersFromApprovedChanges(groupID)
        }
    }

    fun removeChangesFromDayInclusive(dayOfTheMonth: Int) {
        for ((dayInt, day) in days) {
            if (dayInt >= dayOfTheMonth) {
                day.removePendingChanges()
            }
        }
    }

    fun requireDay(index : Int) : Day{
        val day = days[index]
        require(day != null) {
            "Day $index is missing in Month($monthId $year)"
        }
        return day
    }

    fun getLastEveningParentID(): Int{
        val lastDay = days.values.lastOrNull() ?: throw IllegalArgumentException("Day not found")
        return lastDay.endingParentID

    }
}