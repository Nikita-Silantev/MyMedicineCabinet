package com.example.mymedicinecabinet.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.mymedicinecabinet.MainActivity
import com.example.mymedicinecabinet.R
import com.example.mymedicinecabinet.data.MedicineEntity
import com.example.mymedicinecabinet.domain.DayNumbers
import com.example.mymedicinecabinet.domain.MedicineStatus
import com.example.mymedicinecabinet.domain.packageCount
import com.example.mymedicinecabinet.domain.statusOf
import com.google.android.material.button.MaterialButton

class InventoryFragment : Fragment(R.layout.fragment_inventory) {
    private val viewModel: MedicineViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.findViewById<MaterialButton>(R.id.add_medicine).setOnClickListener {
            (requireActivity() as MainActivity).openForm()
        }
        viewModel.medicines.observe(viewLifecycleOwner) { render(view, it) }
    }

    override fun onResume() {
        super.onResume()
        view?.let { screen -> viewModel.medicines.value?.let { render(screen, it) } }
    }

    private fun render(view: View, medicines: List<MedicineEntity>) {
        val today = DayNumbers.today()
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
            val card = LayoutInflater.from(requireContext()).inflate(R.layout.item_medicine, list, false)
            card.findViewById<TextView>(R.id.medicine_name).text = medicine.name
            card.findViewById<TextView>(R.id.medicine_details).text =
                "Остаток: ${medicine.quantity} ${medicine.unit}  •  до ${DayNumbers.format(medicine.expiryDay)}"
            val status = statusOf(medicine, today)
            card.findViewById<TextView>(R.id.medicine_status).text = when (status) {
                MedicineStatus.EMPTY -> "Запас закончился"
                MedicineStatus.EXPIRED -> "Срок годности истёк"
                MedicineStatus.EXPIRING_SOON -> "Срок скоро истечёт"
                MedicineStatus.GOOD -> "В порядке"
            }
            card.findViewById<MaterialButton>(R.id.medicine_minus).apply {
                isEnabled = medicine.quantity > 0
                setOnClickListener { viewModel.changeQuantity(medicine.id, -1) }
            }
            card.findViewById<MaterialButton>(R.id.medicine_plus).setOnClickListener {
                viewModel.changeQuantity(medicine.id, 1)
            }
            card.findViewById<MaterialButton>(R.id.medicine_edit).setOnClickListener {
                (requireActivity() as MainActivity).openForm(id = medicine.id)
            }
            list.addView(card)
        }
    }
}
