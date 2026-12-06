package com.example.mymedicinecabinet.ui

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.mymedicinecabinet.MainActivity
import com.example.mymedicinecabinet.R
import com.example.mymedicinecabinet.data.MedicineEntity
import com.example.mymedicinecabinet.domain.packageCount
import com.google.android.material.button.MaterialButton

class InventoryFragment : Fragment(R.layout.fragment_inventory) {
    private val viewModel: MedicineViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.findViewById<MaterialButton>(R.id.add_medicine).setOnClickListener {
            (requireActivity() as MainActivity).openForm()
        }
        viewModel.medicines.observe(viewLifecycleOwner) { render(view, it) }
        viewModel.conditions.observe(viewLifecycleOwner) { viewModel.medicines.value?.let { render(view, it) } }
        viewModel.plannedDoses.observe(viewLifecycleOwner) { viewModel.medicines.value?.let { render(view, it) } }
    }

    override fun onResume() {
        super.onResume()
        view?.let { screen -> viewModel.medicines.value?.let { render(screen, it) } }
    }

    private fun render(view: View, medicines: List<MedicineEntity>) {
        view.findViewById<TextView>(R.id.inventory_summary).text =
            "${packageCount(medicines.size)} · по ближайшему сроку годности"
        val list = view.findViewById<LinearLayout>(R.id.medicine_list)
        list.removeAllViews()
        if (medicines.isEmpty()) {
            val empty = TextView(requireContext()).apply {
                text = "Пока пусто. Добавьте первую упаковку и укажите её срок годности."
                textSize = 16f
                setTextColor(requireContext().getColor(R.color.text_muted))
                setPadding(0, 32, 0, 0)
            }
            list.addView(empty)
        }
        medicines.forEach { medicine ->
            MedicineCard.add(this, list, medicine,
                viewModel.conditions.value?.firstOrNull { it.id == medicine.conditionId },
                viewModel.plannedDoses.value.orEmpty(), viewModel)
        }
    }
}
