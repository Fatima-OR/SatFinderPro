package com.example.satfinderpro.ui.history

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.satfinderpro.data.AlignmentHistory
import com.example.satfinderpro.databinding.ItemHistoryBinding
import java.text.SimpleDateFormat
import java.util.*

class HistoryAdapter(
    private val onDelete: (AlignmentHistory) -> Unit
) : RecyclerView.Adapter<HistoryAdapter.ViewHolder>() {

    private var historyList = listOf<AlignmentHistory>()

    fun setHistory(list: List<AlignmentHistory>) {
        historyList = list
        notifyDataSetChanged()
    }

    class ViewHolder(val binding: ItemHistoryBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val history = historyList[position]
        holder.binding.tvSatName.text = history.satelliteName
        holder.binding.tvDate.text = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(history.date))
        holder.binding.tvPosition.text = "Lat: %.4f, Lon: %.4f".format(history.latitude, history.longitude)
        holder.binding.tvAzimuth.text = "Az: %.2f°".format(history.azimuth)
        holder.binding.tvElevation.text = "El: %.2f°".format(history.elevation)
        holder.binding.btnDelete.setOnClickListener { onDelete(history) }
    }

    override fun getItemCount() = historyList.size
}
