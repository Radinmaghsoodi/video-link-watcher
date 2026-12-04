package ir.radindev.videolinkwatcher

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.recyclerview.widget.RecyclerView
import ir.radindev.videolinkwatcher.databinding.ItemLinkBinding

class LinkAdapter(
    private val onCopy: (VideoLink) -> Unit,
    private val onShare: (VideoLink) -> Unit,
    private val onPrimary: (VideoLink) -> Unit
) : RecyclerView.Adapter<LinkAdapter.VH>() {

    class VH(val binding: ItemLinkBinding) : RecyclerView.ViewHolder(binding.root)

    private val items = mutableListOf<VideoLink>()

    fun add(link: VideoLink) {
        items.add(0, link) // newest on top
        notifyItemInserted(0)
    }

    fun clear() {
        val count = items.size
        items.clear()
        notifyItemRangeRemoved(0, count)
    }

    override fun getItemCount() = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemLinkBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        val b = holder.binding
        val ctx = b.root.context
        val color = ContextCompat.getColor(ctx, item.type.colorRes)

        b.typeLabel.text = ctx.getString(item.type.labelRes)
        b.typeLabel.setTextColor(color)
        b.typeLabel.backgroundTintList =
            ColorStateList.valueOf(ColorUtils.setAlphaComponent(color, 40))

        b.sourceLabel.text = "${item.source} · ${item.time}"
        b.fileName.text = item.fileName
        b.hostText.text = item.host
        b.hostText.visibility = if (item.host.isBlank()) View.GONE else View.VISIBLE

        when (item.type) {
            LinkType.DIRECT -> {
                b.primaryButton.visibility = View.VISIBLE
                b.primaryButton.setText(R.string.download)
                b.primaryButton.setIconResource(R.drawable.ic_download)
            }
            LinkType.HLS, LinkType.DASH -> {
                b.primaryButton.visibility = View.VISIBLE
                b.primaryButton.setText(R.string.ytdlp_copy)
                b.primaryButton.setIconResource(R.drawable.ic_content_copy)
            }
            LinkType.BLOB -> b.primaryButton.visibility = View.GONE
        }

        b.copyButton.setOnClickListener { onCopy(item) }
        b.shareButton.setOnClickListener { onShare(item) }
        b.primaryButton.setOnClickListener { onPrimary(item) }
    }
}
