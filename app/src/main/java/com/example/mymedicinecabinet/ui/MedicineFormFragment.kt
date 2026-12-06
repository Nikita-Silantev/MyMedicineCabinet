package com.example.mymedicinecabinet.ui

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.mymedicinecabinet.MainActivity
import com.example.mymedicinecabinet.R
import com.example.mymedicinecabinet.data.MedicineEntity
import com.example.mymedicinecabinet.domain.DayNumbers
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import java.util.Calendar

class MedicineFormFragment : Fragment(R.layout.fragment_medicine_form) {
    private val viewModel: MedicineViewModel by activityViewModels()
    private var expiryDay: Long? = null
    private var catalogKey: String? = null
    private var filled = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val id = requireArguments().getLong(ARG_ID)
        catalogKey = requireArguments().getString(ARG_CATALOG_KEY)
        val name = view.findViewById<TextInputEditText>(R.id.form_name)
        val quantity = view.findViewById<TextInputEditText>(R.id.form_quantity)
        val unit = view.findViewById<TextInputEditText>(R.id.form_unit)
        val note = view.findViewById<TextInputEditText>(R.id.form_note)
        val save = view.findViewById<MaterialButton>(R.id.form_save)
        val delete = view.findViewById<MaterialButton>(R.id.form_delete)
        val dateButton = view.findViewById<MaterialButton>(R.id.form_expiry)

        view.findViewById<MaterialButton>(R.id.form_back).setOnClickListener { close() }
        view.findViewById<TextView>(R.id.form_title).text =
            if (id == 0L) "Добавить лекарство" else "Изменить лекарство"

        if (id == 0L) {
            name.setText(requireArguments().getString(ARG_NAME).orEmpty())
            quantity.setText("1")
            unit.setText("шт.")
        } else {
            save.isEnabled = false
            viewModel.medicines.observe(viewLifecycleOwner) { medicines ->
                if (!filled) medicines.firstOrNull { it.id == id }?.let { medicine ->
                    fill(view, medicine)
                    filled = true
                    save.isEnabled = true
                }
            }
            delete.isVisible = true
            delete.setOnClickListener {
                viewModel.find(id)?.let { medicine ->
                    MaterialAlertDialogBuilder(requireContext())
                        .setTitle("Удалить упаковку?")
                        .setMessage("Запись исчезнет из вашей аптечки.")
                        .setNegativeButton("Отмена", null)
                        .setPositiveButton("Удалить") { _, _ ->
                            viewModel.delete(medicine)
                            close()
                        }.show()
                }
            }
        }

        savedInstanceState?.let { state ->
            if (state.containsKey(STATE_EXPIRY)) {
                expiryDay = state.getLong(STATE_EXPIRY)
                dateButton.text = "Годен до ${DayNumbers.format(expiryDay!!)}"
            }
        }
        dateButton.setOnClickListener {
            val selected = expiryDay?.let(DayNumbers::calendar) ?: Calendar.getInstance()
            DatePickerDialog(
                requireContext(),
                { _, year, month, day ->
                    expiryDay = DayNumbers.of(year, month, day)
                    dateButton.text = "Годен до ${DayNumbers.format(expiryDay!!)}"
                },
                selected.get(Calendar.YEAR),
                selected.get(Calendar.MONTH),
                selected.get(Calendar.DAY_OF_MONTH),
            ).show()
        }
        save.setOnClickListener {
            val error = viewModel.save(
                id = id,
                name = name.text?.toString().orEmpty(),
                quantityText = quantity.text?.toString().orEmpty(),
                unit = unit.text?.toString().orEmpty(),
                expiryDay = expiryDay,
                catalogKey = catalogKey,
                note = note.text?.toString().orEmpty(),
            )
            if (error == null) close()
            else view.findViewById<TextView>(R.id.form_error).apply {
                text = error
                isVisible = true
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        expiryDay?.let { outState.putLong(STATE_EXPIRY, it) }
        super.onSaveInstanceState(outState)
    }

    private fun fill(view: View, medicine: MedicineEntity) {
        view.findViewById<TextInputEditText>(R.id.form_name).setText(medicine.name)
        view.findViewById<TextInputEditText>(R.id.form_quantity).setText(medicine.quantity.toString())
        view.findViewById<TextInputEditText>(R.id.form_unit).setText(medicine.unit)
        view.findViewById<TextInputEditText>(R.id.form_note).setText(medicine.note)
        catalogKey = medicine.catalogKey
        if (expiryDay == null) expiryDay = medicine.expiryDay
        view.findViewById<MaterialButton>(R.id.form_expiry).text =
            "Годен до ${DayNumbers.format(expiryDay!!)}"
    }

    private fun close() = (requireActivity() as MainActivity).closeForm()

    companion object {
        private const val ARG_ID = "medicine_id"
        private const val ARG_NAME = "medicine_name"
        private const val ARG_CATALOG_KEY = "catalog_key"
        private const val STATE_EXPIRY = "expiry_day"

        fun newInstance(id: Long, name: String?, catalogKey: String?): MedicineFormFragment =
            MedicineFormFragment().apply {
                arguments = Bundle().apply {
                    putLong(ARG_ID, id)
                    putString(ARG_NAME, name)
                    putString(ARG_CATALOG_KEY, catalogKey)
                }
            }
    }
}
