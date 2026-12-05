package com.example.concertx.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.concertx.R
import com.example.concertx.model.Concert
import java.text.NumberFormat
import java.util.Locale

class ConcertAdapter(
    private var concertList: List<Concert>,
    private val onItemClick: (Concert) -> Unit
) : RecyclerView.Adapter<ConcertAdapter.ConcertViewHolder>() {

    class ConcertViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val ivConcertPoster: ImageView = itemView.findViewById(R.id.ivConcertPoster)
        val tvConcertTitle: TextView = itemView.findViewById(R.id.tvConcertTitle)
        val tvConcertArtist: TextView = itemView.findViewById(R.id.tvConcertArtist)
        val tvConcertDateLocation: TextView = itemView.findViewById(R.id.tvConcertDateLocation)
        val tvConcertPrice: TextView = itemView.findViewById(R.id.tvConcertPrice)
        val tvStock: TextView = itemView.findViewById(R.id.tvStock)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ConcertViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_concert, parent, false)
        return ConcertViewHolder(view)
    }

    override fun onBindViewHolder(holder: ConcertViewHolder, position: Int) {
        val concert = concertList[position]
        holder.tvConcertTitle.text = concert.title
        holder.tvConcertArtist.text = concert.artist
        holder.tvConcertDateLocation.text = "${concert.date} • ${concert.venue}, ${concert.city}"
        
        val rupiahFormat = NumberFormat.getCurrencyInstance(Locale.Builder().setLanguage("id").setRegion("ID").build())
        holder.tvConcertPrice.text = rupiahFormat.format(concert.price)
        holder.tvStock.text = "Stock: ${concert.stock}"

        if (concert.image.isNotEmpty()) {
            val context = holder.itemView.context
            val resourceId = context.resources.getIdentifier(concert.image, "drawable", context.packageName)
            if (resourceId != 0) {
                holder.ivConcertPoster.setImageResource(resourceId)
            }
        }

        holder.itemView.setOnClickListener {
            onItemClick(concert)
        }
    }

    override fun getItemCount(): Int = concertList.size

    fun updateData(newList: List<Concert>) {
        concertList = newList
        notifyDataSetChanged()
    }
}
