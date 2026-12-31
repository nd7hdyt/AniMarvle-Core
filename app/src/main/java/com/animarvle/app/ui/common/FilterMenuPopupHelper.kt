package com.animarvle.app.ui.common

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.PopupWindow
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.animarvle.app.R
import com.animarvle.app.ui.search.PopupItem

object FilterMenuPopupHelper {

    private var activePopup: PopupWindow? = null

    fun showOptionMenu(
        anchor: View,
        options: List<String>,
        selectedOption: String,
        onOptionSelected: (String) -> Unit,
    ) {
        val entries = options.map { PopupItem(it) }
        show(anchor, entries, selectedOption, onOptionSelected)
    }

    fun show(
        anchor: View,
        entries: List<PopupItem>,
        currentSelection: String,
        onSelected: (String) -> Unit,
    ) {
        activePopup?.dismiss()

        val context = anchor.context
        val popupView = LayoutInflater.from(context).inflate(R.layout.popup_filter_menu, null)
        val rv = popupView.findViewById<RecyclerView>(R.id.rvPopupOptions)

        val popupWidth = dp(context, 200)
        val itemH = dp(context, 44)
        val headerH = dp(context, 32)
        val vertPad = dp(context, 8)
        val totalContentH = entries.sumOf { if (it.isHeader) headerH else itemH } + vertPad

        val (popupHeight, xOffset, yOffset) = computePopupGeometry(
            context = context,
            anchor = anchor,
            popupWidth = popupWidth,
            totalContentH = totalContentH,
            itemH = itemH,
            vertPad = vertPad,
            bottomMargin = dp(context, 108),
            topMargin = dp(context, 92)
        )

        val popup = PopupWindow(
            popupView,
            popupWidth,
            popupHeight,
            true
        ).apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            isOutsideTouchable = true
            isClippingEnabled = true
            elevation = dp(context, 12).toFloat()
        }

        rv.layoutManager = LinearLayoutManager(context)
        rv.adapter = PopupAdapter(entries, currentSelection) { sel ->
            popup.dismiss()
            onSelected(sel)
        }

        // Scroll immediately to active selection
        val selIndex = entries.indexOfFirst { !it.isHeader && it.title.equals(currentSelection, ignoreCase = true) }
        if (selIndex > 0) {
            rv.scrollToPosition(selIndex)
        }

        activePopup = popup
        popup.showAsDropDown(anchor, xOffset, yOffset)
    }

    internal fun computePopupGeometry(
        context: Context,
        anchor: View,
        popupWidth: Int,
        totalContentH: Int,
        itemH: Int,
        vertPad: Int,
        bottomMargin: Int,
        topMargin: Int,
    ): Triple<Int, Int, Int> {
        val location = IntArray(2)
        anchor.getLocationInWindow(location)
        val anchorX = location[0]
        val anchorY = location[1]
        val screenWidth = context.resources.displayMetrics.widthPixels
        val screenHeight = context.resources.displayMetrics.heightPixels
        val gap = dp(context, 6)
        val availableBelow = (screenHeight - anchorY - anchor.height - bottomMargin - gap).coerceAtLeast(0)
        val availableAbove = (anchorY - topMargin - gap).coerceAtLeast(0)
        val maxSnappedH = itemH * 7 + vertPad

        fun snapHeight(maxAvailable: Int): Int {
            val capped = minOf(totalContentH, maxSnappedH, maxAvailable)
            if (capped >= totalContentH) return totalContentH
            val wholeRows = ((capped - vertPad) / itemH).coerceAtLeast(3)
            return minOf(totalContentH, wholeRows * itemH + vertPad)
        }

        val minBelowPreferred = itemH * 4 + vertPad
        val (popupHeight, yOffset) = if (availableBelow >= minBelowPreferred || availableBelow >= availableAbove) {
            val h = snapHeight(availableBelow.coerceAtLeast(itemH * 3 + vertPad))
            h to gap
        } else {
            val h = snapHeight(availableAbove.coerceAtLeast(itemH * 3 + vertPad))
            h to -(h + anchor.height + gap)
        }
        val xOffset = if (anchorX + popupWidth > screenWidth - dp(context, 12)) {
            anchor.width - popupWidth
        } else {
            0
        }
        return Triple(popupHeight, xOffset, yOffset)
    }

    private fun dp(context: Context, value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()

    private class PopupAdapter(
        private val items: List<PopupItem>,
        private val currentSelection: String,
        private val onSelect: (String) -> Unit,
    ) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

        override fun getItemViewType(position: Int): Int =
            if (items[position].isHeader) 0 else 1

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val inflater = LayoutInflater.from(parent.context)
            return if (viewType == 0) {
                val v = inflater.inflate(R.layout.item_filter_popup_header, parent, false)
                HeaderViewHolder(v)
            } else {
                val v = inflater.inflate(R.layout.item_filter_popup_option, parent, false)
                OptionViewHolder(v)
            }
        }

        override fun getItemCount(): Int = items.size

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            val item = items[position]
            if (holder is HeaderViewHolder) {
                holder.tvTitle.text = item.title
            } else if (holder is OptionViewHolder) {
                holder.tvTitle.text = item.title
                val isSelected = item.title.equals(currentSelection, ignoreCase = true)
                val accent = com.animarvle.app.ui.theme.AppTheme.accent(holder.itemView.context)
                holder.tvTitle.setTextColor(if (isSelected) accent else Color.parseColor("#F8F8FA"))
                holder.ivCheck.imageTintList = android.content.res.ColorStateList.valueOf(accent)
                holder.ivCheck.visibility = if (isSelected) View.VISIBLE else View.GONE
                holder.itemView.setOnClickListener { onSelect(item.title) }
            }
        }

        class HeaderViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val tvTitle: TextView = view.findViewById(R.id.tvHeaderTitle)
        }

        class OptionViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val tvTitle: TextView = view.findViewById(R.id.tvOptionTitle)
            val ivCheck: ImageView = view.findViewById(R.id.ivOptionCheck)
        }
    }
}
