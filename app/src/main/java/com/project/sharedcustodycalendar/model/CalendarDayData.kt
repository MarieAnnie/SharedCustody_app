package com.project.sharedcustodycalendar.model

data class CalendarDayData (
    val index : Int,
    var eveningParentID: Int,
    var transfers : Boolean,
    var changesID : String = "",
) {
    var morningParentID: Int = -1

    fun setMorningParentID (id: Int) {
        morningParentID = id
    }

    fun validate(): CalendarDayData {
        require(morningParentID >= 0) {
            "Day ${index} was not initialized with a morning ID"
        }
        return this
    }

}
