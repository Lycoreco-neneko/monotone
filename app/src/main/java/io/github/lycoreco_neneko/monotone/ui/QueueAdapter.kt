package io.github.lycoreco_neneko.monotone.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.media3.common.MediaItem
import androidx.recyclerview.widget.RecyclerView
import io.github.lycoreco_neneko.monotone.R
import io.github.lycoreco_neneko.monotone.databinding.ItemQueueBinding

class QueueAdapter(
    private val onClick: (position: Int) -> Unit,
) : RecyclerView.Adapter<QueueAdapter.QueueViewHolder>() {
    private var items: List<MediaItem> = emptyList()
    private var currentIndex = -1

    fun submit(items: List<MediaItem>, currentIndex: Int) {
        this.items = items
        this.currentIndex = currentIndex
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): QueueViewHolder {
        val binding = ItemQueueBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return QueueViewHolder(binding)
    }

    override fun onBindViewHolder(holder: QueueViewHolder, position: Int) {
        val item = items[position]
        val context = holder.binding.root.context
        val metadata = item.mediaMetadata
        val title = metadata.title?.toString()?.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.unknown_title)
        val artist = metadata.artist?.toString()?.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.unknown_artist)
        val isCurrent = position == currentIndex
        holder.binding.queueIndex.text = String.format(java.util.Locale.ROOT, "%02d", position + 1)
        holder.binding.queueTitle.text = title
        holder.binding.queueArtist.text = artist
        holder.binding.queuePlaying.visibility = if (isCurrent) View.VISIBLE else View.GONE
        holder.binding.root.isSelected = isCurrent
        holder.binding.root.contentDescription = context.getString(
            R.string.queue_accessibility,
            position + 1,
            title,
            artist,
        )
        holder.binding.root.setOnClickListener {
            val adapterPosition = holder.bindingAdapterPosition
            if (adapterPosition != RecyclerView.NO_POSITION) onClick(adapterPosition)
        }
    }

    class QueueViewHolder(val binding: ItemQueueBinding) : RecyclerView.ViewHolder(binding.root)
}
