package com.project.sharedcustodycalendar.utils

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.project.sharedcustodycalendar.model.SessionContext
import com.project.sharedcustodycalendar.objects.CalendarParameters
import com.project.sharedcustodycalendar.objects.Month
import com.project.sharedcustodycalendar.views.TriangleToggleCell
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.time.LocalTime
import kotlin.collections.firstOrNull

object CalendarUIUtils {
    data class CellParams(
        val density : Float,
        val totalHorizontalPadding : Int,
        val screenWidth : Int,
        val marginPx : Int,
        val cellSize : Int,
        val startDayOfWeek : Int
            ) {}

    fun drawLegend(context: Context, legendLayout: LinearLayout) {
        legendLayout.removeAllViews()
        val activeChild = SessionContext.requireActiveChild()
        val parents = activeChild.parents

        parents.forEach { parent ->
            val item = TextView(context).apply {
                text = parent.name
                setPadding(16, 0, 16, 0)
                setBackgroundColor(Color.parseColor(parent.color))
                setTextColor(Color.WHITE)
            }
            legendLayout.addView(item)
        }
    }

    fun updateHeaderAndGrid( params: CalendarParameters,) {
        // Then when you want to set the label:

        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR,  params.year)
            set(Calendar.MONTH, params.month - 1)  // Calendar.MONTH is zero‑based
            set(Calendar.DAY_OF_MONTH, 1)   // to avoid rolling into previous/next month
        }

        val formatter = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        params.monthLabelView.text = formatter.format(cal.time)
        drawCalendarGrid(params)
    }

    fun shiftMonth( delta: Int, params: CalendarParameters ) {
        params.month += delta
        if (params.month < 1) { params.month = 12; params.year-- }
        else if (params.month > 12) { params.month = 1; params.year++ }
        updateHeaderAndGrid( params)

        if (params.cellViews.isNotEmpty()) {
            params.cellViews.forEach { it.updateMonthYear(params.year, params.month) }
        }
    }

    fun addHeader(headerRow: LinearLayout, context: Context) {
        headerRow.removeAllViews()
        val daysOfWeek = listOf("S", "M", "T", "W", "T", "F", "S")
        daysOfWeek.forEach { day ->
            val tv = TextView(context).apply {
                text = day
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
            }
            headerRow.addView(tv)
        }
    }

    fun drawCalendarGrid(params: CalendarParameters) {

        var hasMonthData = false
        val activeChild = SessionContext.requireActiveChild()

        val month = getMonth(params)
        val cellparams = buildTemplate(params)
        val calendarBuilder = CalendarBuilder(month.days, params.calendarTypes, month.morningParentID)


        // Add each day cell
        for (dayData in calendarBuilder.build()) {
            val cell = TriangleToggleCell(
                context = params.context,
                dayData = dayData,
                onToggle = { index, newParent ->

                    val clickedDay = month.days[index] ?: return@TriangleToggleCell

                    params.draftTransfers.resetDraftDay(
                        date = clickedDay.date,
                        toParentID = newParent,
                        time = LocalTime.NOON
                    )

                    drawCalendarGrid(params)
                }
            )

            if (params.isCalendarActivity) {
                cell.isCalendarActive(params.year, params.month)
            } else if (params.isViewer) {
                cell.isViewer(params.year, params.month)
            }

            val position = cellparams.startDayOfWeek + dayData.index
            val row = position / 7
            val col = position % 7

            val layoutParams = GridLayout.LayoutParams(
                GridLayout.spec(row),
                GridLayout.spec(col)
            ).apply {
                width = cellparams.cellSize
                height = cellparams.cellSize
                setMargins(cellparams.marginPx, cellparams.marginPx, cellparams.marginPx, cellparams.marginPx)
            }

            cell.layoutParams = layoutParams
            params.calendarGrid.addView(cell)
            params.cellViews.add(cell)
        }
    }

    private fun buildTemplate(params: CalendarParameters) : CellParams {
        params.calendarGrid.rowCount = 6
        params.calendarGrid.columnCount = 7

        val calendar = Calendar.getInstance()
        calendar.set(Calendar.YEAR, params.year)
        calendar.set(Calendar.MONTH, params.month - 1)
        calendar.set(Calendar.DAY_OF_MONTH, 1)

        val daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        val startDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK) // S

        // Clear previous cells
        params.calendarGrid.removeAllViews()
        params.cellViews.clear()

        val density = params.context.resources.displayMetrics.density
        val totalHorizontalPadding = (8 * 2 * density).toInt()
        val screenWidth = params.context.resources.displayMetrics.widthPixels - totalHorizontalPadding
        val marginPx = (4 * density).toInt()
        val cellSize = (screenWidth - marginPx * 7) / 7

        // Add blank cells before the first day
        for (i in 0 until startDayOfWeek - 1) {
            val emptyView = TextView(params.calendarGrid.context)
            val layoutParams = GridLayout.LayoutParams(
                GridLayout.spec(i / 7),
                GridLayout.spec(i % 7)
            ).apply {
                width = cellSize
                height = cellSize
                setMargins(marginPx, marginPx, marginPx, marginPx)
            }
            emptyView.layoutParams = layoutParams
            params.calendarGrid.addView(emptyView)
        }
        return CellParams (
            density = density,
            totalHorizontalPadding = totalHorizontalPadding,
            screenWidth = screenWidth,
            marginPx = marginPx,
            cellSize = cellSize,
            startDayOfWeek = startDayOfWeek
        )
    }

    fun getNextParent(current: Int): Int {
        val parents = SessionContext.requireActiveChild().parents
        return (current + 1) % parents.size
    }

    fun getMonth(params: CalendarParameters): Month {

        val activeChild = SessionContext.requireActiveChild()
        val calendarMap = activeChild.calendar

        //TODO generate Month
        //month.isComplete?
        val month = calendarMap[params.year.toString()]
            ?.firstOrNull { it.monthId == params.month }
            ?: throw IllegalArgumentException("Month not found")

        val previousMonth = if (params.month > 0) {

            calendarMap[params.year.toString()]
                ?.firstOrNull { it.monthId == (params.month - 1) }

        } else {

            calendarMap[(params.year - 1).toString()]
                ?.firstOrNull { it.monthId == 11 }
        }

        if (previousMonth != null) {
            month.morningParentID = previousMonth.getLastEveningParentID()
        } else {
            month.morningParentID = 0
        }

        return month
    }


}
