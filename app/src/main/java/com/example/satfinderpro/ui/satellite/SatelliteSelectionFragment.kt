package com.example.satfinderpro.ui.satellite

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.satfinderpro.R
import com.example.satfinderpro.data.Satellite
import com.example.satfinderpro.ui.main.MainViewModel

class SatelliteSelectionFragment : Fragment() {

    private val viewModel: MainViewModel by activityViewModels()

    /** 📍 Utilise les satellites définis dans Satellite.ALL_SATELLITES */
    private val satellites = Satellite.ALL_SATELLITES

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_satellite_selection, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val recyclerView = view.findViewById<RecyclerView>(R.id.recyclerViewSatellites)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = SatelliteAdapter(satellites) { satellite ->
            viewModel.selectSatellite(satellite)
            findNavController().popBackStack()
        }
    }

    inner class SatelliteAdapter(
        private val list: List<Satellite>,
        private val onClick: (Satellite) -> Unit
    ) : RecyclerView.Adapter<SatelliteAdapter.ViewHolder>() {

        inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val name: TextView = view.findViewById(R.id.textViewSatelliteName)
            val lon: TextView = view.findViewById(R.id.textViewSatelliteLongitude)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_satellite, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = list[position]
            holder.name.text = item.name
            holder.lon.text = if (item.longitude >= 0) "${item.longitude}°E" else "${-item.longitude}°W"
            holder.itemView.setOnClickListener { onClick(item) }
        }

        override fun getItemCount() = list.size
    }
}
