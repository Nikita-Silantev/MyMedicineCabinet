package com.example.mymedicinecabinet.ui

import android.view.LayoutInflater
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import com.example.mymedicinecabinet.MainActivity
import com.example.mymedicinecabinet.R
import com.example.mymedicinecabinet.data.ConditionEntity
import com.example.mymedicinecabinet.data.MedicineEntity
import com.example.mymedicinecabinet.data.PlannedDoseEntity
import com.example.mymedicinecabinet.domain.DayNumbers
import com.example.mymedicinecabinet.domain.MedicineStatus
import com.example.mymedicinecabinet.domain.MedicineTag
import com.example.mymedicinecabinet.domain.scheduleSummary
import com.example.mymedicinecabinet.domain.statusOf
import com.google.android.material.button.MaterialButton

object MedicineCard {
    fun add(
        fragment: Fragment,
        list: LinearLayout,
        medicine: MedicineEntity,
        condition: ConditionEntity?,
        doses: List<PlannedDoseEntity>,
        viewModel: MedicineViewModel,
    ) {
        val card = LayoutInflater.from(fragment.requireContext()).inflate(R.layout.item_medicine, list, false)
        card.findViewById<TextView>(R.id.medicine_name).text = medicine.name
        val tag = MedicineTag.from(medicine.tagColor)
        card.findViewById<TextView>(R.id.medicine_tag).apply {
            text = tag.title
            background = GradientDrawable().apply {
                setColor(fragment.requireContext().getColor(tag.color))
                cornerRadius = 30f
            }
        }
        card.findViewById<TextView>(R.id.medicine_details).text =
            "Остаток: ${medicine.quantity} ${medicine.unit}  •  до ${DayNumbers.format(medicine.expiryDay)}"
        card.findViewById<TextView>(R.id.medicine_personal_badge).apply {
            isVisible = condition != null
            text = "✦ Своё · ${condition?.name.orEmpty()}"
        }
        PhotoPreview.show(card.findViewById<ImageView>(R.id.medicine_photo), medicine.photoPath)
        val status = statusOf(medicine)
        card.findViewById<TextView>(R.id.medicine_status).text = when (status) {
            MedicineStatus.EMPTY -> "Запас закончился"
            MedicineStatus.EXPIRED -> "Срок годности истёк"
            MedicineStatus.EXPIRING_SOON -> "Срок скоро истечёт"
            MedicineStatus.GOOD -> "В порядке"
        }
        card.findViewById<TextView>(R.id.medicine_schedule).apply {
            isVisible = condition != null
            text = if (condition != null) scheduleSummary(medicine, doses.filter { it.medicineId == medicine.id }) else ""
        }
        card.findViewById<MaterialButton>(R.id.medicine_minus).apply {
            isEnabled = medicine.quantity > 0
            setOnClickListener { viewModel.changeQuantity(medicine.id, -1) }
        }
        card.findViewById<MaterialButton>(R.id.medicine_plus).setOnClickListener {
            viewModel.changeQuantity(medicine.id, 1)
        }
        card.findViewById<MaterialButton>(R.id.medicine_edit).setOnClickListener {
            (fragment.requireActivity() as MainActivity).openForm(id = medicine.id)
        }
        list.addView(card)
    }
}
