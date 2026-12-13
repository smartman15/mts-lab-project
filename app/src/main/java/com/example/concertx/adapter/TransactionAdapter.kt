package com.example.concertx.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.concertx.R
import com.example.concertx.model.Transaction
import com.example.concertx.utils.QuantityValidationResult
import com.example.concertx.utils.TransactionValidator

class TransactionAdapter(
    private var transactions: List<Transaction>,
    private val onUpdateQuantity: (Transaction, Int) -> Unit,
    private val onDeleteClick: (Transaction) -> Unit,
) : RecyclerView.Adapter<TransactionAdapter.TransactionViewHolder>() {

    class TransactionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val ivPoster: ImageView = itemView.findViewById(R.id.ivTransactionPoster)
        val tvTitle: TextView = itemView.findViewById(R.id.tvTransactionTitle)
        val tvVenueDate: TextView = itemView.findViewById(R.id.tvTransactionVenueDate)
        val tvQuantity: TextView = itemView.findViewById(R.id.tvTransactionQuantity)
        val etUpdateQuantity: EditText = itemView.findViewById(R.id.etUpdateQuantity)
        val btnUpdate: Button = itemView.findViewById(R.id.btnUpdateTransaction)
        val btnDelete: Button = itemView.findViewById(R.id.btnDeleteTransaction)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TransactionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_transaction, parent, false)
        return TransactionViewHolder(view)
    }

    override fun onBindViewHolder(holder: TransactionViewHolder, position: Int) {
        val transaction = transactions[position]

        holder.tvTitle.text = transaction.concertTitle
        holder.tvVenueDate.text = "${transaction.concertDate} • ${transaction.concertVenue}"
        holder.tvQuantity.text = "Quantity: ${transaction.quantity}"
        holder.etUpdateQuantity.text.clear()
        holder.etUpdateQuantity.error = null

        if (transaction.concertImage.isNotEmpty()) {
            val context = holder.itemView.context
            val resourceId = context.resources.getIdentifier(
                transaction.concertImage,
                "drawable",
                context.packageName
            )
            if (resourceId != 0) {
                holder.ivPoster.setImageResource(resourceId)
            } else {
                holder.ivPoster.setImageResource(R.drawable.ic_launcher_foreground)
            }
        } else {
            holder.ivPoster.setImageResource(R.drawable.ic_launcher_foreground)
        }

        holder.btnUpdate.setOnClickListener {
            when (val validation = TransactionValidator.validateQuantity(holder.etUpdateQuantity.text.toString())) {
                is QuantityValidationResult.Invalid -> {
                    holder.etUpdateQuantity.error = validation.message
                    holder.etUpdateQuantity.requestFocus()
                }
                is QuantityValidationResult.Valid -> {
                    holder.etUpdateQuantity.error = null
                    onUpdateQuantity(transaction, validation.quantity)
                }
            }
        }

        holder.btnDelete.setOnClickListener {
            onDeleteClick(transaction)
        }
    }

    override fun getItemCount(): Int = transactions.size

    fun updateData(newList: List<Transaction>) {
        transactions = newList
        notifyDataSetChanged()
    }
}
