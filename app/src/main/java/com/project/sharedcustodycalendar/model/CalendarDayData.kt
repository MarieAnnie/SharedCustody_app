package com.project.sharedcustodycalendar.model

data class CalendarDayData (
    val index : Int,
    var eveningParentID: Int,
    var transfers : Boolean,
    var changesID : String = "",
) {
    var morningParentID: Int? = null

    fun setMorningParentID (id: Int) {
        morningParentID = id
    }

    fun validate(): CalendarDayData {
        require(morningParentID != null) {
            "Day ${index} was not initialized with a morning ID"
        }
        return this
    }

}

/*
    fun onCellToggled(index: Int, newParent: Int) {

        draftGroup.resetDraftDay(index, newParent, LocalTime.NOON)

        calendarData = buildDisplayCalendar(official, draftGroup, mode)

        adapter.notifyDataSetChanged()
    }
    fun buildDisplayCalendar(
    official: List<CalendarDayData>,
    drafts: Map<LocalDate, List<DraftTransferGroup.DraftTransfer>>,
    mode: CalendarMode
): List<CalendarDayData> {

    val result = mutableListOf<CalendarDayData>()

    for (i in official.indices) {
        val current = official[i]

        val previous = when (mode) {
            CalendarMode.PATTERN -> official[(i - 1 + official.size) % official.size]
            CalendarMode.REAL -> official.getOrNull(i - 1)
        }

        val draftForDay = drafts[current.date] ?: emptyList()

        val sortedDrafts = draftForDay.sortedBy { it.time }

        // --- derive morning ---
        val morning = previous?.eveningParentID ?: current.morningParentID

        // --- derive evening ---
        val evening = if (sortedDrafts.isNotEmpty()) {
            sortedDrafts.last().toParentID
        } else {
            current.eveningParentID
        }

        result.add(
            current.copy(
                morningParentID = morning,
                eveningParentID = evening,
                transfers = sortedDrafts.isNotEmpty(),
                changesID = sortedDrafts.firstOrNull()?.let { "draft" } ?: ""
            )
        )
    }

    return result
}


 */