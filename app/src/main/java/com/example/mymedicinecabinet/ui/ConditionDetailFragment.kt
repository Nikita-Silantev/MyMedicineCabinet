package com.example.mymedicinecabinet.ui

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.mymedicinecabinet.MainActivity
import com.example.mymedicinecabinet.R
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class ConditionDetailFragment : Fragment(R.layout.fragment_condition_detail) {
    private val viewModel: MedicineViewModel by activityViewModels()
    private val conditionId: Long get() = requireArguments().getLong(ARG_CONDITION_ID)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val activity = requireActivity() as MainActivity
        view.findViewById<MaterialButton>(R.id.condition_back).setOnClickListener { activity.closeForm() }
        view.findViewById<MaterialButton>(R.id.add_personal_medicine).setOnClickListener {
            activity.openForm(conditionId = conditionId)
        }
        view.findViewById<MaterialButton>(R.id.edit_condition).setOnClickListener {
            viewModel.findCondition(conditionId)?.let { ConditionEditor.show(requireContext(), viewModel, it) }
        }
        view.findViewById<MaterialButton>(R.id.delete_condition).setOnClickListener {
            viewModel.findCondition(conditionId)?.let { condition ->
                val count = viewModel.medicines.value.orEmpty().count { it.conditionId == conditionId }
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Удалить состояние?")
                    .setMessage("Также будут удалены $count связанных препаратов и их планы приёма.")
                    .setNegativeButton("Отмена", null)
                    .setPositiveButton("Удалить") { _, _ ->
                        viewModel.deleteCondition(condition)
                        activity.closeForm()
                    }.show()
            }
        }
        viewModel.conditions.observe(viewLifecycleOwner) { render(view) }
        viewModel.medicines.observe(viewLifecycleOwner) { render(view) }
        viewModel.plannedDoses.observe(viewLifecycleOwner) { render(view) }
    }

    private fun render(view: View) {
        val condition = viewModel.findCondition(conditionId) ?: return
        view.findViewById<TextView>(R.id.condition_title).text = condition.name
        view.findViewById<TextView>(R.id.condition_note).text = condition.note.ifBlank { "Ваш личный план препаратов" }
        val list = view.findViewById<LinearLayout>(R.id.condition_medicine_list)
        list.removeAllViews()
        val medicines = viewModel.medicines.value.orEmpty().filter { it.conditionId == conditionId }
        if (medicines.isEmpty()) list.addView(TextView(requireContext()).apply {
            text = "Здесь пока нет препаратов. Добавьте тот, который вы используете."
            textSize = 15f
            setTextColor(requireContext().getColor(R.color.text_muted))
        })
        medicines.forEach {
            MedicineCard.add(this, list, it, condition, viewModel.plannedDoses.value.orEmpty(), viewModel)
        }
    }

    companion object {
        private const val ARG_CONDITION_ID = "condition_id"
        fun newInstance(conditionId: Long) = ConditionDetailFragment().apply {
            arguments = Bundle().apply { putLong(ARG_CONDITION_ID, conditionId) }
        }
    }
}
