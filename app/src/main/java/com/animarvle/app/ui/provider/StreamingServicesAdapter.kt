package com.animarvle.app.ui.provider

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.animarvle.app.R

class StreamingServicesAdapter(
    private val onItemClick: (StreamingServiceItem) -> Unit
) : ListAdapter<StreamingServiceItem, StreamingServicesAdapter.ViewHolder>(ServiceDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_streaming_service_grid, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val ivBadge: ImageView = view.findViewById(R.id.ivServiceBadge)
        private val tvInitial: TextView = view.findViewById(R.id.tvServiceInitial)
        private val tvName: TextView = view.findViewById(R.id.tvServiceName)

        fun bind(item: StreamingServiceItem) {
            tvName.text = item.name

            if (item.localDrawableRes != 0) {
                ivBadge.visibility = View.VISIBLE
                ivBadge.setImageResource(item.localDrawableRes)
                tvInitial.visibility = View.GONE
            } else if (!item.logoPath.isNullOrBlank()) {
                ivBadge.visibility = View.VISIBLE
                tvInitial.visibility = View.GONE
                val url = if (item.logoPath.startsWith("http")) item.logoPath else "https://image.tmdb.org/t/p/w500${item.logoPath}"
                ivBadge.load(url) {
                    crossfade(true)
                }
            } else {
                ivBadge.visibility = View.GONE
                tvInitial.visibility = View.VISIBLE
                tvInitial.text = item.name.take(1).uppercase()
            }

            itemView.setOnClickListener {
                onItemClick(item)
            }
        }
    }
}

class ServiceDiffCallback : DiffUtil.ItemCallback<StreamingServiceItem>() {
    override fun areItemsTheSame(oldItem: StreamingServiceItem, newItem: StreamingServiceItem): Boolean =
        oldItem.id == newItem.id

    override fun areContentsTheSame(oldItem: StreamingServiceItem, newItem: StreamingServiceItem): Boolean =
        oldItem == newItem
}
