package io.github.lycoreco_neneko.monotone.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import io.github.lycoreco_neneko.monotone.R
import io.github.lycoreco_neneko.monotone.data.FolderGroup
import io.github.lycoreco_neneko.monotone.data.Track
import io.github.lycoreco_neneko.monotone.databinding.ItemFolderBinding
import io.github.lycoreco_neneko.monotone.databinding.ItemTrackBinding
import io.github.lycoreco_neneko.monotone.util.TrackFormat

class TrackAdapter(
    private val onClick: (position: Int, track: Track) -> Unit,
) : RecyclerView.Adapter<TrackAdapter.TrackViewHolder>() {
    private var items: List<Track> = emptyList()

    init {
        setHasStableIds(true)
    }

    fun submitItems(newItems: List<Track>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun getItemId(position: Int): Long = items[position].id

    override fun getItemCount(): Int = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TrackViewHolder {
        val binding = ItemTrackBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TrackViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TrackViewHolder, position: Int) {
        val track = items[position]
        val context = holder.binding.root.context
        holder.binding.trackTitle.text = track.title
        val subtitle = buildList {
            add(track.artist)
            add(track.album)
            val duration = TrackFormat.formatDuration(track.durationMs)
            if (duration != "--:--") add(duration)
        }.joinToString(" · ")
        holder.binding.trackSubtitle.text = subtitle
        holder.binding.root.contentDescription = context.getString(
            R.string.track_accessibility,
            track.title,
            track.artist,
            track.album,
        )
        holder.binding.root.setOnClickListener {
            val adapterPosition = holder.bindingAdapterPosition
            if (adapterPosition != RecyclerView.NO_POSITION) {
                onClick(adapterPosition, items[adapterPosition])
            }
        }
    }

    class TrackViewHolder(val binding: ItemTrackBinding) : RecyclerView.ViewHolder(binding.root)
}

class FolderAdapter(
    private val onClick: (FolderGroup) -> Unit,
) : RecyclerView.Adapter<FolderAdapter.FolderViewHolder>() {
    private var items: List<FolderGroup> = emptyList()

    init {
        setHasStableIds(true)
    }

    fun submitItems(newItems: List<FolderGroup>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun getItemId(position: Int): Long = items[position].path.hashCode().toLong()

    override fun getItemCount(): Int = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FolderViewHolder {
        val binding = ItemFolderBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return FolderViewHolder(binding)
    }

    override fun onBindViewHolder(holder: FolderViewHolder, position: Int) {
        val folder = items[position]
        val context = holder.binding.root.context
        holder.binding.folderName.text = folder.name
        holder.binding.folderSummary.text = context.getString(
            R.string.folder_row_subtitle,
            folder.tracks.size,
            folder.path.ifEmpty { folder.name },
        )
        holder.binding.root.contentDescription = context.getString(
            R.string.folder_accessibility,
            folder.name,
            folder.tracks.size,
        )
        holder.binding.root.setOnClickListener {
            val adapterPosition = holder.bindingAdapterPosition
            if (adapterPosition != RecyclerView.NO_POSITION) {
                onClick(items[adapterPosition])
            }
        }
    }

    class FolderViewHolder(val binding: ItemFolderBinding) : RecyclerView.ViewHolder(binding.root)
}
