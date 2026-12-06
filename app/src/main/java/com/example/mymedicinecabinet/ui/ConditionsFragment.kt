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
import com.google.android.material.button.MaterialButton

class ConditionsFragment : Fragment(R.layout.fragment_conditions) {
    private val viewModel: MedicineViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        view.findViewById<MaterialButton>(R.id.add_condition).setOnClickListener {
            ConditionEditor.show(requireContext(), viewModel)
        }
        viewModel.conditions.observe(viewLifecycleOwner) { render(view) }
        viewModel.medicines.observe(viewLifecycleOwner) { render(view) }
    }

    private fun render(view: View) {
        val list = view.findViewById<LinearLayout>(R.id.condition_list)
        list.removeAllViews()
        val conditions = viewModel.conditions.value.orEmpty()
        val medicines = viewModel.medicines.value.orEmpty()
        if (conditions.isEmpty()) {
            list.addView(TextView(requireContext()).apply {
                text = "Здесь пока пусто. Добавьте первое состояние."
                textSize = 16f
                setTextColor(requireContext().getColor(R.color.text_muted))
            })
        }
        conditions.forEach { condition ->
            val card = LayoutInflater.from(requireContext()).inflate(R.layout.item_condition, list, false)
            card.findViewById<TextView>(R.id.item_condition_name).text = condition.name
            val count = medicines.count { it.conditionId == condition.id }
            card.findViewById<TextView>(R.id.item_condition_count).text = "$count препаратов · открыть →"
            card.setOnClickListener { (requireActivity() as MainActivity).openCondition(condition.id) }
            list.addView(card)
        }
    }
}
