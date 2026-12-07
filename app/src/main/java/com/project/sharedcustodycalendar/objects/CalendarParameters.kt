package com.project.sharedcustodycalendar.objects

import android.content.Context
import android.widget.GridLayout
import android.widget.TextView
import com.project.sharedcustodycalendar.model.DraftTransferGroup
import com.project.sharedcustodycalendar.model.SessionContext
import com.project.sharedcustodycalendar.views.TriangleToggleCell

data class CalendarParameters (
    var year: Int,
    var month: Int,

    var monthLabelView: TextView,
    var calendarGrid: GridLayout,
    var context: Context,
    val cellViews: MutableList<TriangleToggleCell> = mutableListOf<TriangleToggleCell>(),

    var isViewer: Boolean = false,
    var isCalendarActivity: Boolean = false,
    var calendarType: CalendarTypes = CalendarTypes.OFFICIAL
){
    val activeChild = SessionContext.requireActiveChild()
    val draftTransfers: DraftTransferGroup = DraftTransferGroup()

}