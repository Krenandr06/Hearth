package com.ST.Hearth.ui

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.dynamicanimation.animation.DynamicAnimation
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.ST.Hearth.R
import com.ST.Hearth.model.AppEntry
import com.ST.Hearth.model.Arranged
import com.ST.Hearth.model.Section
import com.ST.Hearth.model.Slot

/** One row of adapter content: the shelf spacer, a gap between sections, or an app tile. */
sealed class Item {
    object Shelf : Item()
    object Gap : Item()
    data class App(val app: AppEntry, val slot: Slot) : Item()
}

/**
 * Whole home screen in one adapter: shelf spacer, top row, gap, grid. Spacer and gap span the
 * full width; tiles span one column.
 */
class HomeAdapter(
    private val loader: BannerLoader,
    private val shelfHeight: Int,
    private val gapHeight: Int,
    private val onFocus: (Item, View) -> Unit,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    var items: List<Item> = emptyList()
        private set
    var movingPkg: String? = null

    init {
        setHasStableIds(true)
    }

    fun submit(arranged: Arranged) {
        val list = ArrayList<Item>(arranged.top.size + arranged.grid.size + 3)
        list += Item.Shelf
        arranged.top.forEachIndexed { i, a -> list += Item.App(a, Slot(Section.TOP, i)) }
        if (arranged.top.isNotEmpty()) list += Item.Gap
        arranged.grid.forEachIndexed { i, a -> list += Item.App(a, Slot(Section.GRID, i)) }
        val old = items
        items = list
        if (old.isEmpty()) {
            @Suppress("NotifyDataSetChanged") // first fill: nothing to animate from
            notifyDataSetChanged()
            return
        }
        // Diff by identity so the item animator slides neighbours aside when a tile is moved, hidden or added.
        DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize() = old.size
            override fun getNewListSize() = list.size
            override fun areItemsTheSame(o: Int, n: Int) = idOf(old[o]) == idOf(list[n])
            override fun areContentsTheSame(o: Int, n: Int) = old[o] == list[n]
        }).dispatchUpdatesTo(this)
    }

    fun positionOf(slot: Slot): Int = items.indexOfFirst { it is Item.App && it.slot == slot }

    fun positionOf(pkg: String): Int = items.indexOfFirst { it is Item.App && it.app.pkg == pkg }

    fun isFullWidth(position: Int) = items.getOrNull(position).let { it === Item.Shelf || it === Item.Gap }

    override fun getItemCount() = items.size

    private fun idOf(item: Item): Long = when (item) {
        Item.Shelf -> -1L
        Item.Gap -> -2L
        is Item.App -> item.app.pkg.hashCode().toLong() and 0xFFFFFFFFL
    }

    override fun getItemId(position: Int): Long = idOf(items[position])

    override fun getItemViewType(position: Int) = when (items[position]) {
        Item.Shelf, Item.Gap -> TYPE_SPACE
        else -> TYPE_TILE
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        if (viewType == TYPE_SPACE) {
            object : RecyclerView.ViewHolder(View(parent.context).apply { isFocusable = false }) {}
        } else {
            TileHolder(LayoutInflater.from(parent.context).inflate(R.layout.item_tile, parent, false))
        }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = items[position]) {
            Item.Shelf -> holder.itemView.layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, shelfHeight)
            Item.Gap -> holder.itemView.layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, gapHeight)
            is Item.App -> (holder as TileHolder).bindApp(item)
        }
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        (holder as? TileHolder)?.setMoving(false, animate = false)
    }

    inner class TileHolder(view: View) : RecyclerView.ViewHolder(view) {
        val frame: TileFrame = view.findViewById(R.id.frame)
        private val banner: ImageView = view.findViewById(R.id.banner)
        private val icon: ImageView = view.findViewById(R.id.icon)
        private val inner: TextView = view.findViewById(R.id.inner)
        private val label: TextView = view.findViewById(R.id.label)
        private val ring: View = view.findViewById(R.id.ring)
        private val lift = view.resources.displayMetrics.density * 22
        private val scaleX = spring(DynamicAnimation.SCALE_X)
        private val scaleY = spring(DynamicAnimation.SCALE_Y)
        private val raise = spring(DynamicAnimation.TRANSLATION_Z)
        private var wiggle: ValueAnimator? = null
        var boundPkg: String? = null
            private set

        init {
            view.setOnFocusChangeListener { v, has ->
                animateFocus(has)
                if (has) items.getOrNull(bindingAdapterPosition)?.let { onFocus(it, v) }
            }
        }

        private fun spring(property: DynamicAnimation.ViewProperty) = SpringAnimation(frame, property).apply {
            // Snappy response: stiffness 1200f with 0.8f damping.
            spring = SpringForce().setStiffness(1200f).setDampingRatio(0.8f)
        }

        fun bindApp(item: Item.App) {
            val app = item.app
            boundPkg = app.pkg
            label.text = app.label
            itemView.contentDescription = app.label
            val art = loader.cached(app.pkg)
            if (art != null) showArt(art, app.label) else {
                showPlaceholder(app.label)
                loader.load(app) { loaded -> if (boundPkg == app.pkg) showArt(loaded, app.label) }
            }
            setMoving(app.pkg == movingPkg, animate = false)
            snapFocus(itemView.isFocused)
        }

        private fun showPlaceholder(name: String) {
            banner.setImageDrawable(null)
            frame.setBackgroundResource(R.drawable.tile_placeholder)
            icon.visibility = View.GONE
            inner.text = name
            inner.visibility = View.VISIBLE
        }

        private fun showArt(art: Art, name: String) {
            if (art.banner) {
                banner.setImageBitmap(art.bitmap)
                icon.visibility = View.GONE
                inner.visibility = View.GONE
            } else {
                banner.setImageDrawable(null)
                frame.setBackgroundColor(art.color)
                icon.setImageBitmap(art.bitmap)
                icon.visibility = View.VISIBLE
                inner.text = name
                inner.visibility = View.VISIBLE
            }
        }

        private fun restScale(focused: Boolean) = (if (focused) FOCUS_SCALE else 1f) * (if (wiggle != null) GRAB_SCALE else 1f)
        private fun restRaise(focused: Boolean) = (if (focused) lift else 0f) * (if (wiggle != null) 1.6f else 1f)

        private fun animateFocus(focused: Boolean) {
            val s = restScale(focused)
            scaleX.animateToFinalPosition(s)
            scaleY.animateToFinalPosition(s)
            raise.animateToFinalPosition(restRaise(focused))
            label.animate().alpha(if (focused) 1f else 0f).translationY(if (focused) labelShift() else 0f)
                .setDuration(LABEL_MS).setInterpolator(Motion.EASE).start()
            ring.animate().alpha(if (focused) 1f else 0f).setDuration(LABEL_MS).setInterpolator(Motion.EASE).start()
        }

        /** Rebinding must not replay the animation: jump straight to the end state. */
        private fun snapFocus(focused: Boolean) {
            listOf(scaleX, scaleY, raise).forEach { it.cancel() }
            val s = restScale(focused)
            frame.scaleX = s
            frame.scaleY = s
            frame.translationZ = restRaise(focused)
            label.animate().cancel()
            ring.animate().cancel()
            ring.alpha = if (focused) 1f else 0f
            label.alpha = if (focused) 1f else 0f
            label.translationY = if (focused) labelShift() else 0f
        }

        private fun labelShift() = frame.height * (FOCUS_SCALE - 1f) / 2f

        /** Picked up: lifts and grows with a spring while it wiggles; dropped: springs back with a settle. */
        fun setMoving(moving: Boolean, animate: Boolean = true) {
            if (moving == (wiggle != null)) return
            wiggle?.cancel()
            wiggle = null
            frame.rotation = 0f
            if (moving) {
                wiggle = ObjectAnimator.ofFloat(frame, View.ROTATION, -1.5f, 1.5f).apply {
                    duration = 120
                    repeatMode = ValueAnimator.REVERSE
                    repeatCount = ValueAnimator.INFINITE
                    start()
                }
            }
            if (animate) animateFocus(itemView.isFocused)
        }
    }

    companion object {
        const val TYPE_SPACE = 0
        const val TYPE_TILE = 1
        const val FOCUS_SCALE = 1.18f
        const val LABEL_MS = 150L
        const val GRAB_SCALE = 1.07f
    }
}
